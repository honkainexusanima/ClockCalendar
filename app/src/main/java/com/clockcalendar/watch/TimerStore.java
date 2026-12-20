package com.clockcalendar.watch;

import android.content.Context;
import android.content.Intent;
import android.os.Build;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

/** 多计时器：最多 4 个并行，状态存 Prefs，退出应用或重启也能恢复。 */
public final class TimerStore {
    public static final int MAX = 4;
    private static final String KEY = "timers_v2";
    private TimerStore() {}

    /** 单个计时器。 */
    public static class T {
        public int id;
        public long total;
        /** 结束时间点，0 表示已暂停。 */
        public long end;
        /** 暂停时剩余毫秒。 */
        public long paused;
        public String label = "";

        public boolean running() { return end > System.currentTimeMillis(); }

        public boolean paused() { return end == 0 && paused > 0; }

        public boolean active() { return running() || paused(); }

        public long remaining() {
            if (end > 0) return Math.max(0, end - System.currentTimeMillis());
            return Math.max(0, paused);
        }
    }

    public static List<T> list() {
        List<T> out = new ArrayList<>();
        try {
            JSONArray arr = new JSONArray(Prefs.get(KEY, "[]"));
            for (int i = 0; i < arr.length(); i++) {
                JSONObject o = arr.optJSONObject(i);
                if (o == null) continue;
                T t = new T();
                t.id = o.optInt("id", 0);
                t.total = o.optLong("total", 0);
                t.end = o.optLong("end", 0);
                t.paused = o.optLong("paused", 0);
                t.label = o.optString("label", "");
                if (t.active()) out.add(t);
            }
        } catch (Exception ignored) {
        }
        Collections.sort(out, new Comparator<T>() {
            @Override public int compare(T a, T b) { return a.id - b.id; }
        });
        return out;
    }

    private static void save(List<T> list) {
        JSONArray arr = new JSONArray();
        for (T t : list) {
            JSONObject o = new JSONObject();
            try {
                o.put("id", t.id);
                o.put("total", t.total);
                o.put("end", t.end);
                o.put("paused", t.paused);
                o.put("label", t.label == null ? "" : t.label);
            } catch (Exception ignored) {
            }
            arr.put(o);
        }
        Prefs.set(KEY, arr.toString());
    }

    public static T byId(int id) {
        for (T t : list()) if (t.id == id) return t;
        return null;
    }

    public static int activeCount() {
        return list().size();
    }

    public static boolean active() {
        return !list().isEmpty();
    }

    public static long earliestEnd() {
        long best = 0;
        for (T t : list()) {
            if (t.end > 0 && (best == 0 || t.end < best)) best = t.end;
        }
        return best;
    }

    /** 新建计时器，返回其 id；已满 4 个返回 -1。 */
    public static int start(Context c, long ms, String label) {
        List<T> list = list();
        if (list.size() >= MAX) return -1;
        int id = 1;
        for (T t : list) if (t.id >= id) id = t.id + 1;
        T t = new T();
        t.id = id;
        t.total = ms;
        t.end = System.currentTimeMillis() + ms;
        t.label = label == null ? "" : label;
        list.add(t);
        save(list);
        AlarmScheduler.scheduleTimer(c, t.id, t.end);
        startService(c);
        return id;
    }

    public static void pause(Context c, int id) {
        List<T> list = list();
        for (T t : list) {
            if (t.id != id || !t.running()) continue;
            t.paused = t.remaining();
            t.end = 0;
        }
        save(list);
        AlarmScheduler.cancelTimer(c, id);
        if (earliestEnd() == 0) stopService(c);
    }

    public static void resume(Context c, int id) {
        List<T> list = list();
        long end = 0;
        for (T t : list) {
            if (t.id != id || !t.paused()) continue;
            t.end = System.currentTimeMillis() + Math.max(1000L, t.paused);
            t.paused = 0;
            end = t.end;
        }
        save(list);
        if (end > 0) {
            AlarmScheduler.scheduleTimer(c, id, end);
            startService(c);
        }
    }

    /** 运行中加时。 */
    public static void extend(Context c, int id, long ms) {
        List<T> list = list();
        long end = 0;
        for (T t : list) {
            if (t.id != id) continue;
            if (t.running()) {
                t.end = t.end + ms;
                t.total = Math.max(ms, t.total + ms);
                end = t.end;
            } else if (t.paused()) {
                t.paused = Math.max(1000L, t.paused + ms);
                t.total = Math.max(ms, t.total + ms);
            }
        }
        save(list);
        if (end > 0) AlarmScheduler.scheduleTimer(c, id, end);
    }

    public static void cancel(Context c, int id) {
        List<T> list = list();
        for (int i = list.size() - 1; i >= 0; i--) {
            if (list.get(i).id == id) list.remove(i);
        }
        save(list);
        AlarmScheduler.cancelTimer(c, id);
        if (list.isEmpty()) stopService(c);
    }

    /** 到点后移除该计时器（响铃由 AlarmReceiver 负责）。 */
    public static void finish(int id) {
        List<T> list = list();
        for (int i = list.size() - 1; i >= 0; i--) {
            if (list.get(i).id == id) list.remove(i);
        }
        save(list);
        if (list.isEmpty()) {
            try {
                Context c = App.get();
                if (c != null) c.stopService(new Intent(c, TimerService.class));
            } catch (Throwable ignored) {
            }
        }
    }

    public static void cancelAll(Context c) {
        for (T t : list()) AlarmScheduler.cancelTimer(c, t.id);
        save(new ArrayList<T>());
        stopService(c);
    }

    private static void startService(Context c) {
        try {
            Intent i = new Intent(c, TimerService.class);
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                c.startForegroundService(i);
            } else {
                c.startService(i);
            }
        } catch (Throwable ignored) {
        }
    }

    private static void stopService(Context c) {
        try {
            c.stopService(new Intent(c, TimerService.class));
        } catch (Throwable ignored) {
        }
    }
}
