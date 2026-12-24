// SPDX-License-Identifier: GPL-3.0-only
// Copyright (C) 2026 YG
package q.diy.media;

import android.app.Activity;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Typeface;
import android.os.Bundle;
import android.text.InputType;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.io.PrintWriter;
import java.io.StringWriter;

import q.diy.media.miuix.Card;
import q.diy.media.miuix.Dialogs;
import q.diy.media.miuix.SmallTitle;
import q.diy.media.miuix.SmallTopAppBar;
import q.diy.media.miuix.TextButton;
import q.diy.media.miuix.Theme;

/**
 * XML editor for one preset of one surface, using the same ported miuix components as the
 * settings page. Only the tapped surface's document is shown and saved, and saving takes effect
 * immediately.
 */
public class EditorActivity extends Activity {
    static final String EXTRA_PRESET = "preset";
    static final String EXTRA_ISLAND = "island";

    private SharedPreferences prefs;
    private String preset = Settings.LARGE_COVER;
    /** Which surface's document is being edited: true = Super Island, false = notification. */
    private boolean island;
    private EditText code;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        prefs = getSharedPreferences(Settings.PREFS_NAME, MODE_PRIVATE);
        String failure = null;
        try {
            Settings.load(prefs);
            Intent intent = getIntent();
            String requested = intent == null ? null : intent.getStringExtra(EXTRA_PRESET);
            boolean fallback = Settings.activePreset(true).equals(Settings.activePreset(false));
            island = intent != null && intent.getBooleanExtra(EXTRA_ISLAND, fallback);
            preset = valid(requested, island) ? requested : Settings.activePreset(island);
        } catch (Throwable throwable) {
            failure = describeFailure(throwable);
        }
        Theme.applySystemBars(this);
        setContentView(failure != null ? failureScreen(failure) : buildScreen());
    }

    // ------------------------------------------------------------------ screen

    private View buildScreen() {
        LinearLayout root = Theme.vertical(this);
        root.setBackgroundColor(getColor(R.color.page_bg));
        root.addView(SmallTopAppBar.create(this, "编辑布局", new Theme.Action() {
            @Override
            public void run() {
                finish();
            }
        }), Theme.matchWrap());

        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        LinearLayout content = Theme.vertical(this);
        content.setPadding(0, 0, 0, Theme.dp(this, 28));

        content.addView(SmallTitle.create(this,
                (island ? "超级岛媒体布局" : "媒体通知布局 XML")
                        + " · " + Settings.label(preset, island), SmallTitle.INSET_NAVIGATION));

        LinearLayout codeCard = Card.create(this);
        code = new EditText(this);
        code.setBackground(null);
        code.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f);
        code.setTypeface(Typeface.MONOSPACE);
        code.setTextColor(getColor(R.color.text_primary));
        code.setLineSpacing(Theme.dp(this, 4), 1f);
        code.setGravity(Gravity.TOP | Gravity.START);
        code.setInputType(InputType.TYPE_CLASS_TEXT
                | InputType.TYPE_TEXT_FLAG_MULTI_LINE
                | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        code.setHorizontallyScrolling(false);
        code.setImeOptions(EditorInfo.IME_FLAG_NO_ENTER_ACTION);
        code.setText(initialText());
        int codePad = Theme.dp(this, 14);
        code.setPadding(codePad, codePad, codePad, codePad);
        codeCard.addView(code, Theme.matchWrap());
        content.addView(codeCard, Card.margined(this));

        content.addView(TextButton.pair(this, "恢复该预设", new Theme.Action() {
            @Override
            public void run() {
                restorePreset();
            }
        }, "保存 XML", new Theme.Action() {
            @Override
            public void run() {
                saveXml();
            }
        }), Card.margined(this));

        if (Settings.CUSTOM.equals(preset) || Settings.FULL.equals(preset)) {
            TextView saveAs = TextButton.create(this, "保存为预设", new Theme.Action() {
                @Override
                public void run() {
                    askSaveAsPreset();
                }
            });
            LinearLayout.LayoutParams params = Card.margined(this);
            params.topMargin = Theme.dp(this, 2);
            content.addView(saveAs, params);
        }

        scroll.addView(content, new ScrollView.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        root.addView(scroll, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        return root;
    }

    private View failureScreen(String detail) {
        LinearLayout root = Theme.vertical(this);
        root.setBackgroundColor(getColor(R.color.page_bg));
        root.addView(SmallTopAppBar.create(this, "编辑布局", new Theme.Action() {
            @Override
            public void run() {
                finish();
            }
        }), Theme.matchWrap());
        ScrollView scroll = new ScrollView(this);
        TextView view = Theme.text(this, "编辑页面构建失败：\n" + detail, 12f,
                getColor(R.color.error), false);
        view.setTextIsSelectable(true);
        int pad = Theme.dp(this, 16);
        view.setPadding(pad, pad, pad, pad);
        scroll.addView(view, new ScrollView.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        root.addView(scroll, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        return root;
    }

    // ------------------------------------------------------------------ model

    private String initialText() {
        String template = Templates.forPreset(preset, island);
        String saved = Settings.savedXml(preset, island);
        if (saved == null || saved.trim().isEmpty()) return template == null ? "" : template;
        return saved;
    }

    // ------------------------------------------------------------------ actions

    /**
     * Reloads this preset's own document into the editor. A preset the user saved goes back to
     * the exact XML that was saved with it (never to the 自定义 / 完全自定义 default); a built-in
     * preset goes back to its shipped document and default height.
     */
    private void restorePreset() {
        try {
            if (Settings.isUserPreset(preset)) {
                UserPresets.Preset stored = Settings.userPreset(preset, island);
                if (stored == null) return;
                if (code != null) code.setText(stored.xml == null ? "" : stored.xml);
                // Both halves of the saved preset come back: the layout above and the height it
                // was saved with (the height slider may have moved since).
                PrefsStore.setHeight(prefs, preset, stored.savedHeight, island);
                Theme.toast(this, "已恢复该预设（布局与高度）");
                return;
            }
            if (code != null) code.setText(Templates.forPreset(preset, island));
            PrefsStore.resetPreset(prefs, preset, island);
            Theme.toast(this, "已恢复该预设与默认高度");
        } catch (Throwable throwable) {
            report("恢复预设", throwable);
        }
    }

    private void saveXml() {
        String text = code == null ? "" : code.getText().toString();
        try {
            String template = Templates.forPreset(preset, island);
            String bundled = Settings.bundledXml(preset, island);
            // A saved preset stores its own document verbatim; the built-in presets may fall back
            // to their bundled geometry, so an unchanged built-in document is stored as "".
            String value;
            if (!Settings.isUserPreset(preset) && bundled != null && !bundled.isEmpty()
                    && template != null && text.trim().equals(template.trim())) {
                value = "";
            } else {
                value = text;
            }
            PrefsStore.setXml(prefs, preset, island, value);
            if (Settings.isFullCustom(preset, island)) {
                int count = Templates.constraintCount(text);
                if (count > 0) {
                    Theme.toast(this, "已保存 XML（" + count + " 条 Constraint）");
                } else {
                    Theme.toast(this, "已保存，但没有找到 <Constraint> 标签：完全自定义要的是 ConstraintSet 文档"
                            + "（<ConstraintSet><Constraint …/></ConstraintSet>），不是布局文件");
                }
            } else {
                Theme.toast(this, "已保存 XML");
            }
        } catch (Throwable throwable) {
            report("保存 XML", throwable);
        }
    }

    private void askSaveAsPreset() {
        final String text = code == null ? "" : code.getText().toString();
        if (text.trim().isEmpty()) {
            Theme.toast(this, "布局代码为空，先写好再保存为预设");
            return;
        }
        boolean full = Settings.FULL.equals(preset);
        String kind = full ? UserPresets.KIND_FULL : UserPresets.KIND_CUSTOM;
        String base = Settings.label(full ? Settings.FULL : Settings.CUSTOM, island);
        int index = Settings.userPresets(island, kind).size() + 1;
        int height = Settings.heightFor(preset, island);
        String message = "将保存当前布局代码与 " + height + " dp 高度（"
                + (island ? "超级岛" : "媒体通知") + " · "
                + (Settings.isFullCustom(preset, island) ? "按完全自定义实现" : "按自定义实现") + "）。";
        Dialogs.nameDialog(this, "保存为预设", message, base + " " + index, null,
                new Theme.Action() {
                    @Override
                    public void run() {
                    }
                }, new Dialogs.TextAction() {
                    @Override
                    public void run(String name) {
                        saveAsPreset(name, text);
                    }
                });
    }

    private void saveAsPreset(String name, String xml) {
        try {
            if (xml.trim().isEmpty()) {
                Theme.toast(this, "布局代码为空，先写好再保存为预设");
                return;
            }
            String kind = Settings.FULL.equals(preset)
                    ? UserPresets.KIND_FULL : UserPresets.KIND_CUSTOM;
            int height = Settings.heightFor(preset, island);
            PrefsStore.addUserPreset(prefs, island, kind, name, xml, height);
            Theme.toast(this, "已保存预设：" + name + "（" + height + " dp）");
            finish();
        } catch (Throwable throwable) {
            report("保存预设", throwable);
        }
    }

    private boolean valid(String value, boolean island) {
        if (value == null) return false;
        for (String item : Settings.PRESETS) {
            if (item.equals(value)) return true;
        }
        return Settings.userPreset(value, island) != null;
    }

    private String describeFailure(Throwable throwable) {
        StringWriter writer = new StringWriter();
        throwable.printStackTrace(new PrintWriter(writer));
        AppLog.append(getApplicationContext(), "[app] editor failure:\n" + writer);
        return writer.toString();
    }

    private void report(String action, Throwable throwable) {
        AppLog.append(getApplicationContext(), "[app] editor " + action + " failed: " + throwable);
        Theme.toast(this, action + "失败：" + throwable);
    }
}
