// SPDX-License-Identifier: GPL-3.0-only
// Copyright (C) 2026 YG
package q.diy.media;

import android.content.ComponentName;
import android.content.Context;
import android.content.pm.PackageManager;

/**
 * Shows or hides the launcher icon by enabling/disabling the LauncherAlias activity-alias.
 * The real SettingsActivity keeps the LSPosed module-settings category, so the settings page
 * stays reachable from the LSPosed manager after the icon is hidden.
 */
final class LauncherIcon {
    static final String ALIAS = "q.diy.media.LauncherAlias";

    private LauncherIcon() {
    }

    static void apply(Context context, boolean hidden) {
        if (context == null) return;
        try {
            PackageManager manager = context.getPackageManager();
            ComponentName alias = new ComponentName(context, ALIAS);
            int desired = hidden
                    ? PackageManager.COMPONENT_ENABLED_STATE_DISABLED
                    : PackageManager.COMPONENT_ENABLED_STATE_ENABLED;
            if (manager.getComponentEnabledSetting(alias) != desired) {
                manager.setComponentEnabledSetting(alias, desired,
                        PackageManager.DONT_KILL_APP);
            }
        } catch (Throwable throwable) {
            AppLog.append(context, "[app] launcher icon toggle failed: " + throwable);
        }
    }

    /** Re-applies the saved preference (the manifest resets the alias on every reinstall). */
    static void syncSaved(Context context) {
        apply(context, Settings.hideLauncherIcon);
    }
}
