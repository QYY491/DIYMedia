// SPDX-License-Identifier: GPL-3.0-only
// Copyright (C) 2026 YG
// Ported from compose-miuix-ui/miuix v0.9.5-rc06 (Apache-2.0); see THIRD-PARTY.md.
package q.diy.media.miuix;

import android.content.Context;
import android.widget.SeekBar;

import q.diy.media.R;

/**
 * miuix {@code Slider} (basic/Slider.kt, 28 dp minimum height) mapped onto a framework SeekBar
 * with a 6 dp rounded track and a 22 dp thumb, both coloured from the miuix palette.
 */
public final class Slider {
    private Slider() {
    }

    public static SeekBar create(Context context, int max, int value,
                                 SeekBar.OnSeekBarChangeListener listener) {
        SeekBar bar = new SeekBar(context);
        bar.setMax(max);
        bar.setProgress(value);
        bar.setProgressDrawable(context.getDrawable(R.drawable.seek_track));
        bar.setThumb(context.getDrawable(R.drawable.seek_thumb));
        bar.setSplitTrack(false);
        bar.setPadding(Theme.dp(context, 4), Theme.dp(context, 8),
                Theme.dp(context, 4), Theme.dp(context, 8));
        bar.setMinimumHeight(Theme.dp(context, 32));
        bar.setOnSeekBarChangeListener(listener);
        return bar;
    }
}
