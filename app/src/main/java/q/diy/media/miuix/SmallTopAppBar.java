// SPDX-License-Identifier: GPL-3.0-only
// Copyright (C) 2026 YG
// Ported from compose-miuix-ui/miuix v0.9.5-rc06 (Apache-2.0); see THIRD-PARTY.md.
package q.diy.media.miuix;

import android.app.Activity;
import android.graphics.Typeface;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import q.diy.media.R;

/**
 * miuix {@code SmallTopAppBar} (basic/TopAppBar.kt) reduced to what the module needs: 56 dp bar,
 * 40 dp navigation button (16 dp start padding), title in title3 (20 sp medium), surface colour
 * is the page colour.
 */
public final class SmallTopAppBar {
    private SmallTopAppBar() {
    }

    public static LinearLayout create(Activity activity, String title, final Theme.Action onBack) {
        return create(activity, title, onBack, null);
    }

    /**
     * @param onTitleLongClick optional long-press handler for the title text (the title fills the
     *                         bar, so the whole free area of the bar reacts)
     */
    public static LinearLayout create(Activity activity, String title, final Theme.Action onBack,
                                      final Theme.Action onTitleLongClick) {
        boolean withBack = onBack != null;
        LinearLayout bar = Theme.horizontal(activity);
        bar.setMinimumHeight(Theme.dp(activity, 56));
        // 12 dp start padding puts the chevron's tip at 20 dp from the screen edge: the 26 dp icon
        // is the 24 dp ic_back upscaled, whose ink starts 7/24 of the icon in (12 + 7.58 = 19.6),
        // which lines up with the 20 dp page inset of the subtitle.
        bar.setPadding(Theme.dp(activity, withBack ? 12 : 20), 0,
                Theme.dp(activity, 20), 0);
        if (withBack) {
            ImageView back = new ImageView(activity);
            back.setImageResource(R.drawable.ic_back);
            back.setScaleType(ImageView.ScaleType.CENTER_INSIDE);
            back.setBackgroundResource(R.drawable.bg_circle_ripple);
            back.setContentDescription("返回");
            back.setClickable(true);
            back.setFocusable(true);
            back.setOnClickListener(new android.view.View.OnClickListener() {
                @Override
                public void onClick(android.view.View v) {
                    onBack.run();
                }
            });
            // 26 dp: the chevron's ink is 16/24 of the icon = 17.3 dp tall, the same height as the
            // 20 sp title glyphs. 2 dp gap keeps the title at 40 dp, closer to the arrow.
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                    Theme.dp(activity, 26), Theme.dp(activity, 26));
            params.rightMargin = Theme.dp(activity, 2);
            bar.addView(back, params);
        }
        TextView text = Theme.text(activity, title, withBack ? 20f : 24f,
                activity.getColor(R.color.text_primary), false);
        text.setTypeface(Typeface.create(Typeface.DEFAULT, 500, false));
        if (onTitleLongClick != null) {
            text.setLongClickable(true);
            text.setOnLongClickListener(new android.view.View.OnLongClickListener() {
                @Override
                public boolean onLongClick(android.view.View v) {
                    onTitleLongClick.run();
                    return true;
                }
            });
        }
        bar.addView(text, new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        return bar;
    }
}
