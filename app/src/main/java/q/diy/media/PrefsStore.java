// SPDX-License-Identifier: GPL-3.0-only
// Copyright (C) 2026 YG
package q.diy.media;

import android.content.SharedPreferences;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Settings-app side writer for the keys the runtime mirror reads. Every write commits and then
 * pushes the snapshot to LSPosed / SystemUI right away, so a change takes effect without the
 * user tapping "重新同步到 LSPosed".
 */
final class PrefsStore {
    private PrefsStore() {
    }

    static void select(SharedPreferences preferences, String preset, boolean island) {
        // Each surface owns its own preset key; the other surface is never touched.
        preferences.edit()
                .putString(island ? Settings.KEY_ISLAND_PRESET : Settings.KEY_MEDIA_PRESET, preset)
                .commit();
        Settings.load(preferences);
        RemoteSync.requestSync();
    }

    static void setHeight(SharedPreferences preferences, String preset, int height, boolean island) {
        int bounded = Math.max(Settings.MIN_HEIGHT, Math.min(Settings.MAX_HEIGHT, height));
        if (Settings.isUserPreset(preset)) {
            writeUserPresets(preferences, island, UserPresets.withHeight(
                    userPresets(preferences, island), preset, bounded));
            return;
        }
        // Each surface owns its own height key; the other surface is never touched.
        preferences.edit()
                .putInt(island ? Settings.islandHeightKey(preset) : Settings.normalHeightKey(preset),
                        bounded)
                .commit();
        Settings.load(preferences);
        RemoteSync.requestSync();
    }

    static void setBoolean(SharedPreferences preferences, String key, boolean value) {
        preferences.edit().putBoolean(key, value).commit();
        Settings.load(preferences);
        RemoteSync.requestSync();
    }

    static void setXml(SharedPreferences preferences, String preset, boolean island, String xml) {
        if (Settings.isUserPreset(preset)) {
            String json = UserPresets.withXml(userPresets(preferences, island), preset, xml);
            // Saving a saved preset also refreshes the height snapshot that "恢复该预设" restores.
            json = UserPresets.withSavedHeight(json, preset, Settings.heightFor(preset, island));
            writeUserPresets(preferences, island, json);
            return;
        }
        preferences.edit()
                .putString(island ? Settings.islandXmlKey(preset) : Settings.normalXmlKey(preset),
                        xml == null ? "" : xml)
                .commit();
        Settings.load(preferences);
        RemoteSync.requestSync();
    }

    /** Restores a preset's XML and its background height to the built-in defaults. */
    static void resetPreset(SharedPreferences preferences, String preset, boolean island) {
        if (Settings.isUserPreset(preset)) {
            // A saved preset goes back to the document and height of the behaviour it copies.
            String kind = Settings.kind(preset, island);
            if (kind == null) return;
            String json = userPresets(preferences, island);
            json = UserPresets.withXml(json, preset, Settings.bundledXml(kind, island));
            json = UserPresets.withHeight(json, preset, Settings.defaultHeight(kind, island));
            writeUserPresets(preferences, island, json);
            return;
        }
        SharedPreferences.Editor editor = preferences.edit();
        editor.remove(island ? Settings.islandXmlKey(preset) : Settings.normalXmlKey(preset));
        String heightKey = island ? Settings.islandHeightKey(preset) : Settings.normalHeightKey(preset);
        int defaultHeight = Settings.defaultHeight(preset, island);
        if (defaultHeight <= 0) {
            editor.remove(heightKey);
        } else {
            editor.putInt(heightKey, defaultHeight);
        }
        editor.commit();
        Settings.load(preferences);
        RemoteSync.requestSync();
    }

    // ------------------------------------------------------------------ user presets

    /** Saves the editor's XML and its height as a new named preset of that surface. */
    static String addUserPreset(SharedPreferences preferences, boolean island, String kind,
                                String name, String xml, int height) {
        String id = UserPresets.newId();
        String json = userPresets(preferences, island);
        // Extremely unlikely collision (same millisecond): keep adding a suffix until unique.
        int suffix = 1;
        while (json.contains("\"" + id + "\"")) {
            id = id + "_" + suffix++;
        }
        writeUserPresets(preferences, island,
                UserPresets.append(json, id, name, kind, xml, height));
        return id;
    }

    static void renameUserPreset(SharedPreferences preferences, boolean island, String id,
                                 String name) {
        writeUserPresets(preferences, island,
                UserPresets.rename(userPresets(preferences, island), id, name));
    }

    /** Deletes a saved preset; if it was selected, that surface falls back to its base preset. */
    static void deleteUserPreset(SharedPreferences preferences, boolean island, String id) {
        String kind = Settings.kind(id, island);
        String json = UserPresets.remove(userPresets(preferences, island), id);
        String selectedKey = island ? Settings.KEY_ISLAND_PRESET : Settings.KEY_MEDIA_PRESET;
        boolean selected = id.equals(preferences.getString(selectedKey, ""));
        SharedPreferences.Editor editor = preferences.edit()
                .putString(island ? Settings.KEY_USER_PRESETS_ISLAND
                        : Settings.KEY_USER_PRESETS_NORMAL, json);
        if (selected) {
            editor.putString(selectedKey, UserPresets.KIND_FULL.equals(kind)
                    ? Settings.FULL : Settings.CUSTOM);
        }
        editor.commit();
        Settings.load(preferences);
        RemoteSync.requestSync();
    }

    /** Renames a built-in preset of that surface only (empty name restores the stock label). */
    static void renameBuiltinPreset(SharedPreferences preferences, boolean island, String preset,
                                    String name) {
        Map<String, String> names = new LinkedHashMap<>(
                island ? Settings.islandPresetNames : Settings.normalPresetNames);
        String trimmed = name == null ? "" : name.trim();
        if (trimmed.isEmpty()) {
            names.remove(preset);
        } else {
            names.put(preset, trimmed);
        }
        preferences.edit()
                .putString(island ? Settings.KEY_PRESET_NAMES_ISLAND
                        : Settings.KEY_PRESET_NAMES_NORMAL, UserPresets.writeNames(names))
                .commit();
        Settings.load(preferences);
        RemoteSync.requestSync();
    }

    private static String userPresets(SharedPreferences preferences, boolean island) {
        return preferences.getString(island ? Settings.KEY_USER_PRESETS_ISLAND
                : Settings.KEY_USER_PRESETS_NORMAL, "");
    }

    private static void writeUserPresets(SharedPreferences preferences, boolean island, String json) {
        preferences.edit()
                .putString(island ? Settings.KEY_USER_PRESETS_ISLAND
                        : Settings.KEY_USER_PRESETS_NORMAL, json == null ? "" : json)
                .commit();
        Settings.load(preferences);
        RemoteSync.requestSync();
    }
}
