package org.transgram.update;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class GithubReleaseTest {

    private static final String JSON = "{"
        + "\"tag_name\":\"v13.2.2-fix\","
        + "\"name\":\"TransGram 13.2.2 fix\","
        + "\"html_url\":\"https://github.com/xmlans/Transgram-android/releases/tag/v13.2.2-fix\","
        + "\"draft\":false,\"prerelease\":false,"
        + "\"body\":\"## What's new\\r\\n\\r\\n- **Night theme**: readable tabs\\r\\n- Fixed `links`\","
        + "\"assets\":["
        + "{\"name\":\"SHA256SUMS.txt\",\"size\":90,\"browser_download_url\":\"https://example.com/SHA256SUMS.txt\"},"
        + "{\"name\":\"TransGram-x86.apk\",\"size\":10,\"browser_download_url\":\"https://example.com/x86.apk\"},"
        + "{\"name\":\"TransGram-13.2.2-fix-arm64.APK\",\"size\":52777457,\"browser_download_url\":\"https://example.com/arm64.apk\"}"
        + "],\"unknown_field\":{\"x\":1}}";

    @Test
    public void readsTheFieldsTheUpdaterNeeds() throws Exception {
        GithubRelease r = GithubRelease.parse(JSON);
        assertEquals("v13.2.2-fix", r.tagName);
        assertEquals("https://github.com/xmlans/Transgram-android/releases/tag/v13.2.2-fix", r.htmlUrl);
        assertFalse(r.prerelease);
        assertEquals(3, r.assets.size());
    }

    @Test
    public void prefersTheArm64Apk() throws Exception {
        GithubRelease.Asset apk = GithubRelease.parse(JSON).apkAsset();
        assertNotNull(apk);
        assertEquals("https://example.com/arm64.apk", apk.browserDownloadUrl);
        assertEquals(52777457L, apk.size);
    }

    @Test
    public void fallsBackToTheOnlyApk() throws Exception {
        GithubRelease r = GithubRelease.parse("{\"tag_name\":\"v1\",\"assets\":[{\"name\":\"a.apk\",\"size\":5,\"browser_download_url\":\"https://e/a.apk\"}]}");
        assertEquals("a.apk", r.apkAsset().name);
        assertNull(r.sumsAsset());
    }

    @Test
    public void noApkMeansNoAsset() throws Exception {
        GithubRelease r = GithubRelease.parse("{\"tag_name\":\"v1\",\"assets\":[]}");
        assertNull(r.apkAsset());
        GithubRelease none = GithubRelease.parse("{\"tag_name\":\"v1\"}");
        assertNull(none.apkAsset());
    }

    @Test
    public void findsTheChecksumFile() throws Exception {
        assertEquals("SHA256SUMS.txt", GithubRelease.parse(JSON).sumsAsset().name);
    }

    @Test(expected = IllegalArgumentException.class)
    public void rejectsBrokenJson() throws Exception {
        GithubRelease.parse("{not json");
    }

    @Test(expected = IllegalArgumentException.class)
    public void rejectsReleaseWithoutTag() throws Exception {
        GithubRelease.parse("{\"name\":\"x\"}");
    }

    @Test
    public void readsChecksumLinesInBothSha256sumFormats() {
        String sums = "2552E34DAD70F0EFA854ED7AA942A24A8E87EE0ABF6A28E32A584DB7861F7D8E  TransGram-13.2.2-arm64.apk\n"
            + "aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa *other.apk\r\n";
        assertEquals("2552e34dad70f0efa854ed7aa942a24a8e87ee0abf6a28e32a584db7861f7d8e",
            GithubRelease.expectedSha256(sums, "TransGram-13.2.2-arm64.apk"));
        assertEquals("aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa",
            GithubRelease.expectedSha256(sums, "other.apk"));
        assertNull(GithubRelease.expectedSha256(sums, "missing.apk"));
        assertNull(GithubRelease.expectedSha256("not-a-hash  x.apk", "x.apk"));
        assertNull(GithubRelease.expectedSha256(null, "x.apk"));
    }

    @Test
    public void notesArePlainAndShort() {
        String notes = GithubRelease.plainNotes("## What's new\r\n\r\n- **Night theme**: readable tabs\r\n- Fixed `links`\n\n\n\nEnd", 1000);
        assertEquals("What's new\n\n• Night theme: readable tabs\n• Fixed links\n\nEnd", notes);
        String cut = GithubRelease.plainNotes("abcdefghij", 5);
        assertEquals("abcd…", cut);
        assertEquals("", GithubRelease.plainNotes(null, 10));
    }

    @Test
    public void safeFileNameKeepsOnlyPlainCharacters() {
        assertEquals("TransGram-13.2.2-fix.apk", GithubRelease.safeFileName("TransGram-13.2.2-fix.apk"));
        assertEquals("evil_name.apk", GithubRelease.safeFileName("../evil name.apk"));
        assertTrue(GithubRelease.safeFileName("x").endsWith(".apk"));
    }
}
