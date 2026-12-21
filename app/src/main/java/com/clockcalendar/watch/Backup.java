package com.clockcalendar.watch;

import android.content.Context;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

/** 数据备份：闹钟、日程、待办与常用设置导出为一份 JSON，可再导入恢复。 */
final class Backup {

    private Backup() {}

    static JSONObject snapshot() {
        JSONObject o = new JSONObject();
        try {
            o.put("app", "ClockCalendar");
            o.put("format", 1);
            o.put("exported", System.currentTimeMillis());

            JSONArray alarms = new JSONArray();
            for (Alarm a : Alarm.all()) alarms.put(a.toJson());
            o.put("alarms", alarms);

            JSONArray events = new JSONArray();
            for (Event e : Event.all()) events.put(e.toJson());
            o.put("events", events);

            JSONArray tasks = new JSONArray();
            for (Task t : Task.all()) tasks.put(t.toJson());
            o.put("tasks", tasks);

            JSONObject p = new JSONObject();
            p.put("theme", Prefs.get("theme", "dark"));
            p.put("night_mode", Prefs.get("night_mode", "off"));
            p.put("time24", Prefs.getBool("time24", true));
            p.put("week_start", Prefs.getInt("week_start", 0));
            p.put("clock_style", Prefs.get("clock_style", "dial"));
            p.put("show_seconds", Prefs.getBool("show_seconds", true));
            p.put("font_scale", Prefs.get("font_scale", "1.0"));
            o.put("prefs", p);
        } catch (Throwable ignored) {
        }
        return o;
    }

    /** 返回导入的条目数，失败抛异常。 */
    static String restore(Context c, String body) throws Exception {
        JSONObject o = new JSONObject(body);
        if (!"ClockCalendar".equals(o.optString("app", ""))) {
            throw new RuntimeException("备份文件格式不符");
        }
        List<Alarm> alarms = new ArrayList<>();
        JSONArray ja = o.optJSONArray("alarms");
        if (ja != null) {
            for (int i = 0; i < ja.length(); i++) {
                JSONObject j = ja.optJSONObject(i);
                if (j != null) alarms.add(Alarm.from(j));
            }
        }
        List<Event> events = new ArrayList<>();
        JSONArray je = o.optJSONArray("events");
        if (je != null) {
            for (int i = 0; i < je.length(); i++) {
                JSONObject j = je.optJSONObject(i);
                if (j != null) events.add(Event.from(j));
            }
        }
        List<Task> tasks = new ArrayList<>();
        JSONArray jt = o.optJSONArray("tasks");
        if (jt != null) {
            for (int i = 0; i < jt.length(); i++) {
                JSONObject j = jt.optJSONObject(i);
                if (j != null) tasks.add(Task.from(j));
            }
        }
        Alarm.saveAll(alarms);
        Event.saveAll(events);
        Task.saveAll(tasks);

        JSONObject p = o.optJSONObject("prefs");
        if (p != null) {
            if (p.has("theme")) Prefs.set("theme", p.optString("theme", "dark"));
            if (p.has("night_mode")) Prefs.set("night_mode", p.optString("night_mode", "off"));
            if (p.has("time24")) Prefs.setBool("time24", p.optBoolean("time24", true));
            if (p.has("week_start")) Prefs.setInt("week_start", p.optInt("week_start", 0));
            if (p.has("clock_style")) Prefs.set("clock_style", p.optString("clock_style", "dial"));
            if (p.has("show_seconds")) Prefs.setBool("show_seconds", p.optBoolean("show_seconds", true));
            if (p.has("font_scale")) Prefs.set("font_scale", p.optString("font_scale", "1.0"));
        }

        AlarmScheduler.ensureAll(c);
        Task.ensureAll(c);
        Ui.resetMetrics();
        return alarms.size() + "/" + events.size() + "/" + tasks.size();
    }
}
