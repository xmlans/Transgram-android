package org.transgram.a11y;

import static org.telegram.messenger.LocaleController.getString;

import android.text.TextUtils;
import android.view.View;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.DownloadController;
import org.telegram.messenger.FileLoader;
import org.telegram.messenger.MediaController;
import org.telegram.messenger.MessageObject;
import org.telegram.messenger.R;
import org.telegram.ui.Components.TranscribeButton;
import org.telegram.ui.Dictation.DictationAsr;
import org.telegram.ui.Dictation.DictationLanguages;

import java.io.File;
import java.lang.ref.WeakReference;

/**
 * The screen reader stops on a voice message: Telegram's recognizer on this device turns it into text, which is then read.
 * Only on the device: the voice is never sent to a server from here. Main thread only.
 */
public final class VoiceText {
    /** Swiping past a message must not start anything. */
    private static final long SETTLE_MS = 600;
    /** Focus leaves a bubble for a moment while its row is redrawn with the text found so far. */
    private static final long LOST_MS = 1500;

    private static MessageObject focused;
    /** The bubble that has the focus: a row being redrawn is replaced by another view with the same message. */
    private static WeakReference<View> focusedIn;
    private static MessageObject started;
    private static Runnable pending, lost;
    private static boolean saidModelMissing, saidDownloading;

    private VoiceText() {}

    public static boolean isOn() {
        try {
            return TransGramA11y.isEnabled() && TransGramA11y.prefs().getBoolean("voice_text", true);
        } catch (ClassCastException e) {
            return TransGramA11y.isEnabled();
        }
    }

    public static void setOn(boolean on) {
        TransGramA11y.prefs().edit().putBoolean("voice_text", on).apply();
        TransGramA11y.speechVersion++;
        if (!on) stop();
    }

    /** The server offers speech models to this account. */
    public static boolean isSupported() {
        return DictationAsr.isSupported();
    }

    /** The recognised text to speak for a voice message, also when its text is folded away on screen; null when there is none. */
    public static CharSequence textOf(MessageObject m) {
        if (!isOn() || !m.isVoice() || !hasResult(m) || TextUtils.isEmpty(m.messageOwner.voiceTranscription)) return null;
        return m.messageOwner.voiceTranscription;
    }

    private static boolean hasResult(MessageObject m) {
        return m.messageOwner.voiceTranscription != null && m.messageOwner.voiceTranscriptionFinal;
    }

    /** The screen reader is on the bubble {@code in}, or on an element inside it, which shows {@code m}. */
    public static void onFocus(View in, MessageObject m) {
        if (lost != null) {
            AndroidUtilities.cancelRunOnUIThread(lost);
            lost = null;
        }
        cancelPending();
        if (started != null && !same(started, m)) stop(); // moved on: do not keep the phone busy with the last one
        focused = m;
        focusedIn = in == null ? null : new WeakReference<>(in);
        if (m == null || !m.isVoice() || !isOn() || !AndroidUtilities.isAccessibilityScreenReaderEnabled()) return;
        pending = () -> {
            pending = null;
            if (focused == m) start(m);
        };
        AndroidUtilities.runOnUIThread(pending, SETTLE_MS);
    }

    /** The focus left the bubble {@code from}, or the bubble left the screen. */
    public static void onFocusLost(View from) {
        if (focused == null || focusedIn == null || focusedIn.get() != from) return;
        cancelPending(); // coming back queues it again
        if (lost != null) return;
        lost = () -> {
            lost = null;
            onFocus(null, null);
        };
        AndroidUtilities.runOnUIThread(lost, LOST_MS);
    }

    private static void cancelPending() {
        if (pending == null) return;
        AndroidUtilities.cancelRunOnUIThread(pending);
        pending = null;
    }

    private static void start(MessageObject m) {
        VoiceTextPolicy.State s = new VoiceTextPolicy.State();
        s.switchedOn = isOn();
        s.voice = m.isVoice();
        // a secret chat puts its own timer on every message; there the text goes with the message
        s.playOnce = m.messageOwner.media != null && m.messageOwner.media.ttl_seconds != 0 && !TranscribeButton.isSecret(m);
        s.sent = m.isSent();
        s.durationSec = (int) m.getDuration();
        s.onDevice = TranscribeButton.useLocal(m);
        s.hasResult = hasResult(m);
        s.running = TranscribeButton.isTranscribing(m);
        File file = FileLoader.getInstance(m.currentAccount).getPathToMessage(m.messageOwner);
        s.fileReady = file != null && file.exists() || DownloadController.getInstance(m.currentAccount).canDownloadMedia(m);
        DictationAsr.Route route = s.onDevice ? DictationAsr.route(DictationLanguages.collectForFile(m.getDialogId())) : null;
        if (s.onDevice && route == null) return; // the list of language packs is still loading: next time
        s.needsModel = route != null && DictationAsr.needsManualDownload(route.model);
        switch (VoiceTextPolicy.decide(s)) {
            case SAY_MODEL_MISSING:
                sayModelMissing();
                break;
            case START:
                if (!DictationAsr.isDownloaded(route.model) && !saidDownloading) {
                    saidDownloading = true;
                    AndroidUtilities.makeAccessibilityAnnouncement(getString(R.string.TgVoiceTextDownloading));
                }
                started = m;
                TranscribeButton.tgTranscribeQuietly(m);
                break;
            default:
                break;
        }
    }

    private static void stop() {
        MessageObject m = started;
        started = null;
        if (m != null) TranscribeButton.tgStopQuietly(m);
    }

    /** Whether this transcription was started here: it must not open a settings page in the user's face. */
    public static boolean startedHere(MessageObject m) {
        return started != null && same(started, m);
    }

    /** Once per app start: the language pack is missing and may not download by itself. */
    public static void sayModelMissing() {
        if (saidModelMissing) return;
        saidModelMissing = true;
        AndroidUtilities.makeAccessibilityAnnouncement(getString(R.string.TgVoiceTextNoModel));
    }

    /** A transcription ended; {@code text} is null when it failed and empty when no words were heard. */
    public static void onDone(MessageObject m, String text) {
        if (!startedHere(m)) return;
        started = null;
        if (focused == null || !same(focused, m) || !AndroidUtilities.isAccessibilityScreenReaderEnabled()) return;
        if (TextUtils.isEmpty(text) || MediaController.getInstance().isPlayingMessage(m)) return; // the voice itself is being heard
        AndroidUtilities.makeAccessibilityAnnouncement(text);
    }

    private static boolean same(MessageObject a, MessageObject b) {
        return a == b || a != null && b != null && a.currentAccount == b.currentAccount
                && a.getDialogId() == b.getDialogId() && a.getId() == b.getId();
    }
}
