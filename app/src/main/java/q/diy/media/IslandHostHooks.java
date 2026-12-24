// SPDX-License-Identifier: GPL-3.0-only
// Copyright (C) 2026 YG
package q.diy.media;

import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.view.View;
import android.view.ViewGroup;

import java.lang.ref.WeakReference;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import java.util.concurrent.ConcurrentHashMap;

import io.github.libxposed.api.XposedInterface;
import io.github.libxposed.api.XposedModule;

/**
 * Aligns the expanded Super Island host geometry with the configured media island height.
 * Only the media player's own height is propagated; other Super Island cards keep stock sizing.
 */
final class IslandHostHooks {
    static final String CONTENT_CLASS =
            "miui.systemui.dynamicisland.window.content.DynamicIslandBaseContentView";
    private static final String PLAYER_CLASS =
            "com.android.systemui.statusbar.notification.mediaisland.PlayerIslandConstraintLayout";
    private static final String TAG = "QDiyMedia";
    private static final Set<Method> INSTALLED = ConcurrentHashMap.newKeySet();
    private static final Map<Object, HostState> HOSTS =
            Collections.synchronizedMap(new WeakHashMap<>());
    private static final Handler MAIN = new Handler(Looper.getMainLooper());
    private static volatile Method expandedSizeMethod;

    private static final class HostState {
        final WeakReference<Object> data;
        final int width;
        final int height;

        HostState(Object data, int width, int height) {
            this.data = new WeakReference<>(data);
            this.width = width;
            this.height = height;
        }
    }

    /**
     * Re-runs updateExpandedSize for islands that are currently showing the media player, so a
     * height change resizes the visible island content immediately instead of waiting for the
     * next island expand/collapse or a SystemUI restart.
     */
    static void refreshMediaIslandHeight() {
        final Method method = expandedSizeMethod;
        if (method == null) return;
        Runnable task = () -> {
            List<Map.Entry<Object, HostState>> snapshot;
            synchronized (HOSTS) {
                snapshot = new ArrayList<>(HOSTS.entrySet());
            }
            for (Map.Entry<Object, HostState> entry : snapshot) {
                Object host = entry.getKey();
                HostState state = entry.getValue();
                if (host == null || state == null) continue;
                Object data = state.data.get();
                if (data == null) continue;
                try {
                    method.invoke(host, state.width, state.height, data);
                } catch (Throwable ignored) {
                    // The next island update re-applies the height through the hook.
                }
            }
        };
        if (Looper.myLooper() == Looper.getMainLooper()) {
            task.run();
        } else {
            MAIN.post(task);
        }
    }

    private IslandHostHooks() {
    }

    static boolean install(XposedModule module, ClassLoader loader) {
        if (loader == null) return false;
        try {
            Class<?> type = Class.forName(CONTENT_CLASS, false, loader);
            int before = INSTALLED.size();
            installLoaded(module, type);
            return INSTALLED.size() > before;
        } catch (Throwable error) {
            Log.w(TAG, "Super Island host geometry hook unavailable", error);
            return false;
        }
    }

    static void installLoaded(XposedModule module, Class<?> type) throws Exception {
        for (Method method : type.getDeclaredMethods()) {
            Class<?>[] parameters = method.getParameterTypes();
            if (!"updateExpandedSize".equals(method.getName()) || parameters.length != 3
                    || parameters[0] != int.class || parameters[1] != int.class
                    || !"com.android.systemui.plugins.miui.dynamicisland.DynamicIslandData"
                    .equals(parameters[2].getName())) continue;
            // These fields are resolved once, outside the callback. Do not silently continue
            // with a broken height cap on a different plugin revision.
            Field maximum = type.getDeclaredField("expandedViewMaxHeight");
            Field actual = type.getDeclaredField("expandedViewHeight");
            maximum.setAccessible(true);
            actual.setAccessible(true);
            if (!INSTALLED.add(method)) continue;
            try {
                module.hook(method)
                        .setId("q-diy-media-island-expanded-size")
                        .setExceptionMode(XposedInterface.ExceptionMode.PROTECTIVE)
                        .intercept(chain -> {
                            Object data = chain.getArg(2);
                            Settings.ensureLoaded();
                            View content = contentView(data);
                            if (content == null) return chain.proceed();
                            View player = findPlayer(content, 0);
                            int mediaHeight = player == null ? 0
                                    : MediaLayout.requestedMediaIslandHeight(player.getContext());
                            if (mediaHeight <= 0) return chain.proceed();
                            Object host = chain.getThisObject();
                            expandedSizeMethod = method;
                            if (data != null) {
                                synchronized (HOSTS) {
                                    HOSTS.put(host, new HostState(data,
                                            (Integer) chain.getArg(0), (Integer) chain.getArg(1)));
                                }
                            }
                            int stockMaximum = maximum.getInt(host);
                            int previous = actual.getInt(host);
                            int minimum = minimumExpandedHeight(content);
                            int baseHeight = SuperIslandContentMargin.contentHeight(
                                    mediaHeight, minimum, stockMaximum, true);
                            // The stock cap is shared by media and other events. Widen it only
                            // for this call so the media height is not clipped away.
                            maximum.setInt(host, Math.max(stockMaximum, baseHeight));
                            Object result;
                            try {
                                result = chain.proceed(new Object[]{chain.getArg(0), baseHeight, data});
                            } finally {
                                maximum.setInt(host, stockMaximum);
                            }
                            int applied = actual.getInt(host);
                            if (previous != applied) {
                                Log.i(TAG, "Media island host height: " + previous + " -> "
                                        + applied + ", requested=" + baseHeight
                                        + ", player=" + player.getHeight());
                            }
                            return result;
                        });
                Log.i(TAG, "Installed Super Island host geometry hook");
            } catch (Throwable error) {
                INSTALLED.remove(method);
                throw error;
            }
        }
    }

    private static View contentView(Object data) {
        if (data == null) return null;
        try {
            Object view = data.getClass().getMethod("getView").invoke(data);
            return view instanceof View ? (View) view : null;
        } catch (ReflectiveOperationException | RuntimeException ignored) {
            return null;
        }
    }

    private static boolean isPromoted(Object data) {
        try {
            Object extras = data.getClass().getMethod("getExtras").invoke(data);
            return extras instanceof Bundle && ((Bundle) extras).getBoolean("miui.focus.isPromoted");
        } catch (ReflectiveOperationException | RuntimeException ignored) {
            return false;
        }
    }

    private static int minimumExpandedHeight(View view) {
        int id = view.getResources().getIdentifier(
                "expanded_min_height", "dimen", "miui.systemui.plugin");
        return id == 0 ? 0 : view.getResources().getDimensionPixelSize(id);
    }

    private static View findPlayer(View view, int depth) {
        if (depth > 12) return null;
        for (Class<?> type = view.getClass(); type != null; type = type.getSuperclass()) {
            if (PLAYER_CLASS.equals(type.getName())) return view;
        }
        if (view instanceof ViewGroup) {
            ViewGroup group = (ViewGroup) view;
            for (int index = 0; index < group.getChildCount(); index++) {
                View player = findPlayer(group.getChildAt(index), depth + 1);
                if (player != null) return player;
            }
        }
        return null;
    }
}
