package com.clockcalendar.watch;

import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.io.File;

/** 检查更新页面：读取 update.json，下载后可拉起系统安装器。 */
public class UpdateActivity extends BaseActivity {
    private TextView status;
    private TextView notes;
    private TextView action;
    private BarView progress;
    private UpdateChecker.Info info;
    private boolean downloading;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        LinearLayout root = Ui.col(this);
        root.setBackgroundColor(Ui.BG);
        setContentView(root);
        root.addView(Ui.topBar(this, "检查更新", new View.OnClickListener() {
            @Override public void onClick(View v) {
                finish();
            }
        }));

        ScrollView scroll = new ScrollView(this);
        scroll.setVerticalScrollBarEnabled(false);
        root.addView(scroll, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1));
        LinearLayout content = Ui.col(this);
        content.setPadding(dp(10), dp(4), dp(10), dp(10));
        scroll.addView(content);

        LinearLayout card = Ui.card(this, 10);
        content.addView(card);
        card.addView(Ui.bold(this, "时钟日历", 14, Ui.TEXT));
        TextView cur = Ui.text(this, Lang.tr("当前版本") + " v" + UpdateChecker.currentVersion(this),
                10, Ui.SUB);
        cur.setPadding(0, dp(2), 0, 0);
        card.addView(cur);

        status = Ui.text(this, "正在检查更新…", 11, Ui.TEXT);
        status.setPadding(0, dp(10), 0, 0);
        content.addView(status);

        progress = new BarView(this);
        LinearLayout.LayoutParams plp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(4));
        plp.topMargin = dp(8);
        progress.setVisibility(View.GONE);
        content.addView(progress, plp);

        notes = Ui.text(this, "", 9.5f, Ui.SUB);
        notes.setPadding(0, dp(8), 0, 0);
        content.addView(notes);

        action = Ui.primaryButton(this, "立即检查");
        action.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams alp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        alp.topMargin = dp(12);
        content.addView(action, alp);
        action.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                if (downloading) return;
                if (info != null && info.versionCode > UpdateChecker.currentCode(UpdateActivity.this)) {
                    startDownload();
                } else {
                    check();
                }
            }
        });

        check();
    }

    private void check() {
        status.setText("正在检查更新…");
        notes.setText("");
        action.setText("立即检查");
        info = null;
        progress.setVisibility(View.GONE);
        UpdateChecker.check(new UpdateChecker.Callback() {
            @Override public void onResult(UpdateChecker.Info result, String error) {
                if (error != null) {
                    status.setText("检查失败：" + error);
                    action.setText("重试");
                    return;
                }
                info = result;
                if (result.versionCode > UpdateChecker.currentCode(UpdateActivity.this)) {
                    status.setText("发现新版本 v" + result.versionName);
                    String n = result.notes == null ? "" : result.notes.trim();
                    notes.setText(n.isEmpty() ? "" : n);
                    action.setText("立即更新");
                } else {
                    status.setText("已是最新版本 v" + UpdateChecker.currentVersion(UpdateActivity.this));
                    notes.setText(result.notes == null ? "" : result.notes);
                    action.setText("重新检查");
                }
            }
        });
    }

    private void startDownload() {
        downloading = true;
        progress.setVisibility(View.VISIBLE);
        progress.setProgress(0f);
        status.setText("正在下载 v" + info.versionName + "…");
        action.setText("下载中…");
        final UpdateChecker.Info target = info;
        new Thread(new Runnable() {
            @Override public void run() {
                try {
                    final File apk = UpdateChecker.download(getApplicationContext(), target,
                            new UpdateChecker.Progress() {
                                @Override public void onProgress(final int percent, long downloaded, long total) {
                                    Ui.ui(new Runnable() {
                                        @Override public void run() {
                                            progress.setProgress(percent / 100f);
                                            status.setText("正在下载 " + percent + "%");
                                        }
                                    });
                                }
                            });
                    Ui.ui(new Runnable() {
                        @Override public void run() {
                            downloading = false;
                            progress.setProgress(1f);
                            status.setText("下载完成，正在打开安装器…");
                            action.setText("重新安装");
                            try {
                                UpdateChecker.install(UpdateActivity.this, apk);
                            } catch (Throwable t) {
                                status.setText("无法打开安装器：" + t.getMessage());
                            }
                        }
                    });
                } catch (final Exception e) {
                    Ui.ui(new Runnable() {
                        @Override public void run() {
                            downloading = false;
                            status.setText("下载失败：" + e.getMessage());
                            action.setText("重试");
                        }
                    });
                }
            }
        }, "update-download").start();
    }
}
