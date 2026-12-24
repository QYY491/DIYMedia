// SPDX-License-Identifier: GPL-3.0-only
// Copyright (C) 2026 YG
package q.diy.media;

import android.content.Context;
import android.content.SharedPreferences;
import android.net.Uri;

import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.HashSet;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Exports / imports every module preference as one JSON document. The target document is chosen
 * by the user through the system file picker (SAF), so no storage permission is needed.
 */
final class BackupStore {
    private static final String FORMAT = "q.diy.media.backup";
    private static final int MAX_BYTES = 4 * 1024 * 1024;

    private BackupStore() {
    }

    /** Writes all preferences of {@code prefs} to {@code uri}; returns the number of entries. */
    static int write(Context context, SharedPreferences prefs, Uri uri) throws Exception {
        Map<String, ?> values = prefs.getAll();
        JSONObject root = new JSONObject();
        root.put("format", FORMAT);
        root.put("version", 1);
        root.put("created", System.currentTimeMillis());
        root.put("values", new JSONObject(SettingsSnapshot.toJson(values)));
        byte[] data = root.toString(2).getBytes(StandardCharsets.UTF_8);
        OutputStream stream = context.getContentResolver().openOutputStream(uri, "wt");
        if (stream == null) throw new IOException("无法打开输出流");
        try {
            stream.write(data);
            stream.flush();
        } finally {
            stream.close();
        }
        return values.size();
    }

    /** Replaces the preferences of {@code prefs} with the document at {@code uri}. */
    static int restore(Context context, SharedPreferences prefs, Uri uri) throws Exception {
        JSONObject root = new JSONObject(readText(context, uri));
        if (!FORMAT.equals(root.optString("format"))) {
            throw new IllegalArgumentException("这不是本模块导出的备份文件");
        }
        JSONObject values = root.optJSONObject("values");
        if (values == null) throw new IllegalArgumentException("备份文件里没有 values 字段");
        Map<String, Object> restored = SettingsSnapshot.fromJson(values.toString());
        if (restored.isEmpty()) throw new IllegalArgumentException("备份文件里没有可恢复的设置");
        SharedPreferences.Editor editor = prefs.edit();
        editor.clear();
        int count = 0;
        for (Map.Entry<String, Object> entry : restored.entrySet()) {
            if (writeValue(editor, entry.getKey(), entry.getValue())) count++;
        }
        if (!editor.commit()) throw new IOException("写入本模块设置失败");
        return count;
    }

    static String fileName(Uri uri) {
        String last = uri.getLastPathSegment();
        if (last == null || last.isEmpty()) return uri.toString();
        int slash = last.lastIndexOf('/');
        return slash >= 0 ? last.substring(slash + 1) : last;
    }

    static String stamp() {
        return new SimpleDateFormat("yyyyMMdd-HHmm", Locale.US).format(new Date());
    }

    private static String readText(Context context, Uri uri) throws Exception {
        InputStream stream = context.getContentResolver().openInputStream(uri);
        if (stream == null) throw new IOException("无法打开输入流");
        try {
            ByteArrayOutputStream buffer = new ByteArrayOutputStream();
            byte[] chunk = new byte[8192];
            while (true) {
                int read = stream.read(chunk);
                if (read < 0) break;
                buffer.write(chunk, 0, read);
                if (buffer.size() > MAX_BYTES) throw new IOException("备份文件过大");
            }
            return new String(buffer.toByteArray(), StandardCharsets.UTF_8);
        } finally {
            stream.close();
        }
    }

    private static boolean writeValue(SharedPreferences.Editor editor, String key, Object value) {
        if (key == null || key.isEmpty() || value == null) return false;
        if (value instanceof Boolean) {
            editor.putBoolean(key, (Boolean) value);
        } else if (value instanceof Integer) {
            editor.putInt(key, (Integer) value);
        } else if (value instanceof Long) {
            editor.putLong(key, (Long) value);
        } else if (value instanceof Float) {
            editor.putFloat(key, (Float) value);
        } else if (value instanceof Number) {
            double number = ((Number) value).doubleValue();
            if (!Double.isNaN(number) && !Double.isInfinite(number)
                    && number == Math.rint(number)
                    && number >= Integer.MIN_VALUE && number <= Integer.MAX_VALUE) {
                editor.putInt(key, (int) number);
            } else {
                editor.putFloat(key, (float) number);
            }
        } else if (value instanceof String) {
            editor.putString(key, (String) value);
        } else if (value instanceof Set) {
            Set<String> strings = new HashSet<>();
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
