package org.transgram.update;

import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * A TransGram release name such as "13.2.2", "v13.2.2-fix" or "13.2.2-fix3". Pure Java.
 *
 * Ordering: the numbers first; at equal numbers a suffixed release comes AFTER the plain one,
 * because TransGram ships "-fix" builds after a release ("13.2.2" &lt; "13.2.2-fix" &lt; "13.2.2-fix2").
 * "fix" without a number counts as fix 1.
 */
public final class ReleaseVersion implements Comparable<ReleaseVersion> {
    private static final Pattern FORMAT = Pattern.compile("(\\d+(?:\\.\\d+)*)(?:[-_.]?([A-Za-z]+)(\\d*))?");

    private final int[] numbers;
    /** Lower case, or null for a plain release. */
    private final String label;
    private final int labelNumber;
    private final String display;

    private ReleaseVersion(int[] numbers, String label, int labelNumber, String display) {
        this.numbers = numbers;
        this.label = label;
        this.labelNumber = labelNumber;
        this.display = display;
    }

    /** Null when the text is not a release name. A leading "v" is ignored. */
    public static ReleaseVersion parse(String text) {
        if (text == null) return null;
        String s = text.trim();
        if (s.startsWith("v") || s.startsWith("V")) s = s.substring(1);
        Matcher m = FORMAT.matcher(s);
        if (!m.matches()) return null;
        String[] parts = m.group(1).split("\\.");
        int[] numbers = new int[parts.length];
        try {
            for (int i = 0; i < parts.length; i++) numbers[i] = Integer.parseInt(parts[i]);
        } catch (NumberFormatException e) {
            return null;
        }
        String label = m.group(2) == null ? null : m.group(2).toLowerCase(Locale.ROOT);
        int labelNumber = 0;
        if (label != null) {
            String n = m.group(3);
            try {
                labelNumber = n.isEmpty() ? 1 : Integer.parseInt(n);
            } catch (NumberFormatException e) {
                return null;
            }
        }
        return new ReleaseVersion(numbers, label, labelNumber, s);
    }

    /** True only when both names parse and {@code latest} sorts after {@code current}. */
    public static boolean isNewer(String latest, String current) {
        ReleaseVersion l = parse(latest);
        ReleaseVersion c = parse(current);
        return l != null && c != null && l.compareTo(c) > 0;
    }

    /** The name without the leading "v", as written in the tag. */
    public String display() {
        return display;
    }

    @Override
    public int compareTo(ReleaseVersion o) {
        int n = Math.max(numbers.length, o.numbers.length);
        for (int i = 0; i < n; i++) {
            int a = i < numbers.length ? numbers[i] : 0;
            int b = i < o.numbers.length ? o.numbers[i] : 0;
            if (a != b) return a < b ? -1 : 1;
        }
        if (label == null || o.label == null) {
            if (label == null && o.label == null) return 0;
            return label == null ? -1 : 1;
        }
        int byLabel = label.compareTo(o.label);
        if (byLabel != 0) return byLabel;
        return Integer.compare(labelNumber, o.labelNumber);
    }

    @Override
    public boolean equals(Object o) {
        return o instanceof ReleaseVersion && compareTo((ReleaseVersion) o) == 0;
    }

    @Override
    public int hashCode() {
        int last = numbers.length - 1;
        while (last >= 0 && numbers[last] == 0) last--; // "13.2" equals "13.2.0"
        int h = 1;
        for (int i = 0; i <= last; i++) h = h * 31 + numbers[i];
        return label == null ? h : (h * 31 + label.hashCode()) * 31 + labelNumber;
    }

    @Override
    public String toString() {
        return display;
    }
}
