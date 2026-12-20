package com.clockcalendar.watch;

import android.content.Context;
import android.content.Intent;
import android.os.Build;

/** 计时器状态：目标时间点存在 Prefs 里，退出应用或重启也能恢复。 */
public final class TimerStore {
    private TimerStore() {}

    public static String label() {
        return Prefs.get("timer_label", "");
    }

    public static long endAt() {
        return Prefs.getLong("timer_end", 0);
    }

    public static long pausedMs() {
        return Prefs.getLong("timer_paused", 0);
    }

    public static long total() {
        return Prefs.getLong("timer_total", 0);
    }

    public static boolean running() {
        return endAt() > System.currentTimeMillis();
    }

    public static boolean paused() {
        return !running() && pausedMs() > 0;
    }

    public static boolean active() {
        return running() || paused();
    }

    public static long remaining() {
        long e = endAt();
        if (e > 0) return Math.max(0, e - System.currentTimeMillis());
        return pausedMs();
    }

    public static void start(Context c, long ms, String label) {
        Prefs.setLong("timer_end", System.currentTimeMillis() + ms);
        Prefs.setLong("timer_total", ms);
        Prefs.setLong("timer_paused", 0);
        Prefs.set("timer_label", label == null ? "" : label);
        AlarmScheduler.scheduleTimer(c, endAt());
        startService(c);
    }

    public static void pause(Context c) {
        long rem = remaining();
        Prefs.setLong("timer_paused", rem);
        Prefs.setLong("timer_end", 0);
        AlarmScheduler.cancelTimer(c);
        stopService(c);
    }

    public static void resume(Context c) {
        long rem = pausedMs();
        if (rem <= 0) return;
        Prefs.setLong("timer_end", System.currentTimeMillis() + rem);
        Prefs.setLong("timer_paused", 0);
        AlarmScheduler.scheduleTimer(c, endAt());
        startService(c);
    }

    /** 运行中加时。 */
    public static void extend(Context c, long ms) {
        if (!running()) return;
        long e = endAt() + ms;
        Prefs.setLong("timer_end", e);
        Prefs.setLong("timer_total", Math.max(ms, total() + ms));
        AlarmScheduler.scheduleTimer(c, e);
    }

    public static void reset(Context c) {
        Prefs.setLong("timer_end", 0);
        Prefs.setLong("timer_paused", 0);
        Prefs.setLong("timer_total", 0);
        AlarmScheduler.cancelTimer(c);
        stopService(c);
    }

    /** 到点后清空状态（响铃由 AlarmReceiver 负责）。 */
    public static void finish() {
        Prefs.setLong("timer_end", 0);
        Prefs.setLong("timer_paused", 0);
        Prefs.setLong("timer_total", 0);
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
