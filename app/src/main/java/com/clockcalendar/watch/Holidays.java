package com.clockcalendar.watch;

import java.util.HashMap;
import java.util.Map;

/** 中国大陆法定节假日与调休（2025-2027，来源：国务院办公厅放假通知）。 */
public final class Holidays {
    private static final Map<String, String> OFF = new HashMap<>();
    private static final Map<String, String> WORK = new HashMap<>();

    static {
        put("2025-01-01", "元旦", true);
        put("2025-01-26", "春节", false);
        put("2025-01-28", "春节", true);
        put("2025-01-29", "春节", true);
        put("2025-01-30", "春节", true);
        put("2025-01-31", "春节", true);
        put("2025-02-01", "春节", true);
        put("2025-02-02", "春节", true);
        put("2025-02-03", "春节", true);
        put("2025-02-04", "春节", true);
        put("2025-02-08", "春节", false);
        put("2025-04-04", "清明节", true);
        put("2025-04-05", "清明节", true);
        put("2025-04-06", "清明节", true);
        put("2025-04-27", "劳动节", false);
        put("2025-05-01", "劳动节", true);
        put("2025-05-02", "劳动节", true);
        put("2025-05-03", "劳动节", true);
        put("2025-05-04", "劳动节", true);
        put("2025-05-05", "劳动节", true);
        put("2025-05-31", "端午节", true);
        put("2025-06-01", "端午节", true);
        put("2025-06-02", "端午节", true);
        put("2025-09-28", "国庆节、中秋节", false);
        put("2025-10-01", "国庆节、中秋节", true);
        put("2025-10-02", "国庆节、中秋节", true);
        put("2025-10-03", "国庆节、中秋节", true);
        put("2025-10-04", "国庆节、中秋节", true);
        put("2025-10-05", "国庆节、中秋节", true);
        put("2025-10-06", "国庆节、中秋节", true);
        put("2025-10-07", "国庆节、中秋节", true);
        put("2025-10-08", "国庆节、中秋节", true);
        put("2025-10-11", "国庆节、中秋节", false);
        put("2026-01-01", "元旦", true);
        put("2026-01-02", "元旦", true);
        put("2026-01-03", "元旦", true);
        put("2026-01-04", "元旦", false);
        put("2026-02-14", "春节", false);
        put("2026-02-15", "春节", true);
        put("2026-02-16", "春节", true);
        put("2026-02-17", "春节", true);
        put("2026-02-18", "春节", true);
        put("2026-02-19", "春节", true);
        put("2026-02-20", "春节", true);
        put("2026-02-21", "春节", true);
        put("2026-02-22", "春节", true);
        put("2026-02-23", "春节", true);
        put("2026-02-28", "春节", false);
        put("2026-04-04", "清明节", true);
        put("2026-04-05", "清明节", true);
        put("2026-04-06", "清明节", true);
        put("2026-05-01", "劳动节", true);
        put("2026-05-02", "劳动节", true);
        put("2026-05-03", "劳动节", true);
        put("2026-05-04", "劳动节", true);
        put("2026-05-05", "劳动节", true);
        put("2026-05-09", "劳动节", false);
        put("2026-06-19", "端午节", true);
        put("2026-06-20", "端午节", true);
        put("2026-06-21", "端午节", true);
        put("2026-09-20", "国庆节", false);
        put("2026-09-25", "中秋节", true);
        put("2026-09-26", "中秋节", true);
        put("2026-09-27", "中秋节", true);
        put("2026-10-01", "国庆节", true);
        put("2026-10-02", "国庆节", true);
        put("2026-10-03", "国庆节", true);
        put("2026-10-04", "国庆节", true);
        put("2026-10-05", "国庆节", true);
        put("2026-10-06", "国庆节", true);
        put("2026-10-07", "国庆节", true);
        put("2026-10-10", "国庆节", false);
        put("2027-01-01", "元旦", true);
        put("2027-01-02", "元旦", true);
        put("2027-01-03", "元旦", true);
        put("2027-01-31", "春节", false);
        put("2027-02-05", "春节", true);
        put("2027-02-06", "春节", true);
        put("2027-02-07", "春节", true);
        put("2027-02-08", "春节", true);
        put("2027-02-09", "春节", true);
        put("2027-02-10", "春节", true);
        put("2027-02-11", "春节", true);
        put("2027-02-12", "春节", true);
        put("2027-02-13", "春节", true);
        put("2027-02-14", "春节", false);
        put("2027-04-03", "清明节", true);
        put("2027-04-04", "清明节", true);
        put("2027-04-05", "清明节", true);
        put("2027-05-01", "劳动节", true);
        put("2027-05-02", "劳动节", true);
        put("2027-05-03", "劳动节", true);
        put("2027-05-04", "劳动节", true);
        put("2027-05-05", "劳动节", true);
        put("2027-05-08", "劳动节", false);
        put("2027-06-09", "端午节", true);
        put("2027-09-15", "中秋节", true);
        put("2027-09-26", "国庆节", false);
        put("2027-10-01", "国庆节", true);
        put("2027-10-02", "国庆节", true);
        put("2027-10-03", "国庆节", true);
        put("2027-10-04", "国庆节", true);
        put("2027-10-05", "国庆节", true);
        put("2027-10-06", "国庆节", true);
        put("2027-10-07", "国庆节", true);
        put("2027-10-09", "国庆节", false);
    }

    private static void put(String date, String name, boolean off) {
        (off ? OFF : WORK).put(date, name);
    }

    private Holidays() {}

    private static String key(long ms) {
        int y = TimeU.year(ms), m = TimeU.month1(ms), d = TimeU.day(ms);
        return String.format(java.util.Locale.US, "%04d-%02d-%02d", y, m, d);
    }

    /** 放假中返回节日名，否则空。 */
    public static String offDay(long ms) {
        String v = OFF.get(key(ms));
        return v == null ? "" : v;
    }

    /** 调休上班日返回说明，否则空。 */
    public static String workDay(long ms) {
        String v = WORK.get(key(ms));
        return v == null ? "" : v;
    }

    public static boolean isOff(long ms) {
        return OFF.containsKey(key(ms));
    }
}
