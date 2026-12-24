package com.iniexe.rollcall;

import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

final class ReleaseUpdateNotifier {
    private static final String API = "https://api.github.com/repos/inianexe/Rollcall/releases?per_page=10";
    static final long REMINDER_DELAY = 24L * 60 * 60 * 1000;
    private static final long CHECK_INTERVAL = 6L * 60 * 60 * 1000;
    private static final ExecutorService EXECUTOR = Executors.newSingleThreadExecutor();

    interface CheckCallback { void onResult(Release release, String error); }

    static final class Release {
        final String tag, title, notes, releaseUrl, apkName, downloadUrl, digest, policy;
        final long versionCode;
        Release(String tag, String title, String notes, String releaseUrl,
                String apkName, String downloadUrl, String digest, long versionCode, String policy) {
            this.tag = tag; this.title = title; this.notes = notes; this.releaseUrl = releaseUrl;
            this.apkName = apkName; this.downloadUrl = downloadUrl; this.digest = digest;
            this.versionCode = versionCode; this.policy = policy;
        }
    }

    private ReleaseUpdateNotifier() { }

    static void check(Context context) {
        Context app = context.getApplicationContext();
        android.content.SharedPreferences prefs = app.getSharedPreferences("release_updates", Context.MODE_PRIVATE);
        long now = System.currentTimeMillis();
        long snoozedUntil = prefs.getLong("snoozed_until", 0);
        if (now - prefs.getLong("last_check", 0) < CHECK_INTERVAL
                && !(snoozedUntil > 0 && now >= snoozedUntil)) return;
        EXECUTOR.execute(() -> {
            try {
                Release release = fetchLatest(app);
                prefs.edit().putLong("last_check", now).apply();
                boolean deferred = release != null && isDeferred(release.tag,
                        prefs.getString("snoozed_tag", ""), prefs.getLong("snoozed_until", 0), now);
                if (release != null && !deferred && isNewer(release, app)) {
                    prefs.edit().remove("snoozed_until").apply();
                    new Handler(Looper.getMainLooper()).post(() -> {
                        if (context instanceof android.app.Activity
                                && !((android.app.Activity) context).isFinishing()
                                && !((android.app.Activity) context).isDestroyed()) openUpdate(context, release);
                    });
                }
            } catch (Exception ignored) {
                // An optional update lookup must not affect app startup or MyCamu sync.
            }
        });
    }

    static void checkNow(Context context, CheckCallback callback) {
        Context app = context.getApplicationContext();
        EXECUTOR.execute(() -> {
            Release release = null;
            String error = "";
            try {
                Release latest = fetchLatest(app);
                if (latest != null && isNewer(latest, app)) release = latest;
            } catch (Exception ignored) { error = "Couldn’t reach GitHub. Check your connection and try again."; }
            Release result = release;
            String resultError = error;
            new Handler(Looper.getMainLooper()).post(() -> callback.onResult(result, resultError));
        });
    }

    static void openUpdate(Context context, Release release) {
        Intent intent = updateIntent(context, release);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        context.startActivity(intent);
    }

    static Intent updateIntent(Context context, Release release) {
        Intent intent = new Intent(context, UpdateActivity.class);
        intent.putExtra(UpdateActivity.EXTRA_TAG, release.tag);
        intent.putExtra(UpdateActivity.EXTRA_TITLE, release.title);
        intent.putExtra(UpdateActivity.EXTRA_NOTES, release.notes);
        intent.putExtra(UpdateActivity.EXTRA_RELEASE_URL, release.releaseUrl);
        intent.putExtra(UpdateActivity.EXTRA_APK_NAME, release.apkName);
        intent.putExtra(UpdateActivity.EXTRA_DOWNLOAD_URL, release.downloadUrl);
        intent.putExtra(UpdateActivity.EXTRA_DIGEST, release.digest);
        intent.putExtra(UpdateActivity.EXTRA_POLICY, release.policy);
        return intent;
    }

    static Release fetchLatest(Context context) throws Exception {
        HttpURLConnection connection = null;
        try {
            connection = (HttpURLConnection) new URL(API).openConnection();
            connection.setRequestProperty("Accept", "application/vnd.github+json");
            connection.setRequestProperty("User-Agent", "Rollcall-Android");
            connection.setConnectTimeout(8000);
            connection.setReadTimeout(8000);
            if (connection.getResponseCode() != HttpURLConnection.HTTP_OK) throw new IllegalStateException("GitHub response");
            ByteArrayOutputStream output = new ByteArrayOutputStream();
            byte[] buffer = new byte[4096];
            int count;
            while ((count = connection.getInputStream().read(buffer)) != -1) {
                if (output.size() + count > 256 * 1024) throw new IllegalStateException("Release response too large");
                output.write(buffer, 0, count);
            }
            JSONArray releases = new JSONArray(new String(output.toByteArray(), StandardCharsets.UTF_8));
            for (int r = 0; r < releases.length(); r++) {
                JSONObject release = releases.optJSONObject(r);
                if (release == null || release.optBoolean("draft") || release.optBoolean("prerelease")) continue;
                String tag = release.optString("tag_name", ""), url = release.optString("html_url", "");
                if (tag.isEmpty() || !isGithubRelease(url)) continue;
                String body = release.optString("body", "");
                Matcher code = Pattern.compile("(?m)^<!-- rollcall-version-code: (\\d+) -->\\s*$").matcher(body);
                Matcher versionNameMatch = Pattern.compile("(?m)^<!-- rollcall-version-name: ([A-Za-z0-9._-]{1,80}) -->\\s*$").matcher(body);
                long versionCode = code.find() ? Long.parseLong(code.group(1)) : -1;
                String versionName = versionNameMatch.find() ? versionNameMatch.group(1) : tag;
                String policy = parsePolicy(body);
                String notes = body.replaceAll("(?m)^<!-- rollcall-(?:version-(?:code|name)|update-policy): .* -->\\s*$", "").trim();
                JSONArray assets = release.optJSONArray("assets");
                if (assets == null) continue;
                for (int i = 0; i < assets.length(); i++) {
                    JSONObject asset = assets.optJSONObject(i);
                    if (asset == null) continue;
                    String name = asset.optString("name", ""), download = asset.optString("browser_download_url", "");
                    if (!matchesApk(name, context.getPackageName().endsWith(".emergency")) || !isGithubDownload(download)) continue;
                    return new Release(versionName, release.optString("name", "Rollcall update"),
                            notes, url, name, download, asset.optString("digest", ""), versionCode, policy);
                }
            }
            return null;
        } finally {
            if (connection != null) connection.disconnect();
        }
    }

    static boolean matchesApk(String name, boolean emergency) {
        String lower = name.toLowerCase(java.util.Locale.ROOT);
        return lower.endsWith(".apk") && !lower.contains("debug")
                && lower.contains("emergency") == emergency;
    }

    static boolean isDeferred(String tag, String snoozedTag, long until, long now) {
        return tag.equals(snoozedTag) && now < until;
    }

    static void snooze(Context context, String tag) {
        context.getSharedPreferences("release_updates", Context.MODE_PRIVATE).edit()
                .putString("snoozed_tag", tag)
                .putLong("snoozed_until", System.currentTimeMillis() + REMINDER_DELAY).apply();
        ReleaseUpdateWorker.remind(context);
        android.app.NotificationManager manager = (android.app.NotificationManager)
                context.getSystemService(Context.NOTIFICATION_SERVICE);
        if (manager != null) manager.cancel(ReleaseUpdateWorker.NOTIFICATION_ID);
    }

    static String parsePolicy(String body) {
        Matcher match = Pattern.compile("(?m)^<!-- rollcall-update-policy: (optional|recommended|required) -->\\s*$")
                .matcher(body == null ? "" : body);
        return match.find() ? match.group(1) : "optional";
    }

    private static String versionName(Context context) throws PackageManager.NameNotFoundException {
        PackageInfo info = Build.VERSION.SDK_INT >= 33
                ? context.getPackageManager().getPackageInfo(context.getPackageName(), PackageManager.PackageInfoFlags.of(0))
                : context.getPackageManager().getPackageInfo(context.getPackageName(), 0);
        return info.versionName == null ? "0" : info.versionName;
    }

    private static long versionCode(Context context) throws PackageManager.NameNotFoundException {
        PackageInfo info = Build.VERSION.SDK_INT >= 33
                ? context.getPackageManager().getPackageInfo(context.getPackageName(), PackageManager.PackageInfoFlags.of(0))
                : context.getPackageManager().getPackageInfo(context.getPackageName(), 0);
        return Build.VERSION.SDK_INT >= 28 ? info.getLongVersionCode() : info.versionCode;
    }

    static boolean isNewer(Release release, Context context) throws PackageManager.NameNotFoundException {
        return release.versionCode > 0 ? release.versionCode > versionCode(context)
                : isNewer(release.tag, versionName(context));
    }

    private static boolean isNewer(String latest, String current) {
        String[] a = latest.replaceFirst("^[vV]", "").split("[.+-]", 4);
        String[] b = current.replaceFirst("^[vV]", "").split("[.+-]", 4);
        try {
            for (int i = 0; i < Math.max(a.length, b.length); i++) {
                int x = i < a.length ? Integer.parseInt(a[i]) : 0;
                int y = i < b.length ? Integer.parseInt(b[i]) : 0;
                if (x != y) return x > y;
            }
        } catch (NumberFormatException ignored) { return false; }
        return false;
    }

    private static boolean isGithubRelease(String value) {
        Uri uri = Uri.parse(value);
        return "https".equals(uri.getScheme()) && "github.com".equals(uri.getHost())
                && uri.getPath() != null && uri.getPath().startsWith("/inianexe/Rollcall/releases/");
    }

    private static boolean isGithubDownload(String value) {
        Uri uri = Uri.parse(value);
        return "https".equals(uri.getScheme()) && "github.com".equals(uri.getHost())
                && uri.getPath() != null && uri.getPath().startsWith("/inianexe/Rollcall/releases/download/");
    }

}
