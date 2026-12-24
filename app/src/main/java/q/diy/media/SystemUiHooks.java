// SPDX-License-Identifier: GPL-3.0-only
// Copyright (C) 2026 YG
// AOD keep-expanded logic follows limczhh/HyperLyric (GPL-3.0); see THIRD-PARTY.md.
package q.diy.media;

import android.content.Context;
import android.content.res.Resources;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.view.View;

import java.lang.reflect.Method;
import java.util.Collections;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;

import io.github.libxposed.api.XposedInterface;
import io.github.libxposed.api.XposedModule;

/**
 * SystemUI / MIUISystemUIPlugin media hooks. Only the classes needed by the two preset
 * surfaces (notification and Super Island) are hooked; everything else in the target process
 * keeps its stock behaviour.
 */
final class SystemUiHooks {
    private static final String TAG = "QDiyMedia";
    private static final String SYSTEM_UI_PLUGIN = "miui.systemui.plugin";

    private static final String CONSTRAINT_SET = "androidx.constraintlayout.widget.ConstraintSet";
    private static final String MEDIA_VIEW_CONTROLLER =
            "com.android.systemui.statusbar.notification.mediacontrol.MiuiMediaViewControllerImpl";
    private static final String MEDIA_NOTIFICATION_CONTROLLER =
            "com.android.systemui.statusbar.notification.mediacontrol.MiuiMediaNotificationControllerImpl";
    private static final String PLAYER_ISLAND =
            "com.android.systemui.statusbar.notification.mediaisland.PlayerIslandConstraintLayout";
    private static final String ISLAND_MEDIA_BINDER =
            "com.android.systemui.statusbar.notification.mediaisland.MiuiIslandMediaViewBinderImpl";
    private static final String KEYGUARD_PANEL =
            "com.android.keyguard.panel.KeyguardPanelViewController";
    private static final String MEDIA_VIEW_HOLDER =
            "com.android.systemui.statusbar.notification.mediacontrol.MiuiMediaViewHolder";
    private static final String MEDIA_HEADER_VIEW =
            "com.android.systemui.statusbar.notification.mediacontrol.MiuiMediaHeaderView";
    private static final String PLUGIN_FACTORY =
            "com.android.systemui.shared.plugins.PluginInstance$PluginFactory";

    private static final Set<Method> INSTALLED = ConcurrentHashMap.newKeySet();
    private static final AtomicBoolean RESOURCE_HOOKS = new AtomicBoolean();
    private static final AtomicBoolean FACTORY_HOOK = new AtomicBoolean();
    private static final Set<ClassLoader> PLUGIN_LOADERS = Collections.synchronizedSet(
            Collections.newSetFromMap(new java.util.WeakHashMap<>()));

    private final XposedModule module;

    SystemUiHooks(XposedModule module) {
        this.module = module;
    }

    /** Installs every hook group that this class loader can resolve. Idempotent per method. */
    void installClasses(ClassLoader classLoader) {
        if (classLoader == null) return;
        installResourceHooks();
        tryInstall(classLoader, CONSTRAINT_SET);
        tryInstall(classLoader, MEDIA_VIEW_CONTROLLER);
        tryInstall(classLoader, MEDIA_NOTIFICATION_CONTROLLER);
        tryInstall(classLoader, MEDIA_HEADER_VIEW);
        tryInstall(classLoader, PLAYER_ISLAND);
        tryInstall(classLoader, ISLAND_MEDIA_BINDER);
        tryInstall(classLoader, KEYGUARD_PANEL);
        try {
            if (IslandHostHooks.install(module, classLoader)) {
                Diag.info("island host hook installed");
            }
        } catch (Throwable throwable) {
            Diag.warn("Super Island host geometry hook unavailable", throwable);
        }
    }

    /** Plugin-package callback: only the classes that live in MIUISystemUIPlugin are hooked. */
    void installPluginClasses(ClassLoader classLoader) {
        if (classLoader == null) return;
        try {
            if (IslandHostHooks.install(module, classLoader)) {
                Diag.info("plugin island host hook installed");
            }
        } catch (Throwable throwable) {
            Diag.warn("plugin island host hook unavailable", throwable);
        }
    }

    private void tryInstall(ClassLoader classLoader, String className) {
        try {
            int before = INSTALLED.size();
            installLoaded(className, Class.forName(className, false, classLoader));
            if (INSTALLED.size() > before) Diag.info("hooked " + simpleName(className));
        } catch (Throwable throwable) {
            Diag.warn("media hook unavailable: " + simpleName(className), throwable);
        }
    }

    private static String simpleName(String className) {
        int index = className.lastIndexOf('.');
        return index >= 0 ? className.substring(index + 1) : className;
    }

    /** Installs only methods declared by a class that has already been loaded. */
    private void installLoaded(String className, Class<?> loadedClass) throws Throwable {
        if (KEYGUARD_PANEL.equals(className)) {
            for (Method method : loadedClass.getDeclaredMethods()) {
                if ("startNotificationWakeAnimation".equals(method.getName())
                        && method.getParameterCount() == 2
                        && method.getParameterTypes()[0] == boolean.class) {
                    hookAodPreparation(method);
                }
            }
            return;
        }
        if (CONSTRAINT_SET.equals(className)) {
            hookConstraintSetLoad(loadedClass.getDeclaredMethod("load", Context.class, int.class));
            for (Method method : loadedClass.getDeclaredMethods()) {
                if ("applyTo".equals(method.getName()) && method.getParameterCount() == 1) {
                    hookConstraintSetApply(method);
                }
            }
            return;
        }
        if (PLAYER_ISLAND.equals(className)) {
            hookIslandMeasuredHeight(loadedClass.getDeclaredMethod("calSizeByDensity"));
            hookIslandMeasure(loadedClass.getDeclaredMethod("onMeasure", int.class, int.class));
            return;
        }
        if (MEDIA_NOTIFICATION_CONTROLLER.equals(className)) {
            hookPresetBinding(loadedClass.getDeclaredMethod("updateLayout$1"));
            return;
        }
        if (MEDIA_HEADER_VIEW.equals(className)) {
            for (Method method : loadedClass.getDeclaredMethods()) {
                if ("setAnimateHeight".equals(method.getName()) && method.getParameterCount() == 1
                        && method.getParameterTypes()[0] == int.class) {
                    hookAodAnimatedHeight(method);
                }
            }
            return;
        }
        if (ISLAND_MEDIA_BINDER.equals(className)) {
            for (Method method : loadedClass.getDeclaredMethods()) {
                if ("attach".equals(method.getName()) && method.getParameterCount() == 2) {
                    hookIslandAttach(method);
                } else if ("bindMediaData".equals(method.getName())
                        || "setSeamless".equals(method.getName())) {
                    hookPresetBinding(method);
                }
            }
            return;
        }
        if (MEDIA_VIEW_CONTROLLER.equals(className)) {
            hookFullAodStateChanged(loadedClass.getDeclaredMethod(
                    "onFullAodStateChanged", boolean.class));
            for (Method method : loadedClass.getDeclaredMethods()) {
                if ("setSeamless".equals(method.getName()) && method.getParameterCount() == 1) {
                    hookSeamless(method);
                } else if (("bindMediaData".equals(method.getName()) && method.getParameterCount() == 1)
                        || "setInfoText".equals(method.getName())) {
                    hookPresetBinding(method);
                } else if ("attach".equals(method.getName()) && method.getParameterCount() == 1
                        && MEDIA_VIEW_HOLDER.equals(method.getParameterTypes()[0].getName())) {
                    hookAttach(method);
                }
            }
        }
    }

    // ------------------------------------------------------------------ ConstraintSet

    private void hookConstraintSetLoad(Method method) throws Throwable {
        if (!INSTALLED.add(method)) return;
        try {
            module.hook(method).setId("q-diy-media-constraint-set")
                    .setExceptionMode(XposedInterface.ExceptionMode.PROTECTIVE)
                    .intercept(chain -> {
                        Object result = chain.proceed();
                        int xmlId = (Integer) chain.getArg(1);
                        Context context = (Context) chain.getArg(0);
                        int kind = RefreshRegistry.classify(context, xmlId);
                        if (kind != 0) {
                            boolean island = kind == 2;
                            if (RefreshRegistry.shouldLogConstraintLoad(xmlId)) {
                                Diag.info("ConstraintSet.load matched xmlId=0x"
                                        + Integer.toHexString(xmlId) + " surface="
                                        + (island ? "island" : "normal"));
                            }
                            synchronized (RefreshRegistry.PENDING_MEDIA_CONSTRAINTS) {
                                RefreshRegistry.PendingMediaConstraint pending =
                                        RefreshRegistry.PENDING_MEDIA_CONSTRAINTS.get(chain.getThisObject());
                                if (pending == null || pending.xmlId != xmlId) {
                                    RefreshRegistry.PENDING_MEDIA_CONSTRAINTS.put(chain.getThisObject(),
                                            new RefreshRegistry.PendingMediaConstraint(context, xmlId));
                                }
                            }
                            MediaLayout.patch(context, chain.getThisObject(), island);
                            RefreshRegistry.markPatched(chain.getThisObject());
                        }
                        return result;
                    });
        } catch (Throwable throwable) {
            INSTALLED.remove(method);
            throw throwable;
        }
    }

    private void hookConstraintSetApply(Method method) throws Throwable {
        if (!INSTALLED.add(method)) return;
        try {
            module.hook(method).setId("q-diy-media-constraint-set-apply")
                    .setExceptionMode(XposedInterface.ExceptionMode.PROTECTIVE)
                    .intercept(chain -> {
                        Object result = chain.proceed();
                        Object target = chain.getArg(0);
                        if (target instanceof View) {
                            View view = (View) target;
                            // A foreign ConstraintSet (control-centre header, QS, keyguard...)
                            // must not be touched at all: no styling, no pending reload.
                            if (RefreshRegistry.isMediaHost(view, view.getContext())) {
                                PresetViewProperties.apply(view);
                                RefreshRegistry.onConstraintApplied(view.getContext(),
                                        chain.getThisObject(), view, method);
                            }
                        }
                        return result;
                    });
        } catch (Throwable throwable) {
            INSTALLED.remove(method);
            throw throwable;
        }
    }

    // ------------------------------------------------------------------ Super Island player root

    /**
     * The media island's root measures itself from calHeight, which HyperOS normally derives
     * from the shared expanded_island_height_dp resource. Updating that field after its own
     * calculation scopes the override to PlayerIslandConstraintLayout, leaving travel and other
     * Super Island cards on their stock height.
     */
    private void hookIslandMeasuredHeight(Method method) throws Throwable {
        if (!INSTALLED.add(method)) return;
        try {
            module.hook(method).setId("q-diy-media-island-measured-height")
                    .setExceptionMode(XposedInterface.ExceptionMode.PROTECTIVE)
                    .intercept(chain -> {
                        Object result = chain.proceed();
                        Settings.ensureLoaded();
                        Object island = chain.getThisObject();
                        if (island instanceof View view) {
                            MediaLayout.rememberMediaIslandRoot(view);
                            MediaLayout.synchronizeMediaIslandRootHeight(view);
                            view.requestLayout();
                        }
                        return result;
                    });
        } catch (Throwable throwable) {
            INSTALLED.remove(method);
            throw throwable;
        }
    }

    private void hookIslandMeasure(Method method) throws Throwable {
        if (!INSTALLED.add(method)) return;
        try {
            module.hook(method).setId("q-diy-media-island-root-measure")
                    .setExceptionMode(XposedInterface.ExceptionMode.PROTECTIVE)
                    .intercept(chain -> {
                        Settings.ensureLoaded();
                        Object island = chain.getThisObject();
                        if (island instanceof View view) {
                            MediaLayout.rememberMediaIslandRoot(view);
                            MediaLayout.synchronizeMediaIslandRootHeight(view);
                        }
                        return chain.proceed();
                    });
        } catch (Throwable throwable) {
            INSTALLED.remove(method);
            throw throwable;
        }
    }

    private void hookIslandAttach(Method method) throws Throwable {
        if (!INSTALLED.add(method)) return;
        try {
            module.hook(method).setId("q-diy-media-island-main-and-dummy-height")
                    .setExceptionMode(XposedInterface.ExceptionMode.PROTECTIVE)
                    .intercept(chain -> {
                        Object result = chain.proceed();
                        Settings.ensureLoaded();
                        synchronizeIslandHolder(chain.getArg(0));
                        synchronizeIslandHolder(chain.getArg(1));
                        return result;
                    });
        } catch (Throwable throwable) {
            INSTALLED.remove(method);
            throw throwable;
        }
    }

    private static void synchronizeIslandHolder(Object holder) {
        Object player = ReflectiveAccess.fieldValue(holder, "player");
        if (!(player instanceof View)) return;
        View root = (View) player;
        MediaLayout.rememberMediaIslandRoot(root);
        MediaLayout.synchronizeMediaIslandRootHeight(root);
        PresetViewProperties.apply(root);
        root.requestLayout();
    }

    // ------------------------------------------------------------------ Full AOD

    private void hookAodPreparation(Method method) throws Throwable {
        if (!INSTALLED.add(method)) return;
        try {
            module.hook(method).setId("q-diy-media-aod-before-native-wake-animation")
                    .setExceptionMode(XposedInterface.ExceptionMode.PROTECTIVE)
                    .intercept(chain -> {
                        AodPreparation.beforeWakeAnimation(chain.getThisObject(),
                                (Boolean) chain.getArg(0), chain.getArg(1));
                        return chain.proceed();
                    });
        } catch (Throwable throwable) {
            INSTALLED.remove(method);
            throw throwable;
        }
    }

    private void hookFullAodStateChanged(Method method) throws Throwable {
        if (!INSTALLED.add(method)) return;
        try {
            module.hook(method).setId("q-diy-media-full-aod-state")
                    .setExceptionMode(XposedInterface.ExceptionMode.PROTECTIVE)
                    .intercept(chain -> {
                        Settings.ensureLoaded();
                        boolean nextAod = (Boolean) chain.getArg(0);
                        boolean wasAod = Settings.aodActive;
                        // HyperLyric's NotificationMediaFullAodHook: when the card must stay
                        // expanded, tell the native controller it is not entering Full AOD, so
                        // it keeps the progress row, actions and the expanded background.
                        boolean keepExpanded = nextAod && AodKeepExpanded.enabled();
                        boolean compact = nextAod && !keepExpanded;
                        Settings.aodActive = nextAod;
                        if (keepExpanded && !wasAod) {
                            Diag.info("Full AOD entering: keep media card expanded (preset="
                                    + Settings.activePreset(false) + ",height="
                                    + Settings.activeHeight(false) + ")");
                        }
                        boolean changed = Settings.inFullAod != compact;
                        if (changed) AodLayoutTransition.begin(chain.getThisObject());
                        Settings.inFullAod = compact;
                        if (changed) {
                            PresetViewProperties.applyController(chain.getThisObject());
                            RefreshRegistry.refreshMediaAodLayouts();
                        }
                        Object result = keepExpanded
                                ? chain.proceed(new Object[]{Boolean.FALSE})
                                : chain.proceed();
                        PresetViewProperties.applyController(chain.getThisObject());
                        return result;
                    });
        } catch (Throwable throwable) {
            INSTALLED.remove(method);
            throw throwable;
        }
    }

    /**
     * HyperLyric's NotificationMediaFullAodAnimatedHeightHook: NotifiFullAodController compresses
     * the media header during the Full AOD transition via setAnimateHeight(height). 0 stays the
     * completion/reset sentinel; every other requested height is replaced by the expanded media
     * height while "禁止媒体卡片折叠" is on.
     */
    private void hookAodAnimatedHeight(Method method) throws Throwable {
        if (!INSTALLED.add(method)) return;
        try {
            module.hook(method).setId("q-diy-media-aod-animate-height")
                    .setExceptionMode(XposedInterface.ExceptionMode.PROTECTIVE)
                    .intercept(chain -> {
                        Settings.ensureLoaded();
                        Object requested = chain.getArg(0);
                        if (!(requested instanceof Integer height) || height == 0) {
                            return chain.proceed();
                        }
                        if (!AodKeepExpanded.enabled()) return chain.proceed();
                        Object self = chain.getThisObject();
                        if (!(self instanceof View header)) return chain.proceed();
                        int expanded = AodKeepExpanded.expandedHeight(header);
                        if (expanded <= 0 || expanded == height) return chain.proceed();
                        return chain.proceed(new Object[]{expanded});
                    });
        } catch (Throwable throwable) {
            INSTALLED.remove(method);
            throw throwable;
        }
    }

    private void hookSeamless(Method method) throws Throwable {
        if (!INSTALLED.add(method)) return;
        try {
            module.hook(method).setId("q-diy-media-seamless-visibility")
                    .setExceptionMode(XposedInterface.ExceptionMode.PROTECTIVE)
                    .intercept(chain -> {
                        Object result = chain.proceed();
                        PresetViewProperties.applyController(chain.getThisObject());
                        return result;
                    });
        } catch (Throwable throwable) {
            INSTALLED.remove(method);
            throw throwable;
        }
    }

    private void hookPresetBinding(Method method) throws Throwable {
        if (!INSTALLED.add(method)) return;
        try {
            module.hook(method).setId("q-diy-media-preset-binding")
                    .setExceptionMode(XposedInterface.ExceptionMode.PROTECTIVE)
                    .intercept(chain -> {
                        Object result = chain.proceed();
                        PresetViewProperties.applyController(chain.getThisObject());
                        return result;
                    });
        } catch (Throwable throwable) {
            INSTALLED.remove(method);
            throw throwable;
        }
    }

    private void hookAttach(Method method) throws Throwable {
        if (!INSTALLED.add(method)) return;
        try {
            module.hook(method).setId("q-diy-media-controller-attach")
                    .setExceptionMode(XposedInterface.ExceptionMode.PROTECTIVE)
                    .intercept(chain -> {
                        Object result = chain.proceed();
                        PresetViewProperties.applyController(chain.getThisObject());
                        return result;
                    });
        } catch (Throwable throwable) {
            INSTALLED.remove(method);
            throw throwable;
        }
    }

    // ------------------------------------------------------------------ Shared resources

    private void installResourceHooks() {
        if (!RESOURCE_HOOKS.compareAndSet(false, true)) return;
        try {
            module.hook(Resources.class.getDeclaredMethod("getDimension", int.class))
                    .setId("q-diy-media-dimension-float")
                    .setExceptionMode(XposedInterface.ExceptionMode.PROTECTIVE)
                    .intercept(chain -> {
                        Settings.ensureLoaded();
                        Object result = chain.proceed();
                        Float replacement = ResourceOverrides.replacementDimension(
                                (Resources) chain.getThisObject(), (Integer) chain.getArg(0));
                        return replacement != null ? replacement : result;
                    });

            module.hook(Resources.class.getDeclaredMethod("getDimensionPixelSize", int.class))
                    .setId("q-diy-media-dimension-pixel-size")
                    .setExceptionMode(XposedInterface.ExceptionMode.PROTECTIVE)
                    .intercept(chain -> {
                        Settings.ensureLoaded();
                        Object result = chain.proceed();
                        Float replacement = ResourceOverrides.replacementDimension(
                                (Resources) chain.getThisObject(), (Integer) chain.getArg(0));
                        return replacement != null ? Math.round(replacement) : result;
                    });

            module.hook(Resources.class.getDeclaredMethod("getDimensionPixelOffset", int.class))
                    .setId("q-diy-media-dimension-pixel-offset")
                    .setExceptionMode(XposedInterface.ExceptionMode.PROTECTIVE)
                    .intercept(chain -> {
                        Settings.ensureLoaded();
                        Object result = chain.proceed();
                        Float replacement = ResourceOverrides.replacementDimension(
                                (Resources) chain.getThisObject(), (Integer) chain.getArg(0));
                        return replacement != null ? (int) replacement.floatValue() : result;
                    });
            Diag.info("resource dimension hooks installed");
        } catch (Throwable throwable) {
            RESOURCE_HOOKS.set(false);
            Diag.warn("media dimension resource hooks unavailable", throwable);
        }
    }

    // ------------------------------------------------------------------ Plugin class loader

    /**
     * HyperOS creates the embedded MIUISystemUIPlugin loader through PluginFactory before it
     * loads the plugin entry component. Hooking this factory gives us the real PathClassLoader
     * of the plugin without joining the ClassLoader.loadClass hook chain.
     */
    void installPluginFactoryHook(ClassLoader classLoader) {
        if (!FACTORY_HOOK.compareAndSet(false, true)) return;
        try {
            Class<?> factory = Class.forName(PLUGIN_FACTORY, false, classLoader);
            Method createClassLoader = factory.getDeclaredMethod("createClassLoader");
            module.hook(createClassLoader)
                    .setId("q-diy-media-plugin-loader-factory")
                    .setExceptionMode(XposedInterface.ExceptionMode.PROTECTIVE)
                    .intercept(chain -> {
                        Object result = chain.proceed();
                        if (!(result instanceof ClassLoader)) return result;
                        Object applicationInfo = ReflectiveAccess.fieldValue(
                                chain.getThisObject(), "pluginAppInfo");
                        Object packageName = ReflectiveAccess.fieldValue(applicationInfo, "packageName");
                        if (SYSTEM_UI_PLUGIN.equals(packageName)
                                && PLUGIN_LOADERS.add((ClassLoader) result)) {
                            Diag.info("plugin class loader created: " + packageName);
                            schedulePluginInstall((ClassLoader) result);
                        }
                        return result;
                    });
            Diag.info("plugin factory hook installed");
        } catch (Throwable throwable) {
            FACTORY_HOOK.set(false);
            Diag.warn("SystemUI plugin loader factory hook unavailable", throwable);
        }
    }

    /** Runs after the first frame window so startup is not delayed by plugin class loading. */
    private void schedulePluginInstall(ClassLoader pluginLoader) {
        try {
            new Handler(Looper.getMainLooper()).postDelayed(() -> {
                try {
                    installPluginClasses(pluginLoader);
                } catch (Throwable throwable) {
                    Diag.warn("SystemUI plugin media hooks unavailable", throwable);
                }
            }, 1200L);
        } catch (Throwable throwable) {
            Diag.warn("could not schedule SystemUI plugin hooks", throwable);
        }
    }
}
