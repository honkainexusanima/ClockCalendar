package com.clockcalendar.watch;

import java.util.Calendar;

/** 农历换算（1900-2100 查表法），用于日历里的农历日期与节日显示。 */
public final class Lunar {
    private static final int[] LUN = {
            0x4bd8, 0x4ae0, 0xa570, 0x54d5, 0xd260, 0xd950, 0x16554, 0x56a0, 0x9ad0, 0x55d2, 0x4ae0, 0xa5b6,
            0xa4d0, 0xd250, 0x1d255, 0xb540, 0xd6a0, 0xada2, 0x95b0, 0x14977, 0x4970, 0xa4b0, 0xb4b5, 0x6a50,
            0x6d40, 0x1ab54, 0x2b60, 0x9570, 0x52f2, 0x4970, 0x6566, 0xd4a0, 0xea50, 0x16a95, 0x5ad0, 0x2b60,
            0x186e3, 0x92e0, 0x1c8d7, 0xc950, 0xd4a0, 0x1d8a6, 0xb550, 0x56a0, 0x1a5b4, 0x25d0, 0x92d0, 0xd2b2,
            0xa950, 0xb557, 0x6ca0, 0xb550, 0x15355, 0x4da0, 0xa5b0, 0x14573, 0x52b0, 0xa9a8, 0xe950, 0x6aa0,
            0xaea6, 0xab50, 0x4b60, 0xaae4, 0xa570, 0x5260, 0xf263, 0xd950, 0x5b57, 0x56a0, 0x96d0, 0x4dd5,
            0x4ad0, 0xa4d0, 0xd4d4, 0xd250, 0xd558, 0xb540, 0xb6a0, 0x195a6, 0x95b0, 0x49b0, 0xa974, 0xa4b0,
            0xb27a, 0x6a50, 0x6d40, 0xaf46, 0xab60, 0x9570, 0x4af5, 0x4970, 0x64b0, 0x74a3, 0xea50, 0x6b58,
            0x5ac0, 0xab60, 0x96d5, 0x92e0, 0xc960, 0xd954, 0xd4a0, 0xda50, 0x7552, 0x56a0, 0xabb7, 0x25d0,
            0x92d0, 0xcab5, 0xa950, 0xb4a0, 0xbaa4, 0xad50, 0x55d9, 0x4ba0, 0xa5b0, 0x15176, 0x52b0, 0xa930,
            0x7954, 0x6aa0, 0xad50, 0x5b52, 0x4b60, 0xa6e6, 0xa4e0, 0xd260, 0xea65, 0xd530, 0x5aa0, 0x76a3,
            0x96d0, 0x4afb, 0x4ad0, 0xa4d0, 0x1d0b6, 0xd250, 0xd520, 0xdd45, 0xb5a0, 0x56d0, 0x55b2, 0x49b0,
            0xa577, 0xa4b0, 0xaa50, 0x1b255, 0x6d20, 0xada0, 0x14b63, 0x9370, 0x49f8, 0x4970, 0x64b0, 0x168a6,
            0xea50, 0x6b20, 0x1a6c4, 0xaae0, 0x92e0, 0xd2e3, 0xc960, 0xd557, 0xd4a0, 0xda50, 0x5d55, 0x56a0,
            0xa6d0, 0x55d4, 0x52d0, 0xa9b8, 0xa950, 0xb4a0, 0xb6a6, 0xad50, 0x55a0, 0xaba4, 0xa5b0, 0x52b0,
            0xb273, 0x6930, 0x7337, 0x6aa0, 0xad50, 0x14b55, 0x4b60, 0xa570, 0x54e4, 0xd160, 0xe968, 0xd520,
            0xdaa0, 0x16aa6, 0x56d0, 0x4ae0, 0xa9d4, 0xa2d0, 0xd150, 0xf252, 0xd520,
    };

    private static final String[] DAYS = {"初一", "初二", "初三", "初四", "初五", "初六", "初七", "初八", "初九", "初十",
            "十一", "十二", "十三", "十四", "十五", "十六", "十七", "十八", "十九", "二十",
            "廿一", "廿二", "廿三", "廿四", "廿五", "廿六", "廿七", "廿八", "廿九", "三十"};
    private static final String[] MONTHS = {"正", "二", "三", "四", "五", "六", "七", "八", "九", "十", "冬", "腊"};
    private static final String[] GAN = {"甲", "乙", "丙", "丁", "戊", "己", "庚", "辛", "壬", "癸"};
    private static final String[] ZHI = {"子", "丑", "寅", "卯", "辰", "巳", "午", "未", "申", "酉", "戌", "亥"};
    private static final String[] ZODIAC = {"鼠", "牛", "虎", "兔", "龙", "蛇", "马", "羊", "猴", "鸡", "狗", "猪"};

    private Lunar() {}

    public static final class Date {
        public int year;
        public int month;
        public int day;
        public boolean leap;
        /** 春节、中秋等农历节日，没有则为空。 */
        public String festival = "";
    }

    private static int leapMonth(int y) {
        return LUN[y - 1900] & 0xf;
    }

    private static int leapDays(int y) {
        if (leapMonth(y) == 0) return 0;
        return (LUN[y - 1900] & 0x10000) != 0 ? 30 : 29;
    }

    private static int monthDays(int y, int m) {
        return (LUN[y - 1900] & (0x10000 >> m)) != 0 ? 30 : 29;
    }

    private static int yearDays(int y) {
        int sum = 348;
        for (int i = 0x8000; i > 0x8; i >>= 1) {
            if ((LUN[y - 1900] & i) != 0) sum++;
        }
        return sum + leapDays(y);
    }

    public static Date solar2lunar(int y, int m, int d) {
        if (y < 1900 || y > 2100) {
            Date out = new Date();
            out.year = y;
            out.month = m;
            out.day = d;
            return out;
        }
        long base = utc(1900, 1, 31);
        long target = utc(y, m, d);
        int offset = (int) Math.floor((target - base) / 86400000.0);
        int i;
        int temp = 0;
        for (i = 1900; i < 2101 && offset > 0; i++) {
            temp = yearDays(i);
            offset -= temp;
        }
        if (offset < 0) {
            offset += temp;
            i--;
        }
        int year = i;
        int leap = leapMonth(year);
        boolean isLeap = false;
        for (i = 1; i < 13 && offset > 0; i++) {
            if (leap > 0 && i == leap + 1 && !isLeap) {
                i--;
                isLeap = true;
                temp = leapDays(year);
            } else {
                temp = monthDays(year, i);
            }
            if (isLeap && i == leap + 1) isLeap = false;
            offset -= temp;
        }
        if (offset == 0 && leap > 0 && i == leap + 1) {
            if (isLeap) {
                isLeap = false;
            } else {
                isLeap = true;
                i--;
            }
        }
        if (offset < 0) {
            offset += temp;
            i--;
        }
        Date out = new Date();
        out.year = year;
        out.month = i;
        out.day = offset + 1;
        out.leap = isLeap;
        out.festival = festival(out);
        return out;
    }

    private static long utc(int y, int m, int d) {
        Calendar c = Calendar.getInstance(java.util.TimeZone.getTimeZone("UTC"));
        c.clear();
        c.set(y, m - 1, d, 0, 0, 0);
        return c.getTimeInMillis();
    }

    private static String festival(Date l) {
        if (l.leap) return "";
        switch (l.month) {
            case 1:
                if (l.day == 1) return "春节";
                if (l.day == 15) return "元宵节";
                break;
            case 5:
                if (l.day == 5) return "端午节";
                break;
            case 7:
                if (l.day == 7) return "七夕";
                if (l.day == 15) return "中元节";
                break;
            case 8:
                if (l.day == 15) return "中秋节";
                break;
            case 9:
                if (l.day == 9) return "重阳节";
                break;
            case 12:
                if (l.day == 8) return "腊八节";
                if (l.day == 23) return "小年";
                break;
            default:
                break;
        }
        return "";
    }

    /** 农历月日文字，如「冬月初五」。 */
    public static String label(Date d) {
        return (d.leap ? "闰" : "") + MONTHS[Math.max(0, Math.min(11, d.month - 1))] + "月" + dayName(d.day);
    }

    /** 只显示日：初一 / 十五 / 廿三。 */
    public static String dayName(int day) {
        if (day < 1 || day > 30) return "";
        return DAYS[day - 1];
    }

    /** 节日优先显示，其次显示农历日。 */
    public static String shortLabel(Date d) {
        if (!d.festival.isEmpty()) return d.festival;
        if (d.day == 1) return (d.leap ? "闰" : "") + MONTHS[Math.max(0, Math.min(11, d.month - 1))] + "月";
        return dayName(d.day);
    }

    /** 24 节气名称，按公历年内顺序（小寒起）。 */
    private static final String[] TERMS = {
            "小寒", "大寒", "立春", "雨水", "惊蛰", "春分", "清明", "谷雨",
            "立夏", "小满", "芒种", "夏至", "小暑", "大暑", "立秋", "处暑",
            "白露", "秋分", "寒露", "霜降", "立冬", "小雪", "大雪", "冬至"};

    /** 每个节气相对 1900-01-06 02:05 的分钟偏移。 */
    private static final int[] TERM_MIN = {
            0, 21208, 42467, 63836, 85337, 107014, 128867, 150921,
            173149, 195551, 218072, 240693, 263343, 285989, 308563, 331033,
            353350, 375494, 397447, 419210, 440795, 462224, 483532, 504758};

    /** 指定公历日的节气名，没有则为空。 */
    public static String term(int y, int m, int d) {
        if (y < 1900 || y > 2100 || m < 1 || m > 12) return "";
        for (int i = 0; i < 2; i++) {
            long minutes = TERM_MIN[(m - 1) * 2 + i];
            long ms = Math.round(31556925974.7 * (y - 1900) + minutes * 60000.0) + BASE_1900;
            java.util.Calendar c = java.util.Calendar.getInstance(java.util.TimeZone.getTimeZone("UTC"));
            c.setTimeInMillis(ms + 8 * 3600000L);
            if (c.get(java.util.Calendar.YEAR) == y
                    && c.get(java.util.Calendar.MONTH) + 1 == m
                    && c.get(java.util.Calendar.DAY_OF_MONTH) == d) {
                return TERMS[(m - 1) * 2 + i];
            }
        }
        return "";
    }

    /** 1900-01-06 02:05（东八区）的 UTC 毫秒。 */
    private static final long BASE_1900 = base1900();

    private static long base1900() {
        java.util.Calendar c = java.util.Calendar.getInstance(java.util.TimeZone.getTimeZone("UTC"));
        c.clear();
        c.set(1900, 0, 5, 18, 5, 0);
        return c.getTimeInMillis();
    }

    /** 干支年 + 生肖，如「丙午 马」。 */
    public static String ganzhi(int lunarYear) {
        int idx = (lunarYear - 4) % 60;
        return GAN[idx % 10] + ZHI[idx % 12] + " " + ZODIAC[(lunarYear - 4) % 12];
    }
}
