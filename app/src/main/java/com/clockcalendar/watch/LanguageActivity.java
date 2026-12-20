package com.clockcalendar.watch;

import android.content.Intent;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

/** 语言：简体中文内置，其它语言包按需下载（豆包 / GitHub 双源），可删除释放空间。 */
public class LanguageActivity extends BaseActivity {

    private final List<Card> cards = new ArrayList<>();
    private TextView current;
    private TextView status;
    private volatile boolean busy;

    private static final class Card {
        final LanguageCatalog.Item item;
        final TextView state;
        final TextView delete;

        Card(LanguageCatalog.Item item, TextView state, TextView delete) {
            this.item = item;
            this.state = state;
            this.delete = delete;
        }
    }

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        LinearLayout root = Ui.col(this);
        root.setBackgroundColor(Ui.BG);
        setContentView(root);
        root.addView(Ui.topBar(this, Lang.tr("语言"), new View.OnClickListener() {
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

        content.addView(Ui.section(this, Lang.tr("界面语言")));
        LinearLayout intro = Ui.card(this, 10);
        content.addView(intro);
        TextView desc = Ui.text(this, Lang.tr("安装包只内置简体中文。其它语言以语言包形式按需下载，"
                + "下载完成立即切换；不再使用时可以删除，释放手表存储。"), 9, Ui.SUB);
        desc.setLineSpacing(0, 1.2f);
        intro.addView(desc);
        current = Ui.text(this, Lang.f("当前语言：%s", Lang.name()), 10, Ui.ACCENT);
        current.setPadding(0, dp(5), 0, 0);
        intro.addView(current);
        status = Ui.text(this, Lang.tr("选择语言包开始下载"), 8.5f, Ui.SUB);
        status.setPadding(0, dp(4), 0, 0);
        intro.addView(status);

        content.addView(builtInCard());

        content.addView(Ui.section(this, Lang.f("在线语言包 · %d 种", LanguageCatalog.ITEMS.length)));
        for (LanguageCatalog.Item item : LanguageCatalog.ITEMS) content.addView(packCard(item));

        TextView tip = Ui.text(this, Lang.tr("语言包是 JSON 文本，切换语言不会影响闹钟、日程、待办与字体设置。"
                + "下载会校验文件大小与 SHA-256，校验失败不会切换当前语言。"), 8.5f, Ui.SUB);
        tip.setLineSpacing(0, 1.2f);
        tip.setPadding(0, dp(8), 0, dp(10));
        content.addView(tip);
    }

    private View builtInCard() {
        LinearLayout card = Ui.row(this);
        card.setBackground(Ui.round(Ui.CARD, 14, this));
        card.setPadding(dp(11), dp(8), dp(8), dp(8));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.topMargin = dp(4);
        card.setLayoutParams(lp);

        LinearLayout text = Ui.col(this);
        text.addView(Ui.bold(this, "简体中文", 12.5f, Ui.TEXT));
        TextView sub = Ui.text(this, Lang.tr("内置 · 无需下载"), 8.5f, Ui.SUB);
        sub.setPadding(0, dp(1), 0, 0);
        text.addView(sub);
        card.addView(text, new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1));

        final boolean on = Lang.ZH.equals(Lang.code());
        TextView action = chip(on ? Lang.tr("使用中") : Lang.tr("应用"), on ? Ui.SUB : Ui.ACCENT);
        action.setGravity(Gravity.CENTER);
        card.addView(action, new LinearLayout.LayoutParams(dp(56), dp(30)));
        if (!on) {
            View.OnClickListener l = new View.OnClickListener() {
                @Override public void onClick(View v) {
                    Lang.use(LanguageActivity.this, Lang.ZH, "简体中文");
                    restart();
                }
            };
            card.setOnClickListener(l);
            action.setOnClickListener(l);
        }
        return card;
    }

    private View packCard(final LanguageCatalog.Item item) {
        LinearLayout card = Ui.card(this, 9);
        LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        clp.topMargin = dp(4);
        card.setLayoutParams(clp);

        LinearLayout head = Ui.row(this);
        head.addView(Ui.bold(this, item.name, 12.5f, Ui.TEXT), new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1));
        head.addView(Ui.text(this, LanguageCatalog.sizeLabel(item.size), 8.5f, Ui.SUB));
        card.addView(head);

        boolean on = item.code.equals(Lang.code());
        TextView state = Ui.text(this, on ? Lang.tr("正在使用") : stateText(item), 8.5f,
                on ? Ui.GREEN : Ui.SUB);
        state.setPadding(0, dp(2), 0, dp(5));
        card.addView(state);

        LinearLayout sources = Ui.row(this);
        TextView doubao = chip(Lang.tr("豆包源"), Ui.ACCENT);
        doubao.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                start(item, false);
            }
        });
        sources.addView(doubao, new LinearLayout.LayoutParams(0, dp(30), 1));
        View gap = new View(this);
        sources.addView(gap, new LinearLayout.LayoutParams(dp(5), 1));
        TextView gh = chip(Lang.tr("GitHub 源"), Ui.TEXT);
        gh.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                start(item, true);
            }
        });
        sources.addView(gh, new LinearLayout.LayoutParams(0, dp(30), 1));
        card.addView(sources);

        TextView del = chip(Lang.tr("删除语言包"), Ui.RED);
        del.setGravity(Gravity.CENTER);
        del.setVisibility(downloaded(item) ? View.VISIBLE : View.GONE);
        del.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                askDelete(item);
            }
        });
        LinearLayout.LayoutParams dlp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(29));
        dlp.topMargin = dp(4);
        card.addView(del, dlp);

        cards.add(new Card(item, state, del));
        return card;
    }

    private String stateText(LanguageCatalog.Item item) {
        return downloaded(item) ? Lang.tr("已下载 · 可删除") : Lang.tr("未下载 · 下载后立即切换");
    }

    private TextView chip(String label, int color) {
        TextView t = Ui.text(this, label, 9.5f, color);
        t.setGravity(Gravity.CENTER);
        t.setBackground(Ui.stroke(Ui.CARD2, Ui.LINE, 9, this));
        return t;
    }

    private boolean downloaded(LanguageCatalog.Item item) {
        return Lang.packFile(this, item.code).isFile();
    }

    private void refresh() {
        current.setText(Lang.f("当前语言：%s", Lang.name()));
        for (Card c : cards) {
            boolean on = c.item.code.equals(Lang.code());
            c.state.setText(on ? Lang.tr("正在使用") : stateText(c.item));
            c.state.setTextColor(on ? Ui.GREEN : Ui.SUB);
            c.delete.setVisibility(downloaded(c.item) ? View.VISIBLE : View.GONE);
        }
    }

    private void askDelete(final LanguageCatalog.Item item) {
        final boolean on = item.code.equals(Lang.code());
        Lang.builder(this)
                .setTitle(Lang.tr("删除语言包"))
                .setMessage(on ? Lang.tr("当前正在使用，删除后切回简体中文并重启。")
                        : Lang.tr("删除后释放手表存储空间。"))
                .setPositiveButton(Lang.tr("删除"), new android.content.DialogInterface.OnClickListener() {
                    @Override public void onClick(android.content.DialogInterface d, int w) {
                        File f = Lang.packFile(LanguageActivity.this, item.code);
                        if (f.isFile() && !f.delete()) {
                            Ui.toast(LanguageActivity.this, Lang.tr("删除失败"));
                            return;
                        }
                        if (on) {
                            Lang.use(LanguageActivity.this, Lang.ZH, "简体中文");
                            restart();
                            return;
                        }
                        refresh();
                        Ui.toast(LanguageActivity.this, Lang.tr("已删除语言包"));
                    }
                })
                .setNegativeButton(Lang.tr("取消"), null)
                .show();
    }

    private void start(final LanguageCatalog.Item item, final boolean github) {
        if (busy) {
            Ui.toast(this, Lang.tr("正在下载，请稍候"));
            return;
        }
        final String url = github ? item.githubUrl : item.doubaoUrl;
        if (url == null || url.isEmpty()) {
            Ui.toast(this, Lang.tr("该源暂无地址"));
            return;
        }
        busy = true;
        status.setText(Lang.f("正在下载 %s · %s", item.name, github ? "GitHub" : Lang.tr("豆包源")));
        Ui.bg(new Runnable() {
            @Override public void run() {
                Throwable error = null;
                final File dir = Lang.dir(LanguageActivity.this);
                File tmp = new File(dir, "download.tmp");
                File out = Lang.packFile(LanguageActivity.this, item.code);
                try {
                    if (tmp.isFile() && !tmp.delete()) throw new RuntimeException("临时文件无法清理");
                    Net.fetch(url, tmp, item.size, item.sha256, "ClockCalendar/1.4.0",
                            new Net.Progress() {
                                @Override public void pct(final int v) {
                                    Ui.ui(new Runnable() {
                                        @Override public void run() {
                                            status.setText(Lang.f("正在下载 %s %d%%", item.name, v));
                                        }
                                    });
                                }
                            });
                    String body = Lang.readText(tmp);
                    if (body == null || !body.contains("\"strings\"")) {
                        throw new RuntimeException("语言包内容无效");
                    }
                    if (out.isFile() && !out.delete()) throw new RuntimeException("旧语言包无法替换");
                    if (!tmp.renameTo(out)) throw new RuntimeException("保存语言包失败");
                    Lang.use(LanguageActivity.this, item.code, item.name);
                } catch (Throwable e) {
                    error = e;
                    try { if (tmp.isFile()) tmp.delete(); } catch (Throwable ignored) {}
                }
                final Throwable failed = error;
                Ui.ui(new Runnable() {
                    @Override public void run() {
                        busy = false;
                        if (failed != null) {
                            String msg = failed.getMessage();
                            if (msg == null || msg.isEmpty()) msg = failed.toString();
                            status.setText(Lang.tr("下载失败") + "：" + msg);
                            Ui.toast(LanguageActivity.this, Lang.tr("下载失败") + "：" + msg);
                            return;
                        }
                        status.setText(Lang.f("已下载并切换：%s", item.name));
                        restart();
                    }
                });
            }
        });
    }

    private void restart() {
        Intent i = new Intent(this, MainActivity.class);
        i.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        i.putExtra("restart_language", true);
        startActivity(i);
        finish();
    }
}
