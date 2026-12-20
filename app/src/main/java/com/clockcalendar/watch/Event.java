package com.clockcalendar.watch;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

/** 日程数据：本地日程与系统日历（只读）共用一套结构。 */
public class Event {
    public int id;
    public String title = "";
    public long start;
    public long end;
    public boolean allDay;
    /** 0 不重复 / 1 每天 / 2 每周 / 3 每月 / 4 每年 */
    public int repeat;
    /** 提前多少分钟提醒，-1 表示不提醒。 */
    public int reminder = 10;
    public String note = "";
    /** 地点。 */
    public String location = "";
    /** 来自系统日历的事件只读。 */
    public boolean system;
    /** 是否同时写入系统日历。 */
    public boolean writeSystem;
    /** 写入系统日历后返回的事件 id，用于更新/删除。 */
    public long sysId;
    /** 颜色索引 0 默认 / 1 蓝 / 2 绿 / 3 橙 / 4 红 / 5 紫。 */
    public int color;
    /** 写入的系统日历 id，0 表示默认日历。 */
    public long calendarId;

    public Event() {}

    public static Event create(long start) {
        Event e = new Event();
        e.id = (int) (System.currentTimeMillis() % 1000000) + (int) (Math.random() * 1000);
        e.start = start;
        e.end = start + 30 * 60000L;
        return e;
    }

    public String timeText() {
        if (allDay) return Lang.tr("全天");
        if (end > start) {
            return TimeU.hm(App.get(), start) + " – " + TimeU.hm(App.get(), end);
        }
        return TimeU.hm(App.get(), start);
    }

    /** 颜色索引对应的色值。 */
    public int colorValue() {
        switch (color) {
            case 1: return 0xFF4EA1FF;
            case 2: return 0xFF3ECF8E;
            case 3: return 0xFFF3A44B;
            case 4: return 0xFFFF6B6B;
            case 5: return 0xFF9B86FF;
            default: return 0xFFF3C56B;
        }
    }

    public String subText() {
        StringBuilder sb = new StringBuilder(timeText());
        if (location != null && !location.isEmpty()) sb.append(" · ").append(location);
        if (repeat != 0) sb.append(" · ").append(TimeU.repeatLabel(repeat));
        if (system) sb.append(" · ").append(Lang.tr("系统日历"));
        return sb.toString();
    }

    public JSONObject toJson() {
        JSONObject o = new JSONObject();
        try {
            o.put("id", id);
            o.put("title", title == null ? "" : title);
            o.put("start", start);
            o.put("end", end);
            o.put("allDay", allDay);
            o.put("repeat", repeat);
            o.put("reminder", reminder);
            o.put("note", note == null ? "" : note);
            o.put("location", location == null ? "" : location);
            o.put("writeSystem", writeSystem);
            o.put("sysId", sysId);
            o.put("color", color);
            o.put("calendarId", calendarId);
        } catch (Exception ignored) {
        }
        return o;
    }

    public static Event from(JSONObject o) {
        Event e = new Event();
        if (o == null) return e;
        e.id = o.optInt("id", 0);
        e.title = o.optString("title", "");
        e.start = o.optLong("start", 0);
        e.end = o.optLong("end", e.start + 1800000L);
        e.allDay = o.optBoolean("allDay", false);
        e.repeat = o.optInt("repeat", 0);
        e.reminder = o.optInt("reminder", 10);
        e.note = o.optString("note", "");
        e.location = o.optString("location", "");
        e.writeSystem = o.optBoolean("writeSystem", false);
        e.sysId = o.optLong("sysId", 0);
        e.color = o.optInt("color", 0);
        e.calendarId = o.optLong("calendarId", 0);
        return e;
    }

    // ------------------ 存储 ------------------

    public static List<Event> all() {
        List<Event> out = new ArrayList<>();
        try {
            JSONArray arr = new JSONArray(Prefs.get("events", "[]"));
            for (int i = 0; i < arr.length(); i++) out.add(from(arr.optJSONObject(i)));
        } catch (Exception ignored) {
        }
        Collections.sort(out, new Comparator<Event>() {
            @Override public int compare(Event a, Event b) {
                return Long.compare(a.start, b.start);
            }
        });
        return out;
    }

    public static void saveAll(List<Event> list) {
        JSONArray arr = new JSONArray();
        for (Event e : list) arr.put(e.toJson());
        Prefs.set("events", arr.toString());
    }

    public static Event byId(int id) {
        for (Event e : all()) if (e.id == id) return e;
        return null;
    }

    public void save() {
        // 勾选了“写入系统日历”时同步到系统日历，拿到 id 后一起落盘。
        if (writeSystem && !system && sysId <= 0) {
            long sid = SystemCalendar.write(App.get(), this);
            if (sid > 0) sysId = sid;
        }
        List<Event> list = all();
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
        EventScheduler.reschedule(App.get(), this);
    }

    public void delete() {
        List<Event> list = all();
        for (int i = list.size() - 1; i >= 0; i--) {
            if (list.get(i).id == id) list.remove(i);
        }
        saveAll(list);
        EventScheduler.cancel(App.get(), this);
        if (!system && sysId > 0) SystemCalendar.remove(App.get(), this);
    }

    /** 某一天（含重复规则）的所有日程。 */
    public static List<Event> onDay(long dayMs) {
        List<Event> out = new ArrayList<>();
        for (Event e : all()) {
            if (occursOn(e, dayMs)) out.add(e);
        }
        Collections.sort(out, new Comparator<Event>() {
            @Override public int compare(Event a, Event b) {
                if (a.allDay != b.allDay) return a.allDay ? -1 : 1;
                return Long.compare(a.start, b.start);
            }
        });
        return out;
    }

    public static boolean occursOn(Event e, long dayMs) {
        long target = TimeU.startOfDay(dayMs);
        long base = TimeU.startOfDay(e.start);
        if (target == base) return true;
        if (target < base) return false;
        switch (e.repeat) {
            case 1:
                return true;
            case 2:
                return TimeU.dow(target) == TimeU.dow(base);
            case 3:
                return TimeU.day(target) == TimeU.day(base);
            case 4:
                return TimeU.day(target) == TimeU.day(base)
                        && TimeU.month1(target) == TimeU.month1(base);
            default:
                return false;
        }
    }

    /** 某天展示用：把重复日程的开始时间平移到当天。 */
    public long occurrenceStart(long dayMs) {
        if (!allDay) {
            return TimeU.at(TimeU.year(dayMs), TimeU.month1(dayMs), TimeU.day(dayMs),
                    TimeU.hour(start), TimeU.minute(start));
        }
        return TimeU.startOfDay(dayMs);
    }
}
