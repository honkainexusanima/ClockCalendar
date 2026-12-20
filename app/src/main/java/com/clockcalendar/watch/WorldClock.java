package com.clockcalendar.watch;

import org.json.JSONArray;
import org.json.JSONObject;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.TimeZone;

/** 世界时钟：内置常用城市时区列表，用户可增删。 */
public final class WorldClock {
    public static final String[][] CATALOG = {
            {"北京", "Asia/Shanghai"},
            {"香港", "Asia/Hong_Kong"},
            {"台北", "Asia/Taipei"},
            {"东京", "Asia/Tokyo"},
            {"首尔", "Asia/Seoul"},
            {"新加坡", "Asia/Singapore"},
            {"曼谷", "Asia/Bangkok"},
            {"新德里", "Asia/Kolkata"},
            {"迪拜", "Asia/Dubai"},
            {"莫斯科", "Europe/Moscow"},
            {"伦敦", "Europe/London"},
            {"巴黎", "Europe/Paris"},
            {"柏林", "Europe/Berlin"},
            {"罗马", "Europe/Rome"},
            {"开罗", "Africa/Cairo"},
            {"约翰内斯堡", "Africa/Johannesburg"},
            {"纽约", "America/New_York"},
            {"芝加哥", "America/Chicago"},
            {"丹佛", "America/Denver"},
            {"洛杉矶", "America/Los_Angeles"},
            {"圣保罗", "America/Sao_Paulo"},
            {"墨西哥城", "America/Mexico_City"},
            {"悉尼", "Australia/Sydney"},
            {"奥克兰", "Pacific/Auckland"},
            {"火奴鲁鲁", "Pacific/Honolulu"},
            {"UTC", "UTC"},
    };

    public static final class Entry {
        public String label = "";
        public String tz = "";

        public Entry() {}

        public Entry(String label, String tz) {
            this.label = label;
            this.tz = tz;
        }

        public JSONObject toJson() {
            JSONObject o = new JSONObject();
            try {
                o.put("label", label);
                o.put("tz", tz);
            } catch (Exception ignored) {
            }
            return o;
        }

        public static Entry from(JSONObject o) {
            Entry e = new Entry();
            if (o == null) return e;
            e.label = o.optString("label", "");
            e.tz = o.optString("tz", "");
            return e;
        }

        public String timeText() {
            try {
                SimpleDateFormat f = new SimpleDateFormat(TimeU.is24() ? "HH:mm" : "h:mm", Locale.US);
                f.setTimeZone(TimeZone.getTimeZone(tz));
                return f.format(new Date());
            } catch (Throwable e) {
                return "--:--";
            }
        }

        /** 与本地日期相比：今天 / 明天 / 昨天。 */
        public String dayTag() {
            try {
                TimeZone zone = TimeZone.getTimeZone(tz);
                Calendar there = Calendar.getInstance(zone);
                Calendar here = Calendar.getInstance();
                int diff = there.get(Calendar.DAY_OF_YEAR) - here.get(Calendar.DAY_OF_YEAR);
                if (there.get(Calendar.YEAR) > here.get(Calendar.YEAR)) diff = 1;
                if (there.get(Calendar.YEAR) < here.get(Calendar.YEAR)) diff = -1;
                if (diff > 0) return Lang.tr("明天");
                if (diff < 0) return Lang.tr("昨天");
                return "";
            } catch (Throwable e) {
                return "";
            }
        }

        public String offsetText() {
            try {
                TimeZone zone = TimeZone.getTimeZone(tz);
                int offset = zone.getOffset(System.currentTimeMillis());
                int local = TimeZone.getDefault().getOffset(System.currentTimeMillis());
                int diff = (offset - local) / 3600000;
                if (diff == 0) return Lang.tr("与本地相同");
                String sign = diff > 0 ? "+" : "";
                return Lang.f("比本地%s%d 小时", sign, diff);
            } catch (Throwable e) {
                return "";
            }
        }
    }

    public static List<Entry> list() {
        List<Entry> out = new ArrayList<>();
        try {
            JSONArray arr = new JSONArray(Prefs.get("world_clocks",
                    "[{\"label\":\"伦敦\",\"tz\":\"Europe/London\"},{\"label\":\"纽约\",\"tz\":\"America/New_York\"},{\"label\":\"东京\",\"tz\":\"Asia/Tokyo\"}]"));
            for (int i = 0; i < arr.length(); i++) out.add(Entry.from(arr.optJSONObject(i)));
        } catch (Exception ignored) {
        }
        return out;
    }

    public static void saveAll(List<Entry> list) {
        JSONArray arr = new JSONArray();
        for (Entry e : list) arr.put(e.toJson());
        Prefs.set("world_clocks", arr.toString());
    }

    public static void add(Entry e) {
        List<Entry> l = list();
        for (Entry x : l) if (x.tz.equals(e.tz)) return;
        l.add(e);
        saveAll(l);
    }

    public static void remove(int index) {
        List<Entry> l = list();
        if (index >= 0 && index < l.size()) {
            l.remove(index);
            saveAll(l);
        }
    }

    public static boolean has(String tz) {
        for (Entry e : list()) if (e.tz.equals(tz)) return true;
        return false;
    }
}
