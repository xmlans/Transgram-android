package org.transgram.info;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class ExactNumbersTest {
    @Test public void smallNumbersHaveNoSeparator() {
        assertEquals("0", ExactNumbers.format(0));
        assertEquals("7", ExactNumbers.format(7));
        assertEquals("999", ExactNumbers.format(999));
    }

    @Test public void thousandsGetCommas() {
        assertEquals("1,000", ExactNumbers.format(1000));
        assertEquals("12,345", ExactNumbers.format(12345));
        assertEquals("1,000,000", ExactNumbers.format(1_000_000));
        assertEquals("12,345,678", ExactNumbers.format(12_345_678));
        assertEquals("2,147,483,647", ExactNumbers.format(Integer.MAX_VALUE));
    }

    @Test public void negativeNumbers() {
        assertEquals("-1,234", ExactNumbers.format(-1234));
        assertEquals("-9,223,372,036,854,775,808", ExactNumbers.format(Long.MIN_VALUE));
    }
}
