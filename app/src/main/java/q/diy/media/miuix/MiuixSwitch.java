// SPDX-License-Identifier: GPL-3.0-only
// Copyright (C) 2026 YG
// Ported from compose-miuix-ui/miuix v0.9.5-rc06 (Apache-2.0); see THIRD-PARTY.md.
package q.diy.media.miuix;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.view.View;
import android.view.animation.DecelerateInterpolator;

import q.diy.media.R;

/**
 * miuix {@code Switch} (basic/Switch.kt): 49 x 28 dp capsule track, 20 dp thumb, 4 dp start inset
 * and a 21 dp travel; the track colour blends from the unchecked grey to the primary colour.
 * Drawn with the framework only, so no Compose runtime is needed.
 */
public final class MiuixSwitch extends View {
    public interface OnCheckedChangeListener {
        void onCheckedChanged(MiuixSwitch view, boolean checked);
    }

    private static final float TRACK_WIDTH_DP = 49f;
    private static final float TRACK_HEIGHT_DP = 28f;
    private static final float THUMB_SIZE_DP = 20f;
    private static final float THUMB_START_DP = 4f;

    private final Paint trackPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint thumbPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final int colorOn;
    private final int colorOff;
    private final int colorThumb;
    private boolean checked;
    private float fraction;
    private ValueAnimator animator;
    private OnCheckedChangeListener listener;

    public MiuixSwitch(Context context) {
        super(context);
        setClickable(true);
        setFocusable(true);
        colorOn = context.getColor(R.color.switch_track_on);
        colorOff = context.getColor(R.color.switch_track_off);
        colorThumb = context.getColor(R.color.switch_thumb);
    }

    public void setOnCheckedChangeListener(OnCheckedChangeListener value) {
        listener = value;
    }

    public boolean isChecked() {
        return checked;
    }

    /** Programmatic update: repaints without notifying the listener. */
    public void setChecked(boolean value) {
        apply(value, false, false);
    }

    @Override
    public boolean performClick() {
        super.performClick();
        apply(!checked, true, true);
        return true;
    }

    private void apply(boolean value, boolean animate, boolean notify) {
        if (checked == value && animator == null) {
            if (notify && listener != null) listener.onCheckedChanged(this, checked);
            return;
        }
        checked = value;
        cancelAnimator();
        float target = value ? 1f : 0f;
        if (!animate || !isAttachedToWindow()) {
            fraction = target;
            invalidate();
        } else {
            ValueAnimator anim = ValueAnimator.ofFloat(fraction, target);
            anim.setDuration(180L);
            anim.setInterpolator(new DecelerateInterpolator());
            anim.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {
                @Override
                public void onAnimationUpdate(ValueAnimator animation) {
                    fraction = (Float) animation.getAnimatedValue();
                    invalidate();
                }
            });
            animator = anim;
            anim.start();
        }
        if (notify && listener != null) listener.onCheckedChanged(this, checked);
    }

    private void cancelAnimator() {
        if (animator != null) {
            animator.cancel();
            animator = null;
        }
    }

    @Override
    protected void onDetachedFromWindow() {
        cancelAnimator();
        super.onDetachedFromWindow();
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        setMeasuredDimension(Theme.dp(getContext(), TRACK_WIDTH_DP),
                Theme.dp(getContext(), TRACK_HEIGHT_DP));
    }

    @Override
    protected void onDraw(Canvas canvas) {
        float width = getWidth();
        float height = getHeight();
        float radius = height / 2f;
        trackPaint.setColor(blend(colorOff, colorOn, fraction));
        canvas.drawRoundRect(0f, 0f, width, height, radius, radius, trackPaint);

        float thumbSize = Theme.dp(getContext(), THUMB_SIZE_DP);
        float start = Theme.dp(getContext(), THUMB_START_DP);
        float travel = width - 2f * start - thumbSize;
        float left = start + travel * fraction;
        thumbPaint.setColor(colorThumb);
        canvas.drawCircle(left + thumbSize / 2f, height / 2f, thumbSize / 2f, thumbPaint);
    }

    private static int blend(int from, int to, float amount) {
        float t = Math.max(0f, Math.min(1f, amount));
        return Color.argb(
                Math.round(Color.alpha(from) + (Color.alpha(to) - Color.alpha(from)) * t),
                Math.round(Color.red(from) + (Color.red(to) - Color.red(from)) * t),
                Math.round(Color.green(from) + (Color.green(to) - Color.green(from)) * t),
                Math.round(Color.blue(from) + (Color.blue(to) - Color.blue(from)) * t));
    }
}
