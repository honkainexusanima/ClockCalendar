package com.clockcalendar.watch;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.widget.RemoteViews;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

/** 今日日程组件：日期 + 农历/节气 + 今天最多 4 条日程。 */
public class AgendaWidget extends AppWidgetProvider {

    @Override public void onUpdate(Context c, AppWidgetManager m, int[] ids) {
        RemoteViews v = build(c);
        for (int id : ids) m.updateAppWidget(id, v);
    }

    static void refresh(Context c) {
        try {
            AppWidgetManager m = AppWidgetManager.getInstance(c);
            int[] ids = m.getAppWidgetIds(new ComponentName(c, AgendaWidget.class));
            if (ids == null || ids.length == 0) return;
            RemoteViews v = build(c);
            for (int id : ids) m.updateAppWidget(id, v);
        } catch (Throwable ignored) {
        }
    }

    private static RemoteViews build(Context c) {
        RemoteViews v = new RemoteViews(c.getPackageName(), R.layout.widget_agenda);
        long now = System.currentTimeMillis();
        v.setTextViewText(R.id.widget_agenda_title, TimeU.dateWeek(c, now));
        v.setTextColor(R.id.widget_agenda_title, Ui.TEXT);

        Lunar.Date ld = Lunar.solar2lunar(TimeU.year(now), TimeU.month1(now), TimeU.day(now));
        String term = Lunar.term(TimeU.year(now), TimeU.month1(now), TimeU.day(now));
        String sub = "en".equals(Lang.code())
                ? (term.isEmpty() ? "Lunar " + Lunar.label(ld) : term)
                : (Lang.tr("农历") + Lunar.label(ld) + (term.isEmpty() ? "" : " · " + Lang.tr(term)));
        v.setTextViewText(R.id.widget_agenda_sub, sub);
        v.setTextColor(R.id.widget_agenda_sub, Ui.ACCENT);

        List<Event> today = new ArrayList<>(Event.onDay(TimeU.startOfDay(now)));
        Collections.sort(today, new Comparator<Event>() {
            @Override public int compare(Event a, Event b) {
                if (a.allDay != b.allDay) return a.allDay ? -1 : 1;
                return Long.compare(a.start, b.start);
            }
        });
        int[] rows = {R.id.widget_agenda_1, R.id.widget_agenda_2, R.id.widget_agenda_3, R.id.widget_agenda_4};
        for (int i = 0; i < rows.length; i++) {
            if (i < today.size()) {
                Event e = today.get(i);
                String line = (e.allDay ? Lang.tr("全天") : TimeU.hm(c, e.start))
                        + "  " + e.title;
                v.setTextViewText(rows[i], line);
                v.setTextColor(rows[i], e.color == 0 ? Ui.TEXT : e.colorValue());
            } else if (i == 0) {
                v.setTextViewText(rows[i], Lang.tr("今天没有日程"));
                v.setTextColor(rows[i], Ui.SUB);
            } else {
                v.setTextViewText(rows[i], "");
            }
        }
        int extra = Math.max(0, today.size() - rows.length);
        if (extra > 0) {
            v.setTextViewText(rows[3], Lang.f("还有 %d 个日程…", extra));
            v.setTextColor(rows[3], Ui.SUB);
        }

        Intent open = new Intent(c, MainActivity.class);
        open.putExtra("page", 1);
        open.putExtra("calendar_mode", 2);
        open.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        int flags = Build.VERSION.SDK_INT >= Build.VERSION_CODES.M
                ? PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
                : PendingIntent.FLAG_UPDATE_CURRENT;
        v.setOnClickPendingIntent(R.id.widget_agenda_title,
                PendingIntent.getActivity(c, 12, open, flags));
        v.setOnClickPendingIntent(R.id.widget_agenda_1,
                PendingIntent.getActivity(c, 13, open, flags));
        return v;
    }
}
