// SPDX-License-Identifier: GPL-3.0-only
// Copyright (C) 2026 YG
package q.diy.media;

import android.content.Context;
import android.content.Intent;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.util.Log;

import io.github.libxposed.api.XposedModule;

/**
 * Target-process diagnostics. Every line goes to logcat, to the LSPosed log (through
 * XposedInterface#log) and, batched, to the module app's own "诊断" section so the user can
 * inspect injection state without adb. Logging is limited to install milestones, settings
 * changes and sampled patch calls, never per-frame paths.
 */
final class Diag {
    static final String TAG = "QDiyMedia";
    static final String ACTION = "q.diy.media.DIAG";
    private static final String MODULE_PACKAGE = "q.diy.media";
    private static final long FLUSH_DELAY_MS = 1200L;
    private static final int MAX_BUFFER = 16000;

    private static final StringBuilder BUFFER = new StringBuilder();
    private static volatile XposedModule module;
    private static volatile Context appContext;
    private static volatile Handler handler;
    private static volatile boolean flushScheduled;

    private Diag() {
    }

    static void bind(XposedModule xposedModule) {
        if (xposedModule != null) module = xposedModule;
    }

    static void attachApplication() {
        Context context = currentApplication();
        if (context != null) {
            Context application = context.getApplicationContext();
            appContext = application != null ? application : context;
        }
    }

    static Context currentApplication() {
        try {
            Class<?> activityThread = Class.forName("android.app.ActivityThread");
            Object application = activityThread.getMethod("currentApplication").invoke(null);
            if (application instanceof Context) return (Context) application;
        } catch (Throwable ignored) {
            // Application not attached yet; the next milestone retries.
        }
        return null;
    }

    static void info(String message) {
        log(Log.INFO, message);
    }

    static void warn(String message, Throwable throwable) {
        log(Log.WARN, message + ": " + throwable);
    }

    static void log(int level, String message) {
        if (!Settings.diagnosticsEnabled) return;
        try {
            Log.println(level, TAG, message);
        } catch (Throwable ignored) {
        }
        XposedModule xposedModule = module;
        if (xposedModule != null) {
            try {
                xposedModule.log(level, TAG, message);
            } catch (Throwable ignored) {
            }
        }
        synchronized (BUFFER) {
            if (BUFFER.length() > MAX_BUFFER) BUFFER.setLength(0);
            BUFFER.append(SystemClock.elapsedRealtime() / 1000L).append("s ")
                    .append(message).append('\n');
        }
        scheduleFlush();
    }

    private static void scheduleFlush() {
        if (flushScheduled) return;
        try {
            Handler main = handler;
            if (main == null) {
                main = new Handler(Looper.getMainLooper());
                handler = main;
            }
            flushScheduled = true;
            main.postDelayed(Diag::flush, FLUSH_DELAY_MS);
        } catch (Throwable ignored) {
            flushScheduled = false;
        }
    }

    private static void flush() {
        flushScheduled = false;
        if (!Settings.diagnosticsEnabled) {
            synchronized (BUFFER) { BUFFER.setLength(0); }
            return;
        }
        String text;
        synchronized (BUFFER) {
            if (BUFFER.length() == 0) return;
            text = BUFFER.toString();
            BUFFER.setLength(0);
        }
        Context context = appContext;
        if (context == null) {
            attachApplication();
            context = appContext;
        }
        if (context == null) return;
        try {
            Intent intent = new Intent(ACTION)
                    .setPackage(MODULE_PACKAGE)
                    .addFlags(Intent.FLAG_RECEIVER_FOREGROUND)
                    .putExtra("lines", text);
            context.sendBroadcast(intent);
        } catch (Throwable ignored) {
        }
    }
}
