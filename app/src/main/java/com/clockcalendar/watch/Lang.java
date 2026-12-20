package com.clockcalendar.watch;

import android.app.AlertDialog;
import android.content.Context;
import android.content.DialogInterface;

import java.util.HashMap;
import java.util.Map;

/**
 * 多语言：简体中文为原文，内置繁體中文 / English / 日本語 三套对照表。
 * 所有界面文字都通过 Lang.tr() 查表，切换语言后界面即时重建。
 */
public final class Lang {
    public static final String[] CODES = {"zh", "zh_TW", "en", "ja"};
    private static final String[] NAMES = {"简体中文", "繁體中文", "English", "日本語"};

    private static String code = "zh";
    private static final Map<String, String> map = new HashMap<>();

    private Lang() {}

    public static synchronized void init(Context c) {
        String saved = Prefs.get("lang_code", "");
        if (saved.isEmpty()) {
            saved = systemDefault();
            Prefs.set("lang_code", saved);
        }
        code = saved;
        if (!isSupported(code)) code = "zh";
        load();
    }

    /** 首次启动按系统语言选择界面语言。 */
    private static String systemDefault() {
        try {
            String l = java.util.Locale.getDefault().getLanguage();
            String country = java.util.Locale.getDefault().getCountry();
            if ("zh".equals(l)) {
                if ("TW".equals(country) || "HK".equals(country) || "MO".equals(country)) return "zh_TW";
                return "zh";
            }
            if ("ja".equals(l)) return "ja";
            if ("en".equals(l)) return "en";
        } catch (Throwable ignored) {
        }
        return "zh";
    }

    public static boolean isSupported(String cd) {
        for (String s : CODES) if (s.equals(cd)) return true;
        return false;
    }

    public static synchronized void use(Context c, String cd) {
        if (!isSupported(cd)) cd = "zh";
        code = cd;
        Prefs.set("lang_code", cd);
        load();
    }

    private static void load() {
        map.clear();
        if ("zh".equals(code)) return;
        int col = "zh_TW".equals(code) ? 3 : ("en".equals(code) ? 1 : 2);
        for (String[] row : LangPacks.TABLE) {
            if (row.length <= col) continue;
            String src = row[0];
            String dst = row[col];
            if (src != null && !src.isEmpty() && dst != null && !dst.isEmpty()) map.put(src, dst);
        }
    }

    public static String code() {
        return code;
    }

    public static String name() {
        for (int i = 0; i < CODES.length; i++) if (CODES[i].equals(code)) return NAMES[i];
        return NAMES[0];
    }

    public static String nameOf(String cd) {
        for (int i = 0; i < CODES.length; i++) if (CODES[i].equals(cd)) return NAMES[i];
        return NAMES[0];
    }

    public static String tr(String s) {
        if (s == null || s.isEmpty() || "zh".equals(code) || map.isEmpty()) return s;
        String hit = map.get(s);
        return hit == null ? s : hit;
    }

    public static CharSequence tr(CharSequence s) {
        if (s == null) return null;
        if (!(s instanceof String)) return s;
        return tr(s.toString());
    }

    public static String f(String zh, Object... args) {
        try {
            return String.format(tr(zh), args);
        } catch (Throwable e) {
            return tr(zh);
        }
    }

    private static final String[][] WEEK = {
            {"周日", "Sun", "日", "週日"},
            {"周一", "Mon", "月", "週一"},
            {"周二", "Tue", "火", "週二"},
            {"周三", "Wed", "水", "週三"},
            {"周四", "Thu", "木", "週四"},
            {"周五", "Fri", "金", "週五"},
            {"周六", "Sat", "土", "週六"},
    };

    private static final String[][] WEEK_FULL = {
            {"星期日", "Sunday", "日曜日", "星期日"},
            {"星期一", "Monday", "月曜日", "星期一"},
            {"星期二", "Tuesday", "火曜日", "星期二"},
            {"星期三", "Wednesday", "水曜日", "星期三"},
            {"星期四", "Thursday", "木曜日", "星期四"},
            {"星期五", "Friday", "金曜日", "星期五"},
            {"星期六", "Saturday", "土曜日", "星期六"},
    };

    private static final String[][] MONTH = {
            {"1月", "Jan", "1月", "1月"}, {"2月", "Feb", "2月", "2月"},
            {"3月", "Mar", "3月", "3月"}, {"4月", "Apr", "4月", "4月"},
            {"5月", "May", "5月", "5月"}, {"6月", "Jun", "6月", "6月"},
            {"7月", "Jul", "7月", "7月"}, {"8月", "Aug", "8月", "8月"},
            {"9月", "Sep", "9月", "9月"}, {"10月", "Oct", "10月", "10月"},
            {"11月", "Nov", "11月", "11月"}, {"12月", "Dec", "12月", "12月"},
    };

    private static int col() {
        return "zh_TW".equals(code) ? 3 : ("en".equals(code) ? 1 : ("ja".equals(code) ? 2 : 0));
    }

    /** 周日为 0。 */
    public static String week(int dow) {
        if (dow < 0 || dow > 6) return "";
        return WEEK[dow][col()];
    }

    public static String weekFull(int dow) {
        if (dow < 0 || dow > 6) return "";
        return WEEK_FULL[dow][col()];
    }

    /** month: 1-12。 */
    public static String month(int month) {
        int i = month - 1;
        if (i < 0 || i > 11) return "";
        return MONTH[i][col()];
    }

    public static AlertDialog.Builder builder(Context c) {
        return new TransBuilder(c);
    }

    private static final class TransBuilder extends AlertDialog.Builder {
        TransBuilder(Context c) {
            super(c);
        }

        @Override public AlertDialog.Builder setTitle(CharSequence title) {
            return super.setTitle(Lang.tr(title));
        }

        @Override public AlertDialog.Builder setMessage(CharSequence message) {
            return super.setMessage(Lang.tr(message));
        }

        @Override public AlertDialog.Builder setPositiveButton(CharSequence text, DialogInterface.OnClickListener l) {
            return super.setPositiveButton(Lang.tr(text), l);
        }

        @Override public AlertDialog.Builder setNegativeButton(CharSequence text, DialogInterface.OnClickListener l) {
            return super.setNegativeButton(Lang.tr(text), l);
        }

        @Override public AlertDialog.Builder setNeutralButton(CharSequence text, DialogInterface.OnClickListener l) {
            return super.setNeutralButton(Lang.tr(text), l);
        }

        @Override public AlertDialog.Builder setItems(CharSequence[] items, DialogInterface.OnClickListener l) {
            CharSequence[] out = new CharSequence[items == null ? 0 : items.length];
            for (int i = 0; i < out.length; i++) out[i] = Lang.tr(items[i]);
            return super.setItems(out, l);
        }

        @Override public AlertDialog.Builder setSingleChoiceItems(CharSequence[] items, int checked,
                                                                  DialogInterface.OnClickListener l) {
            CharSequence[] out = new CharSequence[items == null ? 0 : items.length];
            for (int i = 0; i < out.length; i++) out[i] = Lang.tr(items[i]);
            return super.setSingleChoiceItems(out, checked, l);
        }
    }
}
