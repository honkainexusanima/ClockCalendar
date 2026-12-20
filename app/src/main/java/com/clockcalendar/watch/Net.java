package com.clockcalendar.watch;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.security.MessageDigest;

/** 下载语言包 / 字体：跟随重定向、进度回调、大小与 SHA-256 校验。 */
final class Net {
    interface Progress {
        void pct(int value);
    }

    private Net() {}

    static void fetch(String url, File out, long size, String sha256, String tag, Progress p)
            throws Exception {
        HttpURLConnection conn = null;
        InputStream in = null;
        FileOutputStream os = null;
        try {
            conn = (HttpURLConnection) new URL(url).openConnection();
            conn.setConnectTimeout(15000);
            conn.setReadTimeout(30000);
            conn.setInstanceFollowRedirects(true);
            conn.setRequestProperty("User-Agent", tag);
            int code = conn.getResponseCode();
            if (code != HttpURLConnection.HTTP_OK) throw new RuntimeException("HTTP " + code);
            in = conn.getInputStream();
            os = new FileOutputStream(out);
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] buf = new byte[16384];
            long total = 0;
            long last = 0;
            int n;
            while ((n = in.read(buf)) > 0) {
                os.write(buf, 0, n);
                digest.update(buf, 0, n);
                total += n;
                long now = System.currentTimeMillis();
                if (p != null && size > 0 && now - last >= 250) {
                    last = now;
                    p.pct((int) Math.min(99, total * 100 / size));
                }
            }
            os.flush();
            if (size > 0 && total != size) {
                throw new RuntimeException("大小不符 " + total + "/" + size);
            }
            String actual = hex(digest.digest());
            if (sha256 != null && !sha256.isEmpty() && !actual.equalsIgnoreCase(sha256)) {
                throw new RuntimeException("SHA-256 校验失败");
            }
        } finally {
            try { if (in != null) in.close(); } catch (Throwable ignored) {}
            try { if (os != null) os.close(); } catch (Throwable ignored) {}
            if (conn != null) conn.disconnect();
        }
    }

    static String hex(byte[] bytes) {
        StringBuilder sb = new StringBuilder(bytes.length * 2);
        for (byte b : bytes) {
            sb.append(Character.forDigit((b >> 4) & 0xF, 16));
            sb.append(Character.forDigit(b & 0xF, 16));
        }
        return sb.toString();
    }
}
