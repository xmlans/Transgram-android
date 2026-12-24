package org.transgram.a11y;

/** When a voice message the screen reader stops on is turned into text by itself. Pure Java: no Android classes. */
public final class VoiceTextPolicy {
    /** Longer messages take minutes and a lot of battery: the user starts those with the transcribe button. */
    public static final int MAX_SECONDS = 5 * 60;

    public enum Decision { SKIP, START, SAY_MODEL_MISSING }

    public static final class State {
        public boolean switchedOn;
        public boolean voice;
        public boolean playOnce;
        public boolean sent;
        public int durationSec;
        /** Recognition on this device is available and is what the user's settings choose. */
        public boolean onDevice;
        /** A finished text is already there. */
        public boolean hasResult;
        public boolean running;
        /** The voice file is here, or the auto-download settings allow fetching it. */
        public boolean fileReady;
        /** The language pack is missing and may not download by itself on this network. */
        public boolean needsModel;
    }

    private VoiceTextPolicy() {}

    public static Decision decide(State s) {
        if (!s.switchedOn || !s.voice || s.playOnce || !s.sent) return Decision.SKIP;
        if (!s.onDevice || s.hasResult || s.running) return Decision.SKIP;
        if (s.durationSec > MAX_SECONDS || !s.fileReady) return Decision.SKIP;
        return s.needsModel ? Decision.SAY_MODEL_MISSING : Decision.START;
    }
}
