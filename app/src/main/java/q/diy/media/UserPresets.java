// SPDX-License-Identifier: GPL-3.0-only
// Copyright (C) 2026 YG
package q.diy.media;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * User-defined presets. The whole list of one surface lives in a single preference that holds a
 * JSON array, so one string write keeps the list order, every name and every preset's XML plus
 * its background height together and the existing snapshot sync carries them to SystemUI.
 */
final class UserPresets {
    /** Behaves exactly like 自定义: the XML is an incremental patch over the stock ConstraintSet. */
    static final String KIND_CUSTOM = "custom";
    /** Behaves exactly like 完全自定义: the XML replaces the whole document. */
    static final String KIND_FULL = "full";

    static final class Preset {
        final String id;
        final String name;
        final String kind;
        final String xml;
        /** Live background height of the preset (the height slider writes here). */
        final int height;
        /**
         * Height captured by the last "save" of the preset (保存为预设 / 保存 XML). "恢复该预设"
         * writes this back over {@link #height}, so the height saved with the preset can be
         * restored independently of later slider moves.
         */
        final int savedHeight;

        Preset(String id, String name, String kind, String xml, int height, int savedHeight) {
            this.id = id;
            this.name = name;
            this.kind = kind;
            this.xml = xml;
            this.height = height;
            this.savedHeight = savedHeight;
        }
    }

    private UserPresets() {
    }

    static String newId() {
        return "u_" + Long.toString(System.currentTimeMillis(), 36);
    }

    static List<Preset> parse(String json) {
        if (json == null || json.trim().isEmpty()) return Collections.emptyList();
        List<Preset> list = new ArrayList<>();
        try {
            JSONArray array = new JSONArray(json);
            for (int index = 0; index < array.length(); index++) {
                JSONObject item = array.optJSONObject(index);
                if (item == null) continue;
                String id = item.optString("id", "");
                if (id.isEmpty()) continue;
                String kind = KIND_FULL.equals(item.optString("kind", "")) ? KIND_FULL : KIND_CUSTOM;
                String name = item.optString("name", "");
                if (name.trim().isEmpty()) name = kind.equals(KIND_FULL) ? "完全自定义" : "自定义";
                int height = clamp(item.optInt("height", 0));
                // Backups written before savedHeight existed: the stored height is the saved one.
                int saved = item.has("savedHeight") ? clamp(item.optInt("savedHeight", height))
                        : height;
                list.add(new Preset(id, name, kind, item.optString("xml", ""), height, saved));
            }
        } catch (Throwable ignored) {
            return Collections.emptyList();
        }
        return Collections.unmodifiableList(list);
    }

    static String write(List<Preset> presets) {
        if (presets == null || presets.isEmpty()) return "";
        try {
            JSONArray array = new JSONArray();
            for (Preset preset : presets) {
                JSONObject item = new JSONObject();
                item.put("id", preset.id);
                item.put("name", preset.name);
                item.put("kind", preset.kind);
                item.put("height", preset.height);
                item.put("savedHeight", preset.savedHeight);
                item.put("xml", preset.xml == null ? "" : preset.xml);
                array.put(item);
            }
            return array.toString();
        } catch (Throwable ignored) {
            return "";
        }
    }

    static String append(String json, String id, String name, String kind, String xml, int height) {
        List<Preset> list = new ArrayList<>(parse(json));
        int bounded = clamp(height);
        list.add(new Preset(id, name, kind, xml == null ? "" : xml, bounded, bounded));
        return write(list);
    }

    static String rename(String json, String id, String name) {
        List<Preset> list = new ArrayList<>(parse(json));
        boolean changed = false;
        for (int index = 0; index < list.size(); index++) {
            Preset preset = list.get(index);
            if (!preset.id.equals(id)) continue;
            list.set(index, new Preset(preset.id, name, preset.kind, preset.xml, preset.height,
                    preset.savedHeight));
            changed = true;
        }
        return changed ? write(list) : json;
    }

    static String remove(String json, String id) {
        List<Preset> list = new ArrayList<>(parse(json));
        list.removeIf(preset -> preset.id.equals(id));
        return write(list);
    }

    static String withXml(String json, String id, String xml) {
        List<Preset> list = new ArrayList<>(parse(json));
        for (int index = 0; index < list.size(); index++) {
            Preset preset = list.get(index);
            if (preset.id.equals(id)) {
                list.set(index, new Preset(preset.id, preset.name, preset.kind,
                        xml == null ? "" : xml, preset.height, preset.savedHeight));
            }
        }
        return write(list);
    }

    static String withHeight(String json, String id, int height) {
        List<Preset> list = new ArrayList<>(parse(json));
        for (int index = 0; index < list.size(); index++) {
            Preset preset = list.get(index);
            if (preset.id.equals(id)) {
                list.set(index, new Preset(preset.id, preset.name, preset.kind, preset.xml,
                        clamp(height), preset.savedHeight));
            }
        }
        return write(list);
    }

    /** Records the height of the last explicit save ("保存 XML" refreshes the snapshot). */
    static String withSavedHeight(String json, String id, int height) {
        List<Preset> list = new ArrayList<>(parse(json));
        for (int index = 0; index < list.size(); index++) {
            Preset preset = list.get(index);
            if (preset.id.equals(id)) {
                list.set(index, new Preset(preset.id, preset.name, preset.kind, preset.xml,
                        preset.height, clamp(height)));
            }
        }
        return write(list);
    }

    static int clamp(int height) {
        if (height <= 0) return 150;
        return Math.max(Settings.MIN_HEIGHT, Math.min(Settings.MAX_HEIGHT, height));
    }

    // ------------------------------------------------------------------ built-in rename map

    /** Name overrides of the built-in presets of one surface: {"large_cover":"我的大封面"}. */
    static Map<String, String> parseNames(String json) {
        if (json == null || json.trim().isEmpty()) return Collections.emptyMap();
        Map<String, String> names = new LinkedHashMap<>();
        try {
            JSONObject object = new JSONObject(json);
            java.util.Iterator<String> keys = object.keys();
            while (keys.hasNext()) {
                String key = keys.next();
                String value = object.optString(key, "");
                if (value != null && !value.trim().isEmpty()) names.put(key, value);
            }
        } catch (Throwable ignored) {
            return Collections.emptyMap();
        }
        return Collections.unmodifiableMap(names);
    }

    static String writeNames(Map<String, String> names) {
        if (names == null || names.isEmpty()) return "";
        try {
            JSONObject object = new JSONObject();
            for (Map.Entry<String, String> entry : names.entrySet()) {
                object.put(entry.getKey(), entry.getValue());
            }
            return object.toString();
        } catch (Throwable ignored) {
            return "";
        }
    }
}
