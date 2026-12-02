package org.transgram.info;

import org.telegram.tgnet.TLRPC;

/** TransGram: which Telegram data center a user, group or channel is on (spec 2026-11-15 §3.1). Pure; safe in JVM tests. */
public final class DcInfo {
    private DcInfo() {
    }

    public enum Location { MIAMI, AMSTERDAM, SINGAPORE, OTHER }

    public static Location location(int dc) {
        switch (dc) {
            case 1:
            case 3:
                return Location.MIAMI;
            case 2:
            case 4:
                return Location.AMSTERDAM;
            case 5:
                return Location.SINGAPORE;
            default:
                return Location.OTHER;
        }
    }

    /**
     * Data center of a user, 0 when unknown.
     *
     * @param self      true for the logged-in account
     * @param currentDc ConnectionsManager#getCurrentDatacenterId(), only used when self is true
     */
    public static int userDc(TLRPC.User user, TLRPC.UserFull full, boolean self, int currentDc) {
        if (self && currentDc > 0) {
            return currentDc;
        }
        // A personal photo is one *we* set for this contact, so it lives on our own data center: skip it.
        if (user != null && user.photo instanceof TLRPC.TL_userProfilePhoto && !user.photo.personal && user.photo.dc_id > 0) {
            return user.photo.dc_id;
        }
        if (full != null) {
            if (full.profile_photo != null && full.profile_photo.dc_id > 0) {
                return full.profile_photo.dc_id;
            }
            if (full.fallback_photo != null && full.fallback_photo.dc_id > 0) {
                return full.fallback_photo.dc_id;
            }
        }
        return 0;
    }

    /** Data center of a group or channel, 0 when unknown. */
    public static int chatDc(TLRPC.Chat chat, TLRPC.ChatFull full) {
        if (chat != null && chat.photo instanceof TLRPC.TL_chatPhoto && chat.photo.dc_id > 0) {
            return chat.photo.dc_id;
        }
        if (full != null && full.chat_photo != null && full.chat_photo.dc_id > 0) {
            return full.chat_photo.dc_id;
        }
        return 0;
    }

    /** Bot API style id: "-100" + id for supergroups and channels, "-" + id for basic groups. */
    public static String chatIdText(long chatId, boolean isChannel) {
        return (isChannel ? "-100" : "-") + chatId;
    }

    /** Bot API style id of a peer: users as is, chats as in {@link #chatIdText}. Empty for null. */
    public static String peerIdText(TLRPC.Peer peer) {
        if (peer == null) {
            return "";
        }
        if (peer.channel_id != 0) {
            return chatIdText(peer.channel_id, true);
        }
        if (peer.chat_id != 0) {
            return chatIdText(peer.chat_id, false);
        }
        return Long.toString(peer.user_id);
    }
}
