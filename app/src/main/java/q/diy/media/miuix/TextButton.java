// SPDX-License-Identifier: GPL-3.0-only
// Copyright (C) 2026 YG
// Ported from compose-miuix-ui/miuix v0.9.5-rc06 (Apache-2.0); see THIRD-PARTY.md.
package q.diy.media.miuix;

import android.content.Context;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import q.diy.media.R;

/**
 * miuix {@code TextButton} (basic/Button.kt defaults): 16 dp rounded pill filled with
 * secondaryVariant, 17 sp text in onSecondaryVariant, 40 dp minimum height, 16 / 13 dp inside
 * margin.
 */
public final class TextButton {
    private TextButton() {
    }

    public static TextView create(Context context, String label, final Theme.Action action) {
        TextView view = Theme.text(context, label, 17f, context.getColor(R.color.button_text), false);
        view.setGravity(Gravity.CENTER);
        view.setMinHeight(Theme.dp(context, 44));
        view.setPadding(Theme.dp(context, 16), Theme.dp(context, 11),
                Theme.dp(context, 16), Theme.dp(context, 11));
        view.setBackgroundResource(R.drawable.bg_button);
        view.setClickable(true);
        view.setFocusable(true);
        view.setOnClickListener(new android.view.View.OnClickListener() {
            @Override
            public void onClick(android.view.View v) {
                action.run();
            }
        });
        return view;
    }

    /** Two equal-width pills side by side with a 12 dp gap. */
    public static LinearLayout pair(Context context, String left, Theme.Action onLeft,
                                    String right, Theme.Action onRight) {
        LinearLayout row = Theme.horizontal(context);
        TextView first = create(context, left, onLeft);
        TextView second = create(context, right, onRight);
        LinearLayout.LayoutParams leftParams = new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        leftParams.rightMargin = Theme.dp(context, 6);
        row.addView(first, leftParams);
        LinearLayout.LayoutParams rightParams = new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        rightParams.leftMargin = Theme.dp(context, 6);
        row.addView(second, rightParams);
        return row;
    }
}
