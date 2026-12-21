package com.clockcalendar.watch;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.widget.RemoteViews;

import java.util.Calendar;

/** 桌面小部件：时间 + 日期 + 农历/节气 + 下一个闹钟或今日日程，每分钟刷新。 */
public class ClockWidget extends AppWidgetProvider {
    static final String ACTION_TICK = "com.clockcalendar.watch.WIDGET_TICK";

    @Override public void onUpdate(Context c, AppWidgetManager m, int[] ids) {
        for (int id : ids) m.updateAppWidget(id, build(c));
        schedule(c);
    }

    @Override public void onEnabled(Context c) {
        schedule(c);
    }

    @Override public void onDisabled(Context c) {
        cancel(c);
    }

    @Override public void onReceive(Context c, Intent i) {
        super.onReceive(c, i);
        if (i != null && ACTION_TICK.equals(i.getAction())) {
            refresh(c);
            schedule(c);
        }
    }

    static void refresh(Context c) {
        try {
            AppWidgetManager m = AppWidgetManager.getInstance(c);
            int[] ids = m.getAppWidgetIds(new ComponentName(c, ClockWidget.class));
            if (ids == null || ids.length == 0) return;
            RemoteViews v = build(c);
            for (int id : ids) m.updateAppWidget(id, v);
        } catch (Throwable ignored) {
        }
    }

    private static RemoteViews build(Context c) {
        RemoteViews v = new RemoteViews(c.getPackageName(), R.layout.widget_clock);
        long now = System.currentTimeMillis();
        int hour = TimeU.hour(now);
        int minute = TimeU.minute(now);
        v.setTextViewText(R.id.widget_time, TimeU.hm(c, hour, minute));
        v.setTextColor(R.id.widget_time, Ui.TEXT);
        v.setTextColor(R.id.widget_date, Ui.SUB);
        v.setTextColor(R.id.widget_lunar, Ui.ACCENT);
        v.setTextColor(R.id.widget_info, Ui.GOLD);
        v.setTextViewText(R.id.widget_date, TimeU.dateWeek(c, now));

        Lunar.Date ld = Lunar.solar2lunar(TimeU.year(now), TimeU.month1(now), TimeU.day(now));
        String term = Lunar.term(TimeU.year(now), TimeU.month1(now), TimeU.day(now));
        String lunar = "en".equals(Lang.code())
                ? "Lunar " + Lunar.label(ld)
                : Lang.tr("农历") + Lunar.label(ld) + (term.isEmpty() ? "" : " · " + Lang.tr(term));
        v.setTextViewText(R.id.widget_lunar, lunar);

        Alarm next = null;
        for (Alarm a : Alarm.all()) {
            if (!a.enabled) continue;
            long at = a.nextTrigger(now);
            if (at <= 0) continue;
            if (next == null || at < next.nextTrigger(now)) next = a;
        }
        String info;
        if (next != null) {
            info = Lang.tr("下一个闹钟") + " " + next.timeText();
        } else {
            int n = Event.onDay(TimeU.startOfDay(now)).size();
            info = n == 0 ? Lang.tr("今天没有日程") : Lang.f("%d 个日程", n);
        }
        v.setTextViewText(R.id.widget_info, info);

        Intent open = new Intent(c, MainActivity.class);
        open.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        int flags = Build.VERSION.SDK_INT >= Build.VERSION_CODES.M
                ? PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
                : PendingIntent.FLAG_UPDATE_CURRENT;
        v.setOnClickPendingIntent(R.id.widget_time,
                PendingIntent.getActivity(c, 0, open, flags));
        v.setOnClickPendingIntent(R.id.widget_date,
                PendingIntent.getActivity(c, 1, open, flags));
        return v;
    }

    private static void schedule(Context c) {
        try {
            AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
            if (am == null) return;
            long next = System.currentTimeMillis() / 60000L * 60000L + 60000L;
            am.setRepeating(AlarmManager.RTC, next, 60000L, tick(c));
        } catch (Throwable ignored) {
        }
    }

    private static void cancel(Context c) {
        try {
            AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
            if (am != null) am.cancel(tick(c));
        } catch (Throwable ignored) {
        }
    }

    private static PendingIntent tick(Context c) {
        Intent i = new Intent(c, ClockWidget.class);
        i.setAction(ACTION_TICK);
        int flags = Build.VERSION.SDK_INT >= Build.VERSION_CODES.M
                ? PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
                : PendingIntent.FLAG_UPDATE_CURRENT;
        return PendingIntent.getBroadcast(c, 7, i, flags);
    }
}
