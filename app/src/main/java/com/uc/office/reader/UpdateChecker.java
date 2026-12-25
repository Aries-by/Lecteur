package com.uc.office.reader;

import android.app.Activity;
import android.app.DownloadManager;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Environment;
import android.os.Handler;
import android.os.Looper;
import android.text.TextUtils;
import android.widget.Toast;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;

/**
 * GitHub release based update check. Reads the latest release metadata from
 * the repository's public Releases API and, when an APK asset is published,
 * hands the download to Android's DownloadManager.
 */
public final class UpdateChecker {
    public static final String OWNER = "Aries-by";
    public static final String REPO_NAME = "Lecteur";
    public static final String REPO_URL = "https://github.com/" + OWNER + "/" + REPO_NAME;
    public static final String REPO_DISPLAY = "github.com/" + OWNER + "/" + REPO_NAME;
    private static final String API_LATEST = "https://api.github.com/repos/" + OWNER + "/" + REPO_NAME + "/releases/latest";

    private UpdateChecker() {
    }

    public static final class Release {
        public String tag = "";
        public String title = "";
        public String htmlUrl = REPO_URL + "/releases";
        public String notes = "";
        public String apkUrl = "";
        public String apkName = "";
    }

    public interface Callback {
        void onResult(Release release);

        void onNoRelease();

        void onError(String message);
    }

    public static void checkLatest(final Activity activity, final Callback callback) {
        final Handler ui = new Handler(Looper.getMainLooper());
        new Thread(new Runnable() {
            @Override
            public void run() {
                HttpURLConnection conn = null;
                try {
                    URL url = new URL(API_LATEST);
                    conn = (HttpURLConnection) url.openConnection();
                    conn.setRequestMethod("GET");
                    conn.setConnectTimeout(10000);
                    conn.setReadTimeout(10000);
                    conn.setRequestProperty("Accept", "application/vnd.github+json");
                    conn.setRequestProperty("User-Agent", "Lecteur-Android");
                    final int code = conn.getResponseCode();
                    if (code == 404) {
                        ui.post(new Runnable() {
                            @Override
                            public void run() {
                                callback.onNoRelease();
                            }
                        });
                        return;
                    }
                    if (code == 403 || code == 429) {
                        ui.post(new Runnable() {
                            @Override
                            public void run() {
                                callback.onError("GitHub 接口访问受限，请稍后再试");
                            }
                        });
                        return;
                    }
                    if (code < 200 || code >= 300) {
                        ui.post(new Runnable() {
                            @Override
                            public void run() {
                                callback.onError("服务器返回 HTTP " + code);
                            }
                        });
                        return;
                    }
                    InputStream in = conn.getInputStream();
                    ByteArrayOutputStream bos = new ByteArrayOutputStream();
                    byte[] buf = new byte[4096];
                    int n;
                    while ((n = in.read(buf)) != -1) {
                        bos.write(buf, 0, n);
                    }
                    in.close();
                    String body = new String(bos.toByteArray(), "UTF-8");
                    JSONObject root = new JSONObject(body);
                    final Release r = new Release();
                    r.tag = root.optString("tag_name", "").trim();
                    r.title = root.optString("name", r.tag);
                    r.htmlUrl = root.optString("html_url", REPO_URL + "/releases");
                    r.notes = root.optString("body", "");
                    JSONArray assets = root.optJSONArray("assets");
                    if (assets != null) {
                        for (int i = 0; i < assets.length(); i++) {
                            JSONObject a = assets.optJSONObject(i);
                            if (a == null) {
                                continue;
                            }
                            String name = a.optString("name", "");
                            if (name.toLowerCase().endsWith(".apk")) {
                                r.apkName = name;
                                r.apkUrl = a.optString("browser_download_url", "");
                                break;
                            }
                        }
                    }
                    ui.post(new Runnable() {
                        @Override
                        public void run() {
                            callback.onResult(r);
                        }
                    });
                } catch (final Throwable t) {
                    ui.post(new Runnable() {
                        @Override
                        public void run() {
                            callback.onError("网络连接失败，请检查网络后重试");
                        }
                    });
                } finally {
                    if (conn != null) {
                        conn.disconnect();
                    }
                }
            }
        }).start();
    }

    /** Strips a leading "v" from a release tag. */
    public static String cleanVersion(String tag) {
        if (tag == null) {
            return "";
        }
        String s = tag.trim();
        if (s.startsWith("v") || s.startsWith("V")) {
            s = s.substring(1);
        }
        return s;
    }

    /** Returns true when remoteVersion is strictly newer than currentVersion. */
    public static boolean isNewer(String remoteVersion, String currentVersion) {
        return compareVersions(remoteVersion, currentVersion) > 0;
    }

    public static int compareVersions(String a, String b) {
        int[] pa = parseVersion(a);
        int[] pb = parseVersion(b);
        int len = Math.max(pa.length, pb.length);
        for (int i = 0; i < len; i++) {
            int va = i < pa.length ? pa[i] : 0;
            int vb = i < pb.length ? pb[i] : 0;
            if (va != vb) {
                return va > vb ? 1 : -1;
            }
        }
        return 0;
    }

    private static int[] parseVersion(String s) {
        String clean = cleanVersion(s);
        int cut = clean.length();
        for (int i = 0; i < clean.length(); i++) {
            char c = clean.charAt(i);
            if (c == '-' || c == '+' || c == ' ') {
                cut = i;
                break;
            }
        }
        clean = clean.substring(0, cut);
        String[] parts = clean.split("\\.");
        int[] out = new int[parts.length];
        for (int i = 0; i < parts.length; i++) {
            int value = 0;
            String p = parts[i];
            for (int j = 0; j < p.length(); j++) {
                char c = p.charAt(j);
                if (c < '0' || c > '9') {
                    break;
                }
                value = value * 10 + (c - '0');
            }
            out[i] = value;
        }
        return out;
    }

    public static void openUrl(Activity activity, String url) {
        if (TextUtils.isEmpty(url)) {
            url = REPO_URL;
        }
        try {
            Intent i = new Intent(Intent.ACTION_VIEW, Uri.parse(url));
            i.addCategory(Intent.CATEGORY_BROWSABLE);
            activity.startActivity(i);
        } catch (Throwable t) {
            Toast.makeText(activity, "未找到浏览器，项目地址：" + REPO_DISPLAY, Toast.LENGTH_LONG).show();
        }
    }

    public static boolean downloadApk(Activity activity, Release release) {
        if (release == null || TextUtils.isEmpty(release.apkUrl)) {
            return false;
        }
        try {
            String version = cleanVersion(release.tag);
            String fileName = "Lecteur-" + (TextUtils.isEmpty(version) ? "update" : version) + ".apk";
            DownloadManager.Request req = new DownloadManager.Request(Uri.parse(release.apkUrl));
            req.setTitle("正在下载 Lecteur " + version);
            req.setDescription("来自 GitHub Releases");
            req.setMimeType("application/vnd.android.package-archive");
            req.setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED);
            req.setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, fileName);
            DownloadManager dm = (DownloadManager) activity.getSystemService(Context.DOWNLOAD_SERVICE);
            if (dm == null) {
                return false;
            }
            dm.enqueue(req);
            Toast.makeText(activity, "已开始下载，完成后点击通知安装", Toast.LENGTH_LONG).show();
            return true;
        } catch (Throwable t) {
            Toast.makeText(activity, "无法启动下载，改用浏览器打开", Toast.LENGTH_LONG).show();
            return false;
        }
    }
}
