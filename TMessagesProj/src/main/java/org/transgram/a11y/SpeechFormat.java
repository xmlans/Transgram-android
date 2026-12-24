package org.transgram.a11y;

import java.util.TimeZone;

/** Spoken formats for one UI language. Implementations must be pure Java (JVM-testable). */
public interface SpeechFormat {
    String time(long dateMillis, long nowMillis, TimeZone tz);
    String duration(int seconds);
    String size(long bytes);
    String count(int n);
    /** Separator placed between spoken fields. */
    String separator();
    /** Separator between a name and a quoted text ("张三：…" / "Ann: …"). */
    String colon();
    String label(Label label);

    enum Label {
        YOU, PHOTO, VIDEO, VOICE, ROUND_VIDEO, MUSIC, GIF, STICKER, FILE, POLL, LOCATION, CONTACT, MEDIA,
        FORWARDED_FROM, REPLY_TO, EDITED, PINNED, SILENT, SELF_DESTRUCT, PRICE_STARS,
        READ, UNREAD, SENDING, FAILED, REACTIONS, YOU_REACTED, VIEWS, COMMENTS,
        OCR_TEXT, DOWNLOADED_PERCENT, UNREAD_COUNT, MENTIONED, MUTED, PINNED_CHAT, GROUP, CHANNEL, BOT, ONLINE, VERIFIED, SECRET_CHAT,
        // Elements inside a message bubble (BubbleElementSpeech). Labels containing %s / %d are format templates.
        LINK, MENTION, HASHTAG, COMMAND, PHONE, EMAIL, OPENS_SITE,
        BTN_URL, BTN_WEB_APP, BTN_INVITE, BTN_SWITCH_INLINE, BTN_REQUEST_PEER, BTN_BUY, BTN_COPY, BTN_GAME, BTN_URL_AUTH,
        BTN_USER_PROFILE, BTN_DISABLED, LOCKED, LOADING,
        POLL_MULTIPLE, POLL_QUIZ, POLL_ANONYMOUS, POLL_CLOSED, POLL_VOTED, POLL_VOTERS, POLL_VOTERS_ONE,
        ITEM_POSITION, POLL_CHOSEN, VOTES, VOTES_ONE,
        TODO, TODO_PROGRESS, TODO_DONE, TODO_NOT_DONE, TODO_DONE_BY,
        SPOILER
    }
}
