// SPDX-License-Identifier: GPL-3.0-only
// Copyright (C) 2026 YG
// Ported from compose-miuix-ui/miuix v0.9.5-rc06 (Apache-2.0); see THIRD-PARTY.md.
package q.diy.media.miuix;

import android.app.Dialog;
import android.content.Context;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.text.InputFilter;
import android.text.InputType;
import android.util.TypedValue;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.view.inputmethod.EditorInfo;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

import q.diy.media.R;

/**
 * miuix dialog look (overlay/OverlayDialog + layout/DialogContentLayout): 28 dp rounded surface,
 * title in title4 (18 sp bold), 14 sp message, 16 dp pill actions, dim 0.3 (light) / 0.6 (dark).
 */
public final class Dialogs {
    public interface TextAction {
        void run(String text);
    }

    public interface IndexAction {
        void run(int index);
    }

    private Dialogs() {
    }

    private static LinearLayout panel(Context context) {
        LinearLayout panel = Theme.vertical(context);
        panel.setBackgroundResource(R.drawable.bg_dialog);
        panel.setPadding(Theme.dp(context, 24), Theme.dp(context, 22),
                Theme.dp(context, 24), Theme.dp(context, 20));
        return panel;
    }

    private static TextView title(Context context, String value) {
        TextView view = Theme.text(context, value, 18f,
                context.getColor(R.color.text_primary), true);
        view.setPadding(0, 0, 0, Theme.dp(context, 8));
        return view;
    }

    private static TextView message(Context context, String value) {
        TextView view = Theme.text(context, value, 14f,
                context.getColor(R.color.text_summary), false);
        view.setLineSpacing(Theme.dp(context, 4), 1f);
        return view;
    }

    private static Dialog wrap(Context context, LinearLayout panel) {
        Dialog dialog = new Dialog(context);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        dialog.setContentView(panel);
        Window window = dialog.getWindow();
        if (window != null) {
            window.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            int screen = context.getResources().getDisplayMetrics().widthPixels;
            WindowManager.LayoutParams params = window.getAttributes();
            params.width = Math.min(Theme.dp(context, 340), screen - 2 * Theme.dp(context, 40));
            window.setAttributes(params);
            window.addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);
            window.setDimAmount(Theme.night(context) ? 0.6f : 0.3f);
        }
        return dialog;
    }

    private static LinearLayout actions(Context context, String negative, Theme.Action onNegative,
                                        String positive, Theme.Action onPositive) {
        LinearLayout row = TextButton.pair(context, negative, onNegative, positive, onPositive);
        row.setPadding(0, Theme.dp(context, 18), 0, 0);
        return row;
    }

    /** Title + message + cancel / confirm. */
    public static void confirm(Context context, String titleText, String messageText,
                               String negative, String positive, final Theme.Action onPositive) {
        LinearLayout panel = panel(context);
        panel.addView(title(context, titleText));
        panel.addView(message(context, messageText));
        final Dialog dialog = wrap(context, panel);
        panel.addView(actions(context, negative, new Theme.Action() {
            @Override
            public void run() {
                dialog.dismiss();
            }
        }, positive, new Theme.Action() {
            @Override
            public void run() {
                dialog.dismiss();
                onPositive.run();
            }
        }));
        dialog.show();
    }

    /** Title + a stack of full-width pill actions (saved-preset long-press menu). */
    public static void menu(Context context, String titleText, String[] items,
                            final IndexAction onPick) {
        LinearLayout panel = panel(context);
        panel.addView(title(context, titleText));
        final Dialog dialog = wrap(context, panel);
        for (int index = 0; index < items.length; index++) {
            final int picked = index;
            TextView entry = TextButton.create(context, items[index], new Theme.Action() {
                @Override
                public void run() {
                    dialog.dismiss();
                    onPick.run(picked);
                }
            });
            panel.addView(entry, Card.fullWidth(context, index == 0 ? 0 : 10));
        }
        panel.addView(TextButton.create(context, "取消", new Theme.Action() {
            @Override
            public void run() {
                dialog.dismiss();
            }
        }), Card.fullWidth(context, 10));
        dialog.show();
    }

    /** Title + name field (+ optional "use default name") + cancel / save. */
    public static void rename(Context context, String titleText, String initial,
                              boolean showReset, final Theme.Action onReset,
                              final TextAction onSave) {
        nameDialog(context, titleText, null, initial, showReset ? "用默认名称" : null, onReset, onSave);
    }

    /** Title + optional message + name field (+ optional neutral action) + cancel / save. */
    public static void nameDialog(Context context, String titleText, String messageText,
                                  String initial, String neutralLabel, final Theme.Action onNeutral,
                                  final TextAction onSave) {
        LinearLayout panel = panel(context);
        panel.addView(title(context, titleText));
        if (messageText != null) panel.addView(message(context, messageText));
        final EditText input = field(context, initial);
        panel.addView(input, Card.fullWidth(context, 8));
        final Dialog dialog = wrap(context, panel);
        if (neutralLabel != null) {
            panel.addView(TextButton.create(context, neutralLabel, new Theme.Action() {
                @Override
                public void run() {
                    dialog.dismiss();
                    onNeutral.run();
                }
            }), Card.fullWidth(context, 12));
        }
        panel.addView(actions(context, "取消", new Theme.Action() {
            @Override
            public void run() {
                dialog.dismiss();
            }
        }, "保存", new Theme.Action() {
            @Override
            public void run() {
                String name = input.getText().toString().trim();
                if (name.isEmpty()) {
                    Theme.toast(context, "预设名称不能为空");
                    return;
                }
                if (name.length() > 24) name = name.substring(0, 24);
                dialog.dismiss();
                onSave.run(name);
            }
        }));
        dialog.show();
        input.requestFocus();
        Window window = dialog.getWindow();
        if (window != null) {
            window.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_VISIBLE);
        }
    }

    /** Single-line name field: 16 sp, 12 dp rounded fill, 24 character limit. */
    private static EditText field(Context context, String initial) {
        EditText input = new EditText(context);
        input.setText(initial == null ? "" : initial);
        input.setHint("预设名称");
        input.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f);
        input.setTextColor(context.getColor(R.color.text_primary));
        input.setHintTextColor(context.getColor(R.color.text_hint));
        input.setSingleLine(true);
        input.setInputType(InputType.TYPE_CLASS_TEXT);
        input.setImeOptions(EditorInfo.IME_ACTION_DONE);
        input.setFilters(new InputFilter[]{new InputFilter.LengthFilter(24)});
        input.setBackgroundResource(R.drawable.bg_field);
        input.setPadding(Theme.dp(context, 14), Theme.dp(context, 12),
                Theme.dp(context, 14), Theme.dp(context, 12));
        input.setLayoutParams(new ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        return input;
    }
}
