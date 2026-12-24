// SPDX-License-Identifier: GPL-3.0-only
// Copyright (C) 2026 YG
package q.diy.media;

import android.content.SharedPreferences;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Runtime mirror of the module settings. The settings UI writes the very same keys into the
 * module's own SharedPreferences; LSPosed hands that file to target processes as remote
 * preferences. Values are plain scalars (no Context, View or Resources references).
 */
final class Settings {
    static final String PREFS_NAME = "media_settings";

    static final String SYSTEM = "system";
    static final String COMPACT = "compact";
    static final String LARGE_COVER = "large_cover";
    static final String STANDARD = "standard";
    static final String CUSTOM = "custom";
    /** 完全自定义：整份 miui_media_session_normal / miui_media_session_island_normal 被替换。 */
    static final String FULL = "full";
    static final String[] PRESETS = {SYSTEM, COMPACT, LARGE_COVER, STANDARD, CUSTOM, FULL};

    static final String KEY_MEDIA_PRESET = "media_layout_preset";
    static final String KEY_ISLAND_PRESET = "media_island_layout_preset";
    static final String KEY_DISABLE = "disable_media_island_hooks";
    /** 息屏显示（Full AOD）下保持媒体卡片展开，不折叠成紧凑息屏样式。默认开启。 */
    static final String KEY_AOD_KEEP_EXPANDED = "aod_disable_media_card_collapsing";
    /** 是否生成诊断记录（日志/回传）。关闭后目标进程与模块 App 都不再写入诊断记录。 */
    static final String KEY_DIAGNOSTICS = "diagnostics_enabled";
    /** 隐藏桌面图标（仅桌面图标，LSPosed 管理器的模块入口仍可用）。 */
    static final String KEY_HIDE_ICON = "hide_launcher_icon";
    /** 每个表面自己保存的预设（JSON 数组）与自带预设的名称覆盖（JSON 对象）。 */
    static final String KEY_USER_PRESETS_NORMAL = "user_presets_normal";
    static final String KEY_USER_PRESETS_ISLAND = "user_presets_island";
    static final String KEY_PRESET_NAMES_NORMAL = "preset_names_normal";
    static final String KEY_PRESET_NAMES_ISLAND = "preset_names_island";

    /** 用户保存的预设 id 前缀（自带预设名都不以它开头）。 */
    static final String USER_PREFIX = "u_";

    static final int MIN_HEIGHT = 80;
    static final int MAX_HEIGHT = 240;
    static final int FULL_AOD_HEIGHT_DP = 80;

    // ---------------------------------------------------------------- built-in defaults
    // The defaults below are the shipped preset configuration: notification = large_cover,
    // island = large_cover, with the per-preset heights and ConstraintSet documents in DefaultPresets.
    static volatile String mediaLayoutPreset = LARGE_COVER;
    /** 超级岛自己的预设：与媒体通知互不影响。 */
    static volatile String mediaIslandLayoutPreset = LARGE_COVER;
    static volatile boolean disableMediaIslandHooks = false;
    static volatile boolean aodKeepExpanded = true;
    static volatile boolean diagnosticsEnabled = false;
    static volatile boolean hideLauncherIcon = false;

    static volatile int systemMediaHeight = 185;
    static volatile int compactMediaHeight = 84;
    static volatile int largeCoverMediaHeight = 132;
    static volatile int standardMediaHeight = 150;
    static volatile int customMediaHeight = 185;

    // Island heights (dp): each preset has its own island default, never shared with the
    // notification surface.
    static volatile int systemMediaIslandHeight = 168;
    static volatile int compactMediaIslandHeight = 84;
    static volatile int largeCoverMediaIslandHeight = 132;
    static volatile int standardMediaIslandHeight = 150;
    static volatile int customMediaIslandHeight = 168;

    static volatile String systemMediaXml = "";
    static volatile String compactMediaXml = DefaultPresets.COMPACT_NORMAL;
    static volatile String largeCoverMediaXml = DefaultPresets.LARGE_COVER_NORMAL;
    static volatile String standardMediaXml = "";
    static volatile String customMediaConstraintSetXml = DefaultPresets.CUSTOM_NORMAL;

    static volatile String systemMediaIslandXml = "";
    static volatile String compactMediaIslandXml = DefaultPresets.COMPACT_ISLAND;
    static volatile String largeCoverMediaIslandXml = DefaultPresets.LARGE_COVER_ISLAND;
    static volatile String standardMediaIslandXml = DefaultPresets.STANDARD_ISLAND;
    static volatile String customMediaIslandConstraintSetXml = "";
    /** 完全自定义（整份替换）的 XML：媒体通知 / 超级岛。 */
    static volatile String fullMediaConstraintSetXml = DefaultPresets.FULL_NORMAL;
    static volatile String fullMediaIslandConstraintSetXml = DefaultPresets.FULL_ISLAND;
    /** 完全自定义的高度（有高度滑杆，默认取系统 185dp / 168dp）。 */
    static volatile int fullMediaHeight = 185;
    static volatile int fullMediaIslandHeight = 168;

    // User presets saved from the 自定义 / 完全自定义 editors, one JSON array per surface plus the
    // parsed view used by the runtime lookups below.
    static volatile String userPresetsNormal = "";
    static volatile String userPresetsIsland = "";
    static volatile List<UserPresets.Preset> normalPresetList = Collections.emptyList();
    static volatile List<UserPresets.Preset> islandPresetList = Collections.emptyList();
    /** 自带预设被改名后的显示名（按表面分开，键为 preset 名，值为新名字）。 */
    static volatile Map<String, String> normalPresetNames = Collections.emptyMap();
    static volatile Map<String, String> islandPresetNames = Collections.emptyMap();

    // Runtime-only state: aodActive mirrors what SystemUI reported; inFullAod means the media
    // card should use the compact Full AOD presentation (aodActive && !keepExpandedInAod()).
    static volatile boolean aodActive = false;
    static volatile boolean inFullAod = false;

    /** Bumped on every applied settings snapshot so cached ConstraintSets can detect staleness. */
    static volatile int generation;

    private static final AtomicBoolean LISTENING = new AtomicBoolean();
    private static volatile SharedPreferences attached;

    private Settings() {
    }

    /** Whether Full AOD must keep the notification media card expanded (HyperLyric behaviour). */
    static boolean keepExpandedInAod() {
        return aodKeepExpanded && !disableMediaIslandHooks;
    }

    static String normalHeightKey(String preset) {
        return preset + "_media_height";
    }

    static String islandHeightKey(String preset) {
        return preset + "_media_island_height";
    }

    static String normalXmlKey(String preset) {
        if (CUSTOM.equals(preset)) return "custom_media_constraint_set_xml";
        if (FULL.equals(preset)) return "full_media_constraint_set_xml";
        return preset + "_media_xml";
    }

    static String islandXmlKey(String preset) {
        if (CUSTOM.equals(preset)) return "custom_media_island_constraint_set_xml";
        if (FULL.equals(preset)) return "full_media_island_constraint_set_xml";
        return preset + "_media_island_xml";
    }

    /** 完全自定义：该预设不是增量补丁，而是整份替换系统加载的 ConstraintSet。 */
    static boolean isFullCustom(String preset, boolean island) {
        if (FULL.equals(preset)) return true;
        UserPresets.Preset user = userPreset(preset, island);
        return user != null && UserPresets.KIND_FULL.equals(user.kind);
    }

    static boolean isFullCustom(String preset) {
        return isFullCustom(preset, false);
    }

    static void attach(SharedPreferences preferences) {
        if (preferences == null) return;
        load(preferences);
        attached = preferences;
        if (LISTENING.compareAndSet(false, true)) {
            try {
                // Strong reference: SharedPreferences holds listeners weakly, so an inline
                // lambda would be collected and stop firing.
                listener = (p, key) -> {
                    load(p);
                    Diag.info("prefs changed: key=" + key + " " + describe());
                    RefreshRegistry.onSettingsChanged();
                };
                preferences.registerOnSharedPreferenceChangeListener(listener);
            } catch (RuntimeException ignored) {
                LISTENING.set(false);
            }
        }
    }

    private static SharedPreferences.OnSharedPreferenceChangeListener listener;

    /** Compact one-line snapshot for diagnostics; never contains XML bodies. */
    static String describe() {
        int xmlLength = (systemMediaXml + compactMediaXml + largeCoverMediaXml + standardMediaXml
                + customMediaConstraintSetXml + fullMediaConstraintSetXml + systemMediaIslandXml
                + compactMediaIslandXml + largeCoverMediaIslandXml + standardMediaIslandXml
                + customMediaIslandConstraintSetXml + fullMediaIslandConstraintSetXml).length();
        return "preset=" + mediaLayoutPreset
                + ",islandPreset=" + (mediaIslandLayoutPreset == null || mediaIslandLayoutPreset.isEmpty()
                        ? STANDARD : mediaIslandLayoutPreset)
                + ",heights=" + activeHeight(false) + "/" + activeHeight(true)
                + ",xmlChars=" + xmlLength
                + ",aodKeepExpanded=" + aodKeepExpanded
                + ",aodActive=" + aodActive
                + ",diag=" + diagnosticsEnabled
                + ",disable=" + disableMediaIslandHooks
                + ",userPresets=" + normalPresetList.size() + "/" + islandPresetList.size();
    }

    static void ensureLoaded() {
        SharedPreferences preferences = attached;
        if (preferences != null && !LOADED) {
            load(preferences);
        }
    }

    private static volatile boolean LOADED;

    static synchronized void load(SharedPreferences preferences) {
        if (preferences == null) return;
        try {
            applyValues(preferences.getAll());
        } catch (Throwable ignored) {
            // Keep the last usable snapshot; the next remote-preferences change retries.
        }
    }

    /**
     * Applies a snapshot pushed directly by the module app (broadcast / remote preferences) and
     * immediately refreshes the surfaces whose settings changed.
     */
    static synchronized void applySnapshot(Map<String, ?> values) {
        if (values == null) return;
        try {
            applyValues(values);
        } catch (Throwable ignored) {
            return;
        }
        RefreshRegistry.onSettingsChanged();
    }

    private static void applyValues(Map<String, ?> values) {
        // User presets first: the selected preset may be one of them.
        userPresetsNormal = string(values, KEY_USER_PRESETS_NORMAL, "");
        userPresetsIsland = string(values, KEY_USER_PRESETS_ISLAND, "");
        normalPresetList = UserPresets.parse(userPresetsNormal);
        islandPresetList = UserPresets.parse(userPresetsIsland);
        normalPresetNames = UserPresets.parseNames(string(values, KEY_PRESET_NAMES_NORMAL, ""));
        islandPresetNames = UserPresets.parseNames(string(values, KEY_PRESET_NAMES_ISLAND, ""));

        mediaLayoutPreset = normalizePreset(string(values, KEY_MEDIA_PRESET, LARGE_COVER), false, LARGE_COVER);
        mediaIslandLayoutPreset = normalizePreset(string(values, KEY_ISLAND_PRESET, LARGE_COVER), true, LARGE_COVER);
        disableMediaIslandHooks = bool(values, KEY_DISABLE, false);
        aodKeepExpanded = bool(values, KEY_AOD_KEEP_EXPANDED, true);
        diagnosticsEnabled = bool(values, KEY_DIAGNOSTICS, false);
        hideLauncherIcon = bool(values, KEY_HIDE_ICON, false);

        systemMediaHeight = bounded(intValue(values, "system_media_height", 185), 185);
        compactMediaHeight = bounded(intValue(values, "compact_media_height", 84), 84);
        largeCoverMediaHeight = bounded(intValue(values, "large_cover_media_height", 132), 132);
        standardMediaHeight = bounded(intValue(values, "standard_media_height", 150), 150);
        customMediaHeight = bounded(intValue(values, "custom_media_height", 185), 185);

        systemMediaIslandHeight = bounded(intValue(values, "system_media_island_height", 168), 168);
        compactMediaIslandHeight = bounded(intValue(values, "compact_media_island_height", 84), 84);
        largeCoverMediaIslandHeight =
                bounded(intValue(values, "large_cover_media_island_height", 132), 132);
        standardMediaIslandHeight =
                bounded(intValue(values, "standard_media_island_height", 150), 150);
        customMediaIslandHeight = bounded(intValue(values, "custom_media_island_height", 168), 168);

        systemMediaXml = string(values, "system_media_xml", "");
        compactMediaXml = string(values, "compact_media_xml", DefaultPresets.COMPACT_NORMAL);
        largeCoverMediaXml = string(values, "large_cover_media_xml", DefaultPresets.LARGE_COVER_NORMAL);
        standardMediaXml = string(values, "standard_media_xml", "");
        customMediaConstraintSetXml =
                string(values, "custom_media_constraint_set_xml", DefaultPresets.CUSTOM_NORMAL);

        systemMediaIslandXml = string(values, "system_media_island_xml", "");
        compactMediaIslandXml =
                string(values, "compact_media_island_xml", DefaultPresets.COMPACT_ISLAND);
        largeCoverMediaIslandXml =
                string(values, "large_cover_media_island_xml", DefaultPresets.LARGE_COVER_ISLAND);
        standardMediaIslandXml =
                string(values, "standard_media_island_xml", DefaultPresets.STANDARD_ISLAND);
        customMediaIslandConstraintSetXml =
                string(values, "custom_media_island_constraint_set_xml", "");
        fullMediaConstraintSetXml =
                string(values, "full_media_constraint_set_xml", DefaultPresets.FULL_NORMAL);
        fullMediaIslandConstraintSetXml =
                string(values, "full_media_island_constraint_set_xml", DefaultPresets.FULL_ISLAND);
        fullMediaHeight = bounded(intValue(values, "full_media_height", STOCK_MEDIA_HEIGHT),
                STOCK_MEDIA_HEIGHT);
        fullMediaIslandHeight = bounded(intValue(values, "full_media_island_height", 168), 168);
        LOADED = true;
        generation++;
    }

    private static String normalizePreset(String value) {
        return normalizePreset(value, false, LARGE_COVER);
    }

    /** A valid selection is a built-in preset name or a user preset saved on that same surface. */
    private static String normalizePreset(String value, boolean island, String fallback) {
        if (value == null) return fallback;
        for (String preset : PRESETS) {
            if (preset.equals(value)) return value;
        }
        if (userPreset(value, island) != null) return value;
        return fallback;
    }

    private static String string(Map<String, ?> values, String key, String fallback) {
        Object value = values.get(key);
        return value instanceof String ? (String) value : fallback;
    }

    private static boolean bool(Map<String, ?> values, String key, boolean fallback) {
        Object value = values.get(key);
        return value instanceof Boolean ? (Boolean) value : fallback;
    }

    private static int intValue(Map<String, ?> values, String key, int fallback) {
        Object value = values.get(key);
        if (value instanceof Number) return Math.round(((Number) value).floatValue());
        if (value instanceof String text) {
            try {
                return Math.round(Float.parseFloat(text.trim()));
            } catch (NumberFormatException ignored) {
                return fallback;
            }
        }
        return fallback;
    }

    private static int bounded(int requested, int fallback) {
        return Math.max(MIN_HEIGHT, Math.min(MAX_HEIGHT, requested));
    }

    /**
     * Selected preset of a surface. The two surfaces are completely independent: neither one
     * ever inherits the other's selection.
     */
    static String activePreset(boolean island) {
        return island
                ? normalizePreset(mediaIslandLayoutPreset, true, LARGE_COVER)
                : normalizePreset(mediaLayoutPreset, false, LARGE_COVER);
    }

    // ------------------------------------------------------------------ user presets

    /** True for a preset the user saved from the 自定义 / 完全自定义 editor. */
    static boolean isUserPreset(String preset) {
        return preset != null && preset.startsWith(USER_PREFIX);
    }

    static List<UserPresets.Preset> userPresets(boolean island) {
        List<UserPresets.Preset> list = island ? islandPresetList : normalPresetList;
        return list == null ? Collections.emptyList() : list;
    }

    /** User presets of one kind (custom / full) in their stored order. */
    static List<UserPresets.Preset> userPresets(boolean island, String kind) {
        List<UserPresets.Preset> result = new java.util.ArrayList<>();
        for (UserPresets.Preset preset : userPresets(island)) {
            if (preset.kind.equals(kind)) result.add(preset);
        }
        return result;
    }

    static UserPresets.Preset userPreset(String id, boolean island) {
        if (id == null) return null;
        for (UserPresets.Preset preset : userPresets(island)) {
            if (preset.id.equals(id)) return preset;
        }
        return null;
    }

    /** XML / kind of a user preset; the kind also drives which built-in behaviour it copies. */
    static String kind(String preset, boolean island) {
        UserPresets.Preset user = userPreset(preset, island);
        return user == null ? null : user.kind;
    }

    static int normalHeight(String preset) {
        UserPresets.Preset user = userPreset(preset, false);
        if (user != null) return user.height;
        switch (preset == null ? "" : preset) {
            case SYSTEM: return systemMediaHeight;
            case COMPACT: return compactMediaHeight;
            case LARGE_COVER: return largeCoverMediaHeight;
            case STANDARD: return standardMediaHeight;
            // 完全自定义没有高度滑杆：这个值只是诊断用的名义值（系统媒体背景默认 185dp）。
            case FULL: return fullMediaHeight;
            default: return customMediaHeight;
        }
    }

    /** 系统自带的媒体背景高度（dp）：媒体通知 185dp、超级岛 168dp，作为完全自定义的默认高度。 */
    static final int STOCK_MEDIA_HEIGHT = 185;
    static final int STOCK_ISLAND_HEIGHT = 168;

    /** Explicit island height, or 0 when the island still uses its own built-in height. */
    static int islandHeightRaw(String preset) {
        UserPresets.Preset user = userPreset(preset, true);
        if (user != null) return user.height;
        switch (preset == null ? "" : preset) {
            case SYSTEM: return systemMediaIslandHeight;
            case COMPACT: return compactMediaIslandHeight;
            case LARGE_COVER: return largeCoverMediaIslandHeight;
            case STANDARD: return standardMediaIslandHeight;
            case FULL: return fullMediaIslandHeight;
            default: return customMediaIslandHeight;
        }
    }

    /** Built-in height of a preset on the Super Island surface (default configuration). */
    static int defaultIslandHeight(String preset) {
        switch (preset == null ? "" : preset) {
            case SYSTEM: return 168;
            case COMPACT: return 84;
            case LARGE_COVER: return 132;
            case STANDARD: return 150;
            case FULL: return 168;
            default: return 168;
        }
    }

    static int heightFor(String preset, boolean island) {
        if (island) {
            int raw = islandHeightRaw(preset);
            // The island never falls back to the notification height: it uses its own
            // built-in default (168dp for system/full), so the two surfaces stay independent.
            return raw > 0 ? raw : defaultIslandHeight(preset);
        }
        return normalHeight(preset);
    }

    /** Built-in height of a preset on the notification surface (default configuration). */
    static int defaultNormalHeight(String preset) {
        if (isUserPreset(preset)) {
            String kind = kind(preset, false);
            if (kind == null) kind = kind(preset, true);
            return defaultNormalHeight(UserPresets.KIND_FULL.equals(kind) ? FULL : CUSTOM);
        }
        switch (preset == null ? "" : preset) {
            case SYSTEM: return 185;
            case COMPACT: return 84;
            case LARGE_COVER: return 132;
            case STANDARD: return 150;
            case FULL: return STOCK_MEDIA_HEIGHT;
            default: return 185;
        }
    }

    /** Built-in height of a preset on the given surface (each surface has its own table). */
    static int defaultHeight(String preset, boolean island) {
        if (island) {
            if (isUserPreset(preset)) {
                String kind = kind(preset, true);
                if (kind == null) kind = kind(preset, false);
                return defaultIslandHeight(UserPresets.KIND_FULL.equals(kind) ? FULL : CUSTOM);
            }
            return defaultIslandHeight(preset);
        }
        return defaultNormalHeight(preset);
    }

    static int activeHeight(boolean island) {
        return heightFor(activePreset(island), island);
    }

    /** XML currently stored for a preset, without the bundled fallback. */
    static String savedXml(String preset, boolean island) {
        if (isUserPreset(preset)) {
            UserPresets.Preset user = userPreset(preset, island);
            return user == null ? "" : user.xml;
        }
        switch (preset == null ? "" : preset) {
            case SYSTEM: return island ? systemMediaIslandXml : systemMediaXml;
            case COMPACT: return island ? compactMediaIslandXml : compactMediaXml;
            case LARGE_COVER: return island ? largeCoverMediaIslandXml : largeCoverMediaXml;
            case STANDARD: return island ? standardMediaIslandXml : standardMediaXml;
            case FULL: return island ? fullMediaIslandConstraintSetXml : fullMediaConstraintSetXml;
            default: return island ? customMediaIslandConstraintSetXml : customMediaConstraintSetXml;
        }
    }

    /** Effective XML for a preset: saved text first, built-in geometry for compact/large cover. */
    static String presetXml(String preset, boolean island) {
        if (isUserPreset(preset)) {
            // A saved preset carries its own document only: never fall back to built-in geometry.
            UserPresets.Preset user = userPreset(preset, island);
            return user == null ? "" : user.xml;
        }
        String saved = savedXml(preset, island);
        if (saved != null && !saved.isBlank()) return saved;
        return bundledXml(preset, island);
    }

    /**
     * Built-in document of a preset for one surface (the shipped default configuration). Also the
     * text shown by the XML editor and the target of "恢复该预设". A user preset falls back to the
     * document of the built-in behaviour it copies.
     */
    static String bundledXml(String preset, boolean island) {
        if (isUserPreset(preset)) {
            String kind = kind(preset, island);
            if (kind == null) kind = kind(preset, !island);
            return kind == null ? "" : bundledXml(kind, island);
        }
        switch (preset == null ? "" : preset) {
            case COMPACT:
                return island ? DefaultPresets.COMPACT_ISLAND : DefaultPresets.COMPACT_NORMAL;
            case LARGE_COVER:
                return island ? DefaultPresets.LARGE_COVER_ISLAND : DefaultPresets.LARGE_COVER_NORMAL;
            case STANDARD:
                return island ? DefaultPresets.STANDARD_ISLAND : "";
            case CUSTOM:
                return island ? "" : DefaultPresets.CUSTOM_NORMAL;
            case FULL:
                return island ? DefaultPresets.FULL_ISLAND : DefaultPresets.FULL_NORMAL;
            default:
                return "";
        }
    }

    /** 显示名：自带预设可用长按改名，用户预设用保存时输入的名字。 */
    static String label(String preset, boolean island) {
        if (isUserPreset(preset)) {
            UserPresets.Preset user = userPreset(preset, island);
            if (user != null) return user.name;
        } else {
            Map<String, String> names = island ? islandPresetNames : normalPresetNames;
            if (names != null) {
                String renamed = names.get(preset);
                if (renamed != null && !renamed.trim().isEmpty()) return renamed;
            }
        }
        return builtinLabel(preset);
    }

    static String label(String preset) {
        return label(preset, false);
    }

    static String builtinLabel(String preset) {
        switch (preset == null ? "" : preset) {
            case SYSTEM: return "系统默认";
            case COMPACT: return "紧凑";
            case LARGE_COVER: return "大封面";
            case STANDARD: return "标准";
            case FULL: return "完全自定义";
            default: return "自定义";
        }
    }
}
