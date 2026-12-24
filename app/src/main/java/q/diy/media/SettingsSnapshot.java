// SPDX-License-Identifier: GPL-3.0-only
// Copyright (C) 2026 YG
package q.diy.media;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.Map;
import java.util.Set;

/**
 * JSON encoding of a settings snapshot so the module app can hand the complete settings to the
 * SystemUI process in one broadcast, independent of LSPosed remote-preference delivery.
 */
final class SettingsSnapshot {
    private SettingsSnapshot() {
    }

    static String toJson(Map<String, ?> values) {
        JSONObject object = new JSONObject();
        if (values == null) return object.toString();
        for (Map.Entry<String, ?> entry : values.entrySet()) {
            String key = entry.getKey();
            Object value = entry.getValue();
            try {
                if (value instanceof Boolean || value instanceof Integer || value instanceof Long
                        || value instanceof Float || value instanceof Double
                        || value instanceof String) {
                    object.put(key, value);
                } else if (value instanceof Set) {
                    JSONArray array = new JSONArray();
                    for (Object item : (Set<?>) value) {
                        if (item instanceof String) array.put(item);
                    }
                    object.put(key, array);
                }
            } catch (JSONException ignored) {
                // Skip values JSON cannot carry; they have no runtime meaning here.
            }
        }
        return object.toString();
    }

    static Map<String, Object> fromJson(String json) {
        Map<String, Object> result = new HashMap<>();
        if (json == null || json.isEmpty()) return result;
        try {
            JSONObject object = new JSONObject(json);
            Iterator<String> keys = object.keys();
            while (keys.hasNext()) {
                String key = keys.next();
                Object value = object.opt(key);
                if (value instanceof JSONArray) {
                    JSONArray array = (JSONArray) value;
                    Set<String> strings = new HashSet<>();
                    for (int i = 0; i < array.length(); i++) {
                        Object item = array.opt(i);
                        if (item instanceof String) strings.add((String) item);
                    }
                    result.put(key, strings);
                } else if (value instanceof Number || value instanceof Boolean
                        || value instanceof String) {
                    result.put(key, value);
                }
            }
        } catch (JSONException ignored) {
            // Malformed snapshot: keep the current settings.
        }
        return result;
    }
}
