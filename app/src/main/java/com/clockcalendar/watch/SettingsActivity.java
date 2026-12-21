package com.clockcalendar.watch;

import android.Manifest;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;

/** 设置：外观、时钟、提醒权限、关于与更新，分组卡片式布局。 */
public class SettingsActivity extends BaseActivity {

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        buildUi();
    }

    private void buildUi() {
        LinearLayout root = Ui.col(this);
        root.setBackgroundColor(Ui.BG);
        setContentView(root);
        root.addView(Ui.topBar(this, Lang.tr("设置"), new View.OnClickListener() {
            @Override public void onClick(View v) {
                finish();
            }
        }));

        ScrollView scroll = new ScrollView(this);
        scroll.setVerticalScrollBarEnabled(false);
        root.addView(scroll, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1));
        LinearLayout content = Ui.page(this);
        scroll.addView(content);

        // ---------- 外观 ----------
        content.addView(Ui.section(this, Lang.tr("外观")));
        LinearLayout look = Ui.card(this, 0);
        content.addView(look);
        addRow(look, Lang.tr("主题"), themeName(), new View.OnClickListener() {
            @Override public void onClick(View v) {
                chooseTheme();
            }
        });
        addRow(look, Lang.tr("夜间模式"), nightModeName(), new View.OnClickListener() {
            @Override public void onClick(View v) {
                chooseNightMode();
            }
        });
        addRow(look, Lang.tr("语言"), Lang.name(), new View.OnClickListener() {
            @Override public void onClick(View v) {
                startActivity(new Intent(SettingsActivity.this, LanguageActivity.class));
            }
        });
        addRow(look, Lang.tr("字体"), fontFamilyName(), new View.OnClickListener() {
            @Override public void onClick(View v) {
                startActivity(new Intent(SettingsActivity.this, FontActivity.class));
            }
        });
        addRow(look, Lang.tr("字体大小"), fontScaleName(), new View.OnClickListener() {
            @Override public void onClick(View v) {
                chooseFontScale();
            }
        });
        addRow(look, Lang.tr("桌面组件"), Lang.tr("时钟 / 月历 / 日程"),
                new View.OnClickListener() {
                    @Override public void onClick(View v) {
                        startActivity(new Intent(SettingsActivity.this, WidgetsActivity.class));
                    }
                });
        TextView sample = Ui.text(this, "时钟日历 12:30 Alarm 闹钟 カレンダー", 10, Ui.SUB);
        sample.setPadding(dp(11), dp(6), dp(11), dp(9));
        look.addView(sample);

        // ---------- 时钟 ----------
        content.addView(Ui.section(this, Lang.tr("时钟")));
        LinearLayout clock = Ui.card(this, 0);
        content.addView(clock);
        addRow(clock, Lang.tr("表盘样式"), clockStyleName(), new View.OnClickListener() {
            @Override public void onClick(View v) {
                chooseClockStyle();
            }
        });
        addRow(clock, Lang.tr("显示秒针"), Prefs.getBool("show_seconds", true) ? Lang.tr("显示") : Lang.tr("隐藏"),
                new View.OnClickListener() {
                    @Override public void onClick(View v) {
                        Prefs.setBool("show_seconds", !Prefs.getBool("show_seconds", true));
                        refreshUi();
                    }
                });
        addRow(clock, Lang.tr("时间格式"), TimeU.is24() ? Lang.tr("24 小时") : Lang.tr("12 小时"),
                new View.OnClickListener() {
                    @Override public void onClick(View v) {
                        Prefs.setBool("time24", !TimeU.is24());
                        refreshUi();
                    }
                });
        addRow(clock, Lang.tr("每周首日"), TimeU.weekStart() == java.util.Calendar.SUNDAY ? Lang.tr("周日") : Lang.tr("周一"),
                new View.OnClickListener() {
                    @Override public void onClick(View v) {
                        Prefs.setInt("week_start",
                                TimeU.weekStart() == java.util.Calendar.SUNDAY ? 1 : 0);
                        refreshUi();
                    }
                });
        addRow(clock, Lang.tr("夜间大字时钟"), Lang.tr("打开"), new View.OnClickListener() {
            @Override public void onClick(View v) {
                startActivity(new Intent(SettingsActivity.this, NightActivity.class));
            }
        });

        // ---------- 数据 ----------
        content.addView(Ui.section(this, Lang.tr("数据")));
        LinearLayout data = Ui.card(this, 0);
        content.addView(data);
        addRow(data, Lang.tr("备份与恢复"), Lang.f("%d 个闹钟 · %d 个日程",
                Alarm.all().size(), Event.all().size()), new View.OnClickListener() {
            @Override public void onClick(View v) {
                startActivity(new Intent(SettingsActivity.this, BackupActivity.class));
            }
        });

        // ---------- 提醒与权限 ----------
        content.addView(Ui.section(this, Lang.tr("提醒与权限")));
        LinearLayout perm = Ui.card(this, 0);
        content.addView(perm);
        addRow(perm, Lang.tr("通知权限"), notificationsOk() ? Lang.tr("已允许") : Lang.tr("未允许"), new View.OnClickListener() {
            @Override public void onClick(View v) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    ask(new String[]{Manifest.permission.POST_NOTIFICATIONS}, 12);
                } else {
                    openAppSettings();
                }
            }
        });
        addRow(perm, Lang.tr("日历权限"), SystemCalendar.hasPermission(SettingsActivity.this) ? Lang.tr("已允许")
                        : (SystemCalendar.readOnlyPermission(SettingsActivity.this) ? Lang.tr("仅读取") : Lang.tr("未允许")),
                new View.OnClickListener() {
                    @Override public void onClick(View v) {
                        ask(new String[]{Manifest.permission.READ_CALENDAR,
                                Manifest.permission.WRITE_CALENDAR}, 13);
                    }
                });
        addRow(perm, Lang.tr("精确闹钟"), AlarmScheduler.canExact(this) ? Lang.tr("已允许") : Lang.tr("需要允许"),
                new View.OnClickListener() {
                    @Override public void onClick(View v) {
                        openExactAlarm();
                    }
                });
        addRow(perm, Lang.tr("后台运行"), Lang.tr("关闭电池优化"), new View.OnClickListener() {
            @Override public void onClick(View v) {
                openBattery();
            }
        });
        addRow(perm, Lang.tr("系统闹钟音量"), Lang.tr("用音量键调整"), new View.OnClickListener() {
            @Override public void onClick(View v) {
                try {
                    startActivity(new Intent(android.provider.Settings.ACTION_SOUND_SETTINGS));
                } catch (Throwable ignored) {
                    Ui.toast(SettingsActivity.this, Lang.tr("无法打开系统声音设置"));
                }
            }
        });

        // ---------- 关于 ----------
        content.addView(Ui.section(this, Lang.tr("关于")));
        LinearLayout aboutCard = Ui.card(this, 11);
        content.addView(aboutCard);

        LinearLayout brand = Ui.row(this);
        brand.setGravity(Gravity.CENTER_VERTICAL);
        brand.addView(new Ic(this, Ic.CLOCK, dp(26), Ui.ACCENT),
                new LinearLayout.LayoutParams(dp(26), dp(26)));
        LinearLayout brandTexts = Ui.col(this);
        LinearLayout.LayoutParams btlp = new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1);
        btlp.leftMargin = dp(9);
        brandTexts.setLayoutParams(btlp);
        brandTexts.addView(Ui.bold(this, Lang.tr("时钟日历"), 13, Ui.TEXT));
        brandTexts.addView(Ui.text(this, "v" + UpdateChecker.currentVersion(this) + " · 98 KB",
                9, Ui.SUB));
        brand.addView(brandTexts);
        aboutCard.addView(brand);

        TextView about = Ui.text(this, Lang.tr("闹钟与日程提醒由系统精确闹钟驱动；勾选「写入系统日历」的日程会同时出现在系统日历里。") +
                "\n" + Lang.tr("语言：简体中文 / 繁體中文 / English / 日本語；字体内置系统、衬线、等宽，也可导入 TTF/OTF。"),
                8.5f, Ui.SUB);
        about.setPadding(0, dp(7), 0, dp(2));
        aboutCard.addView(about);

        LinearLayout links = Ui.row(this);
        links.setPadding(0, dp(7), 0, 0);
        TextView update = Ui.primaryButton(this, Lang.tr("检查更新"));
        update.setPadding(dp(12), dp(6), dp(12), dp(6));
        links.addView(update);
        update.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                startActivity(new Intent(SettingsActivity.this, UpdateActivity.class));
            }
        });
        TextView repo = Ui.button(this, "GitHub");
        repo.setPadding(dp(12), dp(6), dp(12), dp(6));
        LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        rlp.leftMargin = dp(6);
        links.addView(repo, rlp);
        repo.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                try {
                    startActivity(new Intent(Intent.ACTION_VIEW,
                            Uri.parse("https://github.com/honkainexusanima/ClockCalendar")));
                } catch (Throwable ignored) {
                }
            }
        });
        aboutCard.addView(links);
    }

    /** 在卡片里追加一行（自动加分割线）。 */
    private void addRow(LinearLayout card, String title, String value, View.OnClickListener click) {
        if (card.getChildCount() > 0) card.addView(Ui.divider(this));
        card.addView(Ui.settingRow(this, title, value, click));
    }

    private String clockStyleName() {
        return "digital".equals(Prefs.get("clock_style", "dial")) ? Lang.tr("数字") : Lang.tr("表盘");
    }

    private String fontScaleName() {
        float v = Ui.getFontScale(this);
        if (v < 0.95f) return Lang.tr("小");
        if (v < 1.08f) return Lang.tr("标准");
        if (v < 1.22f) return Lang.tr("大");
        return Lang.tr("特大");
    }

    private String fontFamilyName() {
        String f = FontManager.family();
        if ("serif".equals(f)) return Lang.tr("衬线体");
        if ("mono".equals(f)) return Lang.tr("等宽体");
        if ("custom".equals(f)) {
            String n = FontManager.customName();
            return n.isEmpty() ? Lang.tr("导入字体") : n;
        }
        return Lang.tr("系统默认");
    }

    private String nightModeName() {
        String v = Prefs.get("night_mode", "off");
        if ("on".equals(v)) return Lang.tr("常开");
        if ("auto".equals(v)) return Lang.tr("自动 22:00–7:00");
        return Lang.tr("关闭");
    }

    private void chooseNightMode() {
        final String[] values = {"off", "on", "auto"};
        String[] names = {Lang.tr("关闭"), Lang.tr("常开"), Lang.tr("自动 22:00–7:00")};
        int checked = 0;
        String cur = Prefs.get("night_mode", "off");
        for (int i = 0; i < values.length; i++) if (values[i].equals(cur)) checked = i;
        Lang.builder(this).setTitle(Lang.tr("夜间模式"))
                .setSingleChoiceItems(names, checked, new android.content.DialogInterface.OnClickListener() {
                    @Override public void onClick(android.content.DialogInterface d, int which) {
                        Prefs.set("night_mode", values[which]);
                        d.dismiss();
                        refreshUi();
                    }
                })
                .setNegativeButton(Lang.tr("取消"), null)
                .show();
    }

    private String themeName() {
        String t = Prefs.get("theme", "dark");
        if ("light".equals(t)) return Lang.tr("浅色");
        if ("auto".equals(t)) return Lang.tr("跟随系统");
        return Lang.tr("深色");
    }

    private void chooseClockStyle() {
        final String[] values = {"dial", "digital"};
        String[] names = {Lang.tr("表盘"), Lang.tr("数字")};
        int checked = "digital".equals(Prefs.get("clock_style", "dial")) ? 1 : 0;
        Lang.builder(this).setTitle(Lang.tr("表盘样式"))
                .setSingleChoiceItems(names, checked, new android.content.DialogInterface.OnClickListener() {
                    @Override public void onClick(android.content.DialogInterface d, int which) {
                        Prefs.set("clock_style", values[which]);
                        d.dismiss();
                        refreshUi();
                    }
                })
                .setNegativeButton(Lang.tr("取消"), null)
                .show();
    }

    private void chooseFontScale() {
        final float[] values = {0.9f, 1f, 1.15f, 1.3f};
        String[] names = {Lang.tr("小"), Lang.tr("标准"), Lang.tr("大"), Lang.tr("特大")};
        int checked = 1;
        float cur = Ui.getFontScale(this);
        for (int i = 0; i < values.length; i++) if (Math.abs(values[i] - cur) < 0.05f) checked = i;
        Lang.builder(this).setTitle(Lang.tr("字体大小"))
                .setSingleChoiceItems(names, checked, new android.content.DialogInterface.OnClickListener() {
                    @Override public void onClick(android.content.DialogInterface d, int which) {
                        Prefs.set("font_scale", String.valueOf(values[which]));
                        d.dismiss();
                        refreshUi();
                    }
                })
                .setNegativeButton(Lang.tr("取消"), null)
                .show();
    }

    private void chooseTheme() {
        final String[] values = {"dark", "light", "auto"};
        String[] names = {Lang.tr("深色"), Lang.tr("浅色"), Lang.tr("跟随系统")};
        int checked = 0;
        String cur = Prefs.get("theme", "dark");
        for (int i = 0; i < values.length; i++) if (values[i].equals(cur)) checked = i;
        Lang.builder(this).setTitle(Lang.tr("主题"))
                .setSingleChoiceItems(names, checked, new android.content.DialogInterface.OnClickListener() {
                    @Override public void onClick(android.content.DialogInterface d, int which) {
                        Prefs.set("theme", values[which]);
                        d.dismiss();
                        refreshUi();
                    }
                })
                .setNegativeButton(Lang.tr("取消"), null)
                .show();
    }

    private void openExactAlarm() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) {
            Ui.toast(this, Lang.tr("当前系统不需要额外授权"));
            return;
        }
        try {
            Intent i = new Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM);
            i.setData(Uri.parse("package:" + getPackageName()));
            startActivity(i);
        } catch (Throwable t) {
            try {
                startActivity(new Intent(Settings.ACTION_SETTINGS));
            } catch (Throwable ignored) {
                Ui.toast(this, Lang.tr("无法打开系统设置"));
            }
        }
    }

    private void openBattery() {
        try {
            Intent i = new Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS);
            i.setData(Uri.parse("package:" + getPackageName()));
            startActivity(i);
        } catch (Throwable t) {
            openAppSettings();
        }
    }

    private void openAppSettings() {
        try {
            Intent i = new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS);
            i.setData(Uri.parse("package:" + getPackageName()));
            startActivity(i);
        } catch (Throwable ignored) {
        }
    }

    @Override public void onRequestPermissionsResult(int code, String[] perms, int[] grant) {
        super.onRequestPermissionsResult(code, perms, grant);
        if (code == 12 || code == 13) {
            recreate();
        }
    }
}
