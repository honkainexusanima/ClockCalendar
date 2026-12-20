package com.clockcalendar.watch;

import android.content.Context;
import android.content.SharedPreferences;

/** 轻量本地存储：设置项、闹钟、日程、世界时钟都落在同一个 SharedPreferences。 */
public final class Prefs {
    private static final String NAME = "clock_calendar";
    private static SharedPreferences sp;

    public static void init(Context c) {
        if (sp == null) sp = c.getApplicationContext().getSharedPreferences(NAME, Context.MODE_PRIVATE);
    }

    public static String get(String k, String def) {
        return sp.getString(k, def);
    }

    public static void set(String k, String v) {
        sp.edit().putString(k, v).apply();
    }

    public static boolean getBool(String k, boolean def) {
        return sp.getBoolean(k, def);
    }

    public static void setBool(String k, boolean v) {
        sp.edit().putBoolean(k, v).apply();
    }

    public static int getInt(String k, int def) {
        return sp.getInt(k, def);
    }

    public static void setInt(String k, int v) {
        sp.edit().putInt(k, v).apply();
    }

    public static long getLong(String k, long def) {
        return sp.getLong(k, def);
    }

    public static void setLong(String k, long v) {
        sp.edit().putLong(k, v).apply();
    }

    public static void remove(String k) {
        sp.edit().remove(k).apply();
    }
}
