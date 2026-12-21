package com.clockcalendar.watch;

/** 秒表状态（进程内保留，切页不丢）。 */
public final class Stopwatch {
    private static long accum;
    private static long startAt;
    private static boolean running;
    private static final java.util.List<Long> LAPS = new java.util.ArrayList<>();

    private Stopwatch() {}

    public static long elapsed() {
        return accum + (running ? System.currentTimeMillis() - startAt : 0);
    }

    public static boolean running() {
        return running;
    }

    public static void start() {
        if (running) return;
        startAt = System.currentTimeMillis();
        running = true;
        save();
    }

    public static void stop() {
        if (!running) return;
        accum = elapsed();
        running = false;
        save();
    }

    public static void reset() {
        accum = 0;
        startAt = 0;
        running = false;
        LAPS.clear();
        save();
    }

    /** 退出应用后继续计时：状态写进偏好，重启时按开始时刻恢复。 */
    private static void save() {
        Prefs.setLong("sw_accum", accum);
        Prefs.setLong("sw_start", startAt);
        Prefs.setBool("sw_run", running);
    }

    public static void restore() {
        accum = Prefs.getLong("sw_accum", 0);
        startAt = Prefs.getLong("sw_start", 0);
        running = Prefs.getBool("sw_run", false);
        if (running && (startAt <= 0 || startAt > System.currentTimeMillis())) {
            running = false;
            accum = Math.max(0, accum);
        }
    }

    public static void lap() {
        long now = elapsed();
        long prev = LAPS.isEmpty() ? 0 : LAPS.get(LAPS.size() - 1);
        LAPS.add(now);
        lastLap = now - prev;
    }

    private static long lastLap;

    public static long lastLap() {
        return lastLap;
    }

    public static java.util.List<Long> laps() {
        return LAPS;
    }
}
