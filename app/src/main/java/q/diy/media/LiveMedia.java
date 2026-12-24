// SPDX-License-Identifier: GPL-3.0-only
// Copyright (C) 2026 YG
package q.diy.media;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import android.view.View;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * Immediate re-application of the current preset to live media roots. A fresh
 * androidx ConstraintSet is built from the stock layout XML (the module's ConstraintSet.load
 * hook patches it with the current settings) and applied to the live view, so a settings
 * change becomes visible without waiting for SystemUI to reload its own ConstraintSet or to
 * restart. Only weak view references are retained.
 */
final class LiveMedia {
    private static final String CONSTRAINT_SET = "androidx.constraintlayout.widget.ConstraintSet";
    private static final Map<View, Boolean> ROOTS =
            Collections.synchronizedMap(new WeakHashMap<>());
    private static final Map<View, Integer> APPLIED_GENERATION =
            Collections.synchronizedMap(new WeakHashMap<>());
    private static final ThreadLocal<Boolean> APPLYING = ThreadLocal.withInitial(() -> Boolean.FALSE);
    private static final Handler MAIN = new Handler(Looper.getMainLooper());

    private LiveMedia() {
    }

    static void remember(View root, boolean island) {
        if (root == null) return;
        // Only real media hosts may be re-applied later; a stray view must never receive a
        // media ConstraintSet (ConstraintSet.applyTo writes visibility/alpha for every id it has).
        if (!RefreshRegistry.isMediaHost(root, null)) return;
        ROOTS.put(root, island);
    }

    static void markFresh(View root) {
        if (root == null) return;
        APPLIED_GENERATION.put(root, Settings.generation);
    }

    /** Applies the current settings to a live root when it was last styled for older settings. */
    static void refreshIfStale(View root, boolean island) {
        if (root == null) return;
        if (!RefreshRegistry.isMediaHost(root, null)) return;
        remember(root, island);
        if (Boolean.TRUE.equals(APPLYING.get())) return;
        if (Looper.myLooper() != Looper.getMainLooper()) {
            MAIN.post(() -> refreshIfStale(root, island));
            return;
        }
        Integer applied = APPLIED_GENERATION.get(root);
        if (applied != null && applied == Settings.generation) return;
        if (applyNow(root, island)) {
            Diag.info("live re-apply surface=" + (island ? "island" : "normal")
                    + " preset=" + Settings.activePreset(island)
                    + " height=" + Settings.activeHeight(island)
                    + " xmlChars=" + length(Settings.presetXml(Settings.activePreset(island), island)));
        }
    }

    /** Applies the current preset to every remembered live media root. */
    static void refreshAll() {
        List<Map.Entry<View, Boolean>> snapshot;
        synchronized (ROOTS) {
            snapshot = new ArrayList<>(ROOTS.entrySet());
        }
        for (Map.Entry<View, Boolean> entry : snapshot) {
            View root = entry.getKey();
            if (root == null) continue;
            boolean island = Boolean.TRUE.equals(entry.getValue());
            MAIN.post(() -> {
                if (applyNow(root, island)) {
                    Diag.info("settings applied live: surface=" + (island ? "island" : "normal")
                            + " preset=" + Settings.activePreset(island)
                            + " height=" + Settings.activeHeight(island)
                            + " xmlChars=" + length(Settings.presetXml(Settings.activePreset(island), island)));
                }
            });
        }
    }

    private static int length(String text) {
        return text == null ? 0 : text.length();
    }

    private static boolean applyNow(View root, boolean island) {
        if (root == null || Settings.disableMediaIslandHooks) return false;
        if (Boolean.TRUE.equals(APPLYING.get())) return false;
        APPLYING.set(Boolean.TRUE);
        try {
            Context context = root.getContext();
            if (context == null) return false;
            Class<?> setClass = Class.forName(CONSTRAINT_SET, false, root.getClass().getClassLoader());
            Object constraintSet = setClass.getDeclaredConstructor().newInstance();
            Method load = setClass.getMethod("load", Context.class, int.class);
            // The module's ConstraintSet.load hook applies the current preset to this new set.
            load.invoke(constraintSet, context, RefreshRegistry.xmlIdFor(context, island));
            Method apply = applyMethod(setClass, root);
            if (apply == null) return false;
            apply.invoke(constraintSet, root);
            APPLIED_GENERATION.put(root, Settings.generation);
            root.requestLayout();
            return true;
        } catch (Throwable throwable) {
            return false;
        } finally {
            APPLYING.set(Boolean.FALSE);
        }
    }

    private static Method applyMethod(Class<?> setClass, View root) {
        Method fallback = null;
        for (Method method : setClass.getMethods()) {
            if (!"applyTo".equals(method.getName()) || method.getParameterCount() != 1) continue;
            Class<?> parameter = method.getParameterTypes()[0];
            if (parameter.isInstance(root)) return method;
            if (View.class.equals(parameter)) fallback = method;
        }
        return fallback;
    }
}
