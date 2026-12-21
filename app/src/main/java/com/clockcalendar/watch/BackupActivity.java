package com.clockcalendar.watch;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.io.InputStream;
import java.io.OutputStream;

/** 备份与恢复：导出/导入 JSON，包含闹钟、日程、待办与常用设置。 */
public class BackupActivity extends BaseActivity {
    private static final int REQ_EXPORT = 41;
    private static final int REQ_IMPORT = 42;

    private TextView status;
    private String pending;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        LinearLayout root = Ui.col(this);
        root.setBackgroundColor(Ui.BG);
        setContentView(root);
        root.addView(Ui.topBar(this, Lang.tr("备份与恢复"), new View.OnClickListener() {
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

        content.addView(Ui.section(this, Lang.tr("当前数据")));
        LinearLayout card = Ui.card(this, 10);
        content.addView(card);
        card.addView(Ui.bold(this, Lang.f("%d 个闹钟 · %d 个日程 · %d 项待办",
                Alarm.all().size(), Event.all().size(), Task.all().size()), 11, Ui.TEXT));
        TextView tip = Ui.text(this, Lang.tr("导出的 JSON 含闹钟、日程、待办与主题/时间格式等设置；"
                + "语言包与字体文件体积大，不写入备份。"), 8.5f, Ui.SUB);
        tip.setLineSpacing(0, 1.2f);
        tip.setPadding(0, dp(3), 0, 0);
        card.addView(tip);

        content.addView(Ui.section(this, Lang.tr("操作")));
        TextView export = button(Lang.tr("导出备份文件"), Ui.ACCENT);
        export.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                export();
            }
        });
        LinearLayout.LayoutParams elp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(34));
        elp.topMargin = dp(2);
        content.addView(export, elp);

        TextView restore = button(Lang.tr("从备份文件恢复"), Ui.TEXT);
        restore.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                importFile();
            }
        });
        LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(34));
        rlp.topMargin = dp(6);
        content.addView(restore, rlp);

        status = Ui.text(this, Lang.tr("恢复会覆盖当前闹钟、日程与待办"), 8.5f, Ui.GOLD);
        status.setPadding(0, dp(8), 0, 0);
        content.addView(status);
    }

    private TextView button(String label, int color) {
        TextView t = Ui.text(this, label, 10, color);
        t.setGravity(Gravity.CENTER);
        t.setBackground(Ui.stroke(Ui.CARD2, Ui.LINE, 10, this));
        return t;
    }

    private void export() {
        final java.text.SimpleDateFormat f = new java.text.SimpleDateFormat("yyyyMMdd-HHmm",
                java.util.Locale.CHINA);
        try {
            Intent i = new Intent(Intent.ACTION_CREATE_DOCUMENT);
            i.addCategory(Intent.CATEGORY_OPENABLE);
            i.setType("application/json");
            i.putExtra(Intent.EXTRA_TITLE, "ClockCalendar-" + f.format(new java.util.Date()) + ".json");
            startActivityForResult(i, REQ_EXPORT);
        } catch (Throwable t) {
            Ui.toast(this, Lang.tr("没有可用的文件管理器"));
        }
    }

    private void importFile() {
        try {
            Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT);
            i.addCategory(Intent.CATEGORY_OPENABLE);
            i.setType("*/*");
            startActivityForResult(i, REQ_IMPORT);
        } catch (Throwable t) {
            Ui.toast(this, Lang.tr("没有可用的文件管理器"));
        }
    }

    @Override protected void onActivityResult(int req, int result, Intent data) {
        super.onActivityResult(req, result, data);
        if (result != RESULT_OK || data == null || data.getData() == null) return;
        final Uri uri = data.getData();
        if (req == REQ_EXPORT) {
            final String body = Backup.snapshot().toString();
            Ui.bg(new Runnable() {
                @Override public void run() {
                    boolean ok = false;
                    try {
                        OutputStream os = getContentResolver().openOutputStream(uri);
                        if (os != null) {
                            os.write(body.getBytes("UTF-8"));
                            os.close();
                            ok = true;
                        }
                    } catch (Throwable ignored) {
                    }
                    final boolean done = ok;
                    Ui.ui(new Runnable() {
                        @Override public void run() {
                            status.setText(done ? Lang.tr("已导出备份文件") : Lang.tr("导出失败"));
                            Ui.toast(BackupActivity.this, done ? Lang.tr("已导出备份文件")
                                    : Lang.tr("导出失败"));
                        }
                    });
                }
            });
            return;
        }
        if (req == REQ_IMPORT) {
            Ui.bg(new Runnable() {
                @Override public void run() {
                    String body = null;
                    try {
                        InputStream in = getContentResolver().openInputStream(uri);
                        if (in != null) {
                            java.io.ByteArrayOutputStream bo = new java.io.ByteArrayOutputStream();
                            byte[] buf = new byte[8192];
                            int n;
                            while ((n = in.read(buf)) > 0) bo.write(buf, 0, n);
                            in.close();
                            body = new String(bo.toByteArray(), "UTF-8");
                        }
                    } catch (Throwable ignored) {
                    }
                    final String text = body;
                    Ui.ui(new Runnable() {
                        @Override public void run() {
                            if (text == null || text.trim().isEmpty()) {
                                Ui.toast(BackupActivity.this, Lang.tr("文件无法读取"));
                                return;
                            }
                            confirm(text);
                        }
                    });
                }
            });
        }
    }

    private void confirm(final String body) {
        Lang.builder(this)
                .setTitle(Lang.tr("恢复备份"))
                .setMessage(Lang.tr("将用备份内容覆盖当前闹钟、日程与待办，确定继续？"))
                .setPositiveButton(Lang.tr("恢复"), new android.content.DialogInterface.OnClickListener() {
                    @Override public void onClick(android.content.DialogInterface d, int w) {
                        Ui.bg(new Runnable() {
                            @Override public void run() {
                                String msg;
                                boolean ok = false;
                                try {
                                    Backup.restore(BackupActivity.this, body);
                                    msg = Lang.tr("恢复完成");
                                    ok = true;
                                } catch (Throwable e) {
                                    String m = e.getMessage();
                                    msg = Lang.tr("恢复失败") + "：" + (m == null ? "" : m);
                                }
                                final boolean done = ok;
                                final String out = msg;
                                Ui.ui(new Runnable() {
                                    @Override public void run() {
                                        status.setText(out);
                                        Ui.toast(BackupActivity.this, out);
                                        if (done) recreate();
                                    }
                                });
                            }
                        });
                    }
                })
                .setNegativeButton(Lang.tr("取消"), null)
                .show();
    }
}
