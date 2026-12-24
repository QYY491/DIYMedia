// SPDX-License-Identifier: GPL-3.0-only
// Copyright (C) 2026 YG
package q.diy.media;

import android.content.res.Resources;
import android.view.View;
import android.widget.ImageView;
import java.lang.reflect.Field;
import java.util.HashMap;
import java.util.Map;
import java.util.WeakHashMap;

/** Targeted post-apply styling; snapshots retain only scalar values and an enum. */
final class PresetViewProperties {
    private static final Map<View, Original> ORIGINALS = new WeakHashMap<>();
    private static final Map<Resources, ActionIds> IDS = new WeakHashMap<>();

    private static final ClassValue<Map<String, Field>> FIELDS = new ClassValue<>() {
        @Override protected Map<String, Field> computeValue(Class<?> type) {
            Map<String, Field> result = new HashMap<>();
            for (Field field : type.getFields()) result.put(field.getName(), field);
            return result;
        }
    };

    private PresetViewProperties() {
    }

    static boolean enabledPreset() { return enabledPreset(false) || enabledPreset(true); }

    private static boolean selectedPreset(boolean island) {
        if (Settings.disableMediaIslandHooks) return false;
        String preset = Settings.activePreset(island);
        return "compact".equals(preset) || "large_cover".equals(preset);
    }

    private static boolean enabledPreset(boolean island) {
        return selectedPreset(island) && (island || !Settings.inFullAod);
    }

    static void applyController(Object controller) {
        synchronized (ORIGINALS) {
            if (!enabledPreset() && ORIGINALS.isEmpty() && !Settings.inFullAod) return;
        }
        try {
            Object holder = read(controller, "holder");
            if (holder == null) holder = read(controller, "mediaViewHolder");
            Object player = read(holder, "player");
            if (player instanceof View root) apply(root);
            Object dummy = read(controller, "dummyHolder");
            Object dummyPlayer = read(dummy, "player");
            if (dummyPlayer instanceof View root) apply(root);
        } catch (IllegalAccessException ignored) { }
    }

    private static Object read(Object object, String name) throws IllegalAccessException {
        if (object == null) return null;
        Field field = FIELDS.get(object.getClass()).get(name);
        return field == null ? null : field.get(object);
    }

    static View normalPlayer(Object controller) {
        try {
            Object player = read(read(controller, "holder"), "player");
            return player instanceof View view ? view : null;
        } catch (IllegalAccessException ignored) { return null; }
    }

    static void apply(View root) {
        if (root == null) return;
        ActionIds ids = ids(root);
        boolean island = ids.islandBackground != 0 && root.findViewById(ids.islandBackground) != null;
        // Record the live media root and, when the settings changed after it was last styled,
        // immediately rebuild and apply the layout instead of waiting for SystemUI's next pass.
        LiveMedia.remember(root, island);
        LiveMedia.refreshIfStale(root, island);
        LargeCoverStyle.apply(root);
        boolean enabled = enabledPreset(island);
        synchronized (ORIGINALS) {
            if (!enabled && ORIGINALS.isEmpty() && !Settings.inFullAod) return;
            if (selectedPreset(island)) {
                if (island || (ids.background != 0 && root.findViewById(ids.background) != null)) {
                    ConstraintPlan.hideSuppressedViews(root,
                            Settings.presetXml(Settings.activePreset(island), island), island);
                }
            }
            for (int id : ids.values) {
                if (id == 0) continue;
                View button = root.findViewById(id);
                if (!(button instanceof ImageView image)) continue;
                if (enabled) {
                    if (!ORIGINALS.containsKey(button)) ORIGINALS.put(button, new Original(
                            button.getPaddingLeft(), button.getPaddingTop(), button.getPaddingRight(),
                            button.getPaddingBottom(), image.getScaleType()));
                    if (button.getPaddingLeft() != 0 || button.getPaddingTop() != 0
                            || button.getPaddingRight() != 0 || button.getPaddingBottom() != 0) {
                        button.setPadding(0, 0, 0, 0);
                    }
                    ImageView.ScaleType scale = "large_cover".equals(Settings.activePreset(island))
                            ? ImageView.ScaleType.FIT_CENTER : ImageView.ScaleType.CENTER_INSIDE;
                    if (image.getScaleType() != scale) image.setScaleType(scale);
                } else {
                    Original original = ORIGINALS.remove(button);
                    if (original == null) continue;
                    button.setPadding(original.left, original.top, original.right, original.bottom);
                    image.setScaleType(original.scaleType);
                }
            }
        }
    }

    private static ActionIds ids(View root) {
        Resources resources = root.getResources();
        String packageName = root.getContext().getPackageName();
        synchronized (IDS) {
            ActionIds ids = IDS.get(resources);
            if (ids == null || !ids.packageName.equals(packageName)) {
                ids = new ActionIds(packageName, new int[]{
                        resources.getIdentifier("action0", "id", packageName),
                        resources.getIdentifier("action1", "id", packageName),
                        resources.getIdentifier("action2", "id", packageName),
                        resources.getIdentifier("action3", "id", packageName),
                        resources.getIdentifier("action4", "id", packageName)},
                        resources.getIdentifier("media_bg", "id", packageName),
                        resources.getIdentifier("media_bg_view", "id", packageName));
                IDS.put(resources, ids);
            }
            return ids;
        }
    }

    private record ActionIds(String packageName, int[] values, int background, int islandBackground) {}
    private record Original(int left, int top, int right, int bottom, ImageView.ScaleType scaleType) {}
}
