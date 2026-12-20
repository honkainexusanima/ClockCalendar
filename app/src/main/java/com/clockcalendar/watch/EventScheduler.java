package com.clockcalendar.watch;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.os.Build;

/** 日程提醒排程：按重复规则计算下一次提醒时间。 */
public final class EventScheduler {
    private EventScheduler() {}

    private static PendingIntent intent(Context c, int id) {
        Intent i = new Intent(c, AlarmReceiver.class);
        i.setAction(AlarmScheduler.ACTION_EVENT);
        i.putExtra("id", id);
        int f = PendingIntent.FLAG_UPDATE_CURRENT;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) f |= PendingIntent.FLAG_IMMUTABLE;
        return PendingIntent.getBroadcast(c, id, i, f);
    }

    public static void reschedule(Context c, Event e) {
        cancel(c, e);
        if (e == null || e.reminder < 0) return;
        long now = System.currentTimeMillis();
        long occ = TimeU.nextEvent(e.start, e.repeat, now);
        if (occ <= 0) return;
        long fire = occ - e.reminder * 60000L;
        if (fire <= now) fire = occ;           // 提醒点已过：改为到点提醒
        if (fire <= now) return;
        AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
        if (am == null) return;
        PendingIntent pi = intent(c, e.id);
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !am.canScheduleExactAlarms()) {
                am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, fire, pi);
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, fire, pi);
            } else {
                am.setExact(AlarmManager.RTC_WAKEUP, fire, pi);
            }
        } catch (Throwable t) {
            try {
                am.set(AlarmManager.RTC_WAKEUP, fire, pi);
            } catch (Throwable ignored) {
            }
        }
    }

    public static void cancel(Context c, Event e) {
        if (e == null) return;
        AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
        if (am == null) return;
        try {
            am.cancel(intent(c, e.id));
        } catch (Throwable ignored) {
        }
    }

    public static void ensureAll(Context c) {
        for (Event e : Event.all()) {
            if (e.system) continue;
            try {
                reschedule(c, e);
            } catch (Throwable ignored) {
            }
        }
    }

    /** 提醒触发后，为重复日程排下一次。 */
    public static void afterFire(Context c, Event e) {
        if (e == null || e.repeat == 0) return;
        AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
        if (am == null) return;
        long now = System.currentTimeMillis() + 60000L;
        long occ = TimeU.nextEvent(e.start, e.repeat, now);
        if (occ <= 0) return;
        long fire = occ - e.reminder * 60000L;
        if (fire <= now) fire = occ;
        PendingIntent pi = intent(c, e.id);
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, fire, pi);
            } else {
                am.setExact(AlarmManager.RTC_WAKEUP, fire, pi);
            }
        } catch (Throwable ignored) {
        }
    }
}
