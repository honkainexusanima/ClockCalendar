package com.clockcalendar.watch;

import android.app.Activity;
import android.content.Context;
import android.graphics.Typeface;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewTreeObserver;
import android.widget.TextView;

import java.io.File;
import java.util.Map;
import java.util.WeakHashMap;

/** 字体：系统/衬线/等宽三种内置，另可导入手机里的 TTF/OTF 字体文件。 */
public final class FontManager {
    private static final Object HOOK = new Object();
    private static Typeface cached;
    private static String cachedPath = "";
    private static boolean applying;
    private static final Map<TextView, String> APPLIED = new WeakHashMap<>();

    private FontManager() {}

    public static String customPath() {
        return Prefs.get("font_path", "");
    }

    public static String customName() {
        String n = Prefs.get("font_name", "");
        return n.isEmpty() ? "" : n;
    }

    public static String family() {
        String f = Prefs.get("font_family", "system");
        if ("custom".equals(f) && typeface() == null) return "system";
        return f;
    }

    public static File fontDir(Context c) {
        File d = new File(c.getFilesDir(), "fonts");
        if (!d.isDirectory() && !d.mkdirs()) return c.getFilesDir();
        return d;
    }

    /** 当前生效字体；系统默认返回 null。 */
    public static Typeface typeface() {
        String fam = Prefs.get("font_family", "system");
        if ("serif".equals(fam)) return Typeface.SERIF;
        if ("mono".equals(fam)) return Typeface.create("monospace", Typeface.NORMAL);
        if (!"custom".equals(fam)) return null;
        String p = customPath();
        if (p.isEmpty()) return null;
        if (cached != null && p.equals(cachedPath)) return cached;
        try {
            File f = new File(p);
            if (!f.isFile()) return null;
            cached = Typeface.createFromFile(f);
            cachedPath = p;
            return cached;
        } catch (Throwable e) {
            return null;
        }
    }

    public static void clearCache() {
        cached = null;
        cachedPath = "";
        APPLIED.clear();
    }

    public static void apply(TextView tv) {
        if (tv == null) return;
        Typeface base = typeface();
        if (base == null) return;
        Typeface old = tv.getTypeface();
        int style = old == null ? Typeface.NORMAL : old.getStyle();
        String key = family() + "#" + customPath() + "#" + style;
        if (key.equals(APPLIED.get(tv))) return;
        APPLIED.put(tv, key);
        try {
            tv.setTypeface(base, style);
        } catch (Throwable ignored) {
        }
    }

    public static void apply(View root) {
        if (root == null || applying) return;
        applying = true;
        try {
            walk(root);
        } catch (Throwable ignored) {
        } finally {
            applying = false;
        }
    }

    private static void walk(View v) {
        if (v == null) return;
        if (v instanceof TextView) apply((TextView) v);
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) walk(g.getChildAt(i));
        }
    }

    public static void attach(Activity a) {
        if (a == null) return;
        View decor = a.getWindow() == null ? null : a.getWindow().getDecorView();
        if (decor == null) return;
        apply(decor);
        if (HOOK.equals(decor.getTag())) return;
        decor.setTag(HOOK);
        decor.getViewTreeObserver().addOnGlobalLayoutListener(new ViewTreeObserver.OnGlobalLayoutListener() {
            @Override public void onGlobalLayout() {
                apply(decor);
            }
        });
    }
}
