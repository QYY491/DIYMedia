// SPDX-License-Identifier: GPL-3.0-only
// Copyright (C) 2026 YG
package q.diy.media;

import android.app.Activity;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Typeface;
import android.net.Uri;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.TextView;

import java.util.List;

import q.diy.media.miuix.BasicComponent;
import q.diy.media.miuix.Card;
import q.diy.media.miuix.CheckMark;
import q.diy.media.miuix.Dialogs;
import q.diy.media.miuix.MiuixSwitch;
import q.diy.media.miuix.Slider;
import q.diy.media.miuix.SmallTitle;
import q.diy.media.miuix.SmallTopAppBar;
import q.diy.media.miuix.TextButton;
import q.diy.media.miuix.Theme;

/**
 * "超级岛与媒体组件" page. Only the framework views are used, styled with the handful of miuix
 * components in {@code q.diy.media.miuix} (palette, cards, rows, capsule switch, check mark,
 * slider, pills, dialogs) that were ported from compose-miuix-ui/miuix v0.9.5-rc06.
 *
 * <p>Tapping a preset row opens that preset's ConstraintSet XML editor; tapping the check on the
 * right selects it; long press renames a built-in preset or renames / deletes a saved one.
 */
public class SettingsActivity extends Activity {
    private static final int REQ_BACKUP = 41;
    private static final int REQ_RESTORE = 42;

    private SharedPreferences prefs;
    private ScrollView scroll;
    private LinearLayout content;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        prefs = getSharedPreferences(Settings.PREFS_NAME, MODE_PRIVATE);
        try {
            Settings.load(prefs);
        } catch (Throwable throwable) {
            AppLog.append(getApplicationContext(), "[app] settings load failed: " + throwable);
        }
        Theme.applySystemBars(this);
        setContentView(buildFrame());
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (prefs == null) return;
        try {
            Settings.load(prefs);
        } catch (Throwable throwable) {
            AppLog.append(getApplicationContext(), "[app] settings load failed: " + throwable);
        }
        rebuild();
        // Re-deliver the current snapshot whenever the page becomes visible: a SystemUI process
        // that finished starting between two edits could have missed the earlier broadcast.
        RemoteSync.requestSync();
    }

    // ------------------------------------------------------------------ frame

    private View buildFrame() {
        LinearLayout root = Theme.vertical(this);
        root.setBackgroundColor(getColor(R.color.page_bg));
        // Long press on the page title toggles the launcher icon: the page has no visible switch
        // for it any more.
        root.addView(SmallTopAppBar.create(this, "DIY Media", null, new Theme.Action() {
                    @Override
                    public void run() {
                        toggleLauncherIcon();
                    }
                }),
                new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT));
        scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setVerticalScrollBarEnabled(false);
        content = Theme.vertical(this);
        content.setPadding(0, Theme.dp(this, 4), 0, Theme.dp(this, 28));
        scroll.addView(content, new ScrollView.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT));
        root.addView(scroll, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        return root;
    }

    /** Rebuilds the page from the current settings snapshot. */
    private void rebuild() {
        if (content == null) return;
        final int keepY = scroll == null ? 0 : scroll.getScrollY();
        content.removeAllViews();

        String log = diagLog();
        addCrashBanner(log);
        addSurface(false);
        addSurface(true);
        addAodSection();
        addResyncButton();
        addBackupSection();
        addDiagnosticsSection(log);

        if (scroll != null) {
            scroll.post(new Runnable() {
                @Override
                public void run() {
                    scroll.scrollTo(0, Math.min(keepY,
                            Math.max(0, content.getHeight() - scroll.getHeight())));
                }
            });
        }
    }

    /** Rebuilds after the current input event has finished (the caller's view may be removed). */
    private void refresh() {
        if (content == null) return;
        content.post(new Runnable() {
            @Override
            public void run() {
                rebuild();
            }
        });
    }

    private String diagLog() {
        String log = getSharedPreferences(DiagReceiver.PREFS_NAME, MODE_PRIVATE)
                .getString(DiagReceiver.KEY_LOG, "");
        return log == null ? "" : log;
    }

    private void addCrashBanner(String log) {
        int crashIndex = log.indexOf("[app] crash");
        if (crashIndex < 0) return;
        String tail = log.substring(crashIndex);
        if (tail.length() > 1500) tail = tail.substring(0, 1500);
        LinearLayout card = Card.create(this);
        TextView view = Theme.text(this, "上次崩溃记录：\n" + tail, 11f,
                getColor(R.color.error), false);
        view.setTypeface(Typeface.MONOSPACE);
        view.setTextIsSelectable(true);
        view.setLineSpacing(Theme.dp(this, 2), 1f);
        int pad = Theme.dp(this, 14);
        view.setPadding(pad, pad, pad, pad);
        card.addView(view);
        content.addView(card, Card.margined(this));
    }

    // ------------------------------------------------------------------ surfaces

    private void addSurface(final boolean island) {
        content.addView(SmallTitle.create(this, island ? "超级岛布局预设" : "媒体通知布局预设"));
        String selected = Settings.activePreset(island);
        LinearLayout card = Card.create(this);
        boolean first = true;
        for (String preset : Settings.PRESETS) {
            if (Settings.CUSTOM.equals(preset)) {
                first = addSavedRows(card, island, UserPresets.KIND_CUSTOM, selected, first);
            }
            if (Settings.FULL.equals(preset)) {
                first = addSavedRows(card, island, UserPresets.KIND_FULL, selected, first);
            }
            addPresetRow(card, island, preset, selected, first);
            first = false;
        }
        content.addView(card, Card.margined(this));
        addHeightBlock(island, selected);
    }

    /** Saved presets sit right above the preset they were copied from. */
    private boolean addSavedRows(LinearLayout card, boolean island, String kind, String selected,
                                 boolean first) {
        List<UserPresets.Preset> saved = Settings.userPresets(island, kind);
        for (UserPresets.Preset preset : saved) {
            if (!first) card.addView(Theme.divider(this));
            addPresetRow(card, island, preset.id, selected, true);
            first = false;
        }
        return first;
    }

    private void addPresetRow(LinearLayout card, final boolean island, final String preset,
                              String selected, boolean first) {
        if (!first) card.addView(Theme.divider(this));
        final boolean user = Settings.isUserPreset(preset);
        final String label = Settings.label(preset, island);
        int height = Settings.heightFor(preset, island);
        String summary = height + " dp"
                + (Settings.isFullCustom(preset, island) ? " · 整份 XML 替换" : "");

        LinearLayout row = BasicComponent.create(this, null,
                selectButton(island, preset, preset.equals(selected)), label, summary);
        row.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                openEditor(island, preset);
            }
        });
        if (user) {
            row.setOnLongClickListener(new View.OnLongClickListener() {
                @Override
                public boolean onLongClick(View v) {
                    showUserPresetMenu(island, preset, label);
                    return true;
                }
            });
        } else if (!Settings.CUSTOM.equals(preset) && !Settings.FULL.equals(preset)) {
            row.setOnLongClickListener(new View.OnLongClickListener() {
                @Override
                public boolean onLongClick(View v) {
                    showRenameDialog(island, preset, label, true);
                    return true;
                }
            });
        }
        card.addView(row);
    }

    /** The trailing 44 dp check target; tapping it selects the preset. */
    private View selectButton(final boolean island, final String preset, boolean checked) {
        FrameLayout holder = new FrameLayout(this);
        holder.setMinimumWidth(Theme.dp(this, 44));
        holder.setMinimumHeight(Theme.dp(this, 44));
        holder.setBackgroundResource(R.drawable.bg_circle_ripple);
        holder.setClickable(true);
        holder.setFocusable(true);
        holder.setContentDescription("选择该预设");
        CheckMark check = new CheckMark(this);
        check.setChecked(checked);
        holder.addView(check, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT,
                Gravity.CENTER));
        holder.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                PrefsStore.select(prefs, preset, island);
                refresh();
            }
        });
        return holder;
    }

    private void addHeightBlock(final boolean island, final String selected) {
        LinearLayout card = Card.create(this);
        final int min = Settings.MIN_HEIGHT;
        final int max = Settings.MAX_HEIGHT;
        final int current = Settings.heightFor(selected, island);
        final TextView value = Theme.text(this, current + " dp", 14f,
                getColor(R.color.text_hint), false);
        value.setPadding(0, 0, Theme.dp(this, 4), 0);
        LinearLayout title = BasicComponent.create(this, null, value,
                Settings.label(selected, island) + "高度",
                "拖动滑杆调整该预设的背景高度（" + min + "–" + max + " dp）");
        title.setBackground(null);
        card.addView(title);

        SeekBar bar = Slider.create(this, max - min, current - min,
                new SeekBar.OnSeekBarChangeListener() {
                    @Override
                    public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                        value.setText((min + progress) + " dp");
                    }

                    @Override
                    public void onStartTrackingTouch(SeekBar seekBar) {
                    }

                    @Override
                    public void onStopTrackingTouch(SeekBar seekBar) {
                        int next = min + seekBar.getProgress();
                        if (next != current) {
                            PrefsStore.setHeight(prefs, selected, next, island);
                            refresh();
                        }
                    }
                });
        LinearLayout.LayoutParams barParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        barParams.setMargins(Theme.dp(this, 14), 0, Theme.dp(this, 14), Theme.dp(this, 10));
        card.addView(bar, barParams);
        content.addView(card, Card.margined(this));
    }

    // ------------------------------------------------------------------ other sections

    private void addAodSection() {
        LinearLayout card = Card.create(this);
        card.addView(BasicComponent.switchRow(this, "息屏(AOD)禁止媒体卡片折叠",
                "开启时息屏保持当前预设的展开布局与高度，不再折叠成紧凑息屏样式（建议开启）",
                Settings.aodKeepExpanded, new MiuixSwitch.OnCheckedChangeListener() {
                    @Override
                    public void onCheckedChanged(MiuixSwitch view, boolean checked) {
                        PrefsStore.setBoolean(prefs, Settings.KEY_AOD_KEEP_EXPANDED, checked);
                        refresh();
                    }
                }));
        content.addView(card, Card.margined(this));
    }

    /** Full-width pill right under the AOD switch, as in the reference layout. */
    private void addResyncButton() {
        content.addView(actionButton("重新同步到LSPosed", new Theme.Action() {
            @Override
            public void run() {
                RemoteSync.requestSync();
                refresh();
            }
        }));
    }

    /** Long press on the page title: hides / shows the launcher icon and reports the new state. */
    private void toggleLauncherIcon() {
        try {
            boolean next = !Settings.hideLauncherIcon;
            PrefsStore.setBoolean(prefs, Settings.KEY_HIDE_ICON, next);
            LauncherIcon.apply(this, next);
            refresh();
            Theme.toast(this, next ? "桌面图标已隐藏" : "桌面图标已显示");
        } catch (Throwable throwable) {
            report("切换桌面图标", throwable);
        }
    }

    private void addBackupSection() {
        LinearLayout card = Card.create(this);
        LinearLayout pair = TextButton.pair(this, "备份数据", new Theme.Action() {
            @Override
            public void run() {
                backup();
            }
        }, "恢复数据", new Theme.Action() {
            @Override
            public void run() {
                restore();
            }
        });
        int pad = Theme.dp(this, 12);
        pair.setPadding(pad, pad, pad, pad);
        card.addView(pair, Card.fullWidth(this, 0));
        content.addView(card, Card.margined(this));
    }

    private void addDiagnosticsSection(String log) {
        LinearLayout card = Card.create(this);
        card.addView(BasicComponent.switchRow(this, "记录诊断日志",
                "关闭后不再生成新的诊断记录（模块与系统界面都不再写入日志）",
                Settings.diagnosticsEnabled, new MiuixSwitch.OnCheckedChangeListener() {
                    @Override
                    public void onCheckedChanged(MiuixSwitch view, boolean checked) {
                        PrefsStore.setBoolean(prefs, Settings.KEY_DIAGNOSTICS, checked);
                        refresh();
                    }
                }));
        card.addView(Theme.divider(this));
        card.addView(infoLine("当前设置：" + Settings.describe()));
        card.addView(infoLine("LSPosed 同步：" + RemoteSync.status()));
        card.addView(actionButton("清空诊断记录", new Theme.Action() {
            @Override
            public void run() {
                getSharedPreferences(DiagReceiver.PREFS_NAME, MODE_PRIVATE).edit()
                        .remove(DiagReceiver.KEY_LOG).commit();
                refresh();
            }
        }));
        card.addView(Theme.divider(this));

        String body = log.trim();
        TextView view = Theme.text(this, body.isEmpty() ? "（暂无注入记录）" : body, 11f,
                getColor(R.color.text_hint), false);
        view.setTypeface(Typeface.MONOSPACE);
        view.setTextIsSelectable(true);
        int pad = Theme.dp(this, 16);
        view.setPadding(pad, Theme.dp(this, 10), pad, Theme.dp(this, 12));
        card.addView(view, Card.fullWidth(this, 0));
        content.addView(card, Card.margined(this));
    }

    private TextView infoLine(String text) {
        TextView view = Theme.text(this, text, 12f, getColor(R.color.text_hint), false);
        view.setLineSpacing(Theme.dp(this, 3), 1f);
        int pad = Theme.dp(this, 16);
        view.setPadding(pad, Theme.dp(this, 6), pad, Theme.dp(this, 6));
        return view;
    }

    private TextView actionButton(String label, Theme.Action action) {
        TextView view = TextButton.create(this, label, action);
        LinearLayout.LayoutParams params = Card.fullWidth(this, 0);
        int margin = Theme.dp(this, 10);
        params.setMargins(margin, Theme.dp(this, 4), margin, Theme.dp(this, 4));
        view.setLayoutParams(params);
        return view;
    }

    // ------------------------------------------------------------------ actions

    private void openEditor(final boolean island, final String preset) {
        try {
            Intent intent = new Intent(this, EditorActivity.class);
            intent.putExtra(EditorActivity.EXTRA_PRESET, preset);
            intent.putExtra(EditorActivity.EXTRA_ISLAND, island);
            startActivity(intent);
        } catch (Throwable throwable) {
            AppLog.append(getApplicationContext(), "[app] open editor failed: " + throwable);
            Theme.toast(this, "打开编辑页失败：" + throwable);
        }
    }

    private void showRenameDialog(final boolean island, final String preset, String label,
                                  final boolean builtin) {
        Dialogs.rename(this, "更改预设名称", label, builtin, new Theme.Action() {
            @Override
            public void run() {
                PrefsStore.renameBuiltinPreset(prefs, island, preset, "");
                refresh();
            }
        }, new Dialogs.TextAction() {
            @Override
            public void run(String name) {
                if (builtin) {
                    PrefsStore.renameBuiltinPreset(prefs, island, preset, name);
                } else {
                    PrefsStore.renameUserPreset(prefs, island, preset, name);
                }
                refresh();
                Theme.toast(SettingsActivity.this, "已改名为：" + name);
            }
        });
    }

    private void showUserPresetMenu(final boolean island, final String preset, final String label) {
        Dialogs.menu(this, label, new String[]{"更改预设名称", "删除预设"}, new Dialogs.IndexAction() {
            @Override
            public void run(int index) {
                if (index == 0) {
                    showRenameDialog(island, preset, label, false);
                } else {
                    showDeleteDialog(island, preset, label);
                }
            }
        });
    }

    private void showDeleteDialog(final boolean island, final String preset, final String label) {
        Dialogs.confirm(this, "删除预设",
                "删除后无法恢复：「" + label + "」的布局代码与高度都会被移除。",
                "取消", "删除", new Theme.Action() {
                    @Override
                    public void run() {
                        PrefsStore.deleteUserPreset(prefs, island, preset);
                        refresh();
                        Theme.toast(SettingsActivity.this, "已删除预设：" + label);
                    }
                });
    }

    private void backup() {
        try {
            Intent intent = new Intent(Intent.ACTION_CREATE_DOCUMENT);
            intent.addCategory(Intent.CATEGORY_OPENABLE);
            intent.setType("application/json");
            intent.putExtra(Intent.EXTRA_TITLE, "QDiyMedia-" + BackupStore.stamp() + ".json");
            startActivityForResult(intent, REQ_BACKUP);
        } catch (Throwable throwable) {
            report("备份", throwable);
        }
    }

    private void restore() {
        try {
            Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
            intent.addCategory(Intent.CATEGORY_OPENABLE);
            intent.setType("*/*");
            startActivityForResult(intent, REQ_RESTORE);
        } catch (Throwable throwable) {
            report("恢复", throwable);
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (resultCode != RESULT_OK || data == null) return;
        Uri uri = data.getData();
        if (uri == null) return;
        if (requestCode == REQ_BACKUP) {
            writeBackup(uri);
        } else if (requestCode == REQ_RESTORE) {
            readBackup(uri);
        }
    }

    private void writeBackup(Uri uri) {
        try {
            int count = BackupStore.write(this, prefs, uri);
            Theme.toast(this, "已备份 " + count + " 项设置：" + BackupStore.fileName(uri));
        } catch (Throwable throwable) {
            report("备份", throwable);
        }
    }

    private void readBackup(Uri uri) {
        try {
            int count = BackupStore.restore(this, prefs, uri);
            Settings.load(prefs);
            LauncherIcon.apply(this, Settings.hideLauncherIcon);
            RemoteSync.requestSync();
            refresh();
            Theme.toast(this, "已恢复 " + count + " 项设置");
        } catch (Throwable throwable) {
            report("恢复", throwable);
        }
    }

    private void report(String action, Throwable throwable) {
        AppLog.append(getApplicationContext(), "[app] " + action + " failed: " + throwable);
        Theme.toast(this, action + "失败：" + throwable);
    }
}
