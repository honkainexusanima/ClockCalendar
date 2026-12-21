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
            new Item("zh-TW", "繁體中文", "1.4.0/zh-TW.json", 16570L,
                    "7c6ef0944f60ef701afcdd887f9f305c3ddbae7917fa41369654ed7ac608b51c",
                    "https://aka.doubaocdn.com/s/ZO2LgX3EVV"),
            new Item("en", "English", "1.4.0/en.json", 18246L,
                    "7d636f92dac1359b7eaf8cdc92dee6667e6b6f0d1279ee2749d7f9a2ecd5e7ee",
                    "https://aka.doubaocdn.com/s/0Ux6zb6C2i"),
            new Item("ja", "日本語", "1.4.0/ja.json", 20471L,
                    "74c71be9b2b777c7368138603891224b3e84a9e6517b657d8ac6feda8ca23b7f",
                    "https://aka.doubaocdn.com/s/vOYkxtmnGz")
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
