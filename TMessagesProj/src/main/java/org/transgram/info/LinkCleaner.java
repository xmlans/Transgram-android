package org.transgram.info;

import org.telegram.tgnet.TLRPC;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * TransGram: strips known tracking parameters from links in outgoing text (spec 2026-11-15 §3.5.1).
 * The rules are our own (not copied from ClearURLs or other lists). Pure; safe in JVM tests.
 */
public final class LinkCleaner {
    private LinkCleaner() {
    }

    /** http(s) links made of ASCII URL characters: stops at spaces, CJK text and full-width punctuation. */
    private static final Pattern URL = Pattern.compile("(?i)https?://[A-Za-z0-9\\-._~:/?#\\[\\]@!$&'()*+,;=%]+");

    /** Removed on every site (names compared in lower case), plus everything starting with "utm_". */
    private static final Set<String> GLOBAL = set("fbclid", "gclid", "dclid", "gbraid", "wbraid", "msclkid", "mc_cid", "mc_eid",
            "igshid", "yclid", "twclid", "ttclid", "_hsenc", "_hsmi", "mkt_tok");

    /** Hosts whose links are only redirects to the real (tracked) address. */
    private static final Set<String> SHORT_HOSTS = set("b23.tv", "bili2233.cn", "xhslink.com", "v.douyin.com", "vm.tiktok.com", "vt.tiktok.com",
            "163cn.tv");

    private static final class Site {
        final String[] domains;
        /** Match only these exact hosts, not their subdomains. */
        final boolean exactHosts;
        /** The rule is used only for paths matching this from the start (query and fragment excluded); null = every path. */
        final Pattern path;
        final Set<String> remove;
        final Set<String> keep;
        /** Remove every parameter not in {@link #keep}: for content pages whose share links keep gaining new trackers. */
        final boolean keepOnly;
        /** Lower-case "name=value" parameters that only repeat the default and are removed too, such as Bilibili's p=1. */
        final Set<String> defaults;

        private Site(String[] domains, boolean exactHosts, String path, Set<String> remove, Set<String> keep, boolean keepOnly,
                     Set<String> defaults) {
            this.domains = domains;
            this.exactHosts = exactHosts;
            this.path = path == null ? null : Pattern.compile(path);
            this.remove = remove;
            this.keep = keep;
            this.keepOnly = keepOnly;
            this.defaults = defaults;
        }

        /** Removes the listed parameters (plus the global ones) on these domains and their subdomains. */
        static Site removing(String[] domains, Set<String> remove, Set<String> keep) {
            return new Site(domains, false, null, remove, keep, false, Collections.<String>emptySet());
        }

        /** Like {@link #removing}, only on these exact hosts and on paths matching {@code path}. */
        static Site removing(String[] hosts, String path, Set<String> remove) {
            return new Site(hosts, true, path, remove, Collections.<String>emptySet(), false, Collections.<String>emptySet());
        }

        /** Keeps only {@code keep} on these exact hosts, on paths matching {@code path} (null = every path). */
        static Site keepOnly(String[] hosts, String path, String... keep) {
            return new Site(hosts, true, path, Collections.<String>emptySet(), set(keep), true, Collections.<String>emptySet());
        }

        Site withDefaults(String... nameEqualsValue) {
            return new Site(domains, exactHosts, path == null ? null : path.pattern(), remove, keep, keepOnly, set(nameEqualsValue));
        }
    }

    private static final String[] BILIBILI = {"bilibili.com", "www.bilibili.com", "m.bilibili.com"};
    private static final String[] YOUTUBE = {"youtube.com", "www.youtube.com", "m.youtube.com", "music.youtube.com"};
    private static final String[] X = {"x.com", "www.x.com", "mobile.x.com", "twitter.com", "www.twitter.com", "mobile.twitter.com"};

    /**
     * First match wins. Content pages (a video, a post, a song) keep only the parameters that pick what is shown, because
     * share links keep gaining new tracking fields. Every other page of a site only loses the known trackers, since
     * search, list and settings pages carry real parameters.
     */
    private static final Site[] SITES = {
            // ---- keep only what picks the content ----
            // Douyin's pages carry no real parameters besides these. Other subdomains (open., live., creator.) do and
            // fall through to the list further down.
            Site.keepOnly(new String[]{"douyin.com", "www.douyin.com", "m.douyin.com", "iesdouyin.com", "www.iesdouyin.com"}, null,
                    "modal_id", "sec_uid", "vid", "type", "keyword", "showtab"),
            // p = part of a multi-part video (p=1 is the first one anyway), t / start_progress = where playback starts
            // (articles only as /read/cv<id>: the old /read/mobile?id=<id> has its id as a parameter)
            Site.keepOnly(BILIBILI, "/(video/|bangumi/play/|cheese/play/|opus/|read/cv|dynamic/|audio/)", "p", "t", "start_progress")
                    .withDefaults("p=1"),
            Site.keepOnly(new String[]{"space.bilibili.com"}, "/\\d+/?$"),
            Site.keepOnly(new String[]{"live.bilibili.com"}, "/(h5/)?\\d+/?$"),
            Site.keepOnly(new String[]{"t.bilibili.com"}, "/\\d+/?$"),
            // without xsec_token a note does not open in a browser
            Site.keepOnly(new String[]{"xiaohongshu.com", "www.xiaohongshu.com"}, "/(explore|discovery/item|user/profile)/",
                    "xsec_token", "xsec_source"),
            Site.keepOnly(new String[]{"zhihu.com", "www.zhihu.com", "zhuanlan.zhihu.com"}, "/(question|answer|pin|zvideo|p)/"),
            Site.keepOnly(new String[]{"music.163.com", "y.music.163.com"}, "/(m/)?(song|playlist|album|artist|program|djradio|dj|mv|video)/?$",
                    "id"),
            Site.keepOnly(YOUTUBE, "(/(watch|playlist)$|/(shorts|live)/)", "v", "t", "list", "index", "start"),
            Site.keepOnly(new String[]{"youtu.be"}, null, "t", "list", "index", "start"),
            Site.keepOnly(X, "(/i/web|/[^/]+)/status/\\d+"),
            Site.keepOnly(new String[]{"instagram.com", "www.instagram.com"}, "(/[^/]+)?/(p|reel|reels|tv|stories)/", "img_index"),
            Site.keepOnly(new String[]{"threads.net", "www.threads.net", "threads.com", "www.threads.com"}, "/@[^/]+/post/"),
            Site.keepOnly(new String[]{"tiktok.com", "www.tiktok.com", "m.tiktok.com"}, "/@[^/]*/(video|photo)/"),
            // pt = invite to a shared playlist, context = the playlist / album a track was opened from
            Site.keepOnly(new String[]{"open.spotify.com"}, "(/intl-[a-z-]+)?/(track|album|playlist|artist|episode|show)/", "pt", "context", "t"),

            // ---- the rest of each site: only known trackers ----
            Site.removing(new String[]{"bilibili.com"},
                    set("share_source", "share_medium", "share_plat", "share_session_id", "share_tag", "share_from", "bbid", "buvid", "mid",
                            "up_id", "plat_id", "spmid", "from_spmid", "spm_id_from", "vd_source", "unique_k", "timestamp", "ts", "is_story_h5"),
                    set("p", "t", "start_progress")),
            Site.removing(new String[]{"xiaohongshu.com"},
                    set("app_platform", "app_version", "ignoreengage", "share_from_user_hidden", "author_share", "xhsshare", "shareredid",
                            "apptime", "appuid", "share_id", "share_channel", "wechatwid", "wechatorigin"),
                    set("xsec_token", "xsec_source")),
            Site.removing(new String[]{"douyin.com", "iesdouyin.com"},
                    set("u_code", "did", "iid", "share_sign", "share_version", "ts", "from_aid", "from_ssr", "with_sec_did", "titletype",
                            "timestamp", "schema_type", "share_track_info", "video_share_track_ver", "previous_page"),
                    set()),
            // Articles: __biz, mid, idx and sn pick the article. key / uin / pass_ticket belong to the sharer's own
            // WeChat session. A list, not keep-only: search engines link to /s?src=..&signature=.. and need every field.
            Site.removing(new String[]{"mp.weixin.qq.com"}, "/s(/|$)",
                    set("chksm", "scene", "subscene", "ascene", "sessionid", "clicktime", "enterid", "devicetype", "version", "lang",
                            "nettype", "abtest_cookie", "exportkey", "pass_ticket", "wx_header", "key", "uin", "poc_token", "realreporttime",
                            "from", "isappinstalled", "sharer_shareinfo", "sharer_shareinfo_first", "sharer_sharetime", "sharer_shareid")),
            Site.removing(new String[]{"youtube.com", "youtu.be"}, set("si", "feature", "pp"), set("v", "t", "list", "index")),
            Site.removing(new String[]{"x.com", "twitter.com"}, set("s", "t", "ref_src", "ref_url"), set()),
            Site.removing(new String[]{"instagram.com", "threads.net", "threads.com"}, set("igsh", "xmt", "slof"), set()),
            Site.removing(new String[]{"tiktok.com"},
                    set("_r", "_t", "is_from_webapp", "sender_device", "share_app_id", "share_link_id", "share_item_id", "tt_from", "u_code",
                            "user_id", "sec_user_id", "timestamp", "checksum", "is_copy_url", "social_share_type"),
                    set()),
            Site.removing(new String[]{"open.spotify.com"}, set("si", "pi"), set()),
            Site.removing(new String[]{"reddit.com"}, set("share_id", "rdt"), set()),
            Site.removing(new String[]{"facebook.com"}, set("mibextid", "rdid"), set()),
    };

    /** A link found in text: [start, end) in UTF-16 units, the same units Telegram entities use. */
    public static final class Span {
        public final int start;
        public final int end;
        public final String url;

        Span(int start, int end, String url) {
            this.start = start;
            this.end = end;
            this.url = url;
        }
    }

    public static final class Result {
        public final String text;
        public final boolean changed;

        Result(String text, boolean changed) {
            this.text = text;
            this.changed = changed;
        }
    }

    /** The link without known tracking parameters. Returns the same String instance when nothing changes. */
    public static String cleanUrl(String url) {
        if (url == null) {
            return null;
        }
        int schemeEnd = url.indexOf("://");
        if (schemeEnd <= 0) {
            return url;
        }
        String scheme = url.substring(0, schemeEnd).toLowerCase(Locale.ROOT);
        if (!scheme.equals("http") && !scheme.equals("https")) {
            return url;
        }
        int authStart = schemeEnd + 3;
        int q = url.indexOf('?', authStart);
        int hash = url.indexOf('#', authStart);
        if (q < 0 || (hash >= 0 && hash < q)) {
            return url; // no query string (a '?' after '#' belongs to the fragment)
        }
        int queryEnd = hash >= 0 ? hash : url.length();
        int slash = url.indexOf('/', authStart);
        String path = slash >= 0 && slash < q ? url.substring(slash, q) : "";
        Site site = site(host(url, authStart), path);
        String[] parts = url.substring(q + 1, queryEnd).split("&", -1);
        StringBuilder kept = new StringBuilder();
        boolean removed = false;
        for (String part : parts) {
            if (part.isEmpty()) {
                continue;
            }
            int eq = part.indexOf('=');
            String name = (eq >= 0 ? part.substring(0, eq) : part).toLowerCase(Locale.ROOT);
            if (shouldRemove(name, site) || site != null && site.defaults.contains(part.toLowerCase(Locale.ROOT))) {
                removed = true;
                continue;
            }
            if (kept.length() > 0) {
                kept.append('&');
            }
            kept.append(part);
        }
        if (!removed) {
            return url;
        }
        StringBuilder out = new StringBuilder(url.length());
        out.append(url, 0, q);
        if (kept.length() > 0) {
            out.append('?').append(kept);
        }
        out.append(url, queryEnd, url.length());
        return out.toString();
    }

    /** All http(s) links in the text, trailing punctuation trimmed. */
    public static List<Span> findUrls(String text) {
        ArrayList<Span> out = new ArrayList<>();
        if (text == null || text.isEmpty()) {
            return out;
        }
        Matcher m = URL.matcher(text);
        while (m.find()) {
            int start = m.start();
            int end = trimEnd(text, start, m.end());
            if (end - start > "http://".length()) {
                out.add(new Span(start, end, text.substring(start, end)));
            }
        }
        return out;
    }

    /** Short links (b23.tv, xhslink.com, ...) in the text, to expand before sending. */
    public static List<Span> findShortLinks(String text) {
        ArrayList<Span> out = new ArrayList<>();
        for (Span span : findUrls(text)) {
            if (isShortLink(span.url)) {
                out.add(span);
            }
        }
        return out;
    }

    public static boolean isShortLink(String url) {
        if (url == null) {
            return false;
        }
        int schemeEnd = url.indexOf("://");
        return schemeEnd > 0 && SHORT_HOSTS.contains(host(url, schemeEnd + 3));
    }

    /**
     * Cleans the links in {@code text}. Entity offsets and lengths are updated in place so they still cover the
     * same words, and text-url entities get their address cleaned. Links inside code / pre entities are left alone.
     * All new values are computed first, so nothing is modified if an exception happens on the way.
     */
    public static Result cleanText(String text, List<TLRPC.MessageEntity> entities) {
        if (text == null || text.isEmpty()) {
            return new Result(text, false);
        }
        List<TLRPC.MessageEntity> ents = entities == null ? Collections.<TLRPC.MessageEntity>emptyList() : entities;

        ArrayList<Span> targets = new ArrayList<>();
        ArrayList<String> cleaned = new ArrayList<>();
        for (Span span : findUrls(text)) {
            if (insideCode(span, ents) || runsIntoText(text, span.end)) {
                continue;
            }
            String clean = cleanUrl(span.url);
            if (clean != span.url) {
                targets.add(span);
                cleaned.add(clean);
            }
        }
        String[] newUrls = new String[ents.size()];
        boolean urlEntityChanged = false;
        for (int i = 0; i < ents.size(); i++) {
            TLRPC.MessageEntity e = ents.get(i);
            if (e instanceof TLRPC.TL_messageEntityTextUrl && e.url != null) {
                String clean = cleanUrl(e.url);
                if (clean != e.url) {
                    newUrls[i] = clean;
                    urlEntityChanged = true;
                }
            }
        }
        if (targets.isEmpty() && !urlEntityChanged) {
            return new Result(text, false);
        }

        StringBuilder sb = new StringBuilder(text);
        int[] offs = new int[ents.size()];
        int[] lens = new int[ents.size()];
        for (int i = 0; i < ents.size(); i++) {
            offs[i] = ents.get(i).offset;
            lens[i] = ents.get(i).length;
        }
        for (int t = targets.size() - 1; t >= 0; t--) {
            int s = targets.get(t).start;
            int e = targets.get(t).end;
            String clean = cleaned.get(t);
            int delta = clean.length() - (e - s);
            sb.replace(s, e, clean);
            for (int i = 0; i < ents.size(); i++) {
                int a = offs[i];
                int b = offs[i] + lens[i];
                if (b <= s) {
                    continue; // entirely before the link
                }
                if (a >= e) {
                    offs[i] = a + delta; // entirely after the link
                    continue;
                }
                int na = a < s ? a : s;                          // starts inside the link -> link start
                int nb = b > e ? b + delta : s + clean.length(); // ends inside the link -> end of the new link
                offs[i] = na;
                lens[i] = Math.max(0, nb - na);
            }
        }
        for (int i = 0; i < ents.size(); i++) {
            TLRPC.MessageEntity ent = ents.get(i);
            ent.offset = offs[i];
            ent.length = lens[i];
            if (newUrls[i] != null) {
                ent.url = newUrls[i];
            }
        }
        return new Result(sb.toString(), true);
    }

    /**
     * True when the link ending at {@code end} runs straight into more text, as in "...?si=abc，好听" or "...?x=1）".
     * Telegram's own link finders (LinkifyPort when sending, the server for recipients) keep CJK text, full-width
     * punctuation and emoji in the link, so cleaning it would glue that text onto the path or onto a kept value.
     */
    public static boolean runsIntoText(String text, int end) {
        int i = end;
        while (i < text.length() && ".,;:!?')]".indexOf(text.charAt(i)) >= 0) {
            i++; // punctuation that findUrls trimmed off
        }
        if (i >= text.length()) {
            return false;
        }
        char c = text.charAt(i);
        return !Character.isWhitespace(c) && !Character.isSpaceChar(c) && c != '"' && c != '<' && c != '>';
    }

    /**
     * Links in the chat input that need work before sending: short links (to expand) and links that would be cleaned
     * but run straight into text (they get a space after them so the cleaned link still ends where it should).
     * Runs before getEntities(), so markdown markers are still in the text.
     */
    public static List<Span> linksToPrepare(String text) {
        ArrayList<Span> out = new ArrayList<>();
        for (Span span : findUrls(text)) {
            if (insideBackticks(text, span.start)) {
                continue; // markdown `code` / ```pre```: getEntities makes it a code entity, which is never changed
            }
            if (isShortLink(span.url)) {
                int end = span.end;
                while (end > span.start && "*_~".indexOf(text.charAt(end - 1)) >= 0) {
                    end--; // "**https://b23.tv/x**": closing markdown markers are not part of the short code
                }
                out.add(end == span.end ? span : new Span(span.start, end, text.substring(span.start, end)));
            } else if (needsSpaceAfter(text, span.end) && cleanUrl(span.url) != span.url) {
                out.add(span);
            }
        }
        return out;
    }

    /** In the chat input: the link ending at {@code end} runs into text, not just into a markdown marker getEntities removes. */
    public static boolean needsSpaceAfter(String text, int end) {
        if (!runsIntoText(text, end)) {
            return false;
        }
        int i = end;
        while (".,;:!?')]".indexOf(text.charAt(i)) >= 0) {
            i++; // runsIntoText guarantees a character after these
        }
        return "*_~`|".indexOf(text.charAt(i)) < 0;
    }

    /** Rough markdown check: an odd number of backticks before {@code index} means it is inside `code` or ```pre```. */
    private static boolean insideBackticks(String text, int index) {
        int ticks = 0;
        for (int i = 0; i < index; i++) {
            if (text.charAt(i) == '`') {
                ticks++;
            }
        }
        return ticks % 2 == 1;
    }

    static int trimEnd(String text, int start, int end) {
        int open = count(text, start, end, '(');
        int close = count(text, start, end, ')');
        int openSq = count(text, start, end, '[');
        int closeSq = count(text, start, end, ']');
        while (end > start) {
            char c = text.charAt(end - 1);
            if (c == '.' || c == ',' || c == ';' || c == ':' || c == '!' || c == '?' || c == '\'' || c == '"') {
                end--;
            } else if (c == ')' && open < close) {
                close--;
                end--;
            } else if (c == ']' && openSq < closeSq) {
                closeSq--;
                end--;
            } else {
                break;
            }
        }
        return end;
    }

    /** Lower-case host of the URL whose authority starts at {@code from}, without user info and port. */
    static String host(String url, int from) {
        int end = url.length();
        for (int i = from; i < url.length(); i++) {
            char c = url.charAt(i);
            if (c == '/' || c == '?' || c == '#') {
                end = i;
                break;
            }
        }
        String authority = url.substring(from, end);
        int at = authority.lastIndexOf('@');
        if (at >= 0) {
            authority = authority.substring(at + 1);
        }
        if (authority.startsWith("[")) {
            int close = authority.indexOf(']');
            return (close > 0 ? authority.substring(0, close + 1) : authority).toLowerCase(Locale.ROOT);
        }
        int colon = authority.indexOf(':');
        if (colon >= 0) {
            authority = authority.substring(0, colon);
        }
        return authority.toLowerCase(Locale.ROOT);
    }

    private static boolean shouldRemove(String name, Site site) {
        if (site != null && site.keep.contains(name)) {
            return false;
        }
        if (site != null && site.keepOnly) {
            return true;
        }
        if (name.startsWith("utm_") || GLOBAL.contains(name)) {
            return true;
        }
        return site != null && site.remove.contains(name);
    }

    /** The first rule for this host whose path pattern (if any) matches; {@code path} has no query or fragment. */
    private static Site site(String host, String path) {
        if (host.startsWith("api.")) {
            return null; // API hosts use names like mid / ts as real parameters; global rules still apply
        }
        for (Site s : SITES) {
            if (s.path != null && !s.path.matcher(path).lookingAt()) {
                continue;
            }
            for (String domain : s.domains) {
                if (host.equals(domain) || !s.exactHosts && host.endsWith("." + domain)) {
                    return s;
                }
            }
        }
        return null;
    }

    private static boolean insideCode(Span span, List<TLRPC.MessageEntity> ents) {
        for (TLRPC.MessageEntity e : ents) {
            if ((e instanceof TLRPC.TL_messageEntityCode || e instanceof TLRPC.TL_messageEntityPre)
                    && span.start < e.offset + e.length && span.end > e.offset) {
                return true;
            }
        }
        return false;
    }

    private static int count(String s, int from, int to, char c) {
        int n = 0;
        for (int i = from; i < to; i++) {
            if (s.charAt(i) == c) n++;
        }
        return n;
    }

    private static Set<String> set(String... names) {
        return new HashSet<>(Arrays.asList(names));
    }
}
