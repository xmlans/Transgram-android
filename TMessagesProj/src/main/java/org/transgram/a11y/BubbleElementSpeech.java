package org.transgram.a11y;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import org.transgram.a11y.SpeechFormat.Label;

/**
 * Spoken text for elements inside a message bubble: links, bot buttons, poll answers and checklist items.
 * Pure Java (no Android classes) so it is covered by JVM tests. TgBubbleA11y feeds it from Telegram objects.
 */
public final class BubbleElementSpeech {
    private BubbleElementSpeech() {}

    public enum LinkKind { LINK, MENTION, HASHTAG, COMMAND, PHONE, EMAIL }

    public enum ButtonKind { PLAIN, URL, WEB_APP, INVITE, SWITCH_INLINE, REQUEST_PEER, BUY, COPY, GAME, URL_AUTH, USER_PROFILE, DISABLED }

    /** Facts about a poll, spoken after its question. */
    public static final class PollInfo {
        public boolean quiz;
        public boolean multiple;
        public boolean anonymous;
        public boolean closed;
        public boolean voted;
        public int totalVoters;
    }

    /** "text, type" plus "opens site" for a web link whose text is not the address itself (standard and verbose). */
    public static String link(String text, String url, LinkKind kind, SpeechPreset preset, SpeechFormat f) {
        List<String> parts = new ArrayList<>();
        parts.add(text);
        parts.add(f.label(linkLabel(kind)));
        if (kind == LinkKind.LINK && preset != SpeechPreset.BRIEF && !textIsUrl(text, url)) {
            String host = host(url);
            if (host != null) parts.add(fmt(f.label(Label.OPENS_SITE), host));
        }
        return join(parts, f);
    }

    /** "text, type [site], locked, loading". Plain callback buttons get no type. */
    public static String button(String text, ButtonKind kind, String url, boolean locked, boolean loading, SpeechPreset preset, SpeechFormat f) {
        List<String> parts = new ArrayList<>();
        parts.add(text);
        Label label = buttonLabel(kind);
        if (label != null) {
            String type = f.label(label);
            if (kind == ButtonKind.URL && preset != SpeechPreset.BRIEF) {
                String host = host(url);
                if (host != null) type = type + " " + host;
            }
            parts.add(type);
        }
        if (locked) parts.add(f.label(Label.LOCKED));
        if (loading) parts.add(f.label(Label.LOADING));
        return join(parts, f);
    }

    /** Spoken after the poll question; empty when there is nothing to add. */
    public static String pollSummary(PollInfo poll, SpeechPreset preset, SpeechFormat f) {
        List<String> parts = new ArrayList<>();
        if (poll.quiz) {
            parts.add(f.label(Label.POLL_QUIZ));
        } else if (poll.multiple) {
            parts.add(f.label(Label.POLL_MULTIPLE));
        }
        if (preset != SpeechPreset.BRIEF) {
            if (poll.anonymous) parts.add(f.label(Label.POLL_ANONYMOUS));
            if (poll.closed) parts.add(f.label(Label.POLL_CLOSED));
            if (poll.voted) parts.add(f.label(Label.POLL_VOTED));
        }
        if (preset == SpeechPreset.VERBOSE && poll.totalVoters > 0) {
            parts.add(poll.totalVoters == 1 ? f.label(Label.POLL_VOTERS_ONE) : fmt(f.label(Label.POLL_VOTERS), poll.totalVoters));
        }
        return join(parts, f);
    }

    /**
     * One poll answer. index is 1-based. resultsShown: the results are visible (the user voted or the poll is closed),
     * so percent and votes are known.
     */
    public static String pollOption(String answer, int index, int count, boolean resultsShown, int percent, int votes,
                                    boolean chosen, SpeechPreset preset, SpeechFormat f) {
        List<String> parts = new ArrayList<>();
        parts.add(answer);
        if (preset != SpeechPreset.BRIEF) parts.add(position(index, count, f));
        if (resultsShown) {
            parts.add(percent + "%");
            if (preset != SpeechPreset.BRIEF && chosen) parts.add(f.label(Label.POLL_CHOSEN));
            if (preset == SpeechPreset.VERBOSE) parts.add(votes == 1 ? f.label(Label.VOTES_ONE) : fmt(f.label(Label.VOTES), votes));
        }
        return join(parts, f);
    }

    /** "x of y done" after a checklist title (standard and verbose); empty otherwise. */
    public static String todoProgress(int done, int total, SpeechPreset preset, SpeechFormat f) {
        if (preset == SpeechPreset.BRIEF || total <= 0) return "";
        return fmt(f.label(Label.TODO_PROGRESS), done, total);
    }

    /** One checklist item. index is 1-based; doneBy is spoken only in the verbose preset. */
    public static String todoItem(String title, int index, int count, boolean done, String doneBy, SpeechPreset preset, SpeechFormat f) {
        List<String> parts = new ArrayList<>();
        parts.add(title);
        if (preset != SpeechPreset.BRIEF) parts.add(position(index, count, f));
        parts.add(f.label(done ? Label.TODO_DONE : Label.TODO_NOT_DONE));
        if (done && preset == SpeechPreset.VERBOSE && doneBy != null && !doneBy.isEmpty()) {
            parts.add(fmt(f.label(Label.TODO_DONE_BY), doneBy));
        }
        return join(parts, f);
    }

    /** Host name of a web address without "www.", lower case; null for other schemes (tel:, mailto:, tg:) or no host. */
    static String host(String url) {
        if (url == null) return null;
        String s = url.trim();
        String lower = s.toLowerCase(Locale.ROOT);
        if (lower.startsWith("http://")) {
            s = s.substring(7);
        } else if (lower.startsWith("https://")) {
            s = s.substring(8);
        } else {
            int colon = s.indexOf(':');
            if (colon > 0) {
                String before = s.substring(0, colon);
                if (before.indexOf('.') < 0 && before.indexOf('/') < 0) return null; // a scheme such as mailto: or tg:
            }
        }
        int end = s.length();
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c == '/' || c == '?' || c == '#' || c == '\\') { // browsers treat a backslash like / in web addresses
                end = i;
                break;
            }
        }
        String host = s.substring(0, end);
        int at = host.lastIndexOf('@');
        if (at >= 0) host = host.substring(at + 1);
        int port = host.lastIndexOf(':');
        if (port >= 0) host = host.substring(0, port);
        host = host.toLowerCase(Locale.ROOT);
        if (host.startsWith("www.")) host = host.substring(4);
        while (host.endsWith(".")) host = host.substring(0, host.length() - 1);
        if (host.isEmpty() || host.indexOf('.') < 0 || host.indexOf(' ') >= 0) return null;
        return host;
    }

    /**
     * True when the visible text is the address itself or its shortened beginning. The text must show the whole
     * destination host, so look-alikes ("example.com" linking to example.com.evil.com or example.com@evil.com)
     * still get the real site spoken.
     */
    static boolean textIsUrl(String text, String url) {
        String u = normalize(url);
        if (u.isEmpty()) return true; // no address to tell about
        String t = normalize(text);
        if (t.isEmpty()) return false;
        String h = host(url);
        if (h == null) return t.equals(u);
        if (!t.startsWith(h)) return false;
        if (t.length() > h.length()) {
            char next = t.charAt(h.length());
            if (next != '/' && next != '?' && next != '#') return false;
        }
        return u.startsWith(t);
    }

    private static String normalize(String s) {
        if (s == null) return "";
        String r = s.trim().toLowerCase(Locale.ROOT);
        if (r.startsWith("http://")) r = r.substring(7);
        else if (r.startsWith("https://")) r = r.substring(8);
        if (r.startsWith("www.")) r = r.substring(4);
        boolean changed = true;
        while (changed) {
            changed = false;
            if (r.endsWith("…")) { r = r.substring(0, r.length() - 1); changed = true; }
            if (r.endsWith("...")) { r = r.substring(0, r.length() - 3); changed = true; }
            if (r.endsWith("/")) { r = r.substring(0, r.length() - 1); changed = true; }
        }
        return r;
    }

    private static String position(int index, int count, SpeechFormat f) {
        return fmt(f.label(Label.ITEM_POSITION), index, count);
    }

    private static Label linkLabel(LinkKind kind) {
        switch (kind) {
            case MENTION: return Label.MENTION;
            case HASHTAG: return Label.HASHTAG;
            case COMMAND: return Label.COMMAND;
            case PHONE: return Label.PHONE;
            case EMAIL: return Label.EMAIL;
            case LINK:
            default: return Label.LINK;
        }
    }

    private static Label buttonLabel(ButtonKind kind) {
        switch (kind) {
            case URL: return Label.BTN_URL;
            case WEB_APP: return Label.BTN_WEB_APP;
            case INVITE: return Label.BTN_INVITE;
            case SWITCH_INLINE: return Label.BTN_SWITCH_INLINE;
            case REQUEST_PEER: return Label.BTN_REQUEST_PEER;
            case BUY: return Label.BTN_BUY;
            case COPY: return Label.BTN_COPY;
            case GAME: return Label.BTN_GAME;
            case URL_AUTH: return Label.BTN_URL_AUTH;
            case USER_PROFILE: return Label.BTN_USER_PROFILE;
            case DISABLED: return Label.BTN_DISABLED;
            case PLAIN:
            default: return null;
        }
    }

    private static String fmt(String template, Object... args) {
        return String.format(Locale.ROOT, template, args);
    }

    private static String join(List<String> parts, SpeechFormat f) {
        StringBuilder sb = new StringBuilder();
        for (String p : parts) {
            if (p == null || p.isEmpty()) continue;
            if (sb.length() > 0) sb.append(f.separator());
            sb.append(p);
        }
        return sb.toString();
    }
}
