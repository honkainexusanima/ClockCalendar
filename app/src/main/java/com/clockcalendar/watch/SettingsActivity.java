package com.clockcalendar.watch;

import android.Manifest;
import android.app.AlarmManager;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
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

/** 设置：语言、字体、主题、时间格式、权限、检查更新。 */
public class SettingsActivity extends BaseActivity {
    private static final int REQ_FONT = 21;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        buildUi();
    }

    private void buildUi() {
        LinearLayout root = Ui.col(this);
        root.setBackgroundColor(Ui.BG);
        setContentView(root);
        root.addView(Ui.topBar(this, "设置", new View.OnClickListener() {
            @Override public void onClick(View v) {
                finish();
            }
        }));

        ScrollView scroll = new ScrollView(this);
        scroll.setVerticalScrollBarEnabled(false);
        root.addView(scroll, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1));
        LinearLayout content = Ui.col(this);
        content.setPadding(dp(9), 0, dp(9), dp(10));
        scroll.addView(content);

        content.addView(section("外观"));
        content.addView(item("语言", Lang.name(), new View.OnClickListener() {
            @Override public void onClick(View v) {
                chooseLanguage();
            }
        }));
        content.addView(item("字体大小", fontScaleName(), new View.OnClickListener() {
            @Override public void onClick(View v) {
                chooseFontScale();
            }
        }));
        content.addView(item("字体", fontFamilyName(), new View.OnClickListener() {
            @Override public void onClick(View v) {
                chooseFontFamily();
            }
        }));
        content.addView(item("主题", themeName(), new View.OnClickListener() {
            @Override public void onClick(View v) {
                chooseTheme();
            }
        }));

        content.addView(section("时间与日历"));
        content.addView(item("时间格式", TimeU.is24() ? "24 小时" : "12 小时",
                new View.OnClickListener() {
                    @Override public void onClick(View v) {
                        Prefs.setBool("time24", !TimeU.is24());
                        refreshUi();
                    }
                }));
        content.addView(item("每周首日", TimeU.weekStart() == java.util.Calendar.SUNDAY ? "周日" : "周一",
                new View.OnClickListener() {
                    @Override public void onClick(View v) {
                        Prefs.setInt("week_start",
                                TimeU.weekStart() == java.util.Calendar.SUNDAY ? 1 : 0);
                        refreshUi();
                    }
                }));
        content.addView(item("表盘秒针", Prefs.getBool("show_seconds", true) ? "显示" : "隐藏",
                new View.OnClickListener() {
                    @Override public void onClick(View v) {
                        Prefs.setBool("show_seconds", !Prefs.getBool("show_seconds", true));
                        refreshUi();
                    }
                }));

        content.addView(section("权限与提醒"));
        content.addView(item("通知权限", notificationsOk() ? "已允许" : "未允许",
                new View.OnClickListener() {
                    @Override public void onClick(View v) {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            ask(new String[]{Manifest.permission.POST_NOTIFICATIONS}, 12);
                        } else {
                            openAppSettings();
                        }
                    }
                }));
        content.addView(item("日历权限", SystemCalendar.hasPermission(this) ? "已允许"
                        : (SystemCalendar.readOnlyPermission(this) ? "仅读取" : "未允许"),
                new View.OnClickListener() {
                    @Override public void onClick(View v) {
                        ask(new String[]{Manifest.permission.READ_CALENDAR,
                                Manifest.permission.WRITE_CALENDAR}, 13);
                    }
                }));
        content.addView(item("精确闹钟", AlarmScheduler.canExact(this) ? "已允许" : "需要允许",
                new View.OnClickListener() {
                    @Override public void onClick(View v) {
                        openExactAlarm();
                    }
                }));
        content.addView(item("后台运行", "关闭电池优化", new View.OnClickListener() {
            @Override public void onClick(View v) {
                openBattery();
            }
        }));

        content.addView(section("关于"));
        content.addView(item("检查更新", "v" + UpdateChecker.currentVersion(this),
                new View.OnClickListener() {
                    @Override public void onClick(View v) {
                        startActivity(new Intent(SettingsActivity.this, UpdateActivity.class));
                    }
                }));
        TextView about = Ui.text(this, "时钟日历 v" + UpdateChecker.currentVersion(this) + "\n"
                + Lang.tr("闹钟与日程提醒由系统精确闹钟驱动；勾选「写入系统日历」的日程会同时出现在系统日历里。")
                + "\n" + Lang.tr("语言：简体中文 / 繁體中文 / English / 日本語；字体内置系统、衬线、等宽，也可导入 TTF/OTF。"),
                8.5f, Ui.SUB);
        about.setPadding(0, dp(8), 0, dp(10));
        content.addView(about);
    }

    private TextView section(String s) {
        TextView t = Ui.text(this, s, 9, Ui.SUB);
        t.setPadding(dp(2), dp(10), 0, dp(3));
        return t;
    }

    private View item(String title, String value, View.OnClickListener l) {
        LinearLayout row = Ui.row(this);
        row.setBackground(Ui.glass(this, 11));
        row.setPadding(dp(10), dp(8), dp(10), dp(8));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = dp(5);
        row.setLayoutParams(lp);
        TextView t = Ui.text(this, title, 11, Ui.TEXT);
        t.setLayoutParams(new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1));
        row.addView(t);
        TextView v = Ui.text(this, value, 10, Ui.SUB);
        row.addView(v);
        TextView arrow = Ui.text(this, "›", 14, Ui.LINE);
        arrow.setPadding(dp(5), 0, 0, 0);
        row.addView(arrow);
        row.setOnClickListener(l);
        return row;
    }

    private String fontScaleName() {
        float v = Ui.getFontScale(this);
        if (v < 0.95f) return "小";
        if (v < 1.08f) return "标准";
        if (v < 1.22f) return "大";
        return "特大";
    }

    private String fontFamilyName() {
        String f = FontManager.family();
        if ("serif".equals(f)) return "衬线体";
        if ("mono".equals(f)) return "等宽体";
        if ("custom".equals(f)) {
            String n = FontManager.customName();
            return n.isEmpty() ? "导入字体" : n;
        }
        return "系统默认";
    }

    private String themeName() {
        String t = Prefs.get("theme", "dark");
        if ("light".equals(t)) return "浅色";
        if ("auto".equals(t)) return "跟随系统";
        return "深色";
    }

    private void chooseLanguage() {
        final String[] codes = Lang.CODES;
        String[] names = new String[codes.length];
        for (int i = 0; i < codes.length; i++) names[i] = Lang.nameOf(codes[i]);
        int checked = 0;
        for (int i = 0; i < codes.length; i++) if (codes[i].equals(Lang.code())) checked = i;
        Lang.builder(this).setTitle("语言")
                .setSingleChoiceItems(names, checked, new android.content.DialogInterface.OnClickListener() {
                    @Override public void onClick(android.content.DialogInterface d, int which) {
                        Lang.use(SettingsActivity.this, codes[which]);
                        d.dismiss();
                        refreshUi();
                    }
                })
                .setNegativeButton("取消", null)
                .show();
    }

    private void chooseFontScale() {
        final float[] values = {0.9f, 1f, 1.15f, 1.3f};
        String[] names = {"小", "标准", "大", "特大"};
        int checked = 1;
        float cur = Ui.getFontScale(this);
        for (int i = 0; i < values.length; i++) if (Math.abs(values[i] - cur) < 0.05f) checked = i;
        Lang.builder(this).setTitle("字体大小")
                .setSingleChoiceItems(names, checked, new android.content.DialogInterface.OnClickListener() {
                    @Override public void onClick(android.content.DialogInterface d, int which) {
                        Prefs.set("font_scale", String.valueOf(values[which]));
                        d.dismiss();
                        refreshUi();
                    }
                })
                .setNegativeButton("取消", null)
                .show();
    }

    private void chooseFontFamily() {
        final String[] values = {"system", "serif", "mono", "custom"};
        String[] names = {"系统默认", "衬线体", "等宽体", "导入本地字体…"};
        int checked = 0;
        String cur = Prefs.get("font_family", "system");
        for (int i = 0; i < values.length; i++) if (values[i].equals(cur)) checked = i;
        Lang.builder(this).setTitle("字体")
                .setSingleChoiceItems(names, checked, new android.content.DialogInterface.OnClickListener() {
                    @Override public void onClick(android.content.DialogInterface d, int which) {
                        d.dismiss();
                        if ("custom".equals(values[which])) {
                            pickFont();
                            return;
                        }
                        Prefs.set("font_family", values[which]);
                        refreshUi();
                    }
                })
                .setNegativeButton("取消", null)
                .show();
    }

    private void pickFont() {
        try {
            Intent i = new Intent(Intent.ACTION_GET_CONTENT);
            i.setType("*/*");
            i.addCategory(Intent.CATEGORY_OPENABLE);
            startActivityForResult(Intent.createChooser(i, Lang.tr("选择字体文件")), REQ_FONT);
        } catch (Throwable t) {
            Ui.toast(this, "没有可用的文件选择器");
        }
    }

    @Override protected void onActivityResult(int req, int result, Intent data) {
        super.onActivityResult(req, result, data);
        if (req != REQ_FONT || result != RESULT_OK || data == null || data.getData() == null) return;
        final Uri uri = data.getData();
        String name = "导入字体";
        try {
            String path = uri.getLastPathSegment();
            if (path != null && path.contains("/")) path = path.substring(path.lastIndexOf('/') + 1);
            if (path != null && path.contains(".")) name = path.substring(0, path.lastIndexOf('.'));
        } catch (Throwable ignored) {
        }
        final String fontName = name;
        Ui.bg(new Runnable() {
            @Override public void run() {
                boolean ok = false;
                try {
                    File dir = FontManager.fontDir(getApplicationContext());
                    File out = new File(dir, "custom.ttf");
                    InputStream in = getContentResolver().openInputStream(uri);
                    if (in != null) {
                        FileOutputStream fos = new FileOutputStream(out);
                        byte[] buf = new byte[16384];
                        int n;
                        while ((n = in.read(buf)) > 0) fos.write(buf, 0, n);
                        fos.close();
                        in.close();
                        ok = out.length() > 1024;
                    }
                } catch (Throwable ignored) {
                }
                final boolean success = ok;
                Ui.ui(new Runnable() {
                    @Override public void run() {
                        if (success) {
                            Prefs.set("font_family", "custom");
                            Prefs.set("font_path", new File(FontManager.fontDir(SettingsActivity.this),
                                    "custom.ttf").getAbsolutePath());
                            Prefs.set("font_name", fontName);
                            FontManager.clearCache();
                            refreshUi();
                            Ui.toast(SettingsActivity.this, "字体已应用");
                        } else {
                            Ui.toast(SettingsActivity.this, "字体文件无法读取");
                        }
                    }
                });
            }
        });
    }

    private void chooseTheme() {
        final String[] values = {"dark", "light", "auto"};
        String[] names = {"深色", "浅色", "跟随系统"};
        int checked = 0;
        String cur = Prefs.get("theme", "dark");
        for (int i = 0; i < values.length; i++) if (values[i].equals(cur)) checked = i;
        Lang.builder(this).setTitle("主题")
                .setSingleChoiceItems(names, checked, new android.content.DialogInterface.OnClickListener() {
                    @Override public void onClick(android.content.DialogInterface d, int which) {
                        Prefs.set("theme", values[which]);
                        d.dismiss();
                        refreshUi();
                    }
                })
                .setNegativeButton("取消", null)
                .show();
    }

    private void openExactAlarm() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) {
            Ui.toast(this, "当前系统不需要额外授权");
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
                Ui.toast(this, "无法打开系统设置");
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
