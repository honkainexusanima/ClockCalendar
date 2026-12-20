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
    }

    public static void stop() {
        if (!running) return;
        accum = elapsed();
        running = false;
    }

    public static void reset() {
        accum = 0;
        startAt = 0;
        running = false;
        LAPS.clear();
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
