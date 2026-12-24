// SPDX-License-Identifier: GPL-3.0-only
// Copyright (C) 2026 YG
package q.diy.media;

import android.content.Context;
import android.content.SharedPreferences;
import android.util.Log;

import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicBoolean;

import io.github.libxposed.service.XposedService;

/**
 * Mirrors the module's local "media_settings" prefs into LSPosed's remote preferences store
 * through the XposedService binder. Target processes (SystemUI) hold a read-only snapshot of
 * that store and get a change callback when it is written here.
 */
final class RemoteSync {
    private static final String TAG = "QDiyMedia";

    private static final ExecutorService WORKER = Executors.newSingleThreadExecutor(runnable -> {
        Thread thread = new Thread(runnable, "QDiyMedia-remote-sync");
        thread.setDaemon(true);
        return thread;
    });
    private static final AtomicBoolean PENDING = new AtomicBoolean();

    private static volatile XposedService service;
    private static volatile String status = "未连接到 LSPosed 服务（请在 LSPosed 管理器中启用模块并勾选作用域）";
    private static volatile boolean listenerRegistered;
    private static Context appContext;
    /**
     * Strong reference: SharedPreferences keeps change listeners in a WeakHashMap, so a listener
     * that is only passed inline gets garbage-collected and stops firing. Without this field the
     * automatic push silently died and every change needed the manual "重新同步到 LSPosed" button.
     */
    private static SharedPreferences.OnSharedPreferenceChangeListener listener;

    private RemoteSync() {
    }

    static void install(Context context) {
        Context application = context.getApplicationContext();
        appContext = application != null ? application : context;
        if (listenerRegistered) return;
        listenerRegistered = true;
        try {
            SharedPreferences prefs = appContext.getSharedPreferences(Settings.PREFS_NAME, Context.MODE_PRIVATE);
            listener = (sharedPreferences, key) -> requestSync();
            prefs.registerOnSharedPreferenceChangeListener(listener);
        } catch (Throwable throwable) {
            Log.w(TAG, "local preference listener unavailable", throwable);
            listenerRegistered = false;
        }
    }

    static void onServiceBind(XposedService bound) {
        service = bound;
        try {
            status = "已连接 " + bound.getFrameworkName() + " " + bound.getFrameworkVersion()
                    + "（api " + bound.getApiVersion() + "）";
        } catch (Throwable throwable) {
            status = "已连接 LSPosed 服务";
        }
        requestSync();
    }

    static void onServiceDied() {
        service = null;
        status = "LSPosed 服务已断开，修改会在重新连接后同步";
    }

    static String status() {
        return status;
    }

    /** Queues one coalesced snapshot push; safe to call from any thread. */
    static void requestSync() {
        if (appContext == null) return;
        if (!PENDING.compareAndSet(false, true)) return;
        try {
            WORKER.execute(() -> {
                PENDING.set(false);
                boolean bound = service != null;
                String remote = "skipped";
                try {
                    remote = push(appContext);
                } catch (Throwable throwable) {
                    Log.w(TAG, "remote preference sync failed", throwable);
                    status = "同步失败：" + throwable;
                    remote = "failed";
                }
                boolean sent = broadcastSnapshot(appContext);
                AppLog.append(appContext, "[app] sync remote=" + remote + " bound=" + bound
                        + " broadcast=" + (sent ? "sent" : "failed") + " " + Settings.describe());
                // Second delivery a moment later covers a SystemUI process that is still
                // registering its receiver when the first broadcast lands.
                try {
                    Thread.sleep(600L);
                    if (broadcastSnapshot(appContext)) {
                        AppLog.append(appContext, "[app] sync broadcast retry sent");
                    }
                } catch (InterruptedException ignored) {
                    Thread.currentThread().interrupt();
                } catch (Throwable throwable) {
                    Log.w(TAG, "settings broadcast retry failed", throwable);
                }
            });
        } catch (Throwable throwable) {
            PENDING.set(false);
            Log.w(TAG, "could not schedule remote preference sync", throwable);
        }
    }

    /**
     * Hands the whole snapshot to the SystemUI process directly. This does not depend on the
     * LSPosed remote-preference pipeline: the hooked receiver applies the snapshot and reloads
     * the affected media ConstraintSets immediately.
     */
    private static boolean broadcastSnapshot(Context context) {
        SharedPreferences source = context.getSharedPreferences(Settings.PREFS_NAME, Context.MODE_PRIVATE);
        String json = SettingsSnapshot.toJson(source.getAll());
        if (json.length() > 512 * 1024) return false; // keep well inside the Binder transaction limit
        boolean sent = false;
        for (String target : new String[]{"com.android.systemui", "miui.systemui.plugin"}) {
            try {
                android.content.Intent intent = new android.content.Intent(ACTION_SETTINGS_CHANGED)
                        .setPackage(target)
                        .addFlags(android.content.Intent.FLAG_RECEIVER_FOREGROUND)
                        .putExtra(EXTRA_SNAPSHOT, json);
                context.sendBroadcast(intent);
                sent = true;
            } catch (Throwable throwable) {
                Log.w(TAG, "settings broadcast to " + target + " failed", throwable);
            }
        }
        return sent;
    }

    static final String ACTION_SETTINGS_CHANGED = "q.diy.media.SETTINGS_CHANGED";
    static final String EXTRA_SNAPSHOT = "snapshot";

    private static String push(Context context) {
        XposedService bound = service;
        if (bound == null) return "no-service";
        SharedPreferences source = context.getSharedPreferences(Settings.PREFS_NAME, Context.MODE_PRIVATE);
        Map<String, ?> snapshot = source.getAll();
        SharedPreferences remote = bound.getRemotePreferences(Settings.PREFS_NAME);
        if (remote == null) return "no-remote";
        Map<String, ?> previous = remote.getAll();
        SharedPreferences.Editor editor = remote.edit();
        boolean changed = false;
        for (String key : previous.keySet()) {
            if (!snapshot.containsKey(key)) {
                editor.remove(key);
                changed = true;
            }
        }
        for (Map.Entry<String, ?> entry : snapshot.entrySet()) {
            String key = entry.getKey();
            Object value = entry.getValue();
            if (previous.containsKey(key) && Objects.equals(previous.get(key), value)) continue;
            if (put(editor, key, value)) changed = true;
        }
        if (!changed) {
            status = serviceStatus();
            return "unchanged";
        }
        if (!editor.commit()) {
            status = "写入 LSPosed 远程偏好失败";
            return "commit-failed";
        }
        status = serviceStatus();
        return "pushed";
    }

    private static String serviceStatus() {
        XposedService bound = service;
        if (bound == null) return status;
        try {
            return "已连接 " + bound.getFrameworkName() + " " + bound.getFrameworkVersion()
                    + "（api " + bound.getApiVersion() + "），设置已同步";
        } catch (Throwable throwable) {
            return "已连接 LSPosed 服务，设置已同步";
        }
    }

    private static boolean put(SharedPreferences.Editor editor, String key, Object value) {
        if (value instanceof Boolean) {
            editor.putBoolean(key, (Boolean) value);
        } else if (value instanceof Float) {
            editor.putFloat(key, (Float) value);
        } else if (value instanceof Integer) {
            editor.putInt(key, (Integer) value);
        } else if (value instanceof Long) {
            editor.putLong(key, (Long) value);
        } else if (value instanceof String) {
            editor.putString(key, (String) value);
        } else if (value instanceof Set) {
            java.util.HashSet<String> strings = new java.util.HashSet<>();
            for (Object item : (Set<?>) value) {
                if (item instanceof String) strings.add((String) item);
            }
            editor.putStringSet(key, strings);
        } else {
            return false;
        }
        return true;
    }
}
