package com.clockcalendar.watch;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

/** 闹钟数据与持久化。 */
public class Alarm {
    public int id;
    public int hour = 7;
    public int minute = 30;
    /** bit0 周日 … bit6 周六；0 表示只响一次。 */
    public int mask;
    public String label = "";
    public boolean enabled = true;
    public boolean vibrate = true;
    public boolean sound = true;
    public int snooze = 5;

    public Alarm() {}

    public static Alarm create() {
        Alarm a = new Alarm();
        a.id = (int) (System.currentTimeMillis() % 1000000) + (int) (Math.random() * 1000);
        return a;
    }

    public String timeText() {
        return TimeU.hm(App.get(), hour, minute);
    }

    public String subText() {
        String days = TimeU.daysLabel(mask);
        return label == null || label.isEmpty() ? days : days + " · " + label;
    }

    public JSONObject toJson() {
        JSONObject o = new JSONObject();
        try {
            o.put("id", id);
            o.put("h", hour);
            o.put("m", minute);
            o.put("mask", mask);
            o.put("label", label == null ? "" : label);
            o.put("enabled", enabled);
            o.put("vibrate", vibrate);
            o.put("sound", sound);
            o.put("snooze", snooze);
        } catch (Exception ignored) {
        }
        return o;
    }

    public static Alarm from(JSONObject o) {
        Alarm a = new Alarm();
        if (o == null) return a;
        a.id = o.optInt("id", 0);
        a.hour = o.optInt("h", 7);
        a.minute = o.optInt("m", 30);
        a.mask = o.optInt("mask", 0);
        a.label = o.optString("label", "");
        a.enabled = o.optBoolean("enabled", true);
        a.vibrate = o.optBoolean("vibrate", true);
        a.sound = o.optBoolean("sound", true);
        a.snooze = o.optInt("snooze", 5);
        return a;
    }

    // ------------------ 存储 ------------------

    public static List<Alarm> all() {
        List<Alarm> out = new ArrayList<>();
        try {
            JSONArray arr = new JSONArray(Prefs.get("alarms", "[]"));
            for (int i = 0; i < arr.length(); i++) out.add(from(arr.optJSONObject(i)));
        } catch (Exception ignored) {
        }
        Collections.sort(out, new Comparator<Alarm>() {
            @Override public int compare(Alarm a, Alarm b) {
                if (a.hour != b.hour) return a.hour - b.hour;
                return a.minute - b.minute;
            }
        });
        return out;
    }

    public static void saveAll(List<Alarm> list) {
        JSONArray arr = new JSONArray();
        for (Alarm a : list) arr.put(a.toJson());
        Prefs.set("alarms", arr.toString());
    }

    public static Alarm byId(int id) {
        for (Alarm a : all()) if (a.id == id) return a;
        return null;
    }

    /** 保存一个闹钟（按 id 覆盖或新增），并重排下一次响铃。 */
    public void save() {
        List<Alarm> list = all();
        boolean found = false;
        for (int i = 0; i < list.size(); i++) {
            if (list.get(i).id == id) {
                list.set(i, this);
                found = true;
                break;
            }
        }
        if (!found) list.add(this);
        saveAll(list);
        AlarmScheduler.reschedule(App.get(), this);
    }

    public void delete() {
        List<Alarm> list = all();
        for (int i = list.size() - 1; i >= 0; i--) {
            if (list.get(i).id == id) list.remove(i);
        }
        saveAll(list);
        AlarmScheduler.cancel(App.get(), this);
    }

    public boolean hasRepeat() {
        return mask != 0;
    }
}
