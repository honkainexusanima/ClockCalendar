package com.clockcalendar.watch;

/** 在线语言包清单：只内置简体中文，其它语言包从豆包或 GitHub 下载后使用、可删除。 */
final class LanguageCatalog {

    static final class Item {
        final String code;
        final String name;
        final String file;
        final long size;
        final String sha256;
        final String doubaoUrl;
        final String githubUrl;

        Item(String code, String name, String file, long size, String sha256, String doubaoUrl) {
            this.code = code;
            this.name = name;
            this.file = file;
            this.size = size;
            this.sha256 = sha256;
            this.doubaoUrl = doubaoUrl;
            this.githubUrl = "https://raw.githubusercontent.com/honkainexusanima/ClockCalendar-update/main/language/"
                    + file;
        }
    }

    static final Item[] ITEMS = new Item[]{
            new Item("zh-TW", "繁體中文", "1.4.0/zh-TW.json", 14556L,
                    "1a023aa9c2899cfde15f93a3a6809a814b49c7cbd11404fdb2d9362fe4bc08f0",
                    "https://aka.doubaocdn.com/s/s0Q5EYfDbt"),
            new Item("en", "English", "1.4.0/en.json", 16155L,
                    "89905caf01326273c0e163343153c8657cc1a31af514dd3efdb4792fb5963ada",
                    "https://aka.doubaocdn.com/s/fTsc5XapyT"),
            new Item("ja", "日本語", "1.4.0/ja.json", 18161L,
                    "f28d50fd09cd633731ffdefb447354fbe6e0dbe2b37d18c6581c3468d2654ef3",
                    "https://aka.doubaocdn.com/s/Yo1VRryXH6")
    };

    static Item byCode(String code) {
        for (Item i : ITEMS) if (i.code.equals(code)) return i;
        return null;
    }

    static String sizeLabel(long bytes) {
        if (bytes >= 1048576L) return String.format(java.util.Locale.CHINA, "%.1f MB", bytes / 1048576.0);
        return String.format(java.util.Locale.CHINA, "%.0f KB", Math.max(1, bytes / 1024.0));
    }

    private LanguageCatalog() {}
}
