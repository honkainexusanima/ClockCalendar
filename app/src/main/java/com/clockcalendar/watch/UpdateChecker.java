package com.clockcalendar.watch;

import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageInfo;
import android.net.Uri;
import android.os.Build;

import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;

/** 检查更新：读取 GitHub 上公开的 update.json（与米游社手表版同一套方案）。 */
public final class UpdateChecker {
    private static final String API_URL =
            "https://api.github.com/repos/honkainexusanima/ClockCalendar-update/contents/update.json?ref=main";
    private static final String RAW_URL =
            "https://raw.githubusercontent.com/honkainexusanima/ClockCalendar-update/main/update.json";

    private UpdateChecker() {}

    public interface Callback {
        void onResult(Info info, String error);
    }

    public interface Progress {
        void onProgress(int percent, long downloaded, long total);
    }

    public static final class Info {
        public int versionCode;
        public String versionName = "";
        public String apkUrlGithub = "";
        public String apkUrlDoubao = "";
        public String notes = "";
        public long size;
        public String sha256 = "";

        public String bestUrl() {
            return apkUrlDoubao == null || apkUrlDoubao.isEmpty() ? apkUrlGithub : apkUrlDoubao;
        }
    }

    public static String currentVersion(Context c) {
        try {
            PackageInfo pi = c.getPackageManager().getPackageInfo(c.getPackageName(), 0);
            return pi.versionName == null ? "1.0.0" : pi.versionName;
        } catch (Throwable e) {
            return "1.0.0";
        }
    }

    public static int currentCode(Context c) {
        try {
            PackageInfo pi = c.getPackageManager().getPackageInfo(c.getPackageName(), 0);
            return pi.versionCode;
        } catch (Throwable e) {
            return 0;
        }
    }

    public static void check(final Callback cb) {
        new Thread(new Runnable() {
            @Override public void run() {
                Info info = null;
                String error = null;
                try {
                    info = loadSync();
                } catch (Exception e) {
                    error = e.getMessage() == null ? e.toString() : e.getMessage();
                }
                final Info fi = info;
                final String fe = error;
                Ui.ui(new Runnable() {
                    @Override public void run() {
                        cb.onResult(fi, fe);
                    }
                });
            }
        }, "update-check").start();
    }

    private static Info loadSync() throws Exception {
        String body = null;
        Exception first = null;
        // raw 直链无频率限制，优先；API 仅在 raw 失败时兜底
        try {
            body = fetch(RAW_URL + "?t=" + System.currentTimeMillis(), "application/json", 8000);
        } catch (Exception e) {
            first = e;
        }
        if (body == null || !body.trim().startsWith("{")) {
            try {
                body = fetch(API_URL, "application/vnd.github.raw+json", 8000);
            } catch (Exception e) {
                throw first != null ? first : e;
            }
        }
        JSONObject o = new JSONObject(body);
        Info info = new Info();
        info.versionCode = o.optInt("versionCode", 0);
        info.versionName = o.optString("versionName", "");
        String legacy = o.optString("apkUrl", "");
        info.apkUrlGithub = o.optString("apkUrlGithub", legacy);
        info.apkUrlDoubao = o.optString("apkUrlDoubao", legacy);
        info.notes = o.optString("notes", "");
        info.size = o.optLong("size", 0);
        info.sha256 = o.optString("sha256", "");
        if (info.versionCode <= 0 || info.versionName.isEmpty()
                || (info.apkUrlGithub.isEmpty() && info.apkUrlDoubao.isEmpty())) {
            throw new IOException("update.json 字段不完整");
        }
        return info;
    }

    private static String fetch(String url, String accept, int timeout) throws Exception {
        HttpURLConnection conn = null;
        try {
            conn = (HttpURLConnection) new URL(url).openConnection();
            conn.setConnectTimeout(timeout);
            conn.setReadTimeout(timeout);
            conn.setRequestMethod("GET");
            conn.setRequestProperty("Accept", accept);
            conn.setRequestProperty("User-Agent", "ClockCalendar-Update");
            conn.setRequestProperty("X-GitHub-Api-Version", "2022-11-28");
            int code = conn.getResponseCode();
            if (code != 200) throw new IOException("HTTP " + code);
            BufferedReader br = new BufferedReader(new InputStreamReader(conn.getInputStream(), "UTF-8"));
            StringBuilder sb = new StringBuilder();
            String line;
            while ((line = br.readLine()) != null) sb.append(line).append('\n');
            br.close();
            return sb.toString();
        } finally {
            if (conn != null) conn.disconnect();
        }
    }

    /** 下载安装包到 files/ext/ClockCalendar.apk。 */
    public static File download(Context c, Info info, Progress progress) throws Exception {
        File dir = new File(c.getFilesDir(), "ext");
        if (!dir.isDirectory() && !dir.mkdirs()) throw new IOException("无法创建安装目录");
        File out = new File(dir, "ClockCalendar.apk");
        String[] urls = new String[]{info.apkUrlDoubao, info.apkUrlGithub};
        Exception last = null;
        for (String url : urls) {
            if (url == null || url.isEmpty()) continue;
            try {
                fetchToFile(url, out, info.size, progress);
                if (out.length() > 10000) return out;
            } catch (Exception e) {
                last = e;
            }
        }
        throw last == null ? new IOException("没有可用的下载地址") : last;
    }

    private static void fetchToFile(String url, File out, long expectSize, Progress progress) throws Exception {
        HttpURLConnection conn = null;
        try {
            conn = (HttpURLConnection) new URL(url).openConnection();
            conn.setConnectTimeout(15000);
            conn.setReadTimeout(30000);
            conn.setRequestProperty("User-Agent", "ClockCalendar-Update");
            conn.setInstanceFollowRedirects(true);
            int code = conn.getResponseCode();
            if (code != 200) throw new IOException("HTTP " + code);
            long total = conn.getContentLength() > 0 ? conn.getContentLength() : expectSize;
            InputStream in = conn.getInputStream();
            FileOutputStream fos = new FileOutputStream(out);
            byte[] buf = new byte[32768];
            long got = 0;
            int n;
            int lastPercent = -1;
            while ((n = in.read(buf)) > 0) {
                fos.write(buf, 0, n);
                got += n;
                if (total > 0) {
                    final int percent = (int) (got * 100 / total);
                    if (percent != lastPercent && progress != null) {
                        lastPercent = percent;
                        progress.onProgress(percent, got, total);
                    }
                }
            }
            fos.close();
            in.close();
        } finally {
            if (conn != null) conn.disconnect();
        }
    }

    /** 调起系统安装器。 */
    public static void install(Context c, File apk) {
        Uri uri = ExtFileProvider.uriFor(apk);
        Intent i = new Intent(Intent.ACTION_VIEW);
        i.setDataAndType(uri, "application/vnd.android.package-archive");
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_GRANT_READ_URI_PERMISSION);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            c.grantUriPermission("com.android.packageinstaller", uri, Intent.FLAG_GRANT_READ_URI_PERMISSION);
            c.grantUriPermission("com.google.android.packageinstaller", uri, Intent.FLAG_GRANT_READ_URI_PERMISSION);
        }
        c.startActivity(i);
    }
}
