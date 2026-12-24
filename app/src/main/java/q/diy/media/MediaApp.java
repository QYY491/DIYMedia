// SPDX-License-Identifier: GPL-3.0-only
// Copyright (C) 2026 YG
package q.diy.media;

import android.app.Application;

import java.io.PrintWriter;
import java.io.StringWriter;

import io.github.libxposed.service.XposedService;
import io.github.libxposed.service.XposedServiceHelper;

/**
 * Module app process entry. Binds to LSPosed's remote-preference service so preference changes
 * are pushed into the live remote store that target processes read (a target-side
 * getRemotePreferences() snapshot does not observe the module app's own prefs file).
 */
public final class MediaApp extends Application implements XposedServiceHelper.OnServiceListener {
    @Override
    public void onCreate() {
        super.onCreate();
        Settings.load(getSharedPreferences(Settings.PREFS_NAME, MODE_PRIVATE));
        installCrashLogger();
        RemoteSync.install(this);
        XposedServiceHelper.registerListener(this);
        // Keep the launcher alias in sync with the saved preference (e.g. after the page was
        // opened from the LSPosed manager right after a reinstall).
        LauncherIcon.syncSaved(this);
    }

    /** Records module-app crashes in the diagnostics log so they are visible in the UI. */
    private void installCrashLogger() {
        try {
            final Thread.UncaughtExceptionHandler previous =
                    Thread.getDefaultUncaughtExceptionHandler();
            Thread.setDefaultUncaughtExceptionHandler((thread, throwable) -> {
                try {
                    Settings.load(getSharedPreferences(Settings.PREFS_NAME, MODE_PRIVATE));
                    StringWriter writer = new StringWriter();
                    throwable.printStackTrace(new PrintWriter(writer));
                    String text = writer.toString();
                    if (text.length() > 4000) text = text.substring(0, 4000);
                    AppLog.append(getApplicationContext(),
                            "[app] crash on " + thread.getName() + ":\n" + text);
                } catch (Throwable ignored) {
                }
                if (previous != null) previous.uncaughtException(thread, throwable);
            });
        } catch (Throwable ignored) {
        }
    }

    @Override
    public void onServiceBind(XposedService service) {
        RemoteSync.onServiceBind(service);
    }

    @Override
    public void onServiceDied(XposedService service) {
        RemoteSync.onServiceDied();
    }
}
