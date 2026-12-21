package com.clockcalendar.watch;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.os.Build;
import android.widget.RemoteViews;

import java.util.Calendar;
import java.util.List;

/** 月历组件：整月日历用位图绘制，今天圈选、日程打点、农历与节气。 */
public class MonthWidget extends AppWidgetProvider {

    @Override public void onUpdate(Context c, AppWidgetManager m, int[] ids) {
        RemoteViews v = build(c);
        for (int id : ids) m.updateAppWidget(id, v);
    }

    static void refresh(Context c) {
        try {
            AppWidgetManager m = AppWidgetManager.getInstance(c);
            int[] ids = m.getAppWidgetIds(new ComponentName(c, MonthWidget.class));
            if (ids == null || ids.length == 0) return;
            RemoteViews v = build(c);
            for (int id : ids) m.updateAppWidget(id, v);
        } catch (Throwable ignored) {
        }
    }

    private static RemoteViews build(Context c) {
        RemoteViews v = new RemoteViews(c.getPackageName(), R.layout.widget_month);
        v.setImageViewBitmap(R.id.widget_month_image, render(c));
        Intent open = new Intent(c, MainActivity.class);
        open.putExtra("page", 1);
        open.putExtra("calendar_mode", 0);
        open.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        int flags = Build.VERSION.SDK_INT >= Build.VERSION_CODES.M
                ? PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
                : PendingIntent.FLAG_UPDATE_CURRENT;
        v.setOnClickPendingIntent(R.id.widget_month_image,
                PendingIntent.getActivity(c, 11, open, flags));
        return v;
    }

    private static Bitmap render(Context c) {
        int size = 320;
        Bitmap b = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888);
        Canvas cv = new Canvas(b);
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        long now = System.currentTimeMillis();
        int year = TimeU.year(now);
        int month = TimeU.month1(now);

        p.setColor(Ui.TEXT);
        p.setTextSize(20);
        p.setTextAlign(Paint.Align.LEFT);
        cv.drawText(Lang.f("%d 年 %d 月", year, month), 8, 26, p);

        p.setTextSize(11);
        p.setColor(Ui.SUB);
        p.setTextAlign(Paint.Align.RIGHT);
        cv.drawText(Lang.f("第 %d 周", TimeU.weekOfYear(TimeU.at(year, month, TimeU.day(now), 0, 0))),
                size - 8, 26, p);

        int first = (int) TimeU.at(year, month, 1, 0, 0);
        boolean sundayFirst = TimeU.weekStart() == Calendar.SUNDAY;
        int firstDow = TimeU.dow(first);
        int offset = sundayFirst ? firstDow : (firstDow + 6) % 7;
        int days = TimeU.daysInMonth(year, month);

        float cellW = size / 7f;
        int headerTop = 38;
        p.setTextAlign(Paint.Align.CENTER);
        p.setTextSize(11);
        p.setColor(Ui.SUB);
        for (int i = 0; i < 7; i++) {
            int dow = sundayFirst ? i : (i + 1) % 7;
            cv.drawText(Lang.week(dow), cellW * i + cellW / 2f, headerTop + 10, p);
        }

        int gridTop = headerTop + 18;
        float cellH = (size - gridTop - 2) / 6f;
        Paint circle = new Paint(Paint.ANTI_ALIAS_FLAG);
        List<Event> events = Event.all();

        for (int idx = 0; idx < 42; idx++) {
            int dayNum = idx - offset + 1;
            if (dayNum < 1 || dayNum > days) continue;
            int row = idx / 7;
            int col = idx % 7;
            float cx = cellW * col + cellW / 2f;
            float cy = gridTop + cellH * row + cellH / 2f;
            boolean today = dayNum == TimeU.day(now);
            if (today) {
                circle.setColor(Ui.ACCENT_SOFT);
                cv.drawCircle(cx, cy - 2, Math.min(cellW, cellH) / 2f - 1, circle);
            }
            p.setTextAlign(Paint.Align.CENTER);
            p.setTextSize(14);
            p.setColor(today ? Ui.ACCENT : Ui.TEXT);
            cv.drawText(String.valueOf(dayNum), cx, cy + 2, p);

            long dayMs = TimeU.at(year, month, dayNum, 0, 0);
            String term = Lunar.term(year, month, dayNum);
            Lunar.Date ld = Lunar.solar2lunar(year, month, dayNum);
            String sub = term.isEmpty() ? Lunar.shortLabel(ld) : Lang.tr(term);
            if (!sub.isEmpty()) {
                p.setTextSize(8);
                p.setColor(term.isEmpty() ? Ui.SUB : Ui.GOLD);
                cv.drawText(sub, cx, cy + 14, p);
            }

            boolean has = false;
            for (int i = 0; i < events.size(); i++) {
                if (Event.occursOn(events.get(i), dayMs)) { has = true; break; }
            }
            if (has) {
                circle.setColor(Ui.GOLD);
                cv.drawCircle(cx, cy + 21, 2, circle);
            }
        }
        return b;
    }
}
