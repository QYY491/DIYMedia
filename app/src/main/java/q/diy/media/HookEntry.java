// SPDX-License-Identifier: GPL-3.0-only
// Copyright (C) 2026 YG
package q.diy.media;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.SharedPreferences;
import android.os.Handler;
import android.os.Looper;

import java.util.concurrent.atomic.AtomicBoolean;

import io.github.libxposed.api.XposedModule;
import io.github.libxposed.api.XposedModuleInterface;

/**
 * libxposed API 102 entry point. Scope: com.android.systemui and miui.systemui.plugin only.
 * The module exposes just the media notification / Super Island layout preset features.
 */
public final class HookEntry extends XposedModule {
    private static final String SYSTEM_UI = "com.android.systemui";
    private static final String SYSTEM_UI_PLUGIN = "miui.systemui.plugin";
    private static final String PREFS_NAME = Settings.PREFS_NAME;
    private static final long RETRY_DELAY_MS = 5000L;

    private SystemUiHooks hooks;
    private static final AtomicBoolean RECEIVER_REGISTERED = new AtomicBoolean();

    @Override
    public void onModuleLoaded(XposedModuleInterface.ModuleLoadedParam param) {
        Diag.bind(this);
        Diag.info("module loaded: process=" + param.getProcessName()
                + ", systemServer=" + param.isSystemServer()
                + ", api=" + getApiVersion()
                + ", framework=" + getFrameworkName() + " " + getFrameworkVersion());
    }

    @Override
    public void onPackageLoaded(XposedModuleInterface.PackageLoadedParam param) {
        String packageName = param.getPackageName();
        if (!SYSTEM_UI.equals(packageName) && !SYSTEM_UI_PLUGIN.equals(packageName)) return;
        Diag.bind(this);
        Diag.info("onPackageLoaded: " + packageName);
        attachSettings(packageName);
        RefreshRegistry.resetBaseline();
        if (SYSTEM_UI.equals(packageName)) {
            // HyperOS creates the MIUISystemUIPlugin class loader very early; the factory hook
            // has to be in place before that happens, not at PackageReady.
            try {
                hooks().installPluginFactoryHook(param.getDefaultClassLoader());
            } catch (Throwable throwable) {
                Diag.warn("early plugin factory hook failed", throwable);
            }
        }
    }

    @Override
    public void onPackageReady(XposedModuleInterface.PackageReadyParam param) {
        String packageName = param.getPackageName();
        if (!SYSTEM_UI.equals(packageName) && !SYSTEM_UI_PLUGIN.equals(packageName)) return;
        Diag.bind(this);
        Diag.attachApplication();
        Diag.info("onPackageReady: " + packageName);
        attachSettings(packageName);
        registerSettingsReceiver();
        ClassLoader classLoader = param.getClassLoader();
        SystemUiHooks installed = hooks();
        if (SYSTEM_UI.equals(packageName)) {
            installed.installClasses(classLoader);
            installed.installPluginFactoryHook(classLoader);
            // Classes that are not yet resolvable at startup (newer HyperOS builds) are retried
            // once after the first frames have settled.
            scheduleRetry(installed, classLoader);
        } else {
            installed.installPluginClasses(classLoader);
        }
        Diag.info("hooks installed for " + packageName);
    }

    private void scheduleRetry(SystemUiHooks installed, ClassLoader classLoader) {
        try {
            new Handler(Looper.getMainLooper()).postDelayed(() -> {
                try {
                    installed.installClasses(classLoader);
                    installed.installPluginFactoryHook(classLoader);
                } catch (Throwable throwable) {
                    Diag.warn("hook retry failed", throwable);
                }
            }, RETRY_DELAY_MS);
        } catch (Throwable throwable) {
            Diag.warn("could not schedule hook retry", throwable);
        }
    }

    /**
     * The module app broadcasts a full settings snapshot after every change. This receiver
     * applies it directly, so a layout edit takes effect without restarting SystemUI even when
     * LSPosed's remote-preference callback does not arrive.
     */
    private void registerSettingsReceiver() {
        registerSettingsReceiver(0);
    }

    private void registerSettingsReceiver(int attempt) {
        Context context = Diag.currentApplication();
        if (context == null) {
            Diag.attachApplication();
            context = Diag.currentApplication();
        }
        if (context == null) {
            retrySettingsReceiver(attempt);
            return;
        }
        if (!RECEIVER_REGISTERED.compareAndSet(false, true)) return;
        try {
            BroadcastReceiver receiver = new BroadcastReceiver() {
                @Override
                public void onReceive(Context ctx, Intent intent) {
                    try {
                        String snapshot = intent == null ? null
                                : intent.getStringExtra(RemoteSync.EXTRA_SNAPSHOT);
                        if (snapshot == null) return;
                        Settings.applySnapshot(SettingsSnapshot.fromJson(snapshot));
                        Diag.info("settings snapshot received: " + Settings.describe());
                    } catch (Throwable throwable) {
                        Diag.warn("settings snapshot rejected", throwable);
                    }
                }
            };
            Context application = context.getApplicationContext();
            (application != null ? application : context).registerReceiver(receiver,
                    new IntentFilter(RemoteSync.ACTION_SETTINGS_CHANGED), Context.RECEIVER_EXPORTED);
            Diag.info("settings snapshot receiver registered");
        } catch (Throwable throwable) {
            RECEIVER_REGISTERED.set(false);
            Diag.warn("settings snapshot receiver unavailable", throwable);
            retrySettingsReceiver(attempt);
        }
    }

    /** Application or main looper may not be ready yet when the package becomes ready. */
    private void retrySettingsReceiver(int attempt) {
        if (attempt >= 10) return;
        try {
            new Handler(Looper.getMainLooper()).postDelayed(
                    () -> registerSettingsReceiver(attempt + 1), 1500L);
        } catch (Throwable ignored) {
            // The settings change path still works through remote preferences.
        }
    }

    private void attachSettings(String packageName) {
        try {
            SharedPreferences preferences = getRemotePreferences(PREFS_NAME);
            Settings.attach(preferences);
            Diag.info("prefs " + packageName + ": " + Settings.describe());
        } catch (Throwable throwable) {
            Diag.warn("remote preferences unavailable for " + packageName, throwable);
        }
    }

    private synchronized SystemUiHooks hooks() {
        if (hooks == null) hooks = new SystemUiHooks(this);
        return hooks;
    }
}
