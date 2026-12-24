package org.transgram.a11y;

import java.util.Calendar;
import java.util.Locale;
import java.util.TimeZone;

public class SpeechFormatEn implements SpeechFormat {
    private static final String[] MONTHS = {"Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec"};

    @Override
    public String time(long dateMillis, long nowMillis, TimeZone tz) {
        Calendar d = Calendar.getInstance(tz);
        d.setTimeInMillis(dateMillis);
        Calendar n = Calendar.getInstance(tz);
        n.setTimeInMillis(nowMillis);
        int h = d.get(Calendar.HOUR_OF_DAY), m = d.get(Calendar.MINUTE);
        String clock = String.format(Locale.US, "%d:%02d %s", h % 12 == 0 ? 12 : h % 12, m, h < 12 ? "AM" : "PM");
        int dayDiff = SpeechDates.dayDiff(d, n);
        if (dayDiff == 0) return clock;
        if (dayDiff == 1) return "yesterday " + clock;
        String date = MONTHS[d.get(Calendar.MONTH)] + " " + d.get(Calendar.DAY_OF_MONTH);
        if (d.get(Calendar.YEAR) != n.get(Calendar.YEAR)) date += ", " + d.get(Calendar.YEAR);
        return date + ", " + clock;
    }

    @Override
    public String duration(int seconds) {
        int h = seconds / 3600, m = seconds % 3600 / 60, s = seconds % 60;
        StringBuilder sb = new StringBuilder();
        if (h > 0) sb.append(plural(h, "hour")).append(' ');
        if (h > 0 || m > 0) sb.append(plural(m, "minute")).append(' ');
        sb.append(plural(s, "second"));
        return sb.toString();
    }

    private static String plural(int n, String unit) {
        return n + " " + unit + (n == 1 ? "" : "s");
    }

    @Override public String size(long bytes) { return SpeechDates.size(bytes, " bytes", " "); }
    @Override public String count(int n) { return String.valueOf(n); }
    @Override public String separator() { return ", "; }
    @Override public String colon() { return ": "; }

    @Override
    public String label(Label label) {
        switch (label) {
            case YOU: return "You";
            case PHOTO: return "Photo";
            case OCR_TEXT: return "Text in image";
            case SPOILER: return "hidden spoiler";
            case VIDEO: return "Video";
            case VOICE: return "Voice message";
            case ROUND_VIDEO: return "Video message";
            case MUSIC: return "Music";
            case GIF: return "GIF";
            case STICKER: return "Sticker";
            case FILE: return "File";
            case POLL: return "Poll";
            case LOCATION: return "Location";
            case CONTACT: return "Contact";
            case MEDIA: return "Media";
            case FORWARDED_FROM: return "Forwarded from";
            case REPLY_TO: return "Reply to";
            case EDITED: return "edited";
            case PINNED: return "pinned";
            case SILENT: return "sent silently";
            case SELF_DESTRUCT: return "self-destructing";
            case PRICE_STARS: return "stars";
            case READ: return "read";
            case UNREAD: return "unread";
            case SENDING: return "sending";
            case FAILED: return "failed to send";
            case REACTIONS: return "Reactions";
            case YOU_REACTED: return "you reacted";
            case VIEWS: return "views";
            case COMMENTS: return "comments";
            case DOWNLOADED_PERCENT: return "downloaded";
            case UNREAD_COUNT: return "unread";
            case MENTIONED: return "you were mentioned";
            case MUTED: return "muted";
            case PINNED_CHAT: return "pinned";
            case GROUP: return "group";
            case CHANNEL: return "channel";
            case BOT: return "bot";
            case ONLINE: return "online";
            case VERIFIED: return "verified";
            case SECRET_CHAT: return "secret chat";
            case LINK: return "link";
            case MENTION: return "mention";
            case HASHTAG: return "hashtag";
            case COMMAND: return "command";
            case PHONE: return "phone number";
            case EMAIL: return "email";
            case OPENS_SITE: return "opens %s";
            case BTN_URL: return "opens web page";
            case BTN_WEB_APP: return "opens mini app";
            case BTN_INVITE: return "invite";
            case BTN_SWITCH_INLINE: return "inline mode";
            case BTN_REQUEST_PEER: return "choose a chat";
            case BTN_BUY: return "payment";
            case BTN_COPY: return "copies text";
            case BTN_GAME: return "opens game";
            case BTN_URL_AUTH: return "logs in to website";
            case BTN_USER_PROFILE: return "opens profile";
            case BTN_DISABLED: return "unavailable";
            case LOCKED: return "locked";
            case LOADING: return "loading";
            case POLL_MULTIPLE: return "multiple choice";
            case POLL_QUIZ: return "quiz";
            case POLL_ANONYMOUS: return "anonymous";
            case POLL_CLOSED: return "closed";
            case POLL_VOTED: return "you voted";
            case POLL_VOTERS: return "%d voters";
            case POLL_VOTERS_ONE: return "1 voter";
            case ITEM_POSITION: return "item %1$d of %2$d";
            case POLL_CHOSEN: return "your choice";
            case VOTES: return "%d votes";
            case VOTES_ONE: return "1 vote";
            case TODO: return "checklist";
            case TODO_PROGRESS: return "%1$d of %2$d done";
            case TODO_DONE: return "done";
            case TODO_NOT_DONE: return "not done";
            case TODO_DONE_BY: return "done by %s";
            default: return label.name();
        }
    }
}
