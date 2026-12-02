package org.transgram.info;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import java.util.List;
import java.util.TimeZone;

import org.junit.Test;
import org.telegram.tgnet.TLRPC;

public class MessageDetailsTest {
    private static final TimeZone SHANGHAI = TimeZone.getTimeZone("Asia/Shanghai");

    private static final MessageDetails.Names NAMES = new MessageDetails.Names() {
        @Override public String user(long id) { return id == 777 ? "Alice" : null; }
        @Override public String chat(long id) { return id == 99 ? "News" : null; }
        @Override public String username(long id) { return id == 555 ? "gifbot" : null; }
        @Override public String dcLabel(int dc) { return "DC" + dc + " label"; }
    };

    private static TLRPC.Peer user(long id) {
        TLRPC.Peer peer = new TLRPC.TL_peerUser();
        peer.user_id = id;
        return peer;
    }

    private static TLRPC.Peer channel(long id) {
        TLRPC.Peer peer = new TLRPC.TL_peerChannel();
        peer.channel_id = id;
        return peer;
    }

    private static MessageDetails.Row row(List<MessageDetails.Row> rows, MessageDetails.Field field) {
        for (MessageDetails.Row r : rows) {
            if (r.field == field) return r;
        }
        return null;
    }

    @Test public void plainTextMessage() {
        TLRPC.Message m = new TLRPC.TL_message();
        m.id = 321;
        m.peer_id = user(777);
        m.from_id = user(777);
        m.date = 1700000000;
        List<MessageDetails.Row> rows = MessageDetails.build(m, NAMES, SHANGHAI);
        assertEquals("321", row(rows, MessageDetails.Field.MESSAGE_ID).value);
        assertEquals("777", row(rows, MessageDetails.Field.CHAT_ID).value);
        assertEquals("Alice (777)", row(rows, MessageDetails.Field.SENDER).value);
        assertEquals("777", row(rows, MessageDetails.Field.SENDER).copy);
        assertEquals("2023-11-15 06:13:20 UTC+8", row(rows, MessageDetails.Field.DATE).value);
        assertNull(row(rows, MessageDetails.Field.EDITED));
        assertNull(row(rows, MessageDetails.Field.FORWARD_FROM));
        assertNull(row(rows, MessageDetails.Field.FILE_NAME));
        assertNull(row(rows, MessageDetails.Field.VIEWS));
        assertNull(row(rows, MessageDetails.Field.SIGNATURE));
    }

    @Test public void editedChannelPostWithSignatureAndCounts() {
        TLRPC.Message m = new TLRPC.TL_message();
        m.id = 10;
        m.peer_id = channel(99);
        m.post_author = "Bob";
        m.date = 1700000000;
        m.edit_date = 1700003600;
        m.views = 1234567;
        m.forwards = 89;
        List<MessageDetails.Row> rows = MessageDetails.build(m, NAMES, SHANGHAI);
        assertEquals("-10099", row(rows, MessageDetails.Field.CHAT_ID).value);
        assertEquals("News (-10099)", row(rows, MessageDetails.Field.SENDER).value);
        assertEquals("Bob", row(rows, MessageDetails.Field.SIGNATURE).value);
        assertEquals("2023-11-15 07:13:20 UTC+8", row(rows, MessageDetails.Field.EDITED).value);
        assertEquals("1,234,567", row(rows, MessageDetails.Field.VIEWS).value);
        assertEquals("89", row(rows, MessageDetails.Field.FORWARDS).value);
    }

    @Test public void forwardedFromHiddenUser() {
        TLRPC.Message m = new TLRPC.TL_message();
        m.id = 1;
        m.peer_id = user(777);
        TLRPC.MessageFwdHeader fwd = new TLRPC.TL_messageFwdHeader();
        fwd.from_name = "Secret Person";
        fwd.date = 1600000000;
        m.fwd_from = fwd;
        List<MessageDetails.Row> rows = MessageDetails.build(m, NAMES, SHANGHAI);
        assertEquals("Secret Person", row(rows, MessageDetails.Field.FORWARD_FROM).value);
        assertEquals("2020-09-13 20:26:40 UTC+8", row(rows, MessageDetails.Field.FORWARD_DATE).value);
        assertNull(row(rows, MessageDetails.Field.FORWARD_POST_ID));
    }

    @Test public void forwardedFromChannelAndSaved() {
        TLRPC.Message m = new TLRPC.TL_message();
        m.id = 2;
        m.peer_id = user(777);
        TLRPC.MessageFwdHeader fwd = new TLRPC.TL_messageFwdHeader();
        fwd.from_id = channel(99);
        fwd.channel_post = 4567;
        fwd.saved_from_peer = user(777);
        m.fwd_from = fwd;
        List<MessageDetails.Row> rows = MessageDetails.build(m, NAMES, SHANGHAI);
        assertEquals("News (-10099)", row(rows, MessageDetails.Field.FORWARD_FROM).value);
        assertEquals("-10099", row(rows, MessageDetails.Field.FORWARD_FROM).copy);
        assertEquals("4567", row(rows, MessageDetails.Field.FORWARD_POST_ID).value);
        assertEquals("Alice (777)", row(rows, MessageDetails.Field.SAVED_FROM).value);
        assertNull(row(rows, MessageDetails.Field.FORWARD_DATE));
    }

    @Test public void replyAcrossChatsAndViaBot() {
        TLRPC.Message m = new TLRPC.TL_message();
        m.id = 3;
        m.peer_id = user(777);
        TLRPC.MessageReplyHeader reply = new TLRPC.TL_messageReplyHeader();
        reply.reply_to_msg_id = 88;
        reply.reply_to_peer_id = channel(99);
        m.reply_to = reply;
        m.via_bot_id = 555;
        List<MessageDetails.Row> rows = MessageDetails.build(m, NAMES, SHANGHAI);
        assertEquals("88", row(rows, MessageDetails.Field.REPLY_TO).value);
        assertEquals("News (-10099)", row(rows, MessageDetails.Field.REPLY_CHAT).value);
        assertEquals("@gifbot (555)", row(rows, MessageDetails.Field.VIA_BOT).value);
        assertEquals("@gifbot", row(rows, MessageDetails.Field.VIA_BOT).copy);

        m.via_bot_id = 556;
        rows = MessageDetails.build(m, NAMES, SHANGHAI);
        assertEquals("556", row(rows, MessageDetails.Field.VIA_BOT).value);
    }

    @Test public void documentDetails() {
        TLRPC.TL_document doc = new TLRPC.TL_document();
        doc.size = 1234567;
        doc.mime_type = "video/mp4";
        doc.dc_id = 5;
        TLRPC.TL_documentAttributeFilename name = new TLRPC.TL_documentAttributeFilename();
        name.file_name = "clip.mp4";
        TLRPC.TL_documentAttributeVideo video = new TLRPC.TL_documentAttributeVideo();
        video.w = 1920;
        video.h = 1080;
        video.duration = 3725.4;
        doc.attributes.add(name);
        doc.attributes.add(video);
        TLRPC.TL_messageMediaDocument media = new TLRPC.TL_messageMediaDocument();
        media.document = doc;
        TLRPC.Message m = new TLRPC.TL_message();
        m.id = 4;
        m.media = media;
        List<MessageDetails.Row> rows = MessageDetails.build(m, NAMES, SHANGHAI);
        assertEquals("clip.mp4", row(rows, MessageDetails.Field.FILE_NAME).value);
        assertEquals("1,234,567 B (1.2 MB)", row(rows, MessageDetails.Field.FILE_SIZE).value);
        assertEquals("1234567", row(rows, MessageDetails.Field.FILE_SIZE).copy);
        assertEquals("video/mp4", row(rows, MessageDetails.Field.FILE_TYPE).value);
        assertEquals("1920×1080", row(rows, MessageDetails.Field.DIMENSIONS).value);
        assertEquals("1:02:05", row(rows, MessageDetails.Field.DURATION).value);
        assertEquals("DC5 label", row(rows, MessageDetails.Field.FILE_DC).value);
        assertEquals("DC5", row(rows, MessageDetails.Field.FILE_DC).copy);
    }

    @Test public void photoUsesLargestSize() {
        TLRPC.TL_photo photo = new TLRPC.TL_photo();
        photo.dc_id = 2;
        TLRPC.PhotoSize small = new TLRPC.TL_photoSize();
        small.w = 90;
        small.h = 60;
        small.size = 1000;
        TLRPC.PhotoSize big = new TLRPC.TL_photoSize();
        big.w = 1280;
        big.h = 853;
        big.size = 204800;
        photo.sizes.add(small);
        photo.sizes.add(big);
        TLRPC.TL_messageMediaPhoto media = new TLRPC.TL_messageMediaPhoto();
        media.photo = photo;
        TLRPC.Message m = new TLRPC.TL_message();
        m.id = 5;
        m.media = media;
        List<MessageDetails.Row> rows = MessageDetails.build(m, NAMES, SHANGHAI);
        assertEquals("1280×853", row(rows, MessageDetails.Field.DIMENSIONS).value);
        assertEquals("204,800 B (200.0 KB)", row(rows, MessageDetails.Field.FILE_SIZE).value);
        assertEquals("DC2 label", row(rows, MessageDetails.Field.FILE_DC).value);
        assertNull(row(rows, MessageDetails.Field.FILE_NAME));
    }

    @Test public void timeAndOffsetFormats() {
        assertEquals("UTC", MessageDetails.utcOffset(0));
        assertEquals("UTC+8", MessageDetails.utcOffset(8 * 3600_000));
        assertEquals("UTC+5:30", MessageDetails.utcOffset(19_800_000));
        assertEquals("UTC-3", MessageDetails.utcOffset(-3 * 3600_000));
        assertEquals("UTC-9:30", MessageDetails.utcOffset(-34_200_000));
        assertEquals("2023-11-14 22:13:20 UTC", MessageDetails.time(1700000000, TimeZone.getTimeZone("UTC")));
    }

    @Test public void sizeAndDurationTexts() {
        assertEquals("512 B", MessageDetails.sizeText(512));
        assertEquals("1,024 B (1.0 KB)", MessageDetails.sizeText(1024));
        assertEquals("3,221,225,472 B (3.0 GB)", MessageDetails.sizeText(3_221_225_472L));
        assertEquals("0:05", MessageDetails.durationText(5));
        assertEquals("1:00", MessageDetails.durationText(59.6));
        assertEquals("1:02:05", MessageDetails.durationText(3725.4));
    }

    @Test public void privateChatIdIsTheOtherUser() {
        TLRPC.Message incoming = new TLRPC.TL_message();
        incoming.id = 6;
        incoming.peer_id = user(1); // our own account: this is how Telegram stores incoming private messages
        incoming.from_id = user(777);
        incoming.out = false;
        assertEquals("777", row(MessageDetails.build(incoming, NAMES, SHANGHAI), MessageDetails.Field.CHAT_ID).value);

        TLRPC.Message outgoing = new TLRPC.TL_message();
        outgoing.id = 7;
        outgoing.peer_id = user(777);
        outgoing.from_id = user(1);
        outgoing.out = true;
        List<MessageDetails.Row> rows = MessageDetails.build(outgoing, NAMES, SHANGHAI);
        assertEquals("777", row(rows, MessageDetails.Field.CHAT_ID).value);
        assertEquals("1", row(rows, MessageDetails.Field.SENDER).value);
    }

    @Test public void topicRootIsNotShownAsReply() {
        TLRPC.Message m = new TLRPC.TL_message();
        m.id = 8;
        m.peer_id = channel(99);
        TLRPC.MessageReplyHeader reply = new TLRPC.TL_messageReplyHeader();
        reply.forum_topic = true;
        reply.reply_to_msg_id = 50;
        m.reply_to = reply;
        assertNull(row(MessageDetails.build(m, NAMES, SHANGHAI), MessageDetails.Field.REPLY_TO));

        reply.reply_to_msg_id = 88;
        reply.reply_to_top_id = 50;
        assertEquals("88", row(MessageDetails.build(m, NAMES, SHANGHAI), MessageDetails.Field.REPLY_TO).value);
    }

    @Test public void missingDcLabelFallsBackToNumber() {
        MessageDetails.Names noLabels = new MessageDetails.Names() {
            @Override public String user(long id) { return null; }
            @Override public String chat(long id) { return null; }
            @Override public String username(long id) { return null; }
            @Override public String dcLabel(int dc) { return null; }
        };
        TLRPC.TL_photo photo = new TLRPC.TL_photo();
        photo.dc_id = 4;
        TLRPC.TL_messageMediaPhoto media = new TLRPC.TL_messageMediaPhoto();
        media.photo = photo;
        TLRPC.Message m = new TLRPC.TL_message();
        m.id = 9;
        m.media = media;
        assertEquals("DC4", row(MessageDetails.build(m, noLabels, SHANGHAI), MessageDetails.Field.FILE_DC).value);
    }

    @Test public void legacyDocumentNameField() {
        TLRPC.TL_document doc = new TLRPC.TL_document();
        doc.file_name = "old.pdf";
        TLRPC.TL_messageMediaDocument media = new TLRPC.TL_messageMediaDocument();
        media.document = doc;
        TLRPC.Message m = new TLRPC.TL_message();
        m.id = 10;
        m.media = media;
        assertEquals("old.pdf", row(MessageDetails.build(m, NAMES, SHANGHAI), MessageDetails.Field.FILE_NAME).value);
    }

    @Test public void nullMessageGivesNoRows() {
        assertEquals(0, MessageDetails.build(null, NAMES, SHANGHAI).size());
    }
}
