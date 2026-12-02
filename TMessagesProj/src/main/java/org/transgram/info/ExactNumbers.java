package org.transgram.info;

import org.telegram.messenger.LocaleController;
import org.telegram.messenger.SharedConfig;

/** TransGram: full numbers with thousands separators instead of "1.2K" (spec 2026-11-15 §3.3). */
public final class ExactNumbers {
    private ExactNumbers() {
    }

    /** 1234567 -> "1,234,567". Pure; safe in JVM tests. */
    public static String format(long n) {
        String digits = Long.toString(n);
        boolean negative = n < 0;
        if (negative) {
            digits = digits.substring(1);
        }
        StringBuilder sb = new StringBuilder(digits.length() + digits.length() / 3 + 1);
        if (negative) {
            sb.append('-');
        }
        int lead = digits.length() % 3;
        if (lead == 0) {
            lead = 3;
        }
        sb.append(digits, 0, lead);
        for (int i = lead; i < digits.length(); i += 3) {
            sb.append(',').append(digits, i, i + 3);
        }
        return sb.toString();
    }

    /** True when "Show full numbers" is on. Reads SharedConfig: not for JVM tests. */
    public static boolean enabled() {
        return SharedConfig.tgExactNumbers;
    }

    /** Full number when the switch is on, Telegram's short form ("1.2K") otherwise. Not for JVM tests. */
    public static String shortOrExact(int n) {
        return enabled() ? format(n) : LocaleController.formatShortNumber(n, null);
    }
}
