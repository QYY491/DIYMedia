// SPDX-License-Identifier: GPL-3.0-only
// Copyright (C) 2026 YG
// Ported from compose-miuix-ui/miuix v0.9.5-rc06 (Apache-2.0); see THIRD-PARTY.md.
package q.diy.media.miuix;

import android.app.Activity;
import android.content.Context;
import android.content.res.Configuration;
import android.graphics.Typeface;
import android.util.TypedValue;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.widget.LinearLayout;
import android.widget.TextView;

import q.diy.media.R;

/**
 * Palette, type scale and spacing tokens of compose-miuix-ui/miuix v0.9.5-rc06, ported by hand.
 * Only what this module's two pages use is included: the light / dark colour scheme values from
 * {@code miuix/theme/Colors.kt} and the text styles from {@code miuix/theme/TextStyles.kt}.
 */
public final class Theme {
    /** Zero-argument callback used by the components. */
    public interface Action {
        void run();
    }

    private Theme() {
    }

    public static int dp(Context context, float value) {
        return Math.round(value * context.getResources().getDisplayMetrics().density);
    }

    public static boolean night(Context context) {
        return (context.getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK)
                == Configuration.UI_MODE_NIGHT_YES;
    }

    public static void toast(Context context, String text) {
        android.widget.Toast.makeText(context, text, android.widget.Toast.LENGTH_SHORT).show();
    }

    /** Paints the system bars with the page colour and picks the matching icon tone. */
    public static void applySystemBars(Activity activity) {
        Window window = activity.getWindow();
        int background = activity.getColor(R.color.page_bg);
        window.setStatusBarColor(background);
        window.setNavigationBarColor(background);
        View decor = window.getDecorView();
        int flags = decor.getSystemUiVisibility();
        if (night(activity)) {
            flags &= ~View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR;
            flags &= ~View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR;
        } else {
            flags |= View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR;
            flags |= View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR;
        }
        decor.setSystemUiVisibility(flags);
    }

    /** TextView with the given size (sp), colour and weight; no extra font padding. */
    public static TextView text(Context context, CharSequence value, float sizeSp, int color,
                                boolean bold) {
        TextView view = new TextView(context);
        view.setText(value);
        view.setTextSize(TypedValue.COMPLEX_UNIT_SP, sizeSp);
        view.setTextColor(color);
        if (bold) view.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.BOLD));
        view.setIncludeFontPadding(false);
        return view;
    }

    /** Explanatory paragraph under a section title (12 sp, line height ~17 sp). */
    public static TextView hint(Context context, String value) {
        TextView view = text(context, value, 12f, context.getColor(R.color.text_hint), false);
        view.setLineSpacing(dp(context, 4), 1f);
        view.setPadding(dp(context, 28), dp(context, 2), dp(context, 28), dp(context, 8));
        return view;
    }

    /** 1 dp line inset 16 dp on both sides, always inside a Card. */
    public static View divider(Context context) {
        View view = new View(context);
        view.setBackgroundColor(context.getColor(R.color.divider));
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, Math.max(1, dp(context, 1)));
        params.setMargins(dp(context, 16), 0, dp(context, 16), 0);
        view.setLayoutParams(params);
        return view;
    }

    public static LinearLayout vertical(Context context) {
        LinearLayout layout = new LinearLayout(context);
        layout.setOrientation(LinearLayout.VERTICAL);
        return layout;
    }

    public static LinearLayout horizontal(Context context) {
        LinearLayout layout = new LinearLayout(context);
        layout.setOrientation(LinearLayout.HORIZONTAL);
        layout.setGravity(android.view.Gravity.CENTER_VERTICAL);
        return layout;
    }

    public static LinearLayout.LayoutParams matchWrap() {
        return new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
    }

    public static LinearLayout.LayoutParams wrap() {
        return new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
    }
}
