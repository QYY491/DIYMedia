// SPDX-License-Identifier: GPL-3.0-only
// Copyright (C) 2026 YG
// Ported from compose-miuix-ui/miuix v0.9.5-rc06 (Apache-2.0); see THIRD-PARTY.md.
package q.diy.media.miuix;

import android.content.Context;
import android.widget.TextView;

import q.diy.media.R;

/**
 * miuix {@code SmallTitle} (basic/SmallTitle.kt): subtitle text style (14 sp bold),
 * onBackgroundVariant colour. The start inset is 20 dp so the subtitle lines up with the page
 * title of {@link SmallTopAppBar} when the bar has no navigation icon.
 */
public final class SmallTitle {
    /** Left inset that matches the title of a {@link SmallTopAppBar} without a back button. */
    public static final int INSET_PAGE = 20;
    /** Left inset that matches the title of a {@link SmallTopAppBar} with a 40 dp back button. */
    public static final int INSET_BACK = 52;
    /**
     * Left inset of the editor subtitle: 20 dp page inset, which is also where the back chevron
     * tip lands (12 dp bar padding + 7/24 of the 26 dp icon).
     */
    public static final int INSET_NAVIGATION = 20;

    private SmallTitle() {
    }

    public static TextView create(Context context, String value) {
        return create(context, value, INSET_PAGE);
    }

    public static TextView create(Context context, String value, int leftDp) {
        TextView view = Theme.text(context, value, 14f, context.getColor(R.color.text_hint), true);
        view.setPadding(Theme.dp(context, leftDp), Theme.dp(context, 10),
                Theme.dp(context, leftDp), Theme.dp(context, 4));
        return view;
    }
}
