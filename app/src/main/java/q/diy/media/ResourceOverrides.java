// SPDX-License-Identifier: GPL-3.0-only
// Copyright (C) 2026 YG
package q.diy.media;

import android.content.res.Resources;
import java.lang.reflect.Field;
import android.content.res.TypedArray;

/** Media-height resource lookups only; no other system dimension is touched. */
final class ResourceOverrides {
    private ResourceOverrides() {
    }

    /** Applies the preset height regardless of dimen qualifier selection. */
    static Float replacementDimension(Resources resources, int resourceId) {
        if (Settings.disableMediaIslandHooks || resources == null) return null;
        String name = resourceEntryName(resources, resourceId);
        if (name == null) return null;
        float dp;
        switch (name) {
            case "qs_media_session_height_expanded":
                dp = Settings.activeHeight(false);
                break;
            case "qs_media_session_height_expanded_fullAod":
                dp = Settings.FULL_AOD_HEIGHT_DP;
                break;
            default:
                return null;
        }
        return dp * resources.getDisplayMetrics().density;
    }

    static Float replacementTypedArrayDimension(TypedArray array, int index) {
        try {
            int resourceId = array.getResourceId(index, 0);
            if (resourceId == 0) return null;
            Field resourcesField = TypedArray.class.getDeclaredField("mResources");
            resourcesField.setAccessible(true);
            Object resources = resourcesField.get(array);
            return resources instanceof Resources
                    ? replacementDimension((Resources) resources, resourceId) : null;
        } catch (Throwable ignored) {
            return null;
        }
    }

    static String resourceEntryName(Resources resources, int resourceId) {
        try {
            return resources.getResourceEntryName(resourceId);
        } catch (Resources.NotFoundException ignored) {
            return null;
        }
    }
}
