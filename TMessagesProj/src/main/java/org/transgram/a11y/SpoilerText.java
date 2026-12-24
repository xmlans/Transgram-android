package org.transgram.a11y;

import java.util.Arrays;

/** Replaces the spoiler-covered parts of a text with a spoken placeholder. Pure Java: no Android classes. */
public final class SpoilerText {
    private SpoilerText() {}

    /** Start/end pairs -> sorted, clipped to the text, overlapping and touching ones joined. */
    public static int[] merge(int[] pairs, int length) {
        if (pairs == null || length <= 0) return new int[0];
        int[][] ranges = new int[pairs.length / 2][];
        int n = 0;
        for (int i = 0; i + 1 < pairs.length; i += 2) {
            int start = Math.max(0, pairs[i]), end = Math.min(length, pairs[i + 1]);
            if (start < end) ranges[n++] = new int[]{start, end};
        }
        Arrays.sort(ranges, 0, n, (a, b) -> Integer.compare(a[0], b[0]));
        int[] out = new int[n * 2];
        int used = 0;
        for (int i = 0; i < n; i++) {
            if (used > 0 && ranges[i][0] <= out[used - 1]) {
                out[used - 1] = Math.max(out[used - 1], ranges[i][1]);
            } else {
                out[used++] = ranges[i][0];
                out[used++] = ranges[i][1];
            }
        }
        return Arrays.copyOf(out, used);
    }

    public static String mask(String text, int[] pairs, String word) {
        int[] ranges = merge(pairs, text.length());
        StringBuilder sb = new StringBuilder(text);
        for (int i = ranges.length - 2; i >= 0; i -= 2) sb.replace(ranges[i], ranges[i + 1], word);
        return sb.toString();
    }
}
