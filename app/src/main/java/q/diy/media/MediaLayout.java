// SPDX-License-Identifier: GPL-3.0-only
// Copyright (C) 2026 YG
package q.diy.media;

import android.content.Context;
import android.util.Log;
import android.view.View;
import android.view.ViewGroup;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

import static q.diy.media.ReflectiveAccess.*;

/**
 * Media ConstraintSet patching. Every preset is an incremental patch over the stock
 * ConstraintSet loaded by SystemUI: attributes omitted from the XML keep their stock value and
 * the documented "-1" anchors clear a stock constraint.
 */
final class MediaLayout {
    private static final String TAG = "QDiyMedia";
    private static final Map<View, Integer> ORIGINAL_ISLAND_LAYOUT_HEIGHTS =
            Collections.synchronizedMap(new WeakHashMap<>());
    private static final Map<View, Integer> ORIGINAL_ISLAND_CAL_HEIGHTS =
            Collections.synchronizedMap(new WeakHashMap<>());
    private static final Map<View, Boolean> ISLAND_ROOTS =
            Collections.synchronizedMap(new WeakHashMap<>());

    private static final java.util.concurrent.atomic.AtomicInteger PATCH_LOGS =
            new java.util.concurrent.atomic.AtomicInteger();

    private MediaLayout() {
    }

    /** Patches a Media ConstraintSet right after SystemUI loaded the stock XML. */
    static void patch(Context context, Object constraintSet, boolean island) {
        if (Settings.disableMediaIslandHooks || constraintSet == null || context == null) return;
        String activePreset = Settings.activePreset(island);
        if (Settings.isFullCustom(activePreset, island)) {
            // 完全自定义：整份 miui_media_session_normal / miui_media_session_island_normal 被
            // 用户 XML 替换 —— 丢弃系统加载的全部约束，只应用 XML 写出的内容；另外叠加本预设
            // 的高度滑杆值（与其它预设一样，高度滑杆优先于 XML 里背景的高度）。
            String fullXml = Settings.presetXml(activePreset, island);
            boolean applied = ConstraintPlan.applyFull(context, constraintSet, fullXml, island);
            int fullHeightDp = Settings.activeHeight(island);
            int fullBackground = id(context, island ? "media_bg_view" : "media_bg");
            setHeight(constraintSet, fullBackground, dp(context, fullHeightDp));
            int logIndex = PATCH_LOGS.getAndIncrement();
            if (logIndex < 8 || logIndex % 300 == 0) {
                Diag.info("patch surface=" + (island ? "island" : "normal") + " preset=full"
                        + " replace=" + applied + " height=" + fullHeightDp + " xmlChars="
                        + (fullXml == null ? 0 : fullXml.length()));
            }
            return;
        }
        if (!island && Settings.inFullAod) {
            String preset = Settings.activePreset(false);
            if (Settings.COMPACT.equals(preset) || Settings.LARGE_COVER.equals(preset)) {
                ConstraintPlan.apply(context, constraintSet, PresetDefaults.AOD_XML, false);
            }
            // Full AOD shrinks the native background: never reuse an expanded cover/layout.
            setHeight(constraintSet, id(context, "media_bg"), dp(context, Settings.FULL_AOD_HEIGHT_DP));
            return;
        }
        String preset = Settings.activePreset(island);
        if (Settings.STANDARD.equals(preset)) {
            patchStandard(context, constraintSet, island);
        }
        String xml = Settings.presetXml(preset, island);
        int logIndex = PATCH_LOGS.getAndIncrement();
        if (logIndex < 8 || logIndex % 300 == 0) {
            Diag.info("patch surface=" + (island ? "island" : "normal") + " preset=" + preset
                    + " height=" + Settings.activeHeight(island) + " xmlChars="
                    + (xml == null ? 0 : xml.length()) + " bgId="
                    + (id(context, island ? "media_bg_view" : "media_bg") != 0));
        }
        if (xml != null && !xml.trim().isEmpty()) {
            ConstraintPlan.apply(context, constraintSet, xml, island);
        }
        int heightDp = Settings.activeHeight(island);
        // The stock normal media background is 185dp while the island is 168dp. The "system"
        // preset is explicitly 168dp on the island, so leave that stock host untouched.
        if (!island || !Settings.SYSTEM.equals(preset) || heightDp != 168
                || (xml != null && !xml.trim().isEmpty())) {
            int background = id(context, island ? "media_bg_view" : "media_bg");
            setHeight(constraintSet, background, dp(context, heightDp));
        }
    }

    /** The hand-written "standard" geometry (same for both surfaces). */
    private static void patchStandard(Context context, Object constraintSet, boolean island) {
        int parent = 0;
        int mediaBackground = id(context, island ? "media_bg_view" : "media_bg");
        int mediaBackgroundFallback = id(context, "media_bg");
        int albumArt = id(context, "album_art");
        int seamless = id(context, "media_seamless");
        int title = id(context, "header_title");
        int artist = id(context, "header_artist");
        int elapsed = id(context, "media_elapsed_time");
        int progress = id(context, "media_progress_bar");
        int total = id(context, "media_total_time");
        int actions = id(context, "actions");
        int[] action = {id(context, "action0"), id(context, "action1"), id(context, "action2"),
                id(context, "action3"), id(context, "action4")};

        // Do not replace expanded_island_height_dp globally: HyperOS also uses that integer for
        // non-media Super Island cards (for example, 12306). The media island has its own
        // ConstraintSet, so changing its background here keeps this preference media-only.
        int height = dp(context, Settings.activeHeight(island));
        setHeight(constraintSet, mediaBackground, height);
        if (island) setHeight(constraintSet, mediaBackgroundFallback, height);

        Object seamlessLayout = layout(constraintSet, seamless);
        setInt(seamlessLayout, "topMargin", dp(context, 18));
        setInt(seamlessLayout, "endMargin", dp(context, 12));

        Object titleLayout = layout(constraintSet, title);
        Object artistLayout = layout(constraintSet, artist);
        setInt(titleLayout, "topMargin", dp(context, 18));
        if (island) {
            connect(titleLayout, "endToStart", action[4]);
            connect(artistLayout, "endToStart", action[4]);
        }

        Object progressLayout = layout(constraintSet, progress);
        setInt(progressLayout, "mWidth", 0);
        connect(progressLayout, "startToStart", parent);
        connect(progressLayout, "startToEnd", -1);
        connect(progressLayout, "endToEnd", parent);
        connect(progressLayout, "endToStart", -1);
        connect(progressLayout, "topToBottom", albumArt);
        connect(progressLayout, "topToTop", -1);
        connect(progressLayout, "bottomToTop", -1);
        connect(progressLayout, "bottomToBottom", -1);
        setInt(progressLayout, "topMargin", dimen(context, "media_progressbar_margin_top"));
        setInt(progressLayout, "startMargin", dp(context, 46));
        setInt(progressLayout, "endMargin", dp(context, 46));

        Object elapsedLayout = layout(constraintSet, elapsed);
        connect(elapsedLayout, "startToStart", parent);
        connect(elapsedLayout, "startToEnd", -1);
        connect(elapsedLayout, "endToStart", -1);
        connect(elapsedLayout, "endToEnd", -1);
        connect(elapsedLayout, "topToTop", progress);
        connect(elapsedLayout, "topToBottom", -1);
        connect(elapsedLayout, "bottomToBottom", progress);
        connect(elapsedLayout, "bottomToTop", -1);
        setInt(elapsedLayout, "startMargin", dp(context, 8));

        Object totalLayout = layout(constraintSet, total);
        connect(totalLayout, "endToEnd", parent);
        connect(totalLayout, "endToStart", -1);
        connect(totalLayout, "startToStart", -1);
        connect(totalLayout, "startToEnd", -1);
        connect(totalLayout, "topToTop", progress);
        connect(totalLayout, "topToBottom", -1);
        connect(totalLayout, "bottomToBottom", progress);
        connect(totalLayout, "bottomToTop", -1);
        setInt(totalLayout, "endMargin", dp(context, 8));

        Object actionsLayout = layout(constraintSet, actions);
        connect(actionsLayout, "topToBottom", progress);
        connect(actionsLayout, "topToTop", -1);
        setInt(actionsLayout, "topMargin", dp(context, 14));

        setActionConstraints(context, constraintSet, action, actions);
    }

    static void setActionConstraints(Context context, Object constraintSet, int[] action, int actions) {
        if (action[0] == 0) {
            return;
        }
        Object first = layout(constraintSet, action[0]);
        connect(first, "topToTop", actions);
        connect(first, "topToBottom", -1);
        connect(first, "bottomToBottom", actions);
        connect(first, "bottomToTop", -1);
        connect(first, "leftToLeft", actions);
        connect(first, "leftToRight", -1);
        connect(first, "rightToLeft", action[1]);
        connect(first, "rightToRight", -1);
        setInt(first, "topMargin", 0);
        setInt(first, "startMargin", 0);
        setInt(first, "horizontalChainStyle", 0);

        for (int index = 1; index < action.length; index++) {
            Object current = layout(constraintSet, action[index]);
            connect(current, "topToTop", action[0]);
            connect(current, "topToBottom", -1);
            connect(current, "bottomToBottom", action[0]);
            connect(current, "bottomToTop", -1);
        }
        setInt(layout(constraintSet, action[1]), "endMargin", dp(context, 5));
        setInt(layout(constraintSet, action[3]), "startMargin", dp(context, 5));
        setInt(layout(constraintSet, action[4]), "endMargin", 0);
    }

    /** Resolves the height applied to the media island root. Zero leaves the stock host alone. */
    static int requestedMediaIslandHeight(Context context) {
        if (Settings.disableMediaIslandHooks || context == null) return 0;
        String preset = Settings.activePreset(true);
        int height = Settings.activeHeight(true);
        if (Settings.SYSTEM.equals(preset) && height == 168) return 0;
        return dp(context, height);
    }

    /**
     * Synchronizes PlayerIslandConstraintLayout's own measured/root height with its background.
     * The plugin host geometry is handled by IslandHostHooks; changing this player root alone
     * does not resize the plugin's translucent backdrop.
     */
    static void synchronizeMediaIslandRootHeight(View island) {
        if (island == null) return;
        int height = requestedMediaIslandHeight(island.getContext());
        ViewGroup.LayoutParams layoutParams = island.getLayoutParams();
        if (height <= 0) {
            Integer originalCalHeight;
            Integer originalLayoutHeight;
            synchronized (ORIGINAL_ISLAND_CAL_HEIGHTS) {
                originalCalHeight = ORIGINAL_ISLAND_CAL_HEIGHTS.remove(island);
            }
            synchronized (ORIGINAL_ISLAND_LAYOUT_HEIGHTS) {
                originalLayoutHeight = ORIGINAL_ISLAND_LAYOUT_HEIGHTS.remove(island);
            }
            if (originalCalHeight != null) {
                setDeclaredInt(island, "calHeight", originalCalHeight);
            }
            if (layoutParams != null && originalLayoutHeight != null
                    && layoutParams.height != originalLayoutHeight) {
                layoutParams.height = originalLayoutHeight;
                island.setLayoutParams(layoutParams);
            }
            return;
        }
        synchronized (ORIGINAL_ISLAND_CAL_HEIGHTS) {
            if (!ORIGINAL_ISLAND_CAL_HEIGHTS.containsKey(island)) {
                ORIGINAL_ISLAND_CAL_HEIGHTS.put(island,
                        declaredIntField(island, "calHeight", height));
            }
        }
        setDeclaredInt(island, "calHeight", height);
        if (layoutParams == null) return;
        synchronized (ORIGINAL_ISLAND_LAYOUT_HEIGHTS) {
            if (!ORIGINAL_ISLAND_LAYOUT_HEIGHTS.containsKey(island)) {
                ORIGINAL_ISLAND_LAYOUT_HEIGHTS.put(island, layoutParams.height);
            }
        }
        if (layoutParams.height != height) {
            layoutParams.height = height;
            island.setLayoutParams(layoutParams);
        }
    }

    /** Keep both the visible and dummy PlayerIsland roots available after settings changes. */
    static void rememberMediaIslandRoot(View island) {
        if (island == null) return;
        synchronized (ISLAND_ROOTS) {
            ISLAND_ROOTS.put(island, Boolean.TRUE);
        }
    }

    /** Re-measure every cached island root once remote preferences change. */
    static void refreshMediaIslandRoots() {
        List<View> roots;
        synchronized (ISLAND_ROOTS) {
            roots = new ArrayList<>(ISLAND_ROOTS.keySet());
        }
        for (View root : roots) {
            if (root == null) continue;
            root.post(() -> {
                synchronizeMediaIslandRootHeight(root);
                root.requestLayout();
            });
        }
    }

    static int parseConstraintTarget(Context context, String value) {
        if (value == null || "parent".equals(value)) return 0;
        if ("-1".equals(value)) return -1;
        String name = value.startsWith("@") ? value.substring(value.indexOf('/') + 1) : value;
        return id(context, name);
    }

    static int parseDimension(Context context, String value) {
        String dimension = value.trim();
        if ("wrap_content".equals(dimension)) return -2;
        if ("match_parent".equals(dimension) || "fill_parent".equals(dimension)) return -1;
        if (dimension.startsWith("@dimen/")) return dimen(context, dimension.substring(7));
        float multiplier = 1f;
        if (dimension.endsWith("dip") || dimension.endsWith("dp")) {
            multiplier = context.getResources().getDisplayMetrics().density;
            dimension = dimension.replaceFirst("(dip|dp)$", "");
        } else if (dimension.endsWith("sp")) {
            multiplier = context.getResources().getDisplayMetrics().scaledDensity;
            dimension = dimension.substring(0, dimension.length() - 2);
        } else if (dimension.endsWith("px")) {
            dimension = dimension.substring(0, dimension.length() - 2);
        }
        return Math.round(Float.parseFloat(dimension) * multiplier);
    }

    static float parseFloat(String value) {
        return Float.parseFloat(value.trim());
    }

    static int parseChainStyle(String value) {
        if ("spread_inside".equals(value)) return 1;
        if ("packed".equals(value)) return 2;
        return 0;
    }

    private static final Map<String, Integer> ID_CACHE =
            new java.util.concurrent.ConcurrentHashMap<>();
    private static final Map<String, Integer> DIMEN_CACHE =
            new java.util.concurrent.ConcurrentHashMap<>();
    private static final String[] RESOURCE_PACKAGES = {
            "com.android.systemui", "miui.systemui.plugin"
    };

    static int id(Context context, String name) {
        String owner = context.getPackageName();
        String key = owner + "#" + name;
        Integer cached = ID_CACHE.get(key);
        if (cached != null) return cached;
        android.content.res.Resources resources = context.getResources();
        int value = resources.getIdentifier(name, "id", owner);
        if (value == 0) {
            for (String pkg : RESOURCE_PACKAGES) {
                value = resources.getIdentifier(name, "id", pkg);
                if (value != 0) break;
            }
        }
        if (value != 0) ID_CACHE.put(key, value);
        return value;
    }

    static int dimen(Context context, String name) {
        String owner = context.getPackageName();
        String key = owner + "#" + name;
        Integer cached = DIMEN_CACHE.get(key);
        if (cached != null) return cached;
        android.content.res.Resources resources = context.getResources();
        int resourceId = resources.getIdentifier(name, "dimen", owner);
        if (resourceId == 0) {
            for (String pkg : RESOURCE_PACKAGES) {
                resourceId = resources.getIdentifier(name, "dimen", pkg);
                if (resourceId != 0) break;
            }
        }
        if (resourceId == 0) return 0;
        int value = resources.getDimensionPixelSize(resourceId);
        DIMEN_CACHE.put(key, value);
        return value;
    }

    static int dp(Context context, int value) {
        return Math.round(value * context.getResources().getDisplayMetrics().density);
    }

    static void setHeight(Object constraintSet, int viewId, int height) {
        setInt(layout(constraintSet, viewId), "mHeight", height);
    }
}
