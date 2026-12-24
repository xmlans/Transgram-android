package org.transgram.a11y;

import static org.junit.Assert.assertEquals;

import org.junit.Before;
import org.junit.Test;

import org.transgram.a11y.VoiceTextPolicy.Decision;

public class VoiceTextPolicyTest {
    private VoiceTextPolicy.State s;

    /** An ordinary downloaded voice message, everything switched on, recognizer ready. */
    @Before public void ordinaryVoice() {
        s = new VoiceTextPolicy.State();
        s.switchedOn = true;
        s.voice = true;
        s.sent = true;
        s.durationSec = 12;
        s.onDevice = true;
        s.fileReady = true;
    }

    private void expect(Decision d) {
        assertEquals(d, VoiceTextPolicy.decide(s));
    }

    @Test public void ordinaryVoiceIsTranscribed() { expect(Decision.START); }

    @Test public void offMeansNothingHappens() { s.switchedOn = false; expect(Decision.SKIP); }

    @Test public void otherMessagesAreLeftAlone() { s.voice = false; expect(Decision.SKIP); }

    @Test public void unsentMessagesAreLeftAlone() { s.sent = false; expect(Decision.SKIP); }

    /** The one rule that must never break: nobody's voice goes to a server without a tap. */
    @Test public void neverFallsBackToTheServer() {
        s.onDevice = false;
        expect(Decision.SKIP);
        s.needsModel = true;
        expect(Decision.SKIP);
    }

    /** Turning a play-once message into text would get around "once". */
    @Test public void playOnceMessagesAreLeftAlone() { s.playOnce = true; expect(Decision.SKIP); }

    @Test public void doneOrRunningIsNotStartedAgain() {
        s.hasResult = true;
        expect(Decision.SKIP);
        s.hasResult = false;
        s.running = true;
        expect(Decision.SKIP);
    }

    @Test public void veryLongMessagesWaitForTheButton() {
        s.durationSec = VoiceTextPolicy.MAX_SECONDS;
        expect(Decision.START);
        s.durationSec++;
        expect(Decision.SKIP);
    }

    @Test public void fileIsNotFetchedAgainstTheDownloadSettings() { s.fileReady = false; expect(Decision.SKIP); }

    @Test public void missingLanguagePackIsSaidNotOpened() { s.needsModel = true; expect(Decision.SAY_MODEL_MISSING); }
}
