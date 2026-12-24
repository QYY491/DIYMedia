// SPDX-License-Identifier: GPL-3.0-only
// Copyright (C) 2026 YG
package q.diy.media;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;

/** Stores the batched injection report sent by target processes for the settings page. */
public final class DiagReceiver extends BroadcastReceiver {
    static final String PREFS_NAME = "diagnostics";
    static final String KEY_LOG = "log";
    private static final int MAX_STORED = 24000;

    @Override
    public void onReceive(Context context, Intent intent) {
        if (context == null || intent == null) return;
        String lines = intent.getStringExtra("lines");
        if (lines == null || lines.isEmpty()) return;
        try {
            SharedPreferences preferences = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
            String existing = preferences.getString(KEY_LOG, "");
            String next = (existing == null ? "" : existing) + lines;
            if (next.length() > MAX_STORED) next = next.substring(next.length() - MAX_STORED);
            preferences.edit().putString(KEY_LOG, next).commit();
        } catch (Throwable ignored) {
        }
    }
}
