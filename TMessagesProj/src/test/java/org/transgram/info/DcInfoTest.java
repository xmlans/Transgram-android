package org.transgram.info;

import static org.junit.Assert.assertEquals;

import org.junit.Test;
import org.telegram.tgnet.TLRPC;

public class DcInfoTest {
    private static TLRPC.User userWithPhoto(int dc, boolean personal) {
        TLRPC.User user = new TLRPC.TL_user();
        user.id = 42;
        TLRPC.TL_userProfilePhoto photo = new TLRPC.TL_userProfilePhoto();
        photo.dc_id = dc;
        photo.personal = personal;
        user.photo = photo;
        return user;
    }

    private static TLRPC.Photo photo(int dc) {
        TLRPC.TL_photo photo = new TLRPC.TL_photo();
        photo.dc_id = dc;
        return photo;
    }

    @Test public void selfUsesConnectionDc() {
        assertEquals(2, DcInfo.userDc(userWithPhoto(5, false), null, true, 2));
    }

    @Test public void selfWithoutConnectionFallsBackToPhoto() {
        assertEquals(5, DcInfo.userDc(userWithPhoto(5, false), null, true, 0));
    }

    @Test public void otherUserUsesProfilePhotoDc() {
        assertEquals(5, DcInfo.userDc(userWithPhoto(5, false), null, false, 2));
    }

    @Test public void personalPhotoIsSkipped() {
        TLRPC.UserFull full = new TLRPC.TL_userFull();
        full.profile_photo = photo(1);
        assertEquals(1, DcInfo.userDc(userWithPhoto(4, true), full, false, 0));
    }

    @Test public void personalPhotoAloneMeansUnknown() {
        assertEquals(0, DcInfo.userDc(userWithPhoto(4, true), null, false, 0));
    }

    @Test public void fallbackPhotoIsLastResort() {
        TLRPC.UserFull full = new TLRPC.TL_userFull();
        full.fallback_photo = photo(3);
        assertEquals(3, DcInfo.userDc(new TLRPC.TL_user(), full, false, 0));
    }

    @Test public void noPhotoMeansUnknown() {
        assertEquals(0, DcInfo.userDc(new TLRPC.TL_user(), new TLRPC.TL_userFull(), false, 0));
        assertEquals(0, DcInfo.userDc(null, null, false, 0));
    }

    @Test public void chatPhotoDc() {
        TLRPC.Chat chat = new TLRPC.TL_channel();
        TLRPC.TL_chatPhoto photo = new TLRPC.TL_chatPhoto();
        photo.dc_id = 4;
        chat.photo = photo;
        assertEquals(4, DcInfo.chatDc(chat, null));
    }

    @Test public void chatFullPhotoWhenChatHasNone() {
        TLRPC.ChatFull full = new TLRPC.TL_channelFull();
        full.chat_photo = photo(2);
        assertEquals(2, DcInfo.chatDc(new TLRPC.TL_channel(), full));
        assertEquals(0, DcInfo.chatDc(new TLRPC.TL_channel(), new TLRPC.TL_channelFull()));
        assertEquals(0, DcInfo.chatDc(null, null));
    }

    @Test public void locations() {
        assertEquals(DcInfo.Location.MIAMI, DcInfo.location(1));
        assertEquals(DcInfo.Location.MIAMI, DcInfo.location(3));
        assertEquals(DcInfo.Location.AMSTERDAM, DcInfo.location(2));
        assertEquals(DcInfo.Location.AMSTERDAM, DcInfo.location(4));
        assertEquals(DcInfo.Location.SINGAPORE, DcInfo.location(5));
        assertEquals(DcInfo.Location.OTHER, DcInfo.location(0));
        assertEquals(DcInfo.Location.OTHER, DcInfo.location(6));
        assertEquals(DcInfo.Location.OTHER, DcInfo.location(203));
    }

    @Test public void idTexts() {
        assertEquals("-1001234567890", DcInfo.chatIdText(1234567890L, true));
        assertEquals("-12345", DcInfo.chatIdText(12345L, false));
        TLRPC.Peer user = new TLRPC.TL_peerUser();
        user.user_id = 777;
        TLRPC.Peer channel = new TLRPC.TL_peerChannel();
        channel.channel_id = 99;
        TLRPC.Peer chat = new TLRPC.TL_peerChat();
        chat.chat_id = 55;
        assertEquals("777", DcInfo.peerIdText(user));
        assertEquals("-10099", DcInfo.peerIdText(channel));
        assertEquals("-55", DcInfo.peerIdText(chat));
        assertEquals("", DcInfo.peerIdText(null));
    }
}
