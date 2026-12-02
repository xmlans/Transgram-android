package org.transgram.a11y;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import static org.transgram.a11y.ChatContrastPalette.*;

import org.junit.Test;

public class ChatContrastPaletteTest {
    private static final boolean[] MODES = {false, true};

    @Test public void unknownRoleKeepsTheOriginalColor() {
        assertEquals(0xff123456, color(NONE, 0xff123456, false));
        assertEquals(0xff123456, color(99, 0xff123456, true));
    }

    @Test public void lightModeUsesWhiteBackgroundAndBlackOutgoingBubbles() {
        assertEquals(0xffffffff, color(BACKGROUND, 0xff00ff00, false));
        assertEquals(0xffffffff, color(IN_BUBBLE, 0xffeeeeee, false));
        assertEquals(0xff000000, color(OUT_BUBBLE, 0xffeeffdd, false));
        assertEquals(0xffdddddd, color(IN_SELECTED, 0, false));
        assertEquals(0xff333333, color(OUT_SELECTED, 0, false));
        assertEquals(0xff000000, color(IN_TEXT, 0xff888888, false));
        assertEquals(0xffffffff, color(OUT_TEXT, 0xff888888, false));
        assertEquals(0xff0022aa, color(IN_LINK, 0xff2481cc, false));
        assertEquals(0xffb3d1ff, color(OUT_LINK, 0xff2481cc, false));
        assertEquals(0xff000000, color(SERVICE_BACKGROUND, 0x66000000, false));
        assertEquals(0xff333333, color(SERVICE_PRESSED, 0, false));
        assertEquals(0xffffffff, color(SERVICE_TEXT, 0, false));
    }

    @Test public void darkModeIsTheMirrorImage() {
        assertEquals(0xff000000, color(BACKGROUND, 0xff00ff00, true));
        assertEquals(0xff000000, color(IN_BUBBLE, 0xff222222, true));
        assertEquals(0xffffffff, color(OUT_BUBBLE, 0xff334455, true));
        assertEquals(0xff333333, color(IN_SELECTED, 0, true));
        assertEquals(0xffdddddd, color(OUT_SELECTED, 0, true));
        assertEquals(0xffffffff, color(IN_TEXT, 0xff888888, true));
        assertEquals(0xff000000, color(OUT_TEXT, 0xff888888, true));
        assertEquals(0xffb3d1ff, color(IN_LINK, 0xff2481cc, true));
        assertEquals(0xff0022aa, color(OUT_LINK, 0xff2481cc, true));
        assertEquals(0xffffffff, color(SERVICE_BACKGROUND, 0x66000000, true));
        assertEquals(0xffdddddd, color(SERVICE_PRESSED, 0, true));
        assertEquals(0xff000000, color(SERVICE_TEXT, 0, true));
    }

    @Test public void bubbleShadowsDisappear() {
        assertEquals(0, color(SHADOW, 0x40000000, false));
        assertEquals(0, color(SHADOW, 0x40000000, true));
    }

    @Test public void textLinksAndServiceTextReachSevenToOne() {
        for (boolean dark : MODES) {
            int in = color(IN_BUBBLE, 0, dark);
            int out = color(OUT_BUBBLE, 0, dark);
            assertTrue(LowVisionPolicy.contrast(color(IN_TEXT, 0, dark), in) >= 7);
            assertTrue(LowVisionPolicy.contrast(color(OUT_TEXT, 0, dark), out) >= 7);
            assertTrue(LowVisionPolicy.contrast(color(IN_LINK, 0, dark), in) >= 7);
            assertTrue(LowVisionPolicy.contrast(color(OUT_LINK, 0, dark), out) >= 7);
            assertTrue(LowVisionPolicy.contrast(color(IN_TEXT, 0, dark), color(IN_SELECTED, 0, dark)) >= 7);
            assertTrue(LowVisionPolicy.contrast(color(OUT_TEXT, 0, dark), color(OUT_SELECTED, 0, dark)) >= 7);
            assertTrue(LowVisionPolicy.contrast(color(IN_LINK, 0, dark), color(IN_SELECTED, 0, dark)) >= 7);
            assertTrue(LowVisionPolicy.contrast(color(OUT_LINK, 0, dark), color(OUT_SELECTED, 0, dark)) >= 7);
            assertTrue(LowVisionPolicy.contrast(color(SERVICE_TEXT, 0, dark), color(SERVICE_BACKGROUND, 0, dark)) >= 7);
        }
    }

    @Test public void otherBubbleColorsBecomeReadableButStrongAccentsStay() {
        int[] samples = {0xff5ea0d8, 0xff8a8a8a, 0x80000000, 0xff2a6e3f, 0xffffffff, 0xff000000, 0xffe8b0c8};
        for (boolean dark : MODES) {
            for (int sample : samples) {
                assertTrue(LowVisionPolicy.contrast(color(IN_FOREGROUND, sample, dark), color(IN_BUBBLE, 0, dark)) >= 7);
                assertTrue(LowVisionPolicy.contrast(color(OUT_FOREGROUND, sample, dark), color(OUT_BUBBLE, 0, dark)) >= 7);
            }
        }
        // already 8.9:1 on white, so the accent is kept
        assertEquals(0xff0033cc, color(IN_FOREGROUND, 0xff0033cc, false));
    }
}
