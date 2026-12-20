package com.clockcalendar.watch;

import android.Manifest;
import android.content.ContentUris;
import android.content.ContentValues;
import android.content.Context;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.net.Uri;
import android.os.Build;
import android.provider.CalendarContract;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.TimeZone;

/** 系统日历读写：读取手机里已有的日程，写日程时同步到系统日历（系统自带提醒）。 */
public final class SystemCalendar {
    private SystemCalendar() {}

    public static boolean hasPermission(Context c) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.M) return true;
        return c.checkSelfPermission(Manifest.permission.READ_CALENDAR) == PackageManager.PERMISSION_GRANTED
                && c.checkSelfPermission(Manifest.permission.WRITE_CALENDAR) == PackageManager.PERMISSION_GRANTED;
    }

    public static boolean readOnlyPermission(Context c) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.M) return true;
        return c.checkSelfPermission(Manifest.permission.READ_CALENDAR) == PackageManager.PERMISSION_GRANTED;
    }

    /** 读取某个时间段内的系统日程（已展开重复事件）。 */
    public static List<Event> range(Context c, long start, long end) {
        List<Event> out = new ArrayList<>();
        if (!readOnlyPermission(c)) return out;
        Cursor cur = null;
        try {
            Uri.Builder b = CalendarContract.Instances.CONTENT_URI.buildUpon();
            ContentUris.appendId(b, start);
            ContentUris.appendId(b, end - 1);
            cur = c.getContentResolver().query(b.build(), new String[]{
                    CalendarContract.Instances.EVENT_ID,
                    CalendarContract.Instances.TITLE,
                    CalendarContract.Instances.BEGIN,
                    CalendarContract.Instances.END,
                    CalendarContract.Instances.ALL_DAY,
                    CalendarContract.Instances.CALENDAR_DISPLAY_NAME
            }, null, null, CalendarContract.Instances.BEGIN + " ASC");
            if (cur == null) return out;
            while (cur.moveToNext()) {
                Event e = new Event();
                e.id = 800000000 + cur.getInt(0);
                e.sysId = cur.getLong(0);
                e.title = cur.getString(1) == null ? "" : cur.getString(1);
                e.start = cur.getLong(2);
                e.end = cur.getLong(3);
                e.allDay = cur.getInt(4) == 1;
                e.system = true;
                e.reminder = -1;
                e.repeat = 0;
                out.add(e);
            }
        } catch (Throwable ignored) {
        } finally {
            if (cur != null) try { cur.close(); } catch (Throwable ignored) {}
        }
        return out;
    }

    /** 找一个可写日历。 */
    private static long writableCalendar(Context c) {
        Cursor cur = null;
        try {
            String[] proj = {CalendarContract.Calendars._ID, CalendarContract.Calendars.CALENDAR_ACCESS_LEVEL,
                    CalendarContract.Calendars.VISIBLE};
            cur = c.getContentResolver().query(CalendarContract.Calendars.CONTENT_URI, proj,
                    CalendarContract.Calendars.VISIBLE + "=1", null, null);
            if (cur != null) {
                while (cur.moveToNext()) {
                    long id = cur.getLong(0);
                    int level = cur.getInt(1);
                    if (level >= CalendarContract.Calendars.CAL_ACCESS_CONTRIBUTOR) return id;
                }
            }
        } catch (Throwable ignored) {
        } finally {
            if (cur != null) try { cur.close(); } catch (Throwable ignored) {}
        }
        return -1;
    }

    /** 系统日历条目。 */
    public static final class Cal {
        public long id;
        public String name = "";
        public int color;
    }

    /** 列出所有可写日历。 */
    public static List<Cal> calendars(Context c) {
        List<Cal> out = new ArrayList<>();
        if (!readOnlyPermission(c)) return out;
        Cursor cur = null;
        try {
            String[] proj = {CalendarContract.Calendars._ID, CalendarContract.Calendars.CALENDAR_DISPLAY_NAME,
                    CalendarContract.Calendars.CALENDAR_ACCESS_LEVEL,
                    CalendarContract.Calendars.CALENDAR_COLOR};
            cur = c.getContentResolver().query(CalendarContract.Calendars.CONTENT_URI, proj,
                    CalendarContract.Calendars.VISIBLE + "=1", null, null);
            if (cur != null) {
                while (cur.moveToNext()) {
                    if (cur.getInt(2) < CalendarContract.Calendars.CAL_ACCESS_CONTRIBUTOR) continue;
                    Cal cal = new Cal();
                    cal.id = cur.getLong(0);
                    cal.name = cur.getString(1) == null ? "" : cur.getString(1);
                    cal.color = cur.getInt(3);
                    out.add(cal);
                }
            }
        } catch (Throwable ignored) {
        } finally {
            if (cur != null) try { cur.close(); } catch (Throwable ignored) {}
        }
        return out;
    }

    /** 写入系统日历，成功返回事件 id，失败返回 -1。 */
    public static long write(Context c, Event e) {
        if (!hasPermission(c)) return -1;
        long cal = e.calendarId > 0 ? e.calendarId : writableCalendar(c);
        if (cal < 0) return -1;
        try {
            ContentValues v = new ContentValues();
            v.put(CalendarContract.Events.CALENDAR_ID, cal);
            v.put(CalendarContract.Events.TITLE, e.title == null || e.title.isEmpty()
                    ? Lang.tr("日程") : e.title);
            v.put(CalendarContract.Events.DESCRIPTION, e.note == null ? "" : e.note);
            v.put(CalendarContract.Events.DTSTART, e.start);
            v.put(CalendarContract.Events.DTEND, e.allDay ? e.start + 86400000L : Math.max(e.end, e.start + 60000L));
            v.put(CalendarContract.Events.ALL_DAY, e.allDay ? 1 : 0);
            v.put(CalendarContract.Events.EVENT_TIMEZONE, TimeZone.getDefault().getID());
            v.put(CalendarContract.Events.HAS_ALARM, e.reminder >= 0 ? 1 : 0);
            try {
                v.put(CalendarContract.Events.EVENT_COLOR, e.colorValue());
            } catch (Throwable ignored) {
            }
            if (e.repeat == 1) v.put(CalendarContract.Events.RRULE, "FREQ=DAILY");
            else if (e.repeat == 2) v.put(CalendarContract.Events.RRULE, "FREQ=WEEKLY");
            else if (e.repeat == 3) v.put(CalendarContract.Events.RRULE, "FREQ=MONTHLY");
            else if (e.repeat == 4) v.put(CalendarContract.Events.RRULE, "FREQ=YEARLY");
            Uri uri = c.getContentResolver().insert(CalendarContract.Events.CONTENT_URI, v);
            if (uri == null) return -1;
            long id = ContentUris.parseId(uri);
            if (e.reminder >= 0) {
                ContentValues r = new ContentValues();
                r.put(CalendarContract.Reminders.EVENT_ID, id);
                r.put(CalendarContract.Reminders.MINUTES, e.reminder);
                r.put(CalendarContract.Reminders.METHOD, CalendarContract.Reminders.METHOD_ALERT);
                c.getContentResolver().insert(CalendarContract.Reminders.CONTENT_URI, r);
            }
            return id;
        } catch (Throwable t) {
            return -1;
        }
    }

    public static boolean remove(Context c, Event e) {
        if (!hasPermission(c) || e.sysId <= 0) return false;
        try {
            Uri uri = ContentUris.withAppendedId(CalendarContract.Events.CONTENT_URI, e.sysId);
            return c.getContentResolver().delete(uri, null, null) > 0;
        } catch (Throwable t) {
            return false;
        }
    }

    /** 系统日历里是否至少有一个可写日历。 */
    public static boolean writable(Context c) {
        return readOnlyPermission(c) && writableCalendar(c) > 0;
    }

    public static boolean todayHasEvents(Context c) {
        long now = System.currentTimeMillis();
        long dayStart = TimeU.startOfDay(now);
        return !range(c, dayStart, dayStart + 86400000L - 1).isEmpty();
    }

    static Calendar cal() {
        return Calendar.getInstance();
    }
}
