// SPDX-License-Identifier: GPL-3.0-only
// Copyright (C) 2026 YG
package q.diy.media;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import android.view.View;

import java.lang.ref.WeakReference;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;

/**
 * Weak-reference state used to re-apply only the media surface whose settings changed.
 * Nothing here holds a strong reference to a View, Context or ConstraintSet.
 */
final class RefreshRegistry {
    static final int XML_MEDIA_ISLAND_NORMAL = 0x7f180018;
    static final int XML_MEDIA_NORMAL = 0x7f180019;
    static final int XML_MEDIA_ALBUM_NORMAL = 0x7f180016;

    static final Map<Object, PendingMediaConstraint> PENDING_MEDIA_CONSTRAINTS =
            Collections.synchronizedMap(new WeakHashMap<>());

    private static List<Object> lastNormal, lastIsland;
    private static final Map<String, Integer> XML_IDS = new java.util.concurrent.ConcurrentHashMap<>();
    private static final Set<Integer> LOAD_LOGGED = java.util.concurrent.ConcurrentHashMap.newKeySet();
    private static final Handler MAIN = new Handler(Looper.getMainLooper());

    private RefreshRegistry() {
    }

    /**
     * Classifies a ConstraintSet.load() resource id by looking the layout names up in the
     * context's resource table, so OS builds whose ids moved still match. Falls back to the
     * OS 4.0.2.0 baseline ids. 0 = unrelated, 1 = notification surface, 2 = Super Island surface.
     */
    static int classify(Context context, int xmlId) {
        if (context == null || xmlId == 0) return 0;
        if (xmlId == XML_MEDIA_ISLAND_NORMAL) return 2;
        if (xmlId == XML_MEDIA_NORMAL || xmlId == XML_MEDIA_ALBUM_NORMAL) return 1;
        int island = layoutId(context, "miui_media_session_island_normal");
        if (island != 0 && xmlId == island) return 2;
        int normal = layoutId(context, "miui_media_session_normal");
        if (normal != 0 && xmlId == normal) return 1;
        int album = layoutId(context, "miui_media_session_album_normal");
        if (album != 0 && xmlId == album) return 1;
        return 0;
    }

    private static int layoutId(Context context, String name) {
        android.content.res.Resources resources = context.getResources();
        String contextPackage = context.getPackageName();
        String key = contextPackage + "#" + name;
        Integer cached = XML_IDS.get(key);
        if (cached != null) return cached;
        int value = 0;
        for (String pkg : new String[]{contextPackage, "com.android.systemui", "miui.systemui.plugin"}) {
            if (pkg == null || pkg.isEmpty()) continue;
            value = resources.getIdentifier(name, "xml", pkg);
            if (value != 0) break;
        }
        if (value != 0) XML_IDS.put(key, value);
        return value;
    }

    /** Layout resource id used to reload a surface from the stock XML. */
    static int xmlIdFor(Context context, boolean island) {
        if (context != null) {
            int id = layoutId(context, island
                    ? "miui_media_session_island_normal" : "miui_media_session_normal");
            if (id != 0) return id;
        }
        return island ? XML_MEDIA_ISLAND_NORMAL : XML_MEDIA_NORMAL;
    }

    /** Marks the pending patch of a ConstraintSet as applying the current settings generation. */
    static void markPatched(Object constraintSet) {
        PendingMediaConstraint pending = pending(constraintSet);
        if (pending != null) pending.markFresh();
    }

    private static PendingMediaConstraint pending(Object constraintSet) {
        if (constraintSet == null) return null;
        synchronized (PENDING_MEDIA_CONSTRAINTS) {
            return PENDING_MEDIA_CONSTRAINTS.get(constraintSet);
        }
    }

    /**
     * Called from the ConstraintSet.applyTo(View) hook. Registers the target view so a settings
     * change can re-apply the ConstraintSet later, and schedules a reload when the ConstraintSet
     * was patched with an older settings generation (for example when the XML was edited while
     * the media card was detached from the window, or when the ConstraintSet was created before
     * this module finished installing its hooks).
     */
    static void onConstraintApplied(Context context, Object constraintSet, View target,
                                    Method applyMethod) {
        if (constraintSet == null || target == null || applyMethod == null) return;
        Context owner = context != null ? context : target.getContext();
        // ConstraintSet.applyTo() runs all over SystemUI (control-centre header, QS panel,
        // keyguard, notifications...). Only a view that really hosts a media card child is a
        // media surface; everything else must stay completely untouched.
        if (!isMediaHost(target, owner)) return;
        PendingMediaConstraint pending = pending(constraintSet);
        boolean created = false;
        if (pending == null) {
            boolean island = isIslandTarget(owner, target);
            pending = new PendingMediaConstraint(owner, xmlIdFor(owner, island));
            synchronized (PENDING_MEDIA_CONSTRAINTS) {
                PENDING_MEDIA_CONSTRAINTS.put(constraintSet, pending);
            }
            created = true;
        }
        pending.addTarget(target, applyMethod);
        if (created || pending.stale()) pending.reapply(constraintSet);
    }

    /**
     * True only for a layout that actually contains a media card child (notification card
     * background, the island card background or the enlarged album cover). Used as the gate for
     * every entry point fed by a process-wide hook.
     */
    static boolean isMediaHost(View target, Context context) {
        if (!(target instanceof android.view.ViewGroup)) return false;
        Context ctx = context != null ? context : target.getContext();
        if (ctx == null) return false;
        int background = MediaLayout.id(ctx, "media_bg");
        if (background != 0 && target.findViewById(background) != null) return true;
        int islandBackground = MediaLayout.id(ctx, "media_bg_view");
        if (islandBackground != 0 && target.findViewById(islandBackground) != null) return true;
        int album = MediaLayout.id(ctx, "album_art_image");
        return album != 0 && target.findViewById(album) != null;
    }

    private static boolean isIslandTarget(Context context, View target) {
        if (context == null || target == null) return false;
        int id = MediaLayout.id(context, "media_bg_view");
        return id != 0 && target.findViewById(id) != null;
    }

    /** Rate limit: log each matched layout id once per process. */
    static boolean shouldLogConstraintLoad(int xmlId) {
        return LOAD_LOGGED.add(xmlId);
    }

    /** Bit 0: notification surface changed. Bit 1: Super Island surface changed. */
    private static synchronized int changedSurfaces() {
        List<Object> normal = Arrays.asList(
                Settings.disableMediaIslandHooks, Settings.mediaLayoutPreset,
                Settings.aodKeepExpanded,
                Settings.systemMediaHeight, Settings.compactMediaHeight,
                Settings.largeCoverMediaHeight, Settings.standardMediaHeight,
                Settings.customMediaHeight, Settings.fullMediaHeight,
                Settings.systemMediaXml, Settings.compactMediaXml, Settings.largeCoverMediaXml,
                Settings.standardMediaXml, Settings.customMediaConstraintSetXml,
                Settings.fullMediaConstraintSetXml, Settings.userPresetsNormal);
        List<Object> island = Arrays.asList(
                Settings.disableMediaIslandHooks, Settings.activePreset(true),
                Settings.heightFor("system", true), Settings.heightFor("compact", true),
                Settings.heightFor("large_cover", true), Settings.heightFor("standard", true),
                Settings.heightFor("custom", true), Settings.heightFor("full", true),
                Settings.systemMediaIslandXml, Settings.compactMediaIslandXml,
                Settings.largeCoverMediaIslandXml, Settings.standardMediaIslandXml,
                Settings.customMediaIslandConstraintSetXml,
                Settings.fullMediaIslandConstraintSetXml, Settings.userPresetsIsland);
        boolean normalChanged = !normal.equals(lastNormal);
        boolean islandChanged = !island.equals(lastIsland);
        lastNormal = normal;
        lastIsland = island;
        return (normalChanged ? 1 : 0) | (islandChanged ? 2 : 0);
    }

    /** Called once right after the first remote-preferences snapshot has been read. */
    static void resetBaseline() {
        changedSurfaces();
    }

    /** Remote preferences arrived or changed: refresh only the affected media surface. */
    static void onSettingsChanged() {
        int changes = changedSurfaces();
        if (changes == 0) return;
        // Toggling "禁止媒体卡片折叠" while Full AOD is already active switches the layout mode
        // right away instead of waiting for the next AOD entry.
        boolean compact = Settings.aodActive && !Settings.keepExpandedInAod();
        if (Settings.inFullAod != compact) Settings.inFullAod = compact;
        boolean normalChanged = (changes & 1) != 0, islandChanged = (changes & 2) != 0;
        Diag.info("settings changed: normal=" + normalChanged + ",island=" + islandChanged
                + ",pending=" + PENDING_MEDIA_CONSTRAINTS.size());
        if (Settings.disableMediaIslandHooks) return;
        // Player Island is constructed before remote preferences are available in some builds.
        if (islandChanged) {
            MediaLayout.refreshMediaIslandRoots();
            // The expanded island host caches its own height; re-run its sizing pass so a height
            // change is visible on the currently shown island instead of at the next expand.
            IslandHostHooks.refreshMediaIslandHeight();
        }
        List<Map.Entry<Object, PendingMediaConstraint>> constraints;
        synchronized (PENDING_MEDIA_CONSTRAINTS) {
            constraints = new ArrayList<>(PENDING_MEDIA_CONSTRAINTS.entrySet());
        }
        for (Map.Entry<Object, PendingMediaConstraint> entry : constraints) {
            Object constraintSet = entry.getKey();
            PendingMediaConstraint pending = entry.getValue();
            if (constraintSet == null || pending == null) continue;
            if (pending.xmlId == XML_MEDIA_ISLAND_NORMAL ? islandChanged : normalChanged) {
                pending.reapply(constraintSet);
            }
        }
        // Independent path: rebuild the layout from the stock XML and apply it to the live
        // media roots, so a change is visible even when SystemUI's own ConstraintSet is not
        // reachable through PENDING_MEDIA_CONSTRAINTS.
        if (normalChanged || islandChanged) LiveMedia.refreshAll();
    }

    /** Only run at an actual AOD transition, before the native callback resizes/hides its views. */
    static void refreshMediaAodLayouts() {
        List<Map.Entry<Object, PendingMediaConstraint>> constraints;
        synchronized (PENDING_MEDIA_CONSTRAINTS) {
            constraints = new ArrayList<>(PENDING_MEDIA_CONSTRAINTS.entrySet());
        }
        for (Map.Entry<Object, PendingMediaConstraint> entry : constraints) {
            PendingMediaConstraint pending = entry.getValue();
            if (entry.getKey() != null && pending != null && pending.xmlId != XML_MEDIA_ISLAND_NORMAL) {
                pending.reapplyImmediately(entry.getKey());
            }
        }
    }

    static final class PendingMediaConstraint {
        private final WeakReference<Context> context;
        final int xmlId;
        private final List<WeakReference<View>> targets = new ArrayList<>();
        private Method applyMethod;
        private final Set<View> queuedTargets = Collections.newSetFromMap(new WeakHashMap<>());
        private volatile int generation = -1;

        PendingMediaConstraint(Context context, int xmlId) {
            this.context = new WeakReference<>(context);
            this.xmlId = xmlId;
        }

        void markFresh() {
            generation = Settings.generation;
        }

        boolean stale() {
            return generation != Settings.generation;
        }

        synchronized void addTarget(View target, Method method) {
            applyMethod = method;
            for (WeakReference<View> reference : targets) {
                if (reference.get() == target) return;
            }
            targets.add(new WeakReference<>(target));
        }

        private static final ClassValue<Method> LOAD = new ClassValue<>() {
            @Override protected Method computeValue(Class<?> type) {
                try { return type.getMethod("load", Context.class, int.class); }
                catch (NoSuchMethodException ignored) { return null; }
            }
        };

        private static final ClassValue<java.lang.reflect.Constructor<?>> CTOR = new ClassValue<>() {
            @Override protected java.lang.reflect.Constructor<?> computeValue(Class<?> type) {
                try { return type.getDeclaredConstructor(); }
                catch (NoSuchMethodException ignored) { return null; }
            }
        };

        private void reload(Object constraintSet, View target) throws ReflectiveOperationException {
            Method load = LOAD.get(constraintSet.getClass());
            java.lang.reflect.Constructor<?> ctor = CTOR.get(constraintSet.getClass());
            if (load == null || ctor == null || applyMethod == null) return;
            Context owner = context.get();
            Context ctx = owner != null ? owner : target.getContext();
            // Never load into SystemUI's own ConstraintSet instance: ConstraintSet.load() only
            // merges, it does not clear, so the host's constraints (for example the control
            // centre date view with propertySet.visibility = VISIBLE) survive and applyTo()
            // writes them back, undoing whatever another module hid.
            Object fresh = ctor.newInstance();
            load.invoke(fresh, ctx, xmlId);
            applyMethod.invoke(fresh, target);
        }

        synchronized void reapplyImmediately(Object constraintSet) {
            for (WeakReference<View> ref : targets) {
                View target = ref.get();
                if (target == null) continue;
                try { reload(constraintSet, target); }
                catch (ReflectiveOperationException | RuntimeException ignored) { }
            }
        }

        synchronized void reapply(Object constraintSet) {
            for (WeakReference<View> reference : new ArrayList<>(targets)) {
                View target = reference.get();
                if (target == null || applyMethod == null || !queuedTargets.add(target)) continue;
                MAIN.post(() -> {
                    synchronized (PendingMediaConstraint.this) { queuedTargets.remove(target); }
                    try {
                        // Rebuild from the stock XML before applying a different preset. A
                        // previously selected compact preset marks several views GONE; merely
                        // patching the same ConstraintSet cannot restore omitted attributes.
                        // A detached card is still updated here: ConstraintSet.applyTo() works
                        // on detached views and the new layout is used as soon as the media
                        // card is attached to the notification shade or keyguard again.
                        reload(constraintSet, target);
                        target.requestLayout();
                    } catch (ReflectiveOperationException | RuntimeException ignored) {
                        // A stale card is safely refreshed by SystemUI's next media update.
                    }
                });
            }
            targets.removeIf(reference -> reference.get() == null);
        }
    }
}
