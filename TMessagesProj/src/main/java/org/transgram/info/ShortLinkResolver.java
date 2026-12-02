package org.transgram.info;

import java.io.IOException;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** TransGram: follows the redirects of short links such as b23.tv to the real address (spec 2026-11-15 §3.5.2). No Android classes. */
public final class ShortLinkResolver {
    private ShortLinkResolver() {
    }

    static final String USER_AGENT = "Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/124.0.0.0 Mobile Safari/537.36";
    static final int MAX_REDIRECTS = 5;
    /** Do not start a request with less time than this left. */
    static final long MIN_TIME_MS = 50;

    /** Resolves each distinct URL, all within {@code totalMillis}. URLs that fail are left out of the map. */
    public static Map<String, String> resolveAll(List<String> urls, long totalMillis) {
        Map<String, String> out = new LinkedHashMap<>();
        long deadline = System.currentTimeMillis() + totalMillis;
        for (String url : urls) {
            if (out.containsKey(url)) {
                continue;
            }
            String full = resolve(url, deadline);
            if (full != null) {
                out.put(url, full);
            }
        }
        return out;
    }

    /**
     * Address after following redirects, or null when the link could not be expanded before {@code deadline}.
     * Once a redirect has been followed, a later failure (time out, refused, odd Location) keeps the address learned so far.
     */
    public static String resolve(String shortUrl, long deadline) {
        String current = shortUrl;
        boolean redirected = false;
        try {
            for (int hops = 0; ; hops++) {
                if (deadline - System.currentTimeMillis() < MIN_TIME_MS) {
                    return redirected ? current : null;
                }
                Hop hop = fetch(current, deadline);
                if (!isRedirect(hop.code)) {
                    return redirected ? current : null;
                }
                if (hops >= MAX_REDIRECTS) {
                    return null; // a redirect loop or an unusually long chain
                }
                if (hop.location == null || hop.location.isEmpty()) {
                    return redirected ? current : null;
                }
                String next = new URL(new URL(current), hop.location).toString();
                int colon = next.indexOf(':');
                String scheme = colon > 0 ? next.substring(0, colon).toLowerCase(Locale.ROOT) : "";
                if (!scheme.equals("http") && !scheme.equals("https")) {
                    return redirected ? current : null;
                }
                current = next;
                redirected = true;
            }
        } catch (IOException | RuntimeException e) {
            return redirected ? current : null;
        }
    }

    /** HEAD first (cheap); a server that refuses HEAD (4xx/5xx without a redirect) gets a GET. */
    private static Hop fetch(String url, long deadline) throws IOException {
        Hop hop = request(url, "HEAD", deadline);
        if (!isRedirect(hop.code) && hop.code >= 400 && deadline - System.currentTimeMillis() >= MIN_TIME_MS) {
            hop = request(url, "GET", deadline);
        }
        return hop;
    }

    private static final class Hop {
        final int code;
        final String location;

        Hop(int code, String location) {
            this.code = code;
            this.location = location;
        }
    }

    private static Hop request(String url, String method, long deadline) throws IOException {
        int remaining = (int) Math.max(1, deadline - System.currentTimeMillis());
        HttpURLConnection connection = (HttpURLConnection) new URL(url).openConnection();
        try {
            connection.setInstanceFollowRedirects(false);
            connection.setUseCaches(false);
            connection.setRequestMethod(method);
            connection.setRequestProperty("User-Agent", USER_AGENT);
            connection.setConnectTimeout(remaining);
            connection.setReadTimeout(remaining);
            int code = connection.getResponseCode();
            return new Hop(code, connection.getHeaderField("Location"));
        } finally {
            connection.disconnect();
        }
    }

    private static boolean isRedirect(int code) {
        return code == 301 || code == 302 || code == 303 || code == 307 || code == 308;
    }
}
