package com.clockcalendar.watch;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;

/**
 * 字体：系统 / 衬线 / 等宽内置，在线字体与米游社手表版共用同一字体库（GitHub + 豆包镜像），
 * 支持压缩版与原版、可删除，也可以导入手机里的 TTF/OTF。
 */
public class FontActivity extends BaseActivity {
    private static final int REQ_FONT = 31;

    private final List<Card> cards = new ArrayList<>();
    private TextView status;
    private volatile boolean busy;

    private static final class Card {
        final FontCatalog.Item item;
        final TextView state;
        final TextView apply;
        final TextView delete;
        final LinearLayout manage;

        Card(FontCatalog.Item item, TextView state, TextView apply, TextView delete,
             LinearLayout manage) {
            this.item = item;
            this.state = state;
            this.apply = apply;
            this.delete = delete;
            this.manage = manage;
        }
    }

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        LinearLayout root = Ui.col(this);
        root.setBackgroundColor(Ui.BG);
        setContentView(root);
        root.addView(Ui.topBar(this, Lang.tr("字体"), new View.OnClickListener() {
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

        content.addView(Ui.section(this, Lang.tr("当前字体")));
        LinearLayout cur = Ui.card(this, 10);
        content.addView(cur);
        cur.addView(Ui.bold(this, fontName(), 12.5f, Ui.TEXT));
        TextView sample = Ui.text(this, "时钟日历 12:30 Alarm 闹钟 カレンダー", 9.5f, Ui.SUB);
        sample.setPadding(0, dp(3), 0, 0);
        cur.addView(sample);
        status = Ui.text(this, Lang.tr("字体不随安装包分发，按需下载"), 8.5f, Ui.SUB);
        status.setPadding(0, dp(4), 0, 0);
        cur.addView(status);

        content.addView(Ui.section(this, Lang.tr("内置字体")));
        LinearLayout built = Ui.card(this, 0);
        content.addView(built);
        addBuiltIn(built, "system", Lang.tr("系统默认"));
        addBuiltIn(built, "serif", Lang.tr("衬线体"));
        addBuiltIn(built, "mono", Lang.tr("等宽体"));

        content.addView(Ui.section(this, Lang.f("在线字体 · %d 种", FontCatalog.ITEMS.length)));
        for (FontCatalog.Item item : FontCatalog.ITEMS) content.addView(fontCard(item));

        TextView pick = Ui.chip(this, Lang.tr("导入手机里的字体文件…"));
        pick.setGravity(Gravity.CENTER);
        pick.setBackground(Ui.stroke(Ui.CARD2, Ui.LINE, 10, this));
        pick.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                pickFont();
            }
        });
        LinearLayout.LayoutParams plp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(34));
        plp.topMargin = dp(6);
        content.addView(pick, plp);

        TextView tip = Ui.text(this, Lang.tr("在线字体与米游社手表版共用同一字体库（MiyousheWatch-update），"
                + "压缩版体积小、推荐手表使用；原版字形更全。下载会校验大小与 SHA-256。"), 8.5f, Ui.SUB);
        tip.setLineSpacing(0, 1.2f);
        tip.setPadding(0, dp(8), 0, dp(10));
        content.addView(tip);
    }

    private void addBuiltIn(LinearLayout card, final String family, final String label) {
        final boolean on = family.equals(FontManager.family());
        LinearLayout row = Ui.row(this);
        row.setPadding(dp(11), dp(8), dp(8), dp(8));
        TextView name = Ui.text(this, label, 11, Ui.TEXT);
        row.addView(name, new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1));
        TextView action = chip(on ? Lang.tr("使用中") : Lang.tr("应用"), on ? Ui.SUB : Ui.ACCENT);
        action.setGravity(Gravity.CENTER);
        row.addView(action, new LinearLayout.LayoutParams(dp(52), dp(28)));
        View.OnClickListener l = new View.OnClickListener() {
            @Override public void onClick(View v) {
                Prefs.set("font_family", family);
                Prefs.set("font_path", "");
                Prefs.set("font_name", "");
                FontManager.clearCache();
                recreate();
            }
        };
        if (!on) {
            row.setOnClickListener(l);
            action.setOnClickListener(l);
        }
        card.addView(row);
        card.addView(Ui.divider(this));
    }

    private View fontCard(final FontCatalog.Item item) {
        LinearLayout card = Ui.card(this, 9);
        LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        clp.topMargin = dp(4);
        card.setLayoutParams(clp);

        LinearLayout head = Ui.row(this);
        head.addView(Ui.bold(this, item.name, 12.5f, Ui.TEXT), new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1));
        head.addView(Ui.text(this, FontCatalog.sizeLabel(item.compactSize) + " / "
                + FontCatalog.sizeLabel(item.size), 8, Ui.SUB));
        card.addView(head);

        TextView state = Ui.text(this, stateText(item), 8.5f, Ui.SUB);
        state.setPadding(0, dp(2), 0, dp(5));
        card.addView(state);

        LinearLayout actions = Ui.row(this);
        TextView compact = chip(Lang.f("压缩版 %s", FontCatalog.sizeLabel(item.compactSize)), Ui.ACCENT);
        compact.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                start(item, true);
            }
        });
        actions.addView(compact, new LinearLayout.LayoutParams(0, dp(30), 1));
        View gap = new View(this);
        actions.addView(gap, new LinearLayout.LayoutParams(dp(5), 1));
        TextView full = chip(Lang.f("原版 %s", FontCatalog.sizeLabel(item.size)), Ui.TEXT);
        full.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                start(item, false);
            }
        });
        actions.addView(full, new LinearLayout.LayoutParams(0, dp(30), 1));
        card.addView(actions);

        LinearLayout manage = Ui.row(this);
        TextView apply = chip(Lang.tr("应用"), Ui.ACCENT);
        apply.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                applyFont(item);
            }
        });
        manage.addView(apply, new LinearLayout.LayoutParams(0, dp(29), 1));
        View gap2 = new View(this);
        manage.addView(gap2, new LinearLayout.LayoutParams(dp(5), 1));
        TextView del = chip(Lang.tr("删除"), Ui.RED);
        del.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                deleteFont(item);
            }
        });
        manage.addView(del, new LinearLayout.LayoutParams(0, dp(29), 1));
        LinearLayout.LayoutParams mlp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        mlp.topMargin = dp(4);
        card.addView(manage, mlp);

        boolean installed = installed(item);
        apply.setVisibility(installed ? View.VISIBLE : View.GONE);
        del.setVisibility(installed ? View.VISIBLE : View.GONE);
        manage.setVisibility(installed ? View.VISIBLE : View.GONE);

        cards.add(new Card(item, state, apply, del, manage));
        return card;
    }

    private String stateText(FontCatalog.Item item) {
        if (pathOf(item).equals(FontManager.customPath())
                && "custom".equals(Prefs.get("font_family", "system"))) {
            return Lang.tr("正在使用");
        }
        return installed(item) ? Lang.tr("已下载 · 可应用或删除") : Lang.tr("未下载");
    }

    private boolean installed(FontCatalog.Item item) {
        return new File(FontManager.fontDir(this), item.file).isFile();
    }

    private String pathOf(FontCatalog.Item item) {
        return new File(FontManager.fontDir(this), item.file).getAbsolutePath();
    }

    private void refresh() {
        for (Card c : cards) {
            boolean on = pathOf(c.item).equals(FontManager.customPath())
                    && "custom".equals(Prefs.get("font_family", "system"));
            c.state.setText(on ? Lang.tr("正在使用") : stateText(c.item));
            c.state.setTextColor(on ? Ui.GREEN : Ui.SUB);
            boolean ins = installed(c.item);
            c.apply.setVisibility(ins ? View.VISIBLE : View.GONE);
            c.delete.setVisibility(ins ? View.VISIBLE : View.GONE);
            c.manage.setVisibility(ins ? View.VISIBLE : View.GONE);
        }
    }

    private void applyFont(FontCatalog.Item item) {
        File f = new File(FontManager.fontDir(this), item.file);
        if (!f.isFile()) {
            Ui.toast(this, Lang.tr("字体文件不存在，请重新下载"));
            return;
        }
        Prefs.set("font_family", "custom");
        Prefs.set("font_path", f.getAbsolutePath());
        Prefs.set("font_name", item.name);
        FontManager.clearCache();
        Ui.toast(this, Lang.f("已应用字体：%s", item.name));
        recreate();
    }

    private void deleteFont(final FontCatalog.Item item) {
        Lang.builder(this)
                .setTitle(Lang.tr("删除字体"))
                .setMessage(Lang.f("删除「%s」将释放手表存储空间。", item.name))
                .setPositiveButton(Lang.tr("删除"), new android.content.DialogInterface.OnClickListener() {
                    @Override public void onClick(android.content.DialogInterface d, int w) {
                        File f = new File(FontManager.fontDir(FontActivity.this), item.file);
                        boolean current = f.getAbsolutePath().equals(FontManager.customPath());
                        if (f.isFile() && !f.delete()) {
                            Ui.toast(FontActivity.this, Lang.tr("删除失败"));
                            return;
                        }
                        if (current) {
                            Prefs.set("font_family", "system");
                            Prefs.set("font_path", "");
                            Prefs.set("font_name", "");
                            FontManager.clearCache();
                            Ui.toast(FontActivity.this, Lang.tr("已删除字体并切回系统默认"));
                            recreate();
                            return;
                        }
                        refresh();
                        Ui.toast(FontActivity.this, Lang.tr("已删除字体"));
                    }
                })
                .setNegativeButton(Lang.tr("取消"), null)
                .show();
    }

    private void start(final FontCatalog.Item item, final boolean compact) {
        if (busy) {
            Ui.toast(this, Lang.tr("正在下载，请稍候"));
            return;
        }
        busy = true;
        status.setText(Lang.f("正在下载 %s · %s", item.name,
                compact ? Lang.tr("压缩版") : Lang.tr("原版")));
        final String primary = compact ? item.compactDoubaoUrl : item.doubaoUrl;
        final String backup = compact ? item.compactGithubUrl : item.githubUrl;
        final long size = compact ? item.compactSize : item.size;
        final String sha = compact ? item.compactSha256 : item.sha256;
        Ui.bg(new Runnable() {
            @Override public void run() {
                Throwable error = null;
                File dir = FontManager.fontDir(FontActivity.this);
                File tmp = new File(dir, item.file + ".tmp");
                File out = new File(dir, item.file);
                try {
                    if (tmp.isFile() && !tmp.delete()) throw new RuntimeException("临时文件无法清理");
                    boolean ok = false;
                    String last = "";
                    if (primary != null && !primary.isEmpty()) {
                        try {
                            Net.fetch(primary, tmp, size, sha, "ClockCalendar/1.4.0", progress(item));
                            ok = true;
                        } catch (Throwable e) {
                            last = String.valueOf(e.getMessage());
                        }
                    }
                    if (!ok) {
                        if (tmp.isFile()) tmp.delete();
                        Net.fetch(backup, tmp, size, sha, "ClockCalendar/1.4.0", progress(item));
                        ok = true;
                    }
                    if (!ok) throw new RuntimeException(last);
                    if (out.isFile() && !out.delete()) throw new RuntimeException("旧字体无法替换");
                    if (!tmp.renameTo(out)) throw new RuntimeException("保存字体失败");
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
                            Ui.toast(FontActivity.this, Lang.tr("下载失败") + "：" + msg);
                            return;
                        }
                        status.setText(Lang.f("已下载：%s", item.name));
                        refresh();
                        applyFont(item);
                    }
                });
            }
        });
    }

    private Net.Progress progress(final FontCatalog.Item item) {
        return new Net.Progress() {
            @Override public void pct(final int v) {
                Ui.ui(new Runnable() {
                    @Override public void run() {
                        status.setText(Lang.f("正在下载 %s %d%%", item.name, v));
                    }
                });
            }
        };
    }

    private TextView chip(String label, int color) {
        TextView t = Ui.text(this, label, 9.5f, color);
        t.setGravity(Gravity.CENTER);
        t.setBackground(Ui.stroke(Ui.CARD2, Ui.LINE, 9, this));
        return t;
    }

    private String fontName() {
        String f = FontManager.family();
        if ("serif".equals(f)) return Lang.tr("衬线体");
        if ("mono".equals(f)) return Lang.tr("等宽体");
        if ("custom".equals(f)) {
            String n = FontManager.customName();
            return n.isEmpty() ? Lang.tr("导入字体") : n;
        }
        return Lang.tr("系统默认");
    }

    private void pickFont() {
        try {
            Intent i = new Intent(Intent.ACTION_GET_CONTENT);
            i.setType("*/*");
            i.addCategory(Intent.CATEGORY_OPENABLE);
            startActivityForResult(Intent.createChooser(i, Lang.tr("选择字体文件")), REQ_FONT);
        } catch (Throwable t) {
            Ui.toast(this, Lang.tr("没有可用的文件选择器"));
        }
    }

    @Override protected void onActivityResult(int req, int result, Intent data) {
        super.onActivityResult(req, result, data);
        if (req != REQ_FONT || result != RESULT_OK || data == null || data.getData() == null) return;
        final Uri uri = data.getData();
        String name = Lang.tr("导入字体");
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
                File out = new File(FontManager.fontDir(FontActivity.this), "custom.ttf");
                try {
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
                            Prefs.set("font_path", out.getAbsolutePath());
                            Prefs.set("font_name", fontName);
                            FontManager.clearCache();
                            Ui.toast(FontActivity.this, Lang.tr("字体已应用"));
                            recreate();
                        } else {
                            Ui.toast(FontActivity.this, Lang.tr("字体文件无法读取"));
                        }
                    }
                });
            }
        });
    }
}
