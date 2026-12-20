package com.clockcalendar.watch;

import android.content.Context;

import java.util.Calendar;
import java.util.Locale;

/** 时间与日期工具：12/24 小时制、日期排版、月份网格、重复规则下一次触发时间。 */
public final class TimeU {
    public static final long DAY = 24L * 60 * 60 * 1000;

    private TimeU() {}

    public static boolean is24() {
        return Prefs.getBool("time24", true);
    }

    public static int weekStart() {
        int v = Prefs.getInt("week_start", 0);
        return v == 1 ? Calendar.MONDAY : Calendar.SUNDAY;
    }

    private static Calendar cal(long ms) {
        Calendar c = Calendar.getInstance();
        c.setTimeInMillis(ms);
        return c;
    }

    public static Calendar newCal() {
        return Calendar.getInstance();
    }

    public static long startOfDay(long ms) {
        Calendar c = cal(ms);
        c.set(Calendar.HOUR_OF_DAY, 0);
        c.set(Calendar.MINUTE, 0);
        c.set(Calendar.SECOND, 0);
        c.set(Calendar.MILLISECOND, 0);
        return c.getTimeInMillis();
    }

    public static long at(int year, int month1, int day, int hour, int minute) {
        Calendar c = Calendar.getInstance();
        c.set(year, month1 - 1, day, hour, minute, 0);
        c.set(Calendar.MILLISECOND, 0);
        return c.getTimeInMillis();
    }

    public static long plusDays(long ms, int days) {
        Calendar c = cal(ms);
        c.add(Calendar.DAY_OF_MONTH, days);
        return c.getTimeInMillis();
    }

    public static long plusMonths(long ms, int months) {
        Calendar c = cal(ms);
        c.add(Calendar.MONTH, months);
        return c.getTimeInMillis();
    }

    public static long plusMinutes(long ms, int min) {
        return ms + min * 60000L;
    }

    public static boolean sameDay(long a, long b) {
        return startOfDay(a) == startOfDay(b);
    }

    public static int year(long ms) {
        return cal(ms).get(Calendar.YEAR);
    }

    public static int month1(long ms) {
        return cal(ms).get(Calendar.MONTH) + 1;
    }

    public static int day(long ms) {
        return cal(ms).get(Calendar.DAY_OF_MONTH);
    }

    public static int hour(long ms) {
        return cal(ms).get(Calendar.HOUR_OF_DAY);
    }

    public static int minute(long ms) {
        return cal(ms).get(Calendar.MINUTE);
    }

    /** 周日为 0，周六为 6。 */
    public static int dow(long ms) {
        return cal(ms).get(Calendar.DAY_OF_WEEK) - 1;
    }

    public static int daysInMonth(int year, int month1) {
        Calendar c = Calendar.getInstance();
        c.set(year, month1 - 1, 1);
        return c.getActualMaximum(Calendar.DAY_OF_MONTH);
    }

    /** 支持 12/24 小时制的时分。 */
    public static String hm(Context c, int hour, int minute) {
        if (is24()) return String.format(Locale.US, "%02d:%02d", hour, minute);
        int h = hour % 12;
        if (h == 0) h = 12;
        String ap = hour < 12 ? Lang.tr("上午") : Lang.tr("下午");
        return String.format(Locale.US, "%d:%02d %s", h, minute, ap);
    }

    public static String hm(Context c, long ms) {
        return hm(c, hour(ms), minute(ms));
    }

    /** 秒表/计时器用的 00:00 或 00:00:00。 */
    public static String clock(long ms) {
        long total = Math.max(0, ms) / 1000;
        long h = total / 3600;
        long m = (total % 3600) / 60;
        long s = total % 60;
        if (h > 0) return String.format(Locale.US, "%d:%02d:%02d", h, m, s);
        return String.format(Locale.US, "%02d:%02d", m, s);
    }

    /** 秒表用：mm:ss.cc，超过一小时为 h:mm:ss.cc。 */
    public static String clockCs(long ms) {
        long total = Math.max(0, ms);
        long h = total / 3600000L;
        long m = (total % 3600000L) / 60000L;
        long sec = (total % 60000L) / 1000L;
        long cs = (total % 1000L) / 10L;
        if (h > 0) return String.format(Locale.US, "%d:%02d:%02d.%02d", h, m, sec, cs);
        return String.format(Locale.US, "%02d:%02d.%02d", m, sec, cs);
    }

    /** 2026年12月20日 / Dec 20, 2026。 */
    public static String date(Context c, long ms) {
        int y = year(ms), m = month1(ms), d = day(ms);
        if ("en".equals(Lang.code())) return Lang.month(m) + " " + d + ", " + y;
        return y + "年" + Lang.month(m) + d + "日";
    }

    /** 2026年12月 / Dec 2026。 */
    /** ISO 周数（周一为首日），用于月历标题。 */
    public static int weekOfYear(long ms) {
        Calendar c = newCal();
        c.setTimeInMillis(startOfDay(ms));
        int doy = c.get(Calendar.DAY_OF_YEAR);
        int isoDow = ((c.get(Calendar.DAY_OF_WEEK) + 5) % 7) + 1;
        int week = (doy - isoDow + 10) / 7;
        return week < 1 ? 1 : week;
    }

    public static String monthTitle(int year, int month1) {
        if ("en".equals(Lang.code())) return Lang.month(month1) + " " + year;
        return year + "年" + Lang.month(month1);
    }

    public static String dateShort(Context c, long ms) {
        int y = year(ms), m = month1(ms), d = day(ms);
        if ("en".equals(Lang.code())) return Lang.month(m) + " " + d;
        return Lang.month(m) + d + "日";
    }

    /** 12月20日 星期日。 */
    public static String dateWeek(Context c, long ms) {
        return dateShort(c, ms) + " " + Lang.weekFull(dow(ms));
    }

    public static String dateWeekFull(Context c, long ms) {
        return date(c, ms) + " " + Lang.weekFull(dow(ms));
    }

    /** 相对时间：今天 / 明天 / 12月22日。 */
    public static String dayLabel(Context c, long ms) {
        long today = startOfDay(System.currentTimeMillis());
        long d = startOfDay(ms);
        if (d == today) return Lang.tr("今天");
        if (d == today + DAY) return Lang.tr("明天");
        if (d == today - DAY) return Lang.tr("昨天");
        return dateWeek(c, ms);
    }

    public static String duration(Context c, long ms) {
        long sec = Math.max(0, ms) / 1000;
        long h = sec / 3600, m = (sec % 3600) / 60, s = sec % 60;
        if (h > 0) return Lang.f("%d 小时 %d 分钟", h, m);
        if (m > 0) return Lang.f("%d 分钟", m);
        return Lang.f("%d 秒", s);
    }

    /** 下一次响铃：mask 为 0 表示只响一次（今天/明天）。返回 -1 表示无。 */
    public static long nextAlarm(int hour, int minute, int mask, long now) {
        long dayStart = startOfDay(now);
        for (int i = 0; i < 8; i++) {
            long day = plusDays(dayStart, i);
            if (mask != 0) {
                int dow = dow(day);
                if ((mask & (1 << dow)) == 0) continue;
            }
            long t = at(year(day), month1(day), day(day), hour, minute);
            if (t > now + 1000) return t;
            if (mask == 0) continue;
        }
        return -1;
    }

    /**
     * 日程下一次触发。
     * repeat: 0 不重复 / 1 每天 / 2 每周 / 3 每月 / 4 每年
     */
    public static long nextEvent(long start, int repeat, long now) {
        if (repeat == 1) {
            long dayStart = startOfDay(now);
            long t = at(year(dayStart), month1(dayStart), day(dayStart), hour(start), minute(start));
            if (t <= now) t += DAY;
            return t;
        }
        if (repeat == 2) {
            long t = start;
            while (t <= now) t += 7 * DAY;
            return t;
        }
        if (repeat == 3) {
            Calendar c = cal(start);
            int n = 0;
            long t = start;
            while (t <= now && n < 600) {
                c.add(Calendar.MONTH, 1);
                t = c.getTimeInMillis();
                n++;
            }
            return t;
        }
        if (repeat == 4) {
            Calendar c = cal(start);
            int n = 0;
            long t = start;
            while (t <= now && n < 200) {
                c.add(Calendar.YEAR, 1);
                t = c.getTimeInMillis();
                n++;
            }
            return t;
        }
        return start > now ? start : -1;
    }

    public static String repeatLabel(int repeat) {
        switch (repeat) {
            case 1: return Lang.tr("每天");
            case 2: return Lang.tr("每周");
            case 3: return Lang.tr("每月");
            case 4: return Lang.tr("每年");
            default: return Lang.tr("不重复");
        }
    }

    /** 周重复掩码 → “周一、周三、周五” / “每天”（7 天全选） / “工作日”。 */
    public static String daysLabel(int mask) {
        if (mask == 0) return Lang.tr("仅一次");
        if (mask == 0x7F) return Lang.tr("每天");
        if (mask == 0x3E) return Lang.tr("工作日");
        if (mask == 0x41) return Lang.tr("周末");
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < 7; i++) {
            if ((mask & (1 << i)) == 0) continue;
            if (sb.length() > 0) sb.append(" ");
            if ("en".equals(Lang.code())) {
                sb.append(Lang.week(i));
            } else {
                sb.append(Lang.week(i));
            }
        }
        return sb.toString();
    }

    /** 提醒提前量 → 文案。 */
    public static String reminderLabel(int minutes) {
        if (minutes <= 0) return Lang.tr("准时提醒");
        if (minutes < 60) return Lang.f("提前 %d 分钟", minutes);
        if (minutes < 1440) return Lang.f("提前 %d 小时", minutes / 60);
        return Lang.f("提前 %d 天", minutes / 1440);
    }
}
