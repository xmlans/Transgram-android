package org.transgram.a11y;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class SpoilerTextTest {
    private static final String W = "剧透内容";

    @Test public void hidesOneRange() {
        assertEquals("凶手是剧透内容，信不信", SpoilerText.mask("凶手是管家，信不信", new int[]{3, 5}, W));
    }

    @Test public void hidesWholeText() {
        assertEquals(W, SpoilerText.mask("管家", new int[]{0, 2}, W));
    }

    @Test public void overlappingAndTouchingRangesAreSaidOnce() {
        // bold inside a spoiler splits it into runs: one placeholder, not three
        assertArrayEquals(new int[]{1, 6}, SpoilerText.merge(new int[]{1, 3, 3, 5, 4, 6}, 10));
        assertEquals("a" + W + "g", SpoilerText.mask("abcdefg", new int[]{1, 3, 3, 5, 4, 6}, W));
    }

    @Test public void separateRangesKeepTheTextBetween() {
        assertEquals(W + "和" + W, SpoilerText.mask("甲和乙", new int[]{2, 3, 0, 1}, W));
    }

    @Test public void rangesOutsideTheTextAreClipped() {
        assertArrayEquals(new int[]{0, 2, 4, 5}, SpoilerText.merge(new int[]{-3, 2, 4, 99, 7, 9, 3, 3}, 5));
        assertEquals("ab" + W, SpoilerText.mask("abcde", new int[]{2, 50}, W));
    }

    @Test public void nothingToHideKeepsTheText() {
        assertEquals("abc", SpoilerText.mask("abc", new int[0], W));
        assertEquals("abc", SpoilerText.mask("abc", null, W));
        assertEquals("", SpoilerText.mask("", new int[]{0, 4}, W));
    }

    @Test public void labelsExistInBothLanguages() {
        assertEquals(W, new SpeechFormatZh().label(SpeechFormat.Label.SPOILER));
        assertEquals("hidden spoiler", new SpeechFormatEn().label(SpeechFormat.Label.SPOILER));
    }
}
