package org.transgram.update;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Locale;

/**
 * Talks to GitHub Releases. Blocking calls: run them off the main thread.
 * Only ever contacted when the user taps "Check for updates" — no background checks.
 */
public final class UpdateChecker {
    public static final String REPO = "xmlans/Transgram-android";
    public static final String LATEST_API = "https://api.github.com/repos/" + REPO + "/releases/latest";
    public static final String RELEASES_PAGE = "https://github.com/" + REPO + "/releases/latest";

    private static final int MAX_JSON_BYTES = 2 * 1024 * 1024;
    private static final int MAX_SUMS_BYTES = 64 * 1024;
    /** Refuse anything bigger: TransGram's APK is ~55 MB. */
    private static final long MAX_APK_BYTES = 400L * 1024 * 1024;
    private static final int BUFFER = 64 * 1024;

    public interface Cancel {
        boolean isCancelled();
    }

    public interface Progress {
        /** Called on the download thread. */
        void onProgress(long done, long total);
    }

    public static final class CancelledException extends IOException {
        public CancelledException() {
            super("cancelled");
        }
    }

    public static final class ChecksumException extends IOException {
        public ChecksumException() {
            super("checksum mismatch");
        }
    }

    private final String userAgent;

    public UpdateChecker(String currentRelease) {
        this.userAgent = "TransGram/" + currentRelease;
    }

    /** The latest non-draft, non-pre-release release. */
    public GithubRelease fetchLatest() throws IOException {
        String json = new String(get(LATEST_API, MAX_JSON_BYTES, true), StandardCharsets.UTF_8);
        try {
            return GithubRelease.parse(json);
        } catch (IllegalArgumentException e) {
            throw new IOException("unexpected reply from GitHub", e);
        }
    }

    /** The checksum the release publishes for {@code apk}, or null when it publishes none. */
    public String fetchExpectedSha256(GithubRelease release, GithubRelease.Asset apk) throws IOException {
        GithubRelease.Asset sums = release.sumsAsset();
        if (sums == null) return null;
        String text = new String(get(sums.browserDownloadUrl, MAX_SUMS_BYTES, false), StandardCharsets.UTF_8);
        return GithubRelease.expectedSha256(text, apk.name);
    }

    /**
     * Downloads {@code apk} to {@code dest} (via a ".part" file) and checks its size and, when given,
     * its SHA-256. On any failure nothing is left at {@code dest}.
     */
    public void download(GithubRelease.Asset apk, String expectedSha256, File dest, Progress progress, Cancel cancel) throws IOException {
        if (apk.size <= 0 || apk.size > MAX_APK_BYTES) throw new IOException("unexpected APK size " + apk.size);
        File part = new File(dest.getPath() + ".part");
        part.delete();
        dest.delete();
        HttpURLConnection c = open(apk.browserDownloadUrl, false);
        boolean ok = false;
        try {
            int code = c.getResponseCode();
            if (code != HttpURLConnection.HTTP_OK) throw new IOException("HTTP " + code);
            MessageDigest md = sha256();
            long done = 0;
            try (InputStream in = c.getInputStream(); FileOutputStream out = new FileOutputStream(part)) {
                byte[] buf = new byte[BUFFER];
                int n;
                long lastReport = 0;
                while ((n = in.read(buf)) > 0) {
                    if (cancel != null && cancel.isCancelled()) throw new CancelledException();
                    if (done + n > apk.size) throw new IOException("file is bigger than announced");
                    out.write(buf, 0, n);
                    md.update(buf, 0, n);
                    done += n;
                    if (progress != null && (done - lastReport >= 256 * 1024 || done == apk.size)) {
                        lastReport = done;
                        progress.onProgress(done, apk.size);
                    }
                }
            }
            if (done != apk.size) throw new IOException("download ended early at " + done + " of " + apk.size);
            if (expectedSha256 != null && !expectedSha256.equals(hex(md.digest()))) throw new ChecksumException();
            if (!part.renameTo(dest)) throw new IOException("could not save the download");
            ok = true;
        } finally {
            c.disconnect();
            if (!ok) {
                part.delete();
                dest.delete();
            }
        }
    }

    private byte[] get(String url, int maxBytes, boolean api) throws IOException {
        HttpURLConnection c = open(url, api);
        try {
            int code = c.getResponseCode();
            if (code != HttpURLConnection.HTTP_OK) throw new IOException("HTTP " + code);
            try (InputStream in = c.getInputStream()) {
                ByteArrayOutputStream out = new ByteArrayOutputStream();
                byte[] buf = new byte[8192];
                int n;
                while ((n = in.read(buf)) > 0) {
                    if (out.size() + n > maxBytes) throw new IOException("reply too large");
                    out.write(buf, 0, n);
                }
                return out.toByteArray();
            }
        } finally {
            c.disconnect();
        }
    }

    private HttpURLConnection open(String url, boolean api) throws IOException {
        if (url == null || !url.toLowerCase(Locale.ROOT).startsWith("https://")) throw new IOException("only https links are used");
        HttpURLConnection c = (HttpURLConnection) new URL(url).openConnection();
        c.setConnectTimeout(15000);
        c.setReadTimeout(30000);
        c.setInstanceFollowRedirects(true); // asset downloads redirect to GitHub's file host (https -> https)
        c.setRequestProperty("User-Agent", userAgent);
        if (api) {
            c.setRequestProperty("Accept", "application/vnd.github+json");
            c.setRequestProperty("X-GitHub-Api-Version", "2022-11-28");
        }
        return c;
    }

    private static MessageDigest sha256() throws IOException {
        try {
            return MessageDigest.getInstance("SHA-256");
        } catch (Exception e) {
            throw new IOException(e);
        }
    }

    static String hex(byte[] bytes) {
        StringBuilder sb = new StringBuilder(bytes.length * 2);
        for (byte b : bytes) sb.append(String.format(Locale.ROOT, "%02x", b & 0xff));
        return sb.toString();
    }
}
