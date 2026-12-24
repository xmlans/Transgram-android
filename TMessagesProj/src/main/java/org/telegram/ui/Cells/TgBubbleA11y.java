package org.telegram.ui.Cells;

import static org.telegram.messenger.LocaleController.getString;

import android.text.Spannable;
import android.text.style.ClickableSpan;
import android.text.style.URLSpan;
import android.view.accessibility.AccessibilityNodeInfo;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.MessageObject;
import org.telegram.messenger.MessagesController;
import org.telegram.messenger.R;
import org.telegram.messenger.UserObject;
import org.telegram.messenger.utils.tlutils.TLKeyboardHelper;
import org.telegram.tgnet.TLRPC;
import org.telegram.tgnet.tl.TL_keyboard;
import org.telegram.ui.Components.URLSpanBotCommand;
import org.telegram.ui.Components.URLSpanUserMention;
import org.telegram.ui.LinkManager;
import org.transgram.a11y.BubbleElementSpeech;
import org.transgram.a11y.BubbleElementSpeech.ButtonKind;
import org.transgram.a11y.BubbleElementSpeech.LinkKind;
import org.transgram.a11y.MessageSpeechAdapter;
import org.transgram.a11y.SpeechFormat;
import org.transgram.a11y.SpeechPreset;
import org.transgram.a11y.SpoilerGuard;
import org.transgram.a11y.TransGramA11y;

/**
 * TransGram: what a screen reader says for links, bot buttons, poll answers and checklist items inside a bubble.
 * Lives in this package because BotButton, PollButton and the cell fields it reads are package-private.
 * Only called when the TransGram accessibility switch is on.
 */
final class TgBubbleA11y {
    private TgBubbleA11y() {}

    private static SpeechPreset preset() {
        return TransGramA11y.speech().preset();
    }

    private static SpeechFormat format() {
        return TransGramA11y.format();
    }

    // ---- links ----

    static LinkKind linkKind(ClickableSpan span) {
        if (span instanceof URLSpanUserMention) return LinkKind.MENTION;
        if (span instanceof URLSpanBotCommand) return LinkKind.COMMAND;
        String url = urlOf(span);
        if (url.startsWith("@")) return LinkKind.MENTION;
        if (url.startsWith("#") || url.startsWith("$")) return LinkKind.HASHTAG;
        if (url.startsWith("tel:")) return LinkKind.PHONE;
        if (url.startsWith("mailto:")) return LinkKind.EMAIL;
        return LinkKind.LINK;
    }

    static String linkText(ClickableSpan span, String visibleText) {
        String url = span instanceof URLSpan ? ((URLSpan) span).getURL() : null;
        return BubbleElementSpeech.link(visibleText, url, linkKind(span), preset(), format());
    }

    /** What "copy link" copies: the address for web links, the number or e-mail address, otherwise the visible text. */
    static String linkCopyText(ClickableSpan span, String visibleText) {
        String url = urlOf(span);
        switch (linkKind(span)) {
            case LINK: return url.isEmpty() ? visibleText : url;
            case PHONE: return url.substring("tel:".length());
            case EMAIL: return url.substring("mailto:".length());
            default: return visibleText;
        }
    }

    /** Whether this part of the message text is under a spoiler the user has not revealed. */
    static boolean isCovered(ChatMessageCell cell, CharSequence text, int start, int end) {
        if (!TransGramA11y.isEnabled() || cell.currentMessageObject == null || start >= end) return false;
        return SpoilerGuard.hides(cell.currentMessageObject, text, start, end);
    }

    static boolean isCovered(ChatMessageCell cell, ClickableSpan span, boolean caption) {
        if (span == null || cell.currentMessageObject == null) return false;
        CharSequence source = caption ? cell.currentMessageObject.caption : cell.currentMessageObject.messageText;
        if (!(source instanceof Spannable)) return false;
        int[] pos = cell.getRealSpanStartAndEnd((Spannable) source, span);
        return isCovered(cell, source, pos[0], pos[1]);
    }

    static String coveredText() {
        return format().label(SpeechFormat.Label.SPOILER);
    }

    /** "More options" for the long press and a "Copy link" action. */
    static void addLinkActions(AccessibilityNodeInfo info) {
        info.addAction(new AccessibilityNodeInfo.AccessibilityAction(AccessibilityNodeInfo.ACTION_LONG_CLICK, getString(R.string.SgActMoreOptions)));
        info.addAction(new AccessibilityNodeInfo.AccessibilityAction(R.id.sg_act_copy_link, getString(R.string.SgActCopyLink)));
    }

    static void copyLink(ChatMessageCell cell, ClickableSpan span, boolean caption) {
        if (span == null || cell.currentMessageObject == null || isCovered(cell, span, caption)) return;
        CharSequence source = caption ? cell.currentMessageObject.caption : cell.currentMessageObject.messageText;
        if (!(source instanceof Spannable)) return;
        int[] pos = cell.getRealSpanStartAndEnd((Spannable) source, span);
        String visible = source.subSequence(pos[0], pos[1]).toString();
        AndroidUtilities.addToClipboard(linkCopyText(span, visible));
        AndroidUtilities.makeAccessibilityAnnouncement(getString(R.string.LinkCopied));
    }

    private static String urlOf(ClickableSpan span) {
        String url = span instanceof URLSpan ? ((URLSpan) span).getURL() : null;
        return url == null ? "" : url;
    }

    // ---- bot buttons ----

    static ButtonKind buttonKind(BotButton b) {
        if (b.buttonCustom != null || b.button == null) return ButtonKind.PLAIN;
        TL_keyboard.KeyboardInlineButton k = b.button;
        if (TLKeyboardHelper.isButtonWebView(k)) return ButtonKind.WEB_APP;
        TL_keyboard.TL_inlineButtonTypeUrl url = TLKeyboardHelper.getType(k, TL_keyboard.TL_inlineButtonTypeUrl.class);
        if (url != null) {
            if (LinkManager.isWebAppLink(url.url)) return ButtonKind.WEB_APP;
            return b.isInviteButton ? ButtonKind.INVITE : ButtonKind.URL;
        }
        if (TLKeyboardHelper.isType(k, TL_keyboard.TL_inlineButtonTypeSwitchInline.class)) return ButtonKind.SWITCH_INLINE;
        if (TLKeyboardHelper.isType(k, TL_keyboard.TL_buttonTypeRequestPeer.class)) return ButtonKind.REQUEST_PEER;
        if (TLKeyboardHelper.isType(k, TL_keyboard.TL_inlineButtonTypeBuy.class)) return ButtonKind.BUY;
        if (TLKeyboardHelper.isType(k, TL_keyboard.TL_inlineButtonTypeCopy.class)) return ButtonKind.COPY;
        if (TLKeyboardHelper.isType(k, TL_keyboard.TL_inlineButtonTypeGame.class)) return ButtonKind.GAME;
        if (TLKeyboardHelper.isType(k, TL_keyboard.TL_inlineButtonTypeUrlAuth.class)) return ButtonKind.URL_AUTH;
        if (TLKeyboardHelper.isType(k, TL_keyboard.TL_inlineButtonTypeUserProfile.class)) return ButtonKind.USER_PROFILE;
        if (TLKeyboardHelper.isType(k, TL_keyboard.TL_inlineButtonTypeDisabled.class)) return ButtonKind.DISABLED;
        return ButtonKind.PLAIN;
    }

    static String buttonText(ChatMessageCell cell, BotButton b) {
        String title = b.title != null && b.title.getText() != null ? b.title.getText().toString() : "";
        String url = null;
        if (b.button != null) {
            TL_keyboard.TL_inlineButtonTypeUrl typeUrl = TLKeyboardHelper.getType(b.button, TL_keyboard.TL_inlineButtonTypeUrl.class);
            if (typeUrl != null) url = typeUrl.url;
        }
        boolean loading = b.button != null && cell.drawButtonProgress(b.button);
        return BubbleElementSpeech.button(title, buttonKind(b), url, b.isLocked, loading, preset(), format());
    }

    // ---- polls and checklists ----

    /** index is 0-based (the virtual node index); the spoken position is 1-based. */
    static String pollOptionText(ChatMessageCell cell, ChatMessageCell.PollButton button, int index) {
        String title = button.title != null && button.title.getText() != null ? button.title.getText().toString() : "";
        int count = cell.pollButtons.size();
        if (button.task != null) {
            TLRPC.TodoCompletion completion = completion(cell, button);
            return BubbleElementSpeech.todoItem(title, index + 1, count, completion != null, completedBy(cell, completion), preset(), format());
        }
        // Same condition upstream uses to draw the percentages (ChatMessagePoll ~1781, including vote-restricted polls).
        boolean hideResults = cell.lastPoll != null && cell.lastPoll.hide_results_until_close;
        boolean hasResults = cell.currentMessageObject != null && cell.currentMessageObject.hasVoteResults();
        boolean resultsShown = cell.pollVoted && (hasResults || !hideResults) || cell.pollClosed || cell.pollResultsPreview
                || cell.sgPollHasVoteRestrictions() && (!hideResults || hasResults);
        String text = BubbleElementSpeech.pollOption(title, index + 1, count, resultsShown, button.percent, button.count, button.chosen, preset(), format());
        if (resultsShown && cell.lastPoll != null && cell.lastPoll.quiz && (button.chosen || button.correct)) {
            text = text + format().separator() + getString(button.correct ? R.string.AccDescrQuizCorrectAnswer : R.string.AccDescrQuizIncorrectAnswer);
        }
        return text;
    }

    static boolean todoDone(ChatMessageCell cell, ChatMessageCell.PollButton button) {
        return completion(cell, button) != null;
    }

    private static TLRPC.TodoCompletion completion(ChatMessageCell cell, ChatMessageCell.PollButton button) {
        if (button.task == null || cell.currentMessageObject == null) return null;
        TLRPC.MessageMedia media = MessageObject.getMedia(cell.currentMessageObject.messageOwner);
        if (!(media instanceof TLRPC.TL_messageMediaToDo)) return null;
        return MessageSpeechAdapter.completionOf((TLRPC.TL_messageMediaToDo) media, button.task.id);
    }

    private static String completedBy(ChatMessageCell cell, TLRPC.TodoCompletion completion) {
        if (completion == null || completion.completed_by == null || cell.currentMessageObject == null) return null;
        long id = MessageObject.getPeerId(completion.completed_by);
        MessagesController controller = MessagesController.getInstance(cell.currentMessageObject.currentAccount);
        if (id > 0) {
            TLRPC.User user = controller.getUser(id);
            return user != null ? TransGramA11y.spokenName(UserObject.getUserName(user)) : null;
        } else if (id < 0) {
            TLRPC.Chat chat = controller.getChat(-id);
            return chat != null ? TransGramA11y.spokenName(chat.title) : null;
        }
        return null;
    }
}
