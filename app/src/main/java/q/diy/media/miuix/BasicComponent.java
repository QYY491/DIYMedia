// SPDX-License-Identifier: GPL-3.0-only
// Copyright (C) 2026 YG
// Ported from compose-miuix-ui/miuix v0.9.5-rc06 (Apache-2.0); see THIRD-PARTY.md.
package q.diy.media.miuix;

import android.content.Context;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import q.diy.media.R;

/**
 * miuix {@code BasicComponent} (basic/Component.kt): optional leading action, title (headline1,
 * 17 sp) over summary (body2, 14 sp), optional trailing action; 56 dp minimum height and a 16 dp
 * inside margin. Rows are clickable, so they carry the rounded ripple background.
 */
public final class BasicComponent {
    private BasicComponent() {
    }

    public static LinearLayout create(Context context, View start, View end, String title,
                                      String summary) {
        LinearLayout row = Theme.horizontal(context);
        row.setMinimumHeight(Theme.dp(context, 56));
        row.setPadding(Theme.dp(context, 16), Theme.dp(context, 10),
                Theme.dp(context, 16), Theme.dp(context, 10));
        row.setBackgroundResource(R.drawable.bg_row);
        if (start != null) {
            LinearLayout.LayoutParams params = Theme.wrap();
            params.rightMargin = Theme.dp(context, 12);
            row.addView(start, params);
        }
        LinearLayout texts = Theme.vertical(context);
        if (title != null) {
            texts.addView(Theme.text(context, title, 17f,
                    context.getColor(R.color.text_primary), false));
        }
        if (summary != null) {
            TextView line = Theme.text(context, summary, 14f,
                    context.getColor(R.color.text_summary), false);
            line.setLineSpacing(Theme.dp(context, 3), 1f);
            texts.addView(line, Card.fullWidth(context, title == null ? 0 : 2));
        }
        row.addView(texts, new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        if (end != null) {
            LinearLayout.LayoutParams params = Theme.wrap();
            params.leftMargin = Theme.dp(context, 12);
            row.addView(end, params);
        }
        return row;
    }

    /** BasicComponent whose trailing action is a MiuixSwitch. */
    public static LinearLayout switchRow(Context context, String title, String summary,
                                         boolean checked,
                                         final MiuixSwitch.OnCheckedChangeListener listener) {
        MiuixSwitch toggle = new MiuixSwitch(context);
        toggle.setChecked(checked);
        toggle.setOnCheckedChangeListener(listener);
        return create(context, null, toggle, title, summary);
    }
}
