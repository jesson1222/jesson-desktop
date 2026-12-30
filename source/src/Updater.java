package cn.vv5.shanlan;

import android.app.Activity;
import android.content.Intent;
import android.content.pm.PackageInfo;
import android.net.Uri;
import android.os.Build;
import android.os.SystemClock;
import android.provider.Settings;
import java.io.*;
import java.net.HttpURLConnection;
import java.net.URL;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Consumer;
import javax.net.ssl.HttpsURLConnection;
import org.json.*;

/** GitHub Release OTA 在线检测、多线路容错下载、SHA-256 校验与拉起系统安装器 */
final class Updater {
    static final String REPO = "jesson1222/jesson-desktop";
    private static final String[] LATEST_JSON_URLS = {
        "https://github.com/" + REPO + "/releases/latest/download/latest.json",
        "https://gh-proxy.com/https://github.com/" + REPO + "/releases/latest/download/latest.json",
        "https://mirror.ghproxy.com/https://github.com/" + REPO + "/releases/latest/download/latest.json",
        "https://api.github.com/repos/" + REPO + "/releases/latest"
    };
    private static final String DEFAULT_APK_URL =
        "https://github.com/" + REPO + "/releases/latest/download/Jesson-desktop.apk";

    private final Activity activity;
    private final Consumer<String> sink;
    private final ExecutorService io = Executors.newSingleThreadExecutor();
    private volatile boolean busy;
    private volatile long lastAutoCheck = -1800000L;
    private volatile JSONObject latestRemote;

    Updater(Activity activity, Consumer<String> callback) {
        this.activity = activity;
        this.sink = callback;
    }

    int currentCode() {
        try {
            PackageInfo p = activity.getPackageManager().getPackageInfo(activity.getPackageName(), 0);
            return p.versionCode;
        } catch (Exception e) {
            return 0;
        }
    }

    String currentName() {
        try {
            PackageInfo p = activity.getPackageManager().getPackageInfo(activity.getPackageName(), 0);
            return p.versionName == null ? "1.0" : p.versionName;
        } catch (Exception e) {
            return "1.0";
        }
    }

    String versionInfoJson() {
        try {
            return new JSONObject()
                .put("code", currentCode())
                .put("name", currentName())
                .put("pkg", activity.getPackageName())
                .put("repo", REPO)
                .toString();
        } catch (JSONException e) {
            return "{}";
        }
    }

    private void emit(JSONObject obj) {
        try {
            obj.put("currentCode", currentCode()).put("currentName", currentName()).put("repo", REPO);
            sink.accept(obj.toString());
        } catch (Exception ignored) {}
    }

    void check(boolean manual) {
        long now = SystemClock.elapsedRealtime();
        if (!manual && now - lastAutoCheck < 1800000L) return;
        if (busy) {
            if (manual) emitState("checking", "正在处理更新任务，请稍候…");
            return;
        }
        busy = true;
        if (!manual) lastAutoCheck = now;
        if (manual) emitState("checking", "正在从 GitHub 检查新版本…");
        io.execute(() -> {
            try {
                JSONObject remote = fetchLatestMeta();
                if (remote == null) {
                    if (manual) emitState("error", "暂时无法连接更新服务器，请检查车机网络");
                    return;
                }
                int remoteCode = remote.optInt("versionCode", 0);
                int localCode = currentCode();
                latestRemote = remote;
                if (remoteCode > localCode) {
                    JSONObject out = new JSONObject()
                        .put("state", "available")
                        .put("manual", manual)
                        .put("remoteCode", remoteCode)
                        .put("remoteName", remote.optString("versionName", remote.optString("tag", "")))
                        .put("tag", remote.optString("tag", ""))
                        .put("notes", remote.optString("notes", ""))
                        .put("sha256", remote.optString("sha256", ""))
                        .put("size", remote.optLong("size", 0L))
                        .put("url", remote.optString("downloadUrl", DEFAULT_APK_URL));
                    emit(out);
                } else if (manual) {
                    emitState("up_to_date", "当前已是最新版本 v" + currentName());
                }
            } catch (Exception e) {
                if (manual) emitState("error", "检查更新失败：" + e.getClass().getSimpleName());
            } finally {
                busy = false;
            }
        });
    }

    void download() {
        final JSONObject remote = latestRemote;
        if (remote == null) {
            check(true);
            return;
        }
        if (busy) return;
        busy = true;
        io.execute(() -> {
            File dir = new File(activity.getFilesDir(), "updates");
            if (!dir.exists()) dir.mkdirs();
            File part = new File(dir, "update.apk.part");
            File target = new File(dir, "update.apk");
            String expectedSha = remote.optString("sha256", "").trim().toLowerCase(Locale.ROOT);
            String baseUrl = remote.optString("downloadUrl", DEFAULT_APK_URL).trim();
            if (!baseUrl.startsWith("https://")) baseUrl = DEFAULT_APK_URL;

            List<String> urls = new ArrayList<>();
            urls.add(baseUrl);
            if (baseUrl.startsWith("https://github.com/")) {
                urls.add("https://gh-proxy.com/" + baseUrl);
                urls.add("https://mirror.ghproxy.com/" + baseUrl);
            }

            boolean ok = false;
            String lastErr = "下载失败";
            for (String url : urls) {
                if (part.exists()) part.delete();
                try {
                    downloadOne(url, part, remote.optLong("size", 0L));
                    if (!expectedSha.isEmpty()) {
                        String actualSha = sha256(part);
                        if (!expectedSha.equals(actualSha)) {
                            part.delete();
                            lastErr = "安装包完整性校验失败，请重试";
                            continue;
                        }
                    }
                    if (target.exists()) target.delete();
                    if (!part.renameTo(target)) throw new IOException("无法保存更新文件");
                    ok = true;
                    break;
                } catch (Exception e) {
                    lastErr = "下载受阻：" + e.getClass().getSimpleName();
                }
            }
            busy = false;
            if (!ok) {
                emitState("error", lastErr);
                return;
            }
            try {
                emit(new JSONObject()
                    .put("state", "ready")
                    .put("remoteName", remote.optString("versionName", ""))
                    .put("tag", remote.optString("tag", ""))
                    .put("notes", remote.optString("notes", "")));
            } catch (JSONException ignored) {}
            activity.runOnUiThread(this::install);
        });
    }

    void install() {
        File apk = new File(new File(activity.getFilesDir(), "updates"), "update.apk");
        if (!apk.isFile() || apk.length() < 102400L) {
            emitState("error", "未找到已下载的安装包，请重新下载");
            return;
        }
        try {
            if (Build.VERSION.SDK_INT >= 26 && !activity.getPackageManager().canRequestPackageInstalls()) {
                emitState("need_permission", "请先在系统设置中允许「Jesson桌面」安装未知应用，授权后返回再点「立即安装」");
                Intent perm = new Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                    Uri.parse("package:" + activity.getPackageName())).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                activity.startActivity(perm);
                return;
            }
            Uri uri = Uri.parse("content://" + activity.getPackageName() + ".updateprovider/update.apk");
            Intent installIntent = new Intent(Intent.ACTION_VIEW)
                .setDataAndType(uri, "application/vnd.android.package-archive")
                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_ACTIVITY_NEW_TASK);
            activity.startActivity(installIntent);
        } catch (Exception e) {
            emitState("error", "无法调起系统安装器：" + e.getClass().getSimpleName());
        }
    }

    void shutdown() {
        io.shutdownNow();
    }

    private void emitState(String state, String message) {
        try {
            emit(new JSONObject().put("state", state).put("message", message));
        } catch (JSONException ignored) {}
    }

    private JSONObject fetchLatestMeta() {
        for (String u : LATEST_JSON_URLS) {
            try {
                String body = httpGetString(u);
                if (body == null || body.isEmpty()) continue;
                JSONObject j = new JSONObject(body);
                if (j.has("versionCode")) return j;
                // 兼容 GitHub Releases API 响应
                if (j.has("tag_name")) {
                    String tag = j.optString("tag_name", "");
                    String notes = j.optString("body", "");
                    String apkUrl = DEFAULT_APK_URL;
                    long apkSize = 0L;
                    JSONArray assets = j.optJSONArray("assets");
                    if (assets != null) {
                        for (int i = 0; i < assets.length(); i++) {
                            JSONObject a = assets.optJSONObject(i);
                            if (a == null) continue;
                            String name = a.optString("name", "");
                            if ("latest.json".equals(name)) {
                                String lj = httpGetString(a.optString("browser_download_url", ""));
                                if (lj != null && !lj.isEmpty()) {
                                    JSONObject parsed = new JSONObject(lj);
                                    if (parsed.has("versionCode")) return parsed;
                                }
                            }
                            if (name.endsWith(".apk")) {
                                apkUrl = a.optString("browser_download_url", apkUrl);
                                apkSize = a.optLong("size", 0L);
                            }
                        }
                    }
                    int inferred = parseTagVersionCode(tag);
                    return new JSONObject()
                        .put("versionCode", inferred)
                        .put("versionName", tag.replaceFirst("^v", ""))
                        .put("tag", tag)
                        .put("notes", notes)
                        .put("size", apkSize)
                        .put("downloadUrl", apkUrl);
                }
            } catch (Exception ignored) {}
        }
        return null;
    }

    private static int parseTagVersionCode(String tag) {
        if (tag == null) return 0;
        String[] parts = tag.replaceFirst("^v", "").split("\\.");
        try {
            if (parts.length >= 3) {
                return Integer.parseInt(parts[0]) * 10000 + Integer.parseInt(parts[1]) * 100 + Integer.parseInt(parts[2]);
            }
        } catch (Exception ignored) {}
        return 0;
    }

    private HttpsURLConnection openHttpsFollow(String urlStr, int timeoutMs) throws IOException {
        String currentUrl = urlStr;
        for (int hops = 0; hops < 6; hops++) {
            if (!currentUrl.startsWith("https://")) throw new IOException("HTTPS required");
            HttpsURLConnection conn = (HttpsURLConnection) new URL(currentUrl).openConnection();
            conn.setInstanceFollowRedirects(false);
            conn.setConnectTimeout(timeoutMs);
            conn.setReadTimeout(timeoutMs);
            conn.setRequestProperty("User-Agent", "JessonDesktop/" + currentName());
            int code = conn.getResponseCode();
            if (code == 301 || code == 302 || code == 303 || code == 307 || code == 308) {
                String loc = conn.getHeaderField("Location");
                conn.disconnect();
                if (loc == null || !loc.startsWith("https://")) throw new IOException("Unsafe redirect");
                currentUrl = loc;
                continue;
            }
            if (code != HttpURLConnection.HTTP_OK) {
                conn.disconnect();
                throw new IOException("HTTP " + code);
            }
            return conn;
        }
        throw new IOException("Too many redirects");
    }

    private String httpGetString(String urlStr) throws IOException {
        HttpsURLConnection conn = openHttpsFollow(urlStr, 8000);
        try (BufferedReader r = new BufferedReader(new InputStreamReader(conn.getInputStream(), "UTF-8"))) {
            StringBuilder sb = new StringBuilder();
            String line;
            while ((line = r.readLine()) != null && sb.length() < 65536) sb.append(line).append('\n');
            return sb.toString().trim();
        } finally {
            conn.disconnect();
        }
    }

    private void downloadOne(String urlStr, File dest, long fallbackTotal) throws IOException {
        HttpsURLConnection conn = openHttpsFollow(urlStr, 15000);
        long total = conn.getContentLengthLong();
        if (total <= 0L) total = fallbackTotal;
        long loaded = 0L;
        long lastEmit = 0L;
        int lastPct = -1;
        try (InputStream in = conn.getInputStream(); FileOutputStream out = new FileOutputStream(dest)) {
            byte[] buf = new byte[16384];
            int n;
            while ((n = in.read(buf)) > 0) {
                out.write(buf, 0, n);
                loaded += n;
                long now = SystemClock.elapsedRealtime();
                int pct = total > 0 ? (int) Math.min(100, loaded * 100 / total) : -1;
                if (now - lastEmit >= 250 || (pct >= 0 && pct - lastPct >= 2)) {
                    lastEmit = now;
                    lastPct = pct;
                    try {
                        emit(new JSONObject()
                            .put("state", "downloading")
                            .put("progress", pct)
                            .put("loaded", loaded)
                            .put("total", total));
                    } catch (JSONException ignored) {}
                }
            }
            out.flush();
        } finally {
            conn.disconnect();
        }
    }

    private static String sha256(File file) throws Exception {
        MessageDigest md = MessageDigest.getInstance("SHA-256");
        try (InputStream in = new FileInputStream(file)) {
            byte[] buf = new byte[16384];
            int n;
            while ((n = in.read(buf)) > 0) md.update(buf, 0, n);
        }
        StringBuilder sb = new StringBuilder();
        for (byte b : md.digest()) sb.append(String.format(Locale.US, "%02x", b));
        return sb.toString();
    }
}
