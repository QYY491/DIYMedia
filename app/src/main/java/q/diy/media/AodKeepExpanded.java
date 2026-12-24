// SPDX-License-Identifier: GPL-3.0-only
// Copyright (C) 2026 YG
// AOD keep-expanded logic follows limczhh/HyperLyric (GPL-3.0); see THIRD-PARTY.md.
package q.diy.media;

import android.content.res.Resources;
import android.view.View;

/**
 * "息屏显示 - 禁止媒体卡片折叠": keeps the notification media card in its expanded presentation
 * while Full AOD is active, following HyperLyric's NotificationMediaFullAodHook /
 * NotificationMediaFullAodAnimatedHeightHook behaviour:
 * <ul>
 *   <li>MiuiMediaViewControllerImpl.onFullAodStateChanged(true) is redirected to the non-AOD
 *       path so the native code never hides the progress row or switches to its AOD height.</li>
 *   <li>MiuiMediaHeaderView.setAnimateHeight(requested) is given the expanded media height so
 *       the Full AOD transition never compresses the header (0 stays the reset sentinel).</li>
 * </ul>
 */
final class AodKeepExpanded {
    private AodKeepExpanded() {
    }

    static boolean enabled() {
        return Settings.keepExpandedInAod();
    }

    /**
     * Expanded media height in pixels. Resolves the same dimension resource the native layout
     * uses; the module's resource hook replaces qs_media_session_height_expanded with the
     * selected preset height, so this follows the height slider as well.
     */
    static int expandedHeight(View header) {
        if (header == null) return 0;
        try {
            Resources resources = header.getResources();
            int id = 0;
            String contextPackage = header.getContext().getPackageName();
            for (String pkg : new String[]{contextPackage, "com.android.systemui", "miui.systemui.plugin"}) {
                if (pkg == null || pkg.isEmpty()) continue;
                id = resources.getIdentifier("qs_media_session_height_expanded", "dimen", pkg);
                if (id != 0) break;
            }
            if (id != 0) {
                int pixels = resources.getDimensionPixelSize(id);
                if (pixels > 0) return pixels;
            }
        } catch (Throwable ignored) {
            // Fall back to the configured preset height below.
        }
        try {
            return Math.round(Settings.activeHeight(false)
                    * header.getResources().getDisplayMetrics().density);
        } catch (Throwable ignored) {
            return 0;
        }
    }
}
