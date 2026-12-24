// SPDX-License-Identifier: GPL-3.0-only
// Copyright (C) 2026 YG
// Ported from compose-miuix-ui/miuix v0.9.5-rc06 (Apache-2.0); see THIRD-PARTY.md.
package q.diy.media.miuix;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.view.View;

import q.diy.media.R;

/**
 * miuix {@code RadioButton} (basic/RadioButton.kt): the 26 dp check mark used as the selection
 * indicator. Path coordinates are miuix's (taken from miuix-classic SingleChoicePreference):
 * M 10.9 29 L 23.1 40.8 L 44 16 in a 56 viewport, 7/56 stroke, round caps and joins.
 */
public final class CheckMark extends View {
    private static final float VIEWPORT = 56f;
    private static final float STROKE = 7f;
    private static final float START_X = 10.9f;
    private static final float START_Y = 29f;
    private static final float MIDDLE_X = 23.1f;
    private static final float MIDDLE_Y = 40.8f;
    private static final float END_X = 44f;
    private static final float END_Y = 16f;

    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path = new Path();
    private boolean checked;

    public CheckMark(Context context) {
        super(context);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeCap(Paint.Cap.ROUND);
        paint.setStrokeJoin(Paint.Join.ROUND);
        paint.setColor(context.getColor(R.color.primary));
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
    }

    public void setChecked(boolean value) {
        if (checked != value) {
            checked = value;
            invalidate();
        }
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        int size = Theme.dp(getContext(), 26f);
        setMeasuredDimension(size, size);
    }

    @Override
    protected void onDraw(Canvas canvas) {
        if (!checked) return;
        float size = getWidth();
        float scale = size / VIEWPORT;
        float centerX = size / 2f;
        float centerY = getHeight() / 2f;
        paint.setStrokeWidth(STROKE * scale);
        path.rewind();
        path.moveTo(centerX + (START_X - VIEWPORT / 2f) * scale,
                centerY + (START_Y - VIEWPORT / 2f) * scale);
        path.lineTo(centerX + (MIDDLE_X - VIEWPORT / 2f) * scale,
                centerY + (MIDDLE_Y - VIEWPORT / 2f) * scale);
        path.lineTo(centerX + (END_X - VIEWPORT / 2f) * scale,
                centerY + (END_Y - VIEWPORT / 2f) * scale);
        canvas.drawPath(path, paint);
    }
}
