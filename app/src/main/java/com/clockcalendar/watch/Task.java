package com.clockcalendar.watch;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

/** 待办事项：标题、到期时间、提醒、完成状态。 */
public class Task {
    public int id;
    public String title = "";
    /** 到期时间点（含时分）。 */
    public long due;
    /** 提前多少分钟提醒，-1 表示不提醒。 */
    public int reminder = 0;
    public String note = "";
    public boolean done;
    public long doneAt;

    public Task() {}

    public static Task create(long dayMs) {
        Task t = new Task();
        t.id = (int) (System.currentTimeMillis() % 1000000) + (int) (Math.random() * 800);
        long now = System.currentTimeMillis();
        long day = TimeU.startOfDay(dayMs);
        int hour = TimeU.sameDay(day, now) ? Math.min(23, TimeU.hour(now) + 1) : 9;
        t.due = TimeU.at(TimeU.year(day), TimeU.month1(day), TimeU.day(day), hour, 0);
        t.reminder = 0;
        return t;
    }

    public String dueText() {
        if (TimeU.sameDay(due, System.currentTimeMillis())) return Lang.tr("今天") + " " + TimeU.hm(App.get(), due);
        return TimeU.dateWeek(App.get(), due) + " " + TimeU.hm(App.get(), due);
    }

    public JSONObject toJson() {
        JSONObject o = new JSONObject();
        try {
            o.put("id", id);
            o.put("title", title == null ? "" : title);
            o.put("due", due);
            o.put("reminder", reminder);
            o.put("note", note == null ? "" : note);
            o.put("done", done);
            o.put("doneAt", doneAt);
        } catch (Exception ignored) {
        }
        return o;
    }

    public static Task from(JSONObject o) {
        Task t = new Task();
        if (o == null) return t;
        t.id = o.optInt("id", 0);
        t.title = o.optString("title", "");
        t.due = o.optLong("due", 0);
        t.reminder = o.optInt("reminder", 0);
        t.note = o.optString("note", "");
        t.done = o.optBoolean("done", false);
        t.doneAt = o.optLong("doneAt", 0);
        return t;
    }

    public static List<Task> all() {
        List<Task> out = new ArrayList<>();
        try {
            JSONArray arr = new JSONArray(Prefs.get("tasks", "[]"));
            for (int i = 0; i < arr.length(); i++) out.add(from(arr.optJSONObject(i)));
        } catch (Exception ignored) {
        }
        Collections.sort(out, new Comparator<Task>() {
            @Override public int compare(Task a, Task b) {
                if (a.done != b.done) return a.done ? 1 : -1;
                return Long.compare(a.due, b.due);
            }
        });
        return out;
    }

    public static void saveAll(List<Task> list) {
        JSONArray arr = new JSONArray();
        for (Task t : list) arr.put(t.toJson());
        Prefs.set("tasks", arr.toString());
    }

    public static Task byId(int id) {
        for (Task t : all()) if (t.id == id) return t;
        return null;
    }

    /** 未完成数量。 */
    public static int pendingCount() {
        int n = 0;
        for (Task t : all()) if (!t.done) n++;
        return n;
    }

    /** 某天到期且未完成的数量。 */
    public static int pendingOn(long dayMs) {
        int n = 0;
        for (Task t : all()) {
            if (t.done) continue;
            if (TimeU.sameDay(t.due, dayMs)) n++;
        }
        return n;
    }

    /** 某天到期的待办（含已完成）。 */
    public static List<Task> onDay(long dayMs) {
        List<Task> out = new ArrayList<>();
        for (Task t : all()) if (TimeU.sameDay(t.due, dayMs)) out.add(t);
        return out;
    }

    /** 逾期未完成数量。 */
    public static int overdueCount() {
        long now = System.currentTimeMillis();
        int n = 0;
        for (Task t : all()) if (!t.done && t.due < now) n++;
        return n;
    }

    public void save() {
        List<Task> list = all();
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
        schedule();
    }

    public void setDone(boolean value) {
        done = value;
        doneAt = value ? System.currentTimeMillis() : 0;
        save();
    }

    public void delete() {
        List<Task> list = all();
        for (int i = list.size() - 1; i >= 0; i--) {
            if (list.get(i).id == id) list.remove(i);
        }
        saveAll(list);
        cancel();
    }

    private void schedule() {
        try {
            if (done || reminder < 0) {
                AlarmScheduler.cancelTask(App.get(), id);
                return;
            }
            long fire = due - reminder * 60000L;
            if (fire <= System.currentTimeMillis()) {
                // 到期时间已过或提醒点已过：未完成且到期在未来的，到点提醒；否则不排。
                fire = due;
            }
            if (fire > System.currentTimeMillis()) {
                AlarmScheduler.scheduleTask(App.get(), id, fire);
            } else {
                AlarmScheduler.cancelTask(App.get(), id);
            }
        } catch (Throwable ignored) {
        }
    }

    private void cancel() {
        try {
            AlarmScheduler.cancelTask(App.get(), id);
        } catch (Throwable ignored) {
        }
    }

    /** 开机或升级后重建全部待办提醒。 */
    public static void ensureAll(android.content.Context c) {
        for (Task t : all()) {
            if (t.done || t.reminder < 0) continue;
            long fire = t.due - t.reminder * 60000L;
            if (fire <= System.currentTimeMillis()) fire = t.due;
            if (fire > System.currentTimeMillis()) {
                try {
                    AlarmScheduler.scheduleTask(c, t.id, fire);
                } catch (Throwable ignored) {
                }
            }
        }
    }
}
