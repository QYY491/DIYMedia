// SPDX-License-Identifier: GPL-3.0-only
// Copyright (C) 2026 YG
// Ported from compose-miuix-ui/miuix v0.9.5-rc06 (Apache-2.0); see THIRD-PARTY.md.
package q.diy.media.miuix;

import android.content.Context;
import android.widget.LinearLayout;

import q.diy.media.R;

/**
 * miuix {@code Card} (basic/Card.kt): 16 dp rounded surface, no inside margin; callers put rows
 * (BasicComponent) and dividers inside it.
 */
public final class Card {
    private Card() {
    }

    public static LinearLayout create(Context context) {
        LinearLayout card = Theme.vertical(context);
        card.setBackgroundResource(R.drawable.bg_card);
        card.setClipToOutline(true);
        return card;
    }

    /** Standard card margins on the page: 12 dp sides, 6 dp top / bottom. */
    public static LinearLayout.LayoutParams margined(Context context) {
        LinearLayout.LayoutParams params = Theme.matchWrap();
        params.setMargins(Theme.dp(context, 12), Theme.dp(context, 6),
                Theme.dp(context, 12), Theme.dp(context, 6));
        return params;
    }

    /** Full-width child with an optional top margin. */
    public static LinearLayout.LayoutParams fullWidth(Context context, int topMarginDp) {
        LinearLayout.LayoutParams params = Theme.matchWrap();
        if (topMarginDp != 0) params.topMargin = Theme.dp(context, topMarginDp);
        return params;
    }
}
