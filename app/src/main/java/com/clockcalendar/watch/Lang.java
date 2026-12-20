package com.clockcalendar.watch;

import android.app.AlertDialog;
import android.content.Context;
import android.content.DialogInterface;

import org.json.JSONObject;

import java.io.File;
import java.io.FileInputStream;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

/**
 * 多语言：简体中文内置，其它语言以 JSON 语言包按需下载（可删除）。
 * 语言包放在 files/lang/<code>.json，结构 { code, name, version, strings:{原文:译文} }，
 * 键以 * 结尾时按前缀匹配，用于带数字或状态后缀的动态文案。
 */
public final class Lang {
    public static final String ZH = "zh";
    private static String code = ZH;
    private static String name = "简体中文";
    private static Map<String, String> exact = Collections.emptyMap();
    private static final List<Rule> rules = new ArrayList<>();
    private static final Comparator<Rule> ORDER = new Comparator<Rule>() {
        @Override public int compare(Rule a, Rule b) {
            return b.prefix.length() - a.prefix.length();
        }
    };

    private static final class Rule {
        final String prefix;
        final String value;
        Rule(String prefix, String value) {
            this.prefix = prefix;
            this.value = value;
        }
    }

    private Lang() {}

    public static File dir(Context c) {
        File d = new File(c.getFilesDir(), "lang");
        if (!d.isDirectory() && !d.mkdirs()) return c.getFilesDir();
        return d;
    }

    public static File packFile(Context c, String cd) {
        return new File(dir(c), cd + ".json");
    }

    public static synchronized void init(Context c) {
        code = Prefs.get("lang_code", ZH);
        name = Prefs.get("lang_name", "简体中文");
        if (!ZH.equals(code) && !packFile(c, code).isFile()) {
            code = ZH;
            name = "简体中文";
            Prefs.set("lang_code", code);
            Prefs.set("lang_name", name);
        }
        load(c);
    }

    public static synchronized void use(Context c, String newCode, String newName) {
        code = newCode == null || newCode.isEmpty() ? ZH : newCode;
        name = newName == null || newName.isEmpty() ? "简体中文" : newName;
        Prefs.set("lang_code", code);
        Prefs.set("lang_name", name);
        load(c);
    }

    private static synchronized void load(Context c) {
        exact = Collections.emptyMap();
        rules.clear();
        if (ZH.equals(code)) return;
        File f = packFile(c, code);
        if (!f.isFile()) return;
        try {
            JSONObject strings = new JSONObject(read(f)).optJSONObject("strings");
            if (strings == null) return;
            Map<String, String> map = new HashMap<>();
            Iterator<String> it = strings.keys();
            while (it.hasNext()) {
                String k = it.next();
                String v = strings.optString(k, "");
                if (k.isEmpty() || v.isEmpty()) continue;
                if (k.endsWith("*")) {
                    String prefix = k.substring(0, k.length() - 1);
                    if (!prefix.isEmpty()) rules.add(new Rule(prefix, v));
                } else {
                    map.put(k, v);
                }
            }
            exact = map;
            Collections.sort(rules, ORDER);
        } catch (Throwable ignored) {
            exact = Collections.emptyMap();
            rules.clear();
        }
    }

    public static boolean installed(Context c) {
        return ZH.equals(code) || packFile(c, code).isFile();
    }

    public static String code() {
        return code;
    }

    public static String name() {
        return name;
    }

    public static String tr(String s) {
        if (s == null || s.isEmpty() || ZH.equals(code) || exact.isEmpty()) return s;
        String hit = exact.get(s);
        if (hit != null) return hit;
        for (int i = 0; i < rules.size(); i++) {
            Rule r = rules.get(i);
            if (s.startsWith(r.prefix)) {
                String tail = s.substring(r.prefix.length());
                String tailHit = exact.get(tail);
                return r.value + (tailHit == null ? tail : tailHit);
            }
        }
        return s;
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

    private static final String[] WEEK = {"周日", "周一", "周二", "周三", "周四", "周五", "周六"};
    private static final String[] WEEK_FULL = {"星期日", "星期一", "星期二", "星期三", "星期四",
            "星期五", "星期六"};
    private static final String[] MONTH = {"1月", "2月", "3月", "4月", "5月", "6月", "7月",
            "8月", "9月", "10月", "11月", "12月"};

    /** 周日为 0。 */
    public static String week(int dow) {
        if (dow < 0 || dow > 6) return "";
        return tr(WEEK[dow]);
    }

    public static String weekFull(int dow) {
        if (dow < 0 || dow > 6) return "";
        return tr(WEEK_FULL[dow]);
    }

    /** month: 1-12。 */
    public static String month(int month) {
        int i = month - 1;
        if (i < 0 || i > 11) return "";
        return tr(MONTH[i]);
    }

    public static AlertDialog.Builder builder(Context c) {
        return new TransBuilder(c);
    }

    static String readText(File f) {
        try {
            return read(f);
        } catch (Throwable e) {
            return null;
        }
    }

    private static String read(File f) throws Exception {
        FileInputStream in = null;
        try {
            in = new FileInputStream(f);
            byte[] buf = new byte[(int) f.length()];
            int off = 0;
            while (off < buf.length) {
                int n = in.read(buf, off, buf.length - off);
                if (n <= 0) break;
                off += n;
            }
            return new String(buf, 0, off, "UTF-8");
        } finally {
            try {
                if (in != null) in.close();
            } catch (Throwable ignored) {
            }
        }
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
