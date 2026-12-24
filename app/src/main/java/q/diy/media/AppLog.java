// SPDX-License-Identifier: GPL-3.0-only
// Copyright (C) 2026 YG
package q.diy.media;

import android.content.Context;
import android.content.SharedPreferences;

/**
 * Module-app side diagnostics: appended to the same "diagnostics" log the SystemUI injection
 * lines go to, so the settings page shows both ends of the live-update chain. Respects the
 * diagnostics switch.
 */
final class AppLog {
    private static final int MAX_LENGTH = 24000;

    private AppLog() {
    }

    static void append(Context context, String line) {
        if (context == null || line == null) return;
        if (!Settings.diagnosticsEnabled) return;
        try {
            SharedPreferences prefs = context.getApplicationContext()
                    .getSharedPreferences(DiagReceiver.PREFS_NAME, Context.MODE_PRIVATE);
            String existing = prefs.getString(DiagReceiver.KEY_LOG, "");
            StringBuilder builder = new StringBuilder(existing == null ? "" : existing);
            builder.append(line).append('\n');
            if (builder.length() > MAX_LENGTH) {
                builder.delete(0, builder.length() - MAX_LENGTH);
            }
            prefs.edit().putString(DiagReceiver.KEY_LOG, builder.toString()).commit();
        } catch (Throwable ignored) {
            // Diagnostics must never influence normal operation.
        }
    }

    static void clear(Context context) {
        if (context == null) return;
        try {
            context.getApplicationContext()
                    .getSharedPreferences(DiagReceiver.PREFS_NAME, Context.MODE_PRIVATE)
                    .edit().remove(DiagReceiver.KEY_LOG).commit();
        } catch (Throwable ignored) {
        }
    }
}
