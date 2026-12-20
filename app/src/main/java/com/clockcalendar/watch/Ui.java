package com.clockcalendar.watch;

import android.app.Activity;
import android.content.Context;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.os.Handler;
import android.os.Looper;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** 统一界面：深/浅两套配色、小屏自动缩放、玻璃卡片、字体缩放。 */
public final class Ui {
    public static int BG = 0xFF0A0E13;
    public static int CARD = 0xFF151C24;
    public static int CARD2 = 0xFF1E2733;
    public static int TEXT = 0xFFE8EEF6;
    public static int SUB = 0xFF8D9AAA;
    public static int ACCENT = 0xFF4EA1FF;
    public static int ACCENT_SOFT = 0x334EA1FF;
    public static int GOLD = 0xFFF3C56B;
    public static int LINE = 0xFF26313D;
    public static int RED = 0xFFFF6B6B;
    public static int GREEN = 0xFF58D68D;

    private static boolean light;
    private static float scale = 1f;
    private static float textScale = 1f;
    private static boolean metricsReady;

    public static final float SCALE_MIN = 0.60f;
    public static final float SCALE_MAX = 2.00f;

    public static final Handler MAIN = new Handler(Looper.getMainLooper());
    private static final ExecutorService POOL = Executors.newFixedThreadPool(2);

    private Ui() {}

    public static int dp(Context c, float v) {
        if (!metricsReady) applyMetrics(c);
        return Math.max(1, (int) (TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v,
                c.getResources().getDisplayMetrics()) * scale));
    }

    public static int sp(Context c, float v) {
        if (!metricsReady) applyMetrics(c);
        return Math.max(1, (int) (TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, v,
                c.getResources().getDisplayMetrics()) * scale));
    }

    public static boolean isLight() {
        if (!metricsReady) return "light".equals(Prefs.get("theme", "dark"));
        return light;
    }

    /** 夜间模式：on 常开 / auto 22:00–7:00 / off 关闭。 */
    public static boolean nightActive() {
        String v = Prefs.get("night_mode", "off");
        if ("on".equals(v)) return true;
        if ("auto".equals(v)) {
            int h = java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY);
            return h >= 22 || h < 7;
        }
        return false;
    }

    public static void applyTheme(Context c) {
        String mode = Prefs.get("theme", "dark");
        boolean auto = "auto".equals(mode);
        light = !nightActive() && ("light".equals(mode) || (auto && isSystemLight()));
        if (light) {
            BG = 0xFFF1F4F8;
            CARD = 0xFFFFFFFF;
            CARD2 = 0xFFE7EDF4;
            TEXT = 0xFF16202A;
            SUB = 0xFF5F6D7E;
            ACCENT = 0xFF0A6CD6;
            ACCENT_SOFT = 0x220A6CD6;
            GOLD = 0xFFA86B12;
            LINE = 0xFFD3DDE7;
            RED = 0xFFD64545;
            GREEN = 0xFF1F8F52;
        } else {
            BG = 0xFF0A0E13;
            CARD = 0xFF151C24;
            CARD2 = 0xFF1E2733;
            TEXT = 0xFFE8EEF6;
            SUB = 0xFF8D9AAA;
            ACCENT = 0xFF4EA1FF;
            ACCENT_SOFT = 0x334EA1FF;
            GOLD = 0xFFF3C56B;
            LINE = 0xFF26313D;
            RED = 0xFFFF6B6B;
            GREEN = 0xFF58D68D;
        }
    }

    private static boolean isSystemLight() {
        try {
            int mode = App.get().getResources().getConfiguration().uiMode
                    & android.content.res.Configuration.UI_MODE_NIGHT_MASK;
            return mode != android.content.res.Configuration.UI_MODE_NIGHT_YES;
        } catch (Throwable e) {
            return false;
        }
    }

    public static void applyMetrics(Context c) {
        applyTheme(c);
        float auto = autoScale(c);
        float ui = auto;
        String uiRaw = Prefs.get("ui_scale", "");
        if (!uiRaw.isEmpty()) {
            try {
                float v = Float.parseFloat(uiRaw);
                if (v > 0) ui = v;
            } catch (Exception ignored) {
                ui = auto;
            }
        }
        float font = 1f;
        String fontRaw = Prefs.get("font_scale", "");
        if (!fontRaw.isEmpty()) {
            try {
                font = Float.parseFloat(fontRaw);
            } catch (Exception ignored) {
                font = 1f;
            }
        }
        scale = clampScale(ui);
        textScale = clampScale(font);
        metricsReady = true;
    }

    private static float autoScale(Context c) {
        float wdp = c.getResources().getDisplayMetrics().widthPixels
                / c.getResources().getDisplayMetrics().density;
        float hdp = c.getResources().getDisplayMetrics().heightPixels
                / c.getResources().getDisplayMetrics().density;
        float s = wdp < 300 ? 0.82f : (wdp < 340 ? 0.88f : (wdp < 380 ? 0.94f : 1f));
        if (wdp <= 250 || hdp <= 330) s = Math.min(s, 0.80f);
        return s;
    }

    public static float getAutoScale(Context c) {
        return autoScale(c);
    }

    public static float clampScale(float v) {
        if (Float.isNaN(v) || v <= 0) return 1f;
        return Math.max(SCALE_MIN, Math.min(SCALE_MAX, v));
    }

    public static float getFontScale(Context c) {
        if (!metricsReady) applyMetrics(c);
        return textScale;
    }

    public static float getUiScale(Context c) {
        if (!metricsReady) applyMetrics(c);
        return scale;
    }

    public static void resetMetrics() {
        metricsReady = false;
    }

    /** 主题/缩放/字体变化后立即生效。 */
    public static void refresh(Context c) {
        metricsReady = false;
        applyMetrics(c);
        FontManager.clearCache();
    }

    public static GradientDrawable round(int color, float radiusDp, Context c) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(color);
        d.setCornerRadius(dp(c, radiusDp));
        return d;
    }

    public static GradientDrawable stroke(int fill, int strokeColor, float radiusDp, Context c) {
        GradientDrawable d = round(fill, radiusDp, c);
        d.setStroke(dp(c, 1), strokeColor);
        return d;
    }

    /** 玻璃质感卡片：竖向渐变 + 细描边。 */
    public static GradientDrawable glass(Context c, float radiusDp) {
        int top = isLight() ? 0xFFFFFFFF : 0xFF1B2430;
        int bottom = isLight() ? 0xFFF4F8FC : 0xFF121A22;
        GradientDrawable d = new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{top, bottom});
        d.setCornerRadius(dp(c, radiusDp));
        d.setStroke(dp(c, 1), isLight() ? 0x14000000 : 0x14FFFFFF);
        return d;
    }

    public static TextView text(Context c, String s, float size, int color) {
        TextView t = new LangTextView(c);
        t.setText(s);
        t.setTextSize(size * textScale);
        t.setTextColor(color);
        t.setLineSpacing(0, 1.12f);
        FontManager.apply(t);
        return t;
    }

    public static TextView bold(Context c, String s, float size, int color) {
        TextView t = text(c, s, size, color);
        t.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
        FontManager.apply(t);
        return t;
    }

    public static void setTextSize(TextView t, float size) {
        if (t == null) return;
        t.setTextSize(size * textScale);
    }

    public static LinearLayout row(Context c) {
        LinearLayout l = new LinearLayout(c);
        l.setOrientation(LinearLayout.HORIZONTAL);
        l.setGravity(Gravity.CENTER_VERTICAL);
        return l;
    }

    public static LinearLayout col(Context c) {
        LinearLayout l = new LinearLayout(c);
        l.setOrientation(LinearLayout.VERTICAL);
        return l;
    }

    public static LinearLayout.LayoutParams lp(int w, int h) {
        return new LinearLayout.LayoutParams(w, h);
    }

    public static LinearLayout.LayoutParams lp(int w, int h, float weight) {
        return new LinearLayout.LayoutParams(w, h, weight);
    }

    public static Button button(Context c, String label) {
        Button b = new LangButton(c);
        b.setText(label);
        b.setTextSize(12 * textScale);
        b.setTextColor(TEXT);
        b.setAllCaps(false);
        b.setPadding(dp(c, 10), dp(c, 6), dp(c, 10), dp(c, 6));
        b.setMinHeight(0);
        b.setMinWidth(0);
        b.setBackground(stroke(CARD2, LINE, 10, c));
        FontManager.apply(b);
        return b;
    }

    public static Button primaryButton(Context c, String label) {
        Button b = button(c, label);
        b.setTextColor(Color.WHITE);
        b.setBackground(round(ACCENT, 10, c));
        return b;
    }

    public static TextView chip(Context c, String label) {
        TextView t = text(c, label, 11, SUB);
        t.setGravity(Gravity.CENTER);
        t.setPadding(dp(c, 8), dp(c, 4), dp(c, 8), dp(c, 4));
        t.setBackground(stroke(CARD, LINE, 9, c));
        return t;
    }

    public static void selectChip(TextView t, boolean selected, Context c) {
        if (selected) {
            t.setTextColor(Color.WHITE);
            t.setBackground(round(ACCENT, 9, c));
        } else {
            t.setTextColor(SUB);
            t.setBackground(stroke(CARD, LINE, 9, c));
        }
    }

    public static View divider(Context c) {
        View v = new View(c);
        v.setBackgroundColor(LINE);
        v.setLayoutParams(lp(LinearLayout.LayoutParams.MATCH_PARENT, Math.max(1, dp(c, 0.6f))));
        return v;
    }

    public static View spacer(Context c, float h) {
        View v = new View(c);
        v.setLayoutParams(lp(1, dp(c, h)));
        return v;
    }

    public static void toast(Context c, String s) {
        if (c == null) return;
        Toast.makeText(c.getApplicationContext(), Lang.tr(s), Toast.LENGTH_SHORT).show();
    }

    public static void bg(Runnable r) {
        POOL.execute(() -> {
            try {
                r.run();
            } catch (Throwable ignored) {
            }
        });
    }

    public static void ui(Runnable r) {
        MAIN.post(r);
    }

    public static int screenWidth(Context c) {
        return c.getResources().getDisplayMetrics().widthPixels;
    }

    public static int screenHeight(Context c) {
        return c.getResources().getDisplayMetrics().heightPixels;
    }

    public static void finish(Activity a, String msg) {
        if (msg != null && !msg.isEmpty()) toast(a, msg);
        a.finish();
    }

    /** 顶部返回栏。 */
    public static LinearLayout topBar(Context c, String title, View.OnClickListener back) {
        LinearLayout bar = row(c);
        bar.setPadding(dp(c, 8), dp(c, 4), dp(c, 8), dp(c, 2));
        TextView arrow = text(c, "‹", 22, ACCENT);
        arrow.setGravity(Gravity.CENTER);
        arrow.setLayoutParams(lp(dp(c, 26), dp(c, 28)));
        if (back != null) {
            arrow.setOnClickListener(back);
            bar.addView(arrow);
        } else {
            bar.addView(new View(c), lp(dp(c, 26), dp(c, 28)));
        }
        TextView t = bold(c, title, 14, TEXT);
        t.setGravity(Gravity.CENTER);
        t.setLayoutParams(lp(0, dp(c, 28), 1));
        bar.addView(t);
        bar.addView(new View(c), lp(dp(c, 26), dp(c, 28)));
        return bar;
    }

    public static LinearLayout card(Context c, float padDp) {
        LinearLayout l = col(c);
        l.setBackground(glass(c, 16));
        int p = dp(c, padDp);
        l.setPadding(p, p, p, p);
        return l;
    }

    // ---------------------- 统一页面骨架 ----------------------

    public static LinearLayout page(Context c) {
        LinearLayout l = col(c);
        l.setPadding(dp(c, 10), dp(c, 4), dp(c, 10), dp(c, 12));
        return l;
    }

    /** 大标题 + 副标题 + 右侧圆形图标按钮。 */
    public static LinearLayout header(Context c, String title, String sub, View... actions) {
        LinearLayout bar = row(c);
        bar.setPadding(dp(c, 2), dp(c, 8), dp(c, 2), dp(c, 9));
        LinearLayout texts = col(c);
        texts.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1));
        TextView t = bold(c, title, 17, TEXT);
        t.setIncludeFontPadding(false);
        texts.addView(t);
        if (sub != null && !sub.isEmpty()) {
            TextView s = text(c, sub, 9.5f, SUB);
            s.setPadding(0, dp(c, 3), 0, 0);
            texts.addView(s);
        }
        bar.addView(texts);
        if (actions != null) {
            for (View a : actions) {
                if (a == null) continue;
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(dp(c, 30), dp(c, 30));
                lp.leftMargin = dp(c, 6);
                bar.addView(a, lp);
            }
        }
        return bar;
    }

    /** 圆形浅底图标按钮。 */
    public static View iconAction(Context c, int icon, int color, final Runnable click) {
        final android.widget.FrameLayout box = new android.widget.FrameLayout(c);
        box.setBackground(stroke(ACCENT_SOFT, 0x00000000, 15, c));
        Ic ic = new Ic(c, icon, dp(c, 16), color);
        android.widget.FrameLayout.LayoutParams ilp =
                new android.widget.FrameLayout.LayoutParams(dp(c, 16), dp(c, 16));
        ilp.gravity = Gravity.CENTER;
        box.addView(ic, ilp);
        if (click != null) {
            box.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    click.run();
                }
            });
        }
        return box;
    }

    /** 信息小方块：小标签 + 数值。 */
    public static LinearLayout tile(Context c, String label, String value, int dotColor) {
        LinearLayout l = col(c);
        l.setBackground(glass(c, 13));
        int p = dp(c, 9);
        l.setPadding(p, dp(c, 7), p, dp(c, 8));
        LinearLayout head = row(c);
        if (dotColor != 0) {
            View dot = new View(c);
            dot.setBackground(round(dotColor, 3, c));
            LinearLayout.LayoutParams dlp = new LinearLayout.LayoutParams(dp(c, 5), dp(c, 5));
            dlp.rightMargin = dp(c, 5);
            head.addView(dot, dlp);
        }
        head.addView(text(c, label, 8.5f, SUB));
        l.addView(head);
        TextView v = bold(c, value == null ? "" : value, 11.5f, TEXT);
        v.setPadding(0, dp(c, 3), 0, 0);
        l.addView(v);
        return l;
    }

    /** 设置项：标题 + 当前值 + 箭头。 */
    public static LinearLayout settingRow(Context c, String title, String value, View.OnClickListener click) {
        LinearLayout row = row(c);
        int ph = dp(c, 11);
        row.setPadding(ph, dp(c, 9), dp(c, 8), dp(c, 9));
        TextView t = text(c, title, 11, TEXT);
        t.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1));
        row.addView(t);
        TextView v = text(c, value == null ? "" : value, 10, SUB);
        v.setMaxLines(1);
        row.addView(v);
        TextView arrow = text(c, "›", 15, LINE);
        arrow.setPadding(dp(c, 6), 0, dp(c, 2), 0);
        row.addView(arrow);
        if (click != null) row.setOnClickListener(click);
        return row;
    }

    /** 分段控件按钮。 */
    public static TextView segment(Context c, String label) {
        TextView t = text(c, label, 10.5f, SUB);
        t.setGravity(Gravity.CENTER);
        t.setPadding(0, dp(c, 7), 0, dp(c, 7));
        t.setBackground(stroke(CARD, LINE, 11, c));
        return t;
    }

    public static void selectSegment(TextView t, boolean selected, Context c) {
        if (t == null) return;
        if (selected) {
            t.setTextColor(Color.WHITE);
            t.setBackground(round(ACCENT, 11, c));
            t.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
        } else {
            t.setTextColor(SUB);
            t.setBackground(stroke(CARD, LINE, 11, c));
            t.setTypeface(android.graphics.Typeface.DEFAULT);
        }
        FontManager.apply(t);
    }

    /** 小节标题。 */
    public static TextView section(Context c, String s) {
        TextView t = text(c, s, 9, SUB);
        t.setPadding(dp(c, 3), dp(c, 12), 0, dp(c, 5));
        return t;
    }

    /** 等宽大数字（时间、倒计时）。 */
    public static TextView number(Context c, String s, float size, int color) {
        TextView t = bold(c, s, size, color);
        t.setTypeface(android.graphics.Typeface.create("monospace", android.graphics.Typeface.BOLD));
        t.setIncludeFontPadding(false);
        FontManager.apply(t);
        return t;
    }

    /** 圆角提示条。 */
    public static TextView notice(Context c, String s, int color) {
        TextView t = text(c, s, 9, color);
        t.setPadding(dp(c, 9), dp(c, 6), dp(c, 9), dp(c, 6));
        t.setBackground(stroke(isLight() ? 0xFFFFFFFF : 0xFF141C25, LINE, 11, c));
        return t;
    }

    public static LinearLayout.LayoutParams margin(LinearLayout.LayoutParams lp, float top) {
        lp.topMargin = dp(App.get(), top);
        return lp;
    }

    public static View hgap(Context c, float w) {
        View v = new View(c);
        v.setLayoutParams(lp(dp(c, w), 1));
        return v;
    }
}
