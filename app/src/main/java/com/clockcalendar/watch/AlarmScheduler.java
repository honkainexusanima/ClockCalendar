package com.clockcalendar.watch;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.os.Build;

/** 闹钟排程：精确闹钟 + 状态栏下一个闹钟。 */
public final class AlarmScheduler {
    public static final String ACTION_FIRE = "com.clockcalendar.action.ALARM";
    public static final String ACTION_EVENT = "com.clockcalendar.action.EVENT";
    public static final String ACTION_TIMER = "com.clockcalendar.action.TIMER";
    public static final String ACTION_SNOOZE = "com.clockcalendar.action.SNOOZE";
    public static final String ACTION_ALARM = ACTION_FIRE;

    private AlarmScheduler() {}

    private static AlarmManager am(Context c) {
        return (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
    }

    private static PendingIntent alarmIntent(Context c, int id, String action) {
        Intent i = new Intent(c, AlarmReceiver.class);
        i.setAction(action);
        i.putExtra("id", id);
        int f = PendingIntent.FLAG_UPDATE_CURRENT;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) f |= PendingIntent.FLAG_IMMUTABLE;
        return PendingIntent.getBroadcast(c, id, i, f);
    }

    public static boolean canExact(Context c) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return true;
        AlarmManager a = am(c);
        return a != null && a.canScheduleExactAlarms();
    }

    private static void setExact(Context c, long trigger, PendingIntent pi) {
        AlarmManager a = am(c);
        if (a == null) return;
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !a.canScheduleExactAlarms()) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                    a.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, trigger, pi);
                } else {
                    a.set(AlarmManager.RTC_WAKEUP, trigger, pi);
                }
                return;
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                a.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, trigger, pi);
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.KITKAT) {
                a.setExact(AlarmManager.RTC_WAKEUP, trigger, pi);
            } else {
                a.set(AlarmManager.RTC_WAKEUP, trigger, pi);
            }
        } catch (Throwable e) {
            try {
                a.set(AlarmManager.RTC_WAKEUP, trigger, pi);
            } catch (Throwable ignored) {
            }
        }
    }

    public static void reschedule(Context c, Alarm a) {
        cancel(c, a);
        if (a == null || !a.enabled) return;
        long now = System.currentTimeMillis();
        long t = a.nextTrigger(now);
        if (t <= 0) return;
        PendingIntent pi = alarmIntent(c, a.id, ACTION_FIRE);
        AlarmManager am = am(c);
        if (am == null) return;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP && canExact(c)) {
            Intent show = new Intent(c, MainActivity.class);
            PendingIntent showPi = Notify.activity(c, MainActivity.class, 9000 + (a.id % 900), show, 0);
            AlarmManager.AlarmClockInfo info = new AlarmManager.AlarmClockInfo(t, showPi);
            try {
                am.setAlarmClock(info, pi);
                return;
            } catch (Throwable ignored) {
            }
        }
        setExact(c, t, pi);
    }

    public static void cancel(Context c, Alarm a) {
        if (a == null) return;
        AlarmManager am = am(c);
        if (am == null) return;
        try {
            am.cancel(alarmIntent(c, a.id, ACTION_FIRE));
        } catch (Throwable ignored) {
        }
    }

    /** 稍后提醒：临时安排一次。 */
    public static void snooze(Context c, Alarm a, int minutes) {
        if (a == null) return;
        Intent i = new Intent(c, AlarmReceiver.class);
        i.setAction(ACTION_SNOOZE);
        i.putExtra("id", a.id);
        int f = PendingIntent.FLAG_UPDATE_CURRENT;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) f |= PendingIntent.FLAG_IMMUTABLE;
        PendingIntent pi = PendingIntent.getBroadcast(c, a.id, i, f);
        setExact(c, System.currentTimeMillis() + Math.max(1, minutes) * 60000L, pi);
    }

    public static void cancelSnooze(Context c, Alarm a) {
        if (a == null) return;
        Intent i = new Intent(c, AlarmReceiver.class);
        i.setAction(ACTION_SNOOZE);
        i.putExtra("id", a.id);
        int f = PendingIntent.FLAG_UPDATE_CURRENT;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) f |= PendingIntent.FLAG_IMMUTABLE;
        AlarmManager am = am(c);
        if (am != null) am.cancel(PendingIntent.getBroadcast(c, a.id, i, f));
    }

    /** 某个计时器的结束闹钟（多计时器并行，requestCode 按 id 区分）。 */
    public static void scheduleTimer(Context c, int id, long triggerAt) {
        Intent i = new Intent(c, AlarmReceiver.class);
        i.setAction(ACTION_TIMER);
        i.putExtra("id", id);
        int f = PendingIntent.FLAG_UPDATE_CURRENT;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) f |= PendingIntent.FLAG_IMMUTABLE;
        PendingIntent pi = PendingIntent.getBroadcast(c, 70000 + (id % 1000), i, f);
        setExact(c, triggerAt, pi);
    }

    public static void cancelTimer(Context c, int id) {
        Intent i = new Intent(c, AlarmReceiver.class);
        i.setAction(ACTION_TIMER);
        i.putExtra("id", id);
        int f = PendingIntent.FLAG_UPDATE_CURRENT;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) f |= PendingIntent.FLAG_IMMUTABLE;
        AlarmManager a = am(c);
        if (a != null) a.cancel(PendingIntent.getBroadcast(c, 70000 + (id % 1000), i, f));
    }

    public static final String ACTION_TASK = "com.clockcalendar.action.TASK";

    /** 待办提醒。 */
    public static void scheduleTask(Context c, int id, long triggerAt) {
        Intent i = new Intent(c, AlarmReceiver.class);
        i.setAction(ACTION_TASK);
        i.putExtra("id", id);
        int f = PendingIntent.FLAG_UPDATE_CURRENT;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) f |= PendingIntent.FLAG_IMMUTABLE;
        PendingIntent pi = PendingIntent.getBroadcast(c, 60000 + (id % 9000), i, f);
        setExact(c, triggerAt, pi);
    }

    public static void cancelTask(Context c, int id) {
        Intent i = new Intent(c, AlarmReceiver.class);
        i.setAction(ACTION_TASK);
        i.putExtra("id", id);
        int f = PendingIntent.FLAG_UPDATE_CURRENT;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) f |= PendingIntent.FLAG_IMMUTABLE;
        AlarmManager a = am(c);
        if (a != null) a.cancel(PendingIntent.getBroadcast(c, 60000 + (id % 9000), i, f));
    }

    /** 开机、改时间后重建全部闹钟。 */
    public static void ensureAll(Context c) {
        for (Alarm a : Alarm.all()) {
            try {
                reschedule(c, a);
            } catch (Throwable ignored) {
            }
        }
    }

    /** 最近一个待响的闹钟时间，没有则返回 -1。 */
    public static long nextTrigger() {
        long now = System.currentTimeMillis();
        long best = -1;
        for (Alarm a : Alarm.all()) {
            if (!a.enabled) continue;
            long t = a.nextTrigger(now);
            if (t > 0 && (best < 0 || t < best)) best = t;
        }
        return best;
    }
}
