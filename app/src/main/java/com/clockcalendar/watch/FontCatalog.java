package com.clockcalendar.watch;

/**
 * 在线字体清单：字体不随 APK 打包，按需下载。
 * 下载源引用米游社手表版（MiyousheWatch）项目发布的字体库：
 * GitHub 为 MiyousheWatch-update/fonts，豆包源为本应用镜像的压缩版。
 */
final class FontCatalog {

    static final class Item {
        final String name;
        final String file;
        final long size;
        final String sha256;
        final String doubaoUrl;
        final String githubUrl;
        final long compactSize;
        final String compactSha256;
        final String compactDoubaoUrl;
        final String compactGithubUrl;

        Item(String name, String file, long size, String sha256,
             long compactSize, String compactSha256, String compactDoubaoUrl) {
            this.name = name;
            this.file = file;
            this.size = size;
            this.sha256 = sha256;
            this.doubaoUrl = "";
            this.githubUrl = github(file, false);
            this.compactSize = compactSize;
            this.compactSha256 = compactSha256;
            this.compactDoubaoUrl = compactDoubaoUrl;
            this.compactGithubUrl = github(file, true);
        }
    }

    static final Item[] ITEMS = new Item[]{
            new Item("原神", "yuanshen.ttf", 11575332L,
                    "0159a159c5c787ace60d9f4be0c4560821e5773ed2dad701bb2f1a648b4c7c11",
                    2217628L,
                    "370c36ae8d72cc9fff2f23023b04f6a4977261902c4c277d001b667a3d17675a",
                    "https://aka.doubaocdn.com/s/zkCUxSfAeE"),
            new Item("崩坏因缘精灵", "honkai-anima.ttf", 15022416L,
                    "e17163b9967b0d08adda63824a5521c018d865bde91cf57a66048bba1ac8b114",
                    3265320L,
                    "0396b47256b3adbe1517a8d09280de5fc53debb5f1de4d798792e886f7567a68",
                    "https://aka.doubaocdn.com/s/1azPuneh8m"),
            new Item("崩铁官方字幕", "hsr-subtitle.ttf", 8181016L,
                    "bc0da1de2ac0440cf249573fb407eee1dc9d8338c65af6a8c23d219017fca6e9",
                    3740536L,
                    "3d8b4615afb38e94dd879e6272096a43f78035ba2bb3ce327c55261133cda4e7",
                    "https://aka.doubaocdn.com/s/6wGQ6f18d7"),
            new Item("崩铁港澳台", "hsr-hmt.ttf", 5253272L,
                    "3cc8239c3d5564780164701b9041b4f45b715175421d378ea206bb53a6b73934",
                    1230444L,
                    "625c2e8ff306347b920ea69fe336c6cbf03d9631450855fb9f5c925d14bc0491",
                    "https://aka.doubaocdn.com/s/rquDSt1k0y"),
            new Item("崩铁游戏内建", "hsr-ingame.ttf", 12089784L,
                    "b299da998c03ef1e5b8ca306b50dcb37720215aace943c1eb762e7e85fc9e14d",
                    2016800L,
                    "7c4731bbb2d109f7ec2fcc6ee2536362802a8be8195a166a65c4ecf830554789",
                    "https://aka.doubaocdn.com/s/WGkieJNBsV"),
            new Item("星布谷地", "xingbugudi.ttf", 2084492L,
                    "33b7c2b588ebeaa059e76ddcf883a66d64a32c6dce6e499d9aa1869444ae82b6",
                    2008304L,
                    "a8721d7c4aa3e6f151c3a61e5bb21f4ec17c6302f7a4c2d31b0ef3a124b9d05e",
                    "https://aka.doubaocdn.com/s/aigcUHZ8JR"),
            new Item("绝区零粗", "zzz-bold.ttf", 1925852L,
                    "d2ac904501673027d6ca891abdcd346d2ae6527a713fcb477a151b47162185b2",
                    1875092L,
                    "b24427a5556091e720f7d19d68034fe7745874ed9f73e977f288d8546a43da6d",
                    "https://aka.doubaocdn.com/s/ab4OtVhURD"),
            new Item("绝区零细", "zzz-light.ttf", 1666768L,
                    "7e02378ac53e9e79950ac9002d04a9a3238ebb502151634164ee04bcd841f4a4",
                    1625260L,
                    "7ccb9cc0ee2f1341b59fa2661e8c45ebc55e57082698ef80a7a26836ce2981e1",
                    "https://aka.doubaocdn.com/s/tjiQHNl3gW"),
            new Item("学习强国", "xuexiqiangguo.ttf", 9328664L,
                    "41efcd1a542a8e3c3ecb19ea8cc1ef87ef8443f911f7920fa601d207e0c207e6",
                    2690888L,
                    "92768fff21480dfe4afecb5fdb12d5a310cd890e91553e996fdf18000985c164",
                    "https://aka.doubaocdn.com/s/IxXgjcy3CC")
    };

    private static String github(String file, boolean compact) {
        return "https://raw.githubusercontent.com/honkainexusanima/MiyousheWatch-update/main/fonts/"
                + (compact ? "compressed/" : "") + file;
    }

    static String sizeLabel(long bytes) {
        if (bytes >= 1048576L) return String.format(java.util.Locale.CHINA, "%.1f MB", bytes / 1048576.0);
        return String.format(java.util.Locale.CHINA, "%.0f KB", Math.max(1, bytes / 1024.0));
    }

    private FontCatalog() {}
}
