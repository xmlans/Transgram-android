package org.transgram.update;

import com.google.gson.Gson;
import com.google.gson.JsonParseException;
import com.google.gson.annotations.SerializedName;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** The parts of GitHub's "latest release" JSON the updater uses. Pure Java (Gson only). */
public final class GithubRelease {

    public static final class Asset {
        public String name;
        public long size;
        @SerializedName("browser_download_url")
        public String browserDownloadUrl;
    }

    @SerializedName("tag_name")
    public String tagName;
    public String name;
    public String body;
    @SerializedName("html_url")
    public String htmlUrl;
    public boolean draft;
    public boolean prerelease;
    public List<Asset> assets = new ArrayList<>();

    /** @throws IllegalArgumentException when the text is not a release object with a tag. */
    public static GithubRelease parse(String json) {
        GithubRelease r;
        try {
            r = new Gson().fromJson(json, GithubRelease.class);
        } catch (JsonParseException e) {
            throw new IllegalArgumentException("not a release", e);
        }
        if (r == null || r.tagName == null || r.tagName.trim().isEmpty()) {
            throw new IllegalArgumentException("release has no tag");
        }
        if (r.assets == null) r.assets = new ArrayList<>();
        return r;
    }

    /** The APK to install: the arm64 one when there are several, else the first; null if none. */
    public Asset apkAsset() {
        Asset first = null;
        for (Asset a : assets) {
            if (a == null || a.name == null || a.browserDownloadUrl == null) continue;
            String n = a.name.toLowerCase(Locale.ROOT);
            if (!n.endsWith(".apk")) continue;
            if (n.contains("arm64")) return a;
            if (first == null) first = a;
        }
        return first;
    }

    /** The SHA256SUMS file published next to the APK, or null. */
    public Asset sumsAsset() {
        for (Asset a : assets) {
            if (a != null && a.name != null && a.browserDownloadUrl != null
                    && a.name.toLowerCase(Locale.ROOT).startsWith("sha256sums")) {
                return a;
            }
        }
        return null;
    }

    /** The hash for {@code fileName} in sha256sum output ("hash  name" or "hash *name"), lower case; null if absent. */
    public static String expectedSha256(String sums, String fileName) {
        if (sums == null || fileName == null) return null;
        for (String line : sums.split("\\r?\\n")) {
            String t = line.trim();
            int space = t.indexOf(' ');
            if (space != 64) continue;
            String hash = t.substring(0, 64);
            if (!hash.matches("[0-9A-Fa-f]{64}")) continue;
            String name = t.substring(64).trim();
            if (name.startsWith("*")) name = name.substring(1);
            if (name.equals(fileName)) return hash.toLowerCase(Locale.ROOT);
        }
        return null;
    }

    /** Release notes as plain text for a dialog: no Markdown marks, at most {@code max} characters. */
    public static String plainNotes(String markdown, int max) {
        if (markdown == null) return "";
        StringBuilder out = new StringBuilder();
        for (String line : markdown.replace("\r\n", "\n").replace('\r', '\n').split("\n", -1)) {
            String t = line.trim();
            t = t.replaceFirst("^#{1,6}\\s+", "");
            t = t.replaceFirst("^[-*+]\\s+", "• ");
            t = t.replace("**", "").replace("__", "").replace("`", "");
            t = t.replaceAll("\\[([^\\]]+)]\\([^)]*\\)", "$1");
            out.append(t).append('\n');
        }
        String s = out.toString().replaceAll("\n{3,}", "\n\n").trim();
        if (s.length() > max) s = s.substring(0, Math.max(0, max - 1)).trim() + "…";
        return s;
    }

    /** A file name that is safe to create in the app's own folder. Always ends with ".apk". */
    public static String safeFileName(String name) {
        String base = name == null ? "" : name.substring(name.lastIndexOf('/') + 1);
        base = base.substring(base.lastIndexOf('\\') + 1);
        base = base.replaceAll("[^A-Za-z0-9._-]", "_").replaceAll("^\\.+", "");
        if (base.isEmpty()) base = "TransGram-update";
        if (!base.toLowerCase(Locale.ROOT).endsWith(".apk")) base += ".apk";
        return base;
    }
}
