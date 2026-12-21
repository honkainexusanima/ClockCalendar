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
            new Item("zh-TW", "繁體中文", "1.6.0/zh-TW.json", 16456L,
                    "de6f35382ab0cd43ed15471d6a16dad3f7c1464af32057e937d48e0fcc7d5e3f",
                    "https://aka.doubaocdn.com/s/tz2IoHC2WD"),
            new Item("en", "English", "1.6.0/en.json", 17738L,
                    "f2385efd16ecd37856f2e50e75e36096b1ac9ba6f434485c706f08f6b9410601",
                    "https://aka.doubaocdn.com/s/LHJzgoFh0V"),
            new Item("ja", "日本語", "1.6.0/ja.json", 20400L,
                    "28faf262cfdfa341b35aff0c654677a3ddfd1547b3d9e1556af4929a92e563e7",
                    "https://aka.doubaocdn.com/s/xMtKYv9jvX")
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
