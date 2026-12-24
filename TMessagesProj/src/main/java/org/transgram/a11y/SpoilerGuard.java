package org.transgram.a11y;

import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.TextUtils;
import android.text.style.ClickableSpan;

import java.util.ArrayList;

import org.telegram.messenger.MessageObject;
import org.telegram.tgnet.TLRPC;
import org.telegram.ui.Components.TextStyleSpan;

/** Android side of SpoilerText: the screen reader says a placeholder where a sighted user sees a covered spoiler. */
public final class SpoilerGuard {
    private SpoilerGuard() {}

    /** The text of {@code m} as it may be spoken: unchanged once its spoilers are revealed. */
    public static CharSequence mask(MessageObject m, CharSequence text) {
        int[] ranges = ranges(m, text);
        return ranges.length == 0 ? text : replace(text, ranges);
    }

    private static int[] ranges(MessageObject m, CharSequence text) {
        if (TextUtils.isEmpty(text) || m == null || !covered(m)) return new int[0];
        ArrayList<Integer> pairs = new ArrayList<>();
        fromSpans(text, pairs);
        fromEntities(m, text, pairs); // messages built without a layout (chat list, replies) carry no style spans
        return merged(pairs, text.length());
    }

    /** Same, for a text that only carries style spans (quotes, pinned bar, rich messages). */
    public static CharSequence maskSpans(CharSequence text) {
        if (!(text instanceof Spanned)) return text;
        ArrayList<Integer> pairs = new ArrayList<>();
        fromSpans(text, pairs);
        int[] ranges = merged(pairs, text.length());
        return ranges.length == 0 ? text : replace(text, ranges);
    }

    /** Login codes from Telegram are shown in clear to their owner, so they are read too. */
    private static boolean covered(MessageObject m) {
        return !m.isSpoilersRevealed && !m.didSpoilLoginCode();
    }

    /** {@code text} of {@code m} has a part the user has not revealed yet. */
    public static boolean hides(MessageObject m, CharSequence text) {
        return ranges(m, text).length > 0;
    }

    /** Same, for the part between {@code start} and {@code end}. */
    public static boolean hides(MessageObject m, CharSequence text, int start, int end) {
        int[] r = ranges(m, text);
        for (int i = 0; i < r.length; i += 2) if (r[i] < end && r[i + 1] > start) return true;
        return false;
    }

    /** Whether the picture or video is under Telegram's media spoiler: its recognised text is not read either. */
    public static boolean coversMedia(MessageObject m) {
        return m != null && m.hasMediaSpoilers() && !m.isMediaSpoilersRevealed;
    }

    private static void fromSpans(CharSequence text, ArrayList<Integer> out) {
        if (!(text instanceof Spanned)) return;
        Spanned s = (Spanned) text;
        for (TextStyleSpan span : s.getSpans(0, s.length(), TextStyleSpan.class)) {
            if (span.isSpoiler()) {
                out.add(s.getSpanStart(span));
                out.add(s.getSpanEnd(span));
            }
        }
    }

    private static void fromEntities(MessageObject m, CharSequence text, ArrayList<Integer> out) {
        ArrayList<TLRPC.MessageEntity> entities = m.getEntities();
        if (entities == null) return;
        int shift = 0;
        if (!m.translated && !m.summarized) {
            // "Photo", "You joined" … are not the message's own text: its entities do not belong to them
            String raw = m.messageOwner == null ? null : m.messageOwner.message;
            shift = TextUtils.isEmpty(raw) ? -1 : text.toString().indexOf(raw);
            if (shift < 0) return;
        }
        for (TLRPC.MessageEntity e : entities) {
            if (e instanceof TLRPC.TL_messageEntitySpoiler) {
                out.add(shift + e.offset);
                out.add(shift + e.offset + e.length);
            }
        }
    }

    private static int[] merged(ArrayList<Integer> pairs, int length) {
        int[] raw = new int[pairs.size()];
        for (int i = 0; i < raw.length; i++) raw[i] = pairs.get(i);
        return SpoilerText.merge(raw, length);
    }

    private static CharSequence replace(CharSequence text, int[] ranges) {
        String word = TransGramA11y.format().label(SpeechFormat.Label.SPOILER);
        SpannableStringBuilder sb = new SpannableStringBuilder(text);
        for (int i = ranges.length - 2; i >= 0; i -= 2) {
            // a link under the cover would give its address away
            for (ClickableSpan link : sb.getSpans(ranges[i], ranges[i + 1], ClickableSpan.class)) sb.removeSpan(link);
            sb.replace(ranges[i], ranges[i + 1], word);
        }
        return sb;
    }
}
