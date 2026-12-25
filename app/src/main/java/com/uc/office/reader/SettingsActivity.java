package com.uc.office.reader;

import android.app.Activity;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

/**
 * Settings screen in the iOS grouped style. Keeps general options and the
 * GitHub based update check, with the About section anchored at the bottom.
 */
public class SettingsActivity extends Activity {
    private TextView updateSubtitle;
    private boolean checkingUpdate;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        IosUi.configure(this);
        IosUi.styleBars(this, IosUi.GROUPED_BG);
        setContentView(buildUi());
    }

    private int dp(float v) {
        return IosUi.dp(this, v);
    }

    private String versionName() {
        try {
            String v = getPackageManager().getPackageInfo(getPackageName(), 0).versionName;
            if (!TextUtils.isEmpty(v)) {
                return v;
            }
        } catch (Throwable ignored) {
        }
        return "4.3.0";
    }

    private View buildUi() {
        ScrollView sv = new ScrollView(this);
        sv.setBackgroundColor(IosUi.GROUPED_BG);
        sv.setFillViewport(true);
        sv.setOverScrollMode(View.OVER_SCROLL_NEVER);

        LinearLayout content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(dp(16), dp(18), dp(16), dp(40));

        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);
        content.addView(header);

        LinearLayout back = new LinearLayout(this);
        back.setGravity(Gravity.CENTER);
        back.setBackground(IosUi.rounded(IosUi.CARD, 17, this));
        back.setContentDescription("返回");
        IosUi.bindPress(back);
        IconView backIcon = new IconView(this).setGlyph(IconView.BACK).setTint(IosUi.TINT);
        back.addView(backIcon, new LinearLayout.LayoutParams(dp(20), dp(20)));
        back.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
                overridePendingTransition(0, 0);
            }
        });
        header.addView(back, new LinearLayout.LayoutParams(dp(34), dp(34)));

        TextView title = IosUi.text(this, "设置", 34, IosUi.LABEL, 700);
        title.setLetterSpacing(-0.01f);
        LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        tlp.leftMargin = dp(12);
        header.addView(title, tlp);

        // General
        content.addView(sectionHeader("通用"));
        LinearLayout generalCard = RecentViews.groupCard(this);
        generalCard.addView(settingsRow("外观", ThemeStore.label(ThemeStore.getMode(this)), IosUi.LABEL2, true, new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                showThemePicker();
            }
        }));
        generalCard.addView(RecentViews.divider(this));
        generalCard.addView(settingsRow("清空最近打开记录", null, IosUi.RED, true, new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                confirmClearRecent();
            }
        }));
        content.addView(generalCard);

        // Update
        content.addView(sectionHeader("软件更新"));
        LinearLayout updateCard = RecentViews.groupCard(this);
        updateCard.addView(updateRow());
        content.addView(updateCard);

        // About (bottom of settings)
        content.addView(sectionHeader("关于"));
        LinearLayout aboutCard = RecentViews.groupCard(this);
        aboutCard.addView(aboutRepoRow());
        aboutCard.addView(RecentViews.divider(this));
        aboutCard.addView(versionRow());
        content.addView(aboutCard);

        sv.addView(content);
        return sv;
    }

    private View sectionHeader(String label) {
        TextView t = IosUi.text(this, label, 13, IosUi.LABEL2, 400);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = dp(22);
        lp.bottomMargin = dp(8);
        lp.leftMargin = dp(16);
        t.setLayoutParams(lp);
        return t;
    }

    private View settingsRow(String titleText, String subtitleText, int subtitleColor,
                             boolean clickable, View.OnClickListener click) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(16), dp(12), dp(14), dp(12));
        row.setMinimumHeight(dp(56));
        row.setContentDescription(subtitleText == null ? titleText : titleText + "，" + subtitleText);

        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.addView(IosUi.text(this, titleText, 16, IosUi.LABEL, 400));
        if (!TextUtils.isEmpty(subtitleText)) {
            TextView sub = IosUi.text(this, subtitleText, 13, subtitleColor, 400);
            LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            slp.topMargin = dp(3);
            col.addView(sub, slp);
        }
        row.addView(col, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        if (clickable) {
            IosUi.bindPress(row);
            if (click != null) {
                row.setOnClickListener(click);
            }
            IconView chev = new IconView(this).setGlyph(IconView.CHEVRON).setTint(IosUi.GRAY3);
            row.addView(chev, new LinearLayout.LayoutParams(dp(16), dp(16)));
        }
        return row;
    }

    private View updateRow() {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(16), dp(12), dp(14), dp(12));
        row.setMinimumHeight(dp(60));
        row.setContentDescription("检查更新，从 GitHub 获取最新版本");
        IosUi.bindPress(row);
        row.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startUpdateCheck();
            }
        });

        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.addView(IosUi.text(this, "检查更新", 16, IosUi.LABEL, 400));
        updateSubtitle = IosUi.text(this, "从 GitHub 获取最新版本", 13, IosUi.LABEL2, 400);
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        slp.topMargin = dp(3);
        col.addView(updateSubtitle, slp);
        row.addView(col, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        IconView chev = new IconView(this).setGlyph(IconView.CHEVRON).setTint(IosUi.GRAY3);
        row.addView(chev, new LinearLayout.LayoutParams(dp(16), dp(16)));
        return row;
    }

    private View aboutRepoRow() {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(14), dp(12), dp(12), dp(12));
        row.setMinimumHeight(dp(60));
        row.setContentDescription("开源项目，" + UpdateChecker.REPO_DISPLAY);
        IosUi.bindPress(row);
        row.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                UpdateChecker.openUrl(SettingsActivity.this, UpdateChecker.REPO_URL);
            }
        });

        row.addView(RecentViews.iconChip(this, "GH", 0xFF24292F), new LinearLayout.LayoutParams(dp(30), dp(30)));

        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setPadding(dp(14), 0, dp(8), 0);
        col.addView(IosUi.text(this, "开源项目", 16, IosUi.LABEL, 400));
        TextView addr = IosUi.text(this, UpdateChecker.REPO_DISPLAY, 13, IosUi.TINT, 400);
        LinearLayout.LayoutParams alp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        alp.topMargin = dp(3);
        col.addView(addr, alp);
        row.addView(col, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        IconView chev = new IconView(this).setGlyph(IconView.CHEVRON).setTint(IosUi.GRAY3);
        row.addView(chev, new LinearLayout.LayoutParams(dp(16), dp(16)));
        return row;
    }

    private View versionRow() {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.VERTICAL);
        row.setPadding(dp(16), dp(12), dp(16), dp(14));
        row.setContentDescription("版本，" + versionName());
        row.addView(IosUi.text(this, "版本", 16, IosUi.LABEL, 400));
        TextView v = IosUi.text(this, versionName(), 13, IosUi.LABEL2, 400);
        LinearLayout.LayoutParams vlp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        vlp.topMargin = dp(4);
        row.addView(v, vlp);
        return row;
    }

    private void showThemePicker() {
        final String[] options = {"跟随系统", "浅色", "深色"};
        int mode = ThemeStore.getMode(this);
        int selected = mode == ThemeStore.MODE_LIGHT ? 1 : (mode == ThemeStore.MODE_DARK ? 2 : 0);
        IosDialog.choose(this, "外观主题", options, selected, new IosDialog.ChoiceAction() {
            @Override
            public void onChoice(int index) {
                int newMode = index == 1 ? ThemeStore.MODE_LIGHT : (index == 2 ? ThemeStore.MODE_DARK : ThemeStore.MODE_SYSTEM);
                if (newMode == ThemeStore.getMode(SettingsActivity.this)) {
                    return;
                }
                ThemeStore.setMode(SettingsActivity.this, newMode);
                applyTheme();
            }
        });
    }

    private void applyTheme() {
        IosUi.configure(this);
        IosUi.styleBars(this, IosUi.GROUPED_BG);
        setContentView(buildUi());
    }

    private void confirmClearRecent() {
        IosDialog.confirm(this, "清空最近打开记录？", "将移除全部最近打开记录，不会删除本机文件。",
                "清空", true, new IosDialog.Action() {
                    @Override
                    public void run() {
                        RecentStore.clear(SettingsActivity.this);
                        Toast.makeText(SettingsActivity.this, "最近打开记录已清空", Toast.LENGTH_SHORT).show();
                    }
                }, "取消");
    }

    private void startUpdateCheck() {
        if (checkingUpdate) {
            return;
        }
        checkingUpdate = true;
        if (updateSubtitle != null) {
            updateSubtitle.setText("正在检查更新…");
        }
        UpdateChecker.checkLatest(this, new UpdateChecker.Callback() {
            @Override
            public void onResult(final UpdateChecker.Release release) {
                checkingUpdate = false;
                if (updateSubtitle != null) {
                    updateSubtitle.setText("从 GitHub 获取最新版本");
                }
                final String current = versionName();
                String remote = UpdateChecker.cleanVersion(release.tag);
                if (TextUtils.isEmpty(remote) || !UpdateChecker.isNewer(remote, current)) {
                    IosDialog.alert(SettingsActivity.this, "已是最新版本", "当前版本：" + current, "好", null);
                    return;
                }
                StringBuilder msg = new StringBuilder();
                msg.append("当前版本：").append(current).append("\n");
                msg.append("最新版本：").append(remote);
                String notes = release.notes == null ? "" : release.notes.trim();
                if (!TextUtils.isEmpty(notes)) {
                    if (notes.length() > 700) {
                        notes = notes.substring(0, 700) + "…";
                    }
                    msg.append("\n\n").append(notes);
                }
                final boolean hasApk = !TextUtils.isEmpty(release.apkUrl);
                IosDialog.confirm(SettingsActivity.this, "发现新版本 " + remote, msg.toString(),
                        hasApk ? "下载更新" : "打开 GitHub", false, new IosDialog.Action() {
                            @Override
                            public void run() {
                                if (hasApk) {
                                    if (!UpdateChecker.downloadApk(SettingsActivity.this, release)) {
                                        UpdateChecker.openUrl(SettingsActivity.this, release.htmlUrl);
                                    }
                                } else {
                                    UpdateChecker.openUrl(SettingsActivity.this, release.htmlUrl);
                                }
                            }
                        }, "稍后再说");
            }

            @Override
            public void onNoRelease() {
                checkingUpdate = false;
                if (updateSubtitle != null) {
                    updateSubtitle.setText("从 GitHub 获取最新版本");
                }
                IosDialog.confirm(SettingsActivity.this, "暂无可用更新",
                        "GitHub 上暂未发布 Release 版本。\n当前版本：" + versionName(),
                        "打开 GitHub", false, new IosDialog.Action() {
                            @Override
                            public void run() {
                                UpdateChecker.openUrl(SettingsActivity.this, UpdateChecker.REPO_URL + "/releases");
                            }
                        }, "关闭");
            }

            @Override
            public void onError(String message) {
                checkingUpdate = false;
                if (updateSubtitle != null) {
                    updateSubtitle.setText("从 GitHub 获取最新版本");
                }
                IosDialog.confirm(SettingsActivity.this, "检查更新失败",
                        message + "\n当前版本：" + versionName(),
                        "打开 GitHub", false, new IosDialog.Action() {
                            @Override
                            public void run() {
                                UpdateChecker.openUrl(SettingsActivity.this, UpdateChecker.REPO_URL + "/releases");
                            }
                        }, "关闭");
            }
        });
    }

    @Override
    public void onBackPressed() {
        super.onBackPressed();
        overridePendingTransition(0, 0);
    }
}
