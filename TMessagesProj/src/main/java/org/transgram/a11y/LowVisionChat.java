package org.transgram.a11y;

import android.graphics.Paint;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.ui.ActionBar.Theme;

/**
 * "High-contrast chats": which theme colors change, plus the plain background, bubble outline and
 * service colors the chat screen needs. Never writes the saved theme or wallpaper.
 */
public final class LowVisionChat {
    // One instance per mode: the chat view swaps backgrounds when the drawable instance changes.
    private static final ColorDrawable LIGHT_BACKGROUND = new ColorDrawable(0xffffffff);
    private static final ColorDrawable DARK_BACKGROUND = new ColorDrawable(0xff000000);
    private static final Paint OUTLINE = new Paint(Paint.ANTI_ALIAS_FLAG);
    private static volatile int[] roles;

    private LowVisionChat() {}

    public static boolean enabled() {
        return LowVisionSettings.get().chatContrast;
    }

    static boolean dark(Theme.ResourcesProvider provider) {
        return provider != null ? provider.isDark() : Theme.isCurrentThemeDark();
    }

    /** Role of a theme color key in high-contrast chats, or {@link ChatContrastPalette#NONE}. */
    static int role(int key) {
        int[] table = roles;
        if (table == null) {
            roles = table = buildRoles();
        }
        return key >= 0 && key < table.length ? table[key] : ChatContrastPalette.NONE;
    }

    static int color(int role, int original, Theme.ResourcesProvider provider) {
        return ChatContrastPalette.color(role, original, dark(provider));
    }

    public static Drawable background(Theme.ResourcesProvider provider) {
        return dark(provider) ? DARK_BACKGROUND : LIGHT_BACKGROUND;
    }

    public static int bubbleColor(Theme.ResourcesProvider provider, boolean out, boolean selected) {
        int role = out
                ? (selected ? ChatContrastPalette.OUT_SELECTED : ChatContrastPalette.OUT_BUBBLE)
                : (selected ? ChatContrastPalette.IN_SELECTED : ChatContrastPalette.IN_BUBBLE);
        return color(role, 0, provider);
    }

    /** 2dp outline for incoming bubbles, in the incoming text color. Main thread only. */
    public static Paint outlinePaint(Theme.ResourcesProvider provider) {
        OUTLINE.setStyle(Paint.Style.STROKE);
        OUTLINE.setStrokeWidth(AndroidUtilities.dp(2));
        OUTLINE.setColor(color(ChatContrastPalette.IN_TEXT, 0, provider));
        return OUTLINE;
    }

    public static int serviceBackground(Theme.ResourcesProvider provider) {
        return color(ChatContrastPalette.SERVICE_BACKGROUND, 0, provider);
    }

    public static int serviceText(Theme.ResourcesProvider provider) {
        return color(ChatContrastPalette.SERVICE_TEXT, 0, provider);
    }

    /** {background, pressed}, in the format Theme.applyChatServiceMessageColor takes as "custom". */
    public static int[] serviceColors(Theme.ResourcesProvider provider) {
        return new int[]{serviceBackground(provider), color(ChatContrastPalette.SERVICE_PRESSED, 0, provider)};
    }

    private static int[] buildRoles() {
        int[] t = new int[Theme.colorsCount];
        set(t, ChatContrastPalette.BACKGROUND, Theme.key_chat_wallpaper);
        set(t, ChatContrastPalette.IN_BUBBLE, Theme.key_chat_inBubble);
        set(t, ChatContrastPalette.IN_SELECTED, Theme.key_chat_inBubbleSelected);
        set(t, ChatContrastPalette.OUT_BUBBLE, Theme.key_chat_outBubble);
        set(t, ChatContrastPalette.OUT_SELECTED, Theme.key_chat_outBubbleSelected);
        set(t, ChatContrastPalette.SHADOW, Theme.key_chat_inBubbleShadow, Theme.key_chat_outBubbleShadow);
        set(t, ChatContrastPalette.IN_TEXT, Theme.key_chat_messageTextIn);
        set(t, ChatContrastPalette.OUT_TEXT, Theme.key_chat_messageTextOut);
        set(t, ChatContrastPalette.IN_LINK, Theme.key_chat_messageLinkIn);
        set(t, ChatContrastPalette.OUT_LINK, Theme.key_chat_messageLinkOut);
        set(t, ChatContrastPalette.IN_FOREGROUND,
                Theme.key_chat_inTimeText, Theme.key_chat_inTimeSelectedText,
                Theme.key_chat_inViews, Theme.key_chat_inViewsSelected,
                Theme.key_chat_inSentClock, Theme.key_chat_inSentClockSelected,
                Theme.key_chat_inMenu, Theme.key_chat_inMenuSelected,
                Theme.key_chat_inInstant, Theme.key_chat_inInstantSelected, Theme.key_chat_inPreviewInstantText,
                Theme.key_chat_inForwardedNameText, Theme.key_chat_inPsaNameText, Theme.key_chat_inViaBotNameText,
                Theme.key_chat_inQuote, Theme.key_chat_inReplyLine, Theme.key_chat_inReplyNameText,
                Theme.key_chat_inReplyMessageText, Theme.key_chat_inReplyMediaMessageText, Theme.key_chat_inReplyMediaMessageSelectedText,
                Theme.key_chat_inPreviewLine, Theme.key_chat_inSiteNameText,
                Theme.key_chat_inContactNameText, Theme.key_chat_inContactPhoneText, Theme.key_chat_inContactPhoneSelectedText,
                Theme.key_chat_inAdminText, Theme.key_chat_inAdminSelectedText,
                Theme.key_chat_inAudioPerformerText, Theme.key_chat_inAudioPerformerSelectedText, Theme.key_chat_inAudioTitleText,
                Theme.key_chat_inAudioDurationText, Theme.key_chat_inAudioDurationSelectedText,
                Theme.key_chat_inFileNameText, Theme.key_chat_inFileInfoText, Theme.key_chat_inFileInfoSelectedText,
                Theme.key_chat_inVenueInfoText, Theme.key_chat_inVenueInfoSelectedText,
                Theme.key_avatar_nameInMessageRed, Theme.key_avatar_nameInMessageOrange, Theme.key_avatar_nameInMessageViolet,
                Theme.key_avatar_nameInMessageGreen, Theme.key_avatar_nameInMessageCyan, Theme.key_avatar_nameInMessageBlue,
                Theme.key_avatar_nameInMessagePink);
        set(t, ChatContrastPalette.OUT_FOREGROUND,
                Theme.key_chat_outTimeText, Theme.key_chat_outTimeSelectedText,
                Theme.key_chat_outViews, Theme.key_chat_outViewsSelected,
                Theme.key_chat_outSentCheck, Theme.key_chat_outSentCheckSelected,
                Theme.key_chat_outSentCheckRead, Theme.key_chat_outSentCheckReadSelected,
                Theme.key_chat_outSentClock, Theme.key_chat_outSentClockSelected,
                Theme.key_chat_outMenu, Theme.key_chat_outMenuSelected,
                Theme.key_chat_outInstant, Theme.key_chat_outInstantSelected, Theme.key_chat_outPreviewInstantText,
                Theme.key_chat_outForwardedNameText, Theme.key_chat_outPsaNameText, Theme.key_chat_outViaBotNameText,
                Theme.key_chat_outQuote, Theme.key_chat_outReplyLine, Theme.key_chat_outReplyLine2, Theme.key_chat_outReplyNameText,
                Theme.key_chat_outReplyMessageText, Theme.key_chat_outReplyMediaMessageText, Theme.key_chat_outReplyMediaMessageSelectedText,
                Theme.key_chat_outPreviewLine, Theme.key_chat_outSiteNameText,
                Theme.key_chat_outContactNameText, Theme.key_chat_outContactPhoneText, Theme.key_chat_outContactPhoneSelectedText,
                Theme.key_chat_outAdminText, Theme.key_chat_outAdminSelectedText,
                Theme.key_chat_outAudioPerformerText, Theme.key_chat_outAudioPerformerSelectedText, Theme.key_chat_outAudioTitleText,
                Theme.key_chat_outAudioDurationText, Theme.key_chat_outAudioDurationSelectedText,
                Theme.key_chat_outFileNameText, Theme.key_chat_outFileInfoText, Theme.key_chat_outFileInfoSelectedText,
                Theme.key_chat_outVenueInfoText, Theme.key_chat_outVenueInfoSelectedText);
        set(t, ChatContrastPalette.SERVICE_BACKGROUND, Theme.key_chat_serviceBackground, Theme.key_chat_unreadMessagesStartBackground);
        set(t, ChatContrastPalette.SERVICE_PRESSED, Theme.key_chat_serviceBackgroundSelected);
        set(t, ChatContrastPalette.SERVICE_TEXT,
                Theme.key_chat_serviceText, Theme.key_chat_serviceLink, Theme.key_chat_serviceIcon,
                Theme.key_chat_botButtonText, Theme.key_chat_unreadMessagesStartText, Theme.key_chat_unreadMessagesStartArrowIcon);
        return t;
    }

    private static void set(int[] table, int role, int... keys) {
        for (int key : keys) {
            table[key] = role;
        }
    }
}
