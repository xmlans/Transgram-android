package org.transgram.info;

import org.telegram.tgnet.TLRPC;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.TimeZone;

/** TransGram: turns one message into "field + value" rows for the details page (spec 2026-11-15 §3.2). Pure; safe in JVM tests. */
public final class MessageDetails {
    private MessageDetails() {
    }

    public enum Field {
        MESSAGE_ID, CHAT_ID, SENDER, SIGNATURE, DATE, EDITED,
        FORWARD_FROM, FORWARD_DATE, FORWARD_POST_ID, SAVED_FROM,
        REPLY_TO, REPLY_CHAT, VIA_BOT,
        FILE_NAME, FILE_SIZE, FILE_TYPE, DIMENSIONS, DURATION, FILE_DC,
        VIEWS, FORWARDS
    }

    public static final class Row {
        public final Field field;
        /** Text shown on the page. */
        public final String value;
        /** Text put on the clipboard when the row is tapped. */
        public final String copy;

        Row(Field field, String value, String copy) {
            this.field = field;
            this.value = value;
            this.copy = copy;
        }
    }

    /** Lookups the page answers from MessagesController; tests pass a fake. Any method may return null. */
    public interface Names {
        String user(long id);

        String chat(long id);

        String username(long id);

        String dcLabel(int dc);
    }

    public static List<Row> build(TLRPC.Message m, Names names, TimeZone tz) {
        ArrayList<Row> rows = new ArrayList<>();
        if (m == null) {
            return rows;
        }
        if (m.id > 0) { // unsent messages and secret chats use local negative ids
            add(rows, Field.MESSAGE_ID, Integer.toString(m.id));
        }
        TLRPC.Peer chat = chatPeer(m);
        if (chat != null) {
            add(rows, Field.CHAT_ID, DcInfo.peerIdText(chat));
        }
        TLRPC.Peer sender = m.from_id != null ? m.from_id : (m.peer_id != null && m.peer_id.channel_id != 0 ? m.peer_id : null);
        if (sender != null) {
            addPeer(rows, Field.SENDER, sender, names);
        }
        if (!isEmpty(m.post_author)) {
            add(rows, Field.SIGNATURE, m.post_author);
        }
        if (m.date != 0) {
            add(rows, Field.DATE, time(m.date, tz));
        }
        if (m.edit_date != 0) {
            add(rows, Field.EDITED, time(m.edit_date, tz));
        }
        TLRPC.MessageFwdHeader fwd = m.fwd_from;
        if (fwd != null) {
            if (fwd.from_id != null) {
                addPeer(rows, Field.FORWARD_FROM, fwd.from_id, names);
            } else if (!isEmpty(fwd.from_name)) {
                add(rows, Field.FORWARD_FROM, fwd.from_name);
            }
            if (fwd.date != 0) {
                add(rows, Field.FORWARD_DATE, time(fwd.date, tz));
            }
            if (fwd.channel_post != 0) {
                add(rows, Field.FORWARD_POST_ID, Integer.toString(fwd.channel_post));
            }
            if (fwd.saved_from_peer != null) {
                addPeer(rows, Field.SAVED_FROM, fwd.saved_from_peer, names);
            }
        }
        TLRPC.MessageReplyHeader reply = m.reply_to;
        // In a forum topic every message points at the topic root; that alone is not a reply.
        boolean topicRootOnly = reply != null && reply.forum_topic && reply.reply_to_top_id == 0;
        if (reply != null && reply.reply_to_msg_id != 0 && !topicRootOnly) {
            add(rows, Field.REPLY_TO, Integer.toString(reply.reply_to_msg_id));
            if (reply.reply_to_peer_id != null) {
                addPeer(rows, Field.REPLY_CHAT, reply.reply_to_peer_id, names);
            }
        }
        if (m.via_bot_id != 0) {
            String id = Long.toString(m.via_bot_id);
            String username = names.username(m.via_bot_id);
            if (isEmpty(username)) {
                add(rows, Field.VIA_BOT, id);
            } else {
                add(rows, Field.VIA_BOT, "@" + username + " (" + id + ")", "@" + username);
            }
        }
        addMedia(rows, m.media, names);
        if (m.views > 0) {
            add(rows, Field.VIEWS, ExactNumbers.format(m.views));
        }
        if (m.forwards > 0) {
            add(rows, Field.FORWARDS, ExactNumbers.format(m.forwards));
        }
        return rows;
    }

    private static void addMedia(List<Row> rows, TLRPC.MessageMedia media, Names names) {
        if (media == null) {
            return;
        }
        if (media.document instanceof TLRPC.TL_document) {
            TLRPC.Document doc = media.document;
            String fileName = null;
            int w = 0;
            int h = 0;
            double duration = 0;
            for (TLRPC.DocumentAttribute a : doc.attributes) {
                if (a instanceof TLRPC.TL_documentAttributeFilename) {
                    fileName = a.file_name;
                } else if (a instanceof TLRPC.TL_documentAttributeVideo || a instanceof TLRPC.TL_documentAttributeImageSize) {
                    if (a.w > 0 && a.h > 0) {
                        w = a.w;
                        h = a.h;
                    }
                    if (a instanceof TLRPC.TL_documentAttributeVideo && a.duration > 0) {
                        duration = a.duration;
                    }
                } else if (a instanceof TLRPC.TL_documentAttributeAudio && a.duration > 0) {
                    duration = a.duration;
                }
            }
            if (isEmpty(fileName)) {
                fileName = doc.file_name; // legacy layers keep the name here
            }
            if (!isEmpty(fileName)) {
                add(rows, Field.FILE_NAME, fileName);
            }
            if (doc.size > 0) {
                add(rows, Field.FILE_SIZE, sizeText(doc.size), Long.toString(doc.size));
            }
            if (!isEmpty(doc.mime_type)) {
                add(rows, Field.FILE_TYPE, doc.mime_type);
            }
            if (w > 0 && h > 0) {
                add(rows, Field.DIMENSIONS, w + "×" + h);
            }
            if (duration > 0) {
                add(rows, Field.DURATION, durationText(duration));
            }
            if (doc.dc_id > 0) {
                add(rows, Field.FILE_DC, dcText(names, doc.dc_id), "DC" + doc.dc_id);
            }
        } else if (media.photo instanceof TLRPC.TL_photo) {
            TLRPC.Photo photo = media.photo;
            TLRPC.PhotoSize biggest = null;
            for (TLRPC.PhotoSize size : photo.sizes) {
                if (size != null && (biggest == null || (long) size.w * size.h > (long) biggest.w * biggest.h)) {
                    biggest = size;
                }
            }
            if (biggest != null && biggest.size > 0) {
                add(rows, Field.FILE_SIZE, sizeText(biggest.size), Integer.toString(biggest.size));
            }
            if (biggest != null && biggest.w > 0 && biggest.h > 0) {
                add(rows, Field.DIMENSIONS, biggest.w + "×" + biggest.h);
            }
            if (photo.dc_id > 0) {
                add(rows, Field.FILE_DC, dcText(names, photo.dc_id), "DC" + photo.dc_id);
            }
        }
    }

    /**
     * The chat a message belongs to, mirroring MessageObject.getDialogId(): Telegram stores incoming
     * private messages with peer_id = our own account, so the chat is the sender.
     */
    static TLRPC.Peer chatPeer(TLRPC.Message m) {
        TLRPC.Peer peer = m.peer_id;
        if (peer == null || peer.chat_id != 0 || peer.channel_id != 0) {
            return peer;
        }
        if (m.from_id == null || m.out || m.guestchat_via_from != null) {
            return peer;
        }
        return m.from_id;
    }

    private static String dcText(Names names, int dc) {
        String label = names.dcLabel(dc);
        return isEmpty(label) ? "DC" + dc : label;
    }

    private static void addPeer(List<Row> rows, Field field, TLRPC.Peer peer, Names names) {
        String id = DcInfo.peerIdText(peer);
        String name;
        if (peer.channel_id != 0) {
            name = names.chat(peer.channel_id);
        } else if (peer.chat_id != 0) {
            name = names.chat(peer.chat_id);
        } else {
            name = names.user(peer.user_id);
        }
        add(rows, field, isEmpty(name) ? id : name + " (" + id + ")", id);
    }

    /** "2023-11-15 06:13:20 UTC+8". */
    static String time(int unixSeconds, TimeZone tz) {
        long ms = unixSeconds * 1000L;
        SimpleDateFormat format = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US);
        format.setTimeZone(tz);
        return format.format(new Date(ms)) + " " + utcOffset(tz.getOffset(ms));
    }

    /** 0 -> "UTC", +8h -> "UTC+8", +5:30 -> "UTC+5:30". */
    static String utcOffset(int offsetMs) {
        if (offsetMs == 0) {
            return "UTC";
        }
        int minutes = Math.abs(offsetMs) / 60000;
        int h = minutes / 60;
        int m = minutes % 60;
        return "UTC" + (offsetMs < 0 ? "-" : "+") + h + (m != 0 ? String.format(Locale.US, ":%02d", m) : "");
    }

    /** "1,234,567 B (1.2 MB)"; plain "512 B" below 1 KB. */
    static String sizeText(long bytes) {
        String exact = ExactNumbers.format(bytes) + " B";
        if (bytes < 1024) {
            return exact;
        }
        String human;
        if (bytes < 1024L * 1024) {
            human = String.format(Locale.US, "%.1f KB", bytes / 1024.0);
        } else if (bytes < 1024L * 1024 * 1024) {
            human = String.format(Locale.US, "%.1f MB", bytes / (1024.0 * 1024));
        } else {
            human = String.format(Locale.US, "%.1f GB", bytes / (1024.0 * 1024 * 1024));
        }
        return exact + " (" + human + ")";
    }

    /** "0:05", "1:02:05". */
    static String durationText(double seconds) {
        long total = Math.round(seconds);
        long h = total / 3600;
        long m = (total % 3600) / 60;
        long s = total % 60;
        return h > 0 ? String.format(Locale.US, "%d:%02d:%02d", h, m, s) : String.format(Locale.US, "%d:%02d", m, s);
    }

    private static void add(List<Row> rows, Field field, String value) {
        add(rows, field, value, value);
    }

    private static void add(List<Row> rows, Field field, String value, String copy) {
        rows.add(new Row(field, value, copy));
    }

    private static boolean isEmpty(String s) {
        return s == null || s.isEmpty();
    }
}
