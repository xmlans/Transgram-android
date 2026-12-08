package org.transgram.update;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class ReleaseVersionTest {

    @Test
    public void parsesTagsWithAndWithoutPrefixAndSuffix() {
        assertEquals("13.2.2", ReleaseVersion.parse("v13.2.2").display());
        assertEquals("13.2.2-fix", ReleaseVersion.parse("V13.2.2-fix").display());
        assertEquals("13.2.2-fix3", ReleaseVersion.parse(" 13.2.2-fix3 ").display());
        assertEquals("13.3", ReleaseVersion.parse("13.3").display());
    }

    @Test
    public void rejectsNonVersions() {
        assertNull(ReleaseVersion.parse(null));
        assertNull(ReleaseVersion.parse(""));
        assertNull(ReleaseVersion.parse("latest"));
        assertNull(ReleaseVersion.parse("v13.2.2-fix-final"));
    }

    @Test
    public void numbersCompareNumerically() {
        assertTrue(newer("13.10.0", "13.9.9"));
        assertTrue(newer("14", "13.9.9"));
        assertFalse(newer("13.2", "13.2.0"));
        assertFalse(newer("13.2.0", "13.2"));
    }

    @Test
    public void fixReleasesComeAfterTheBaseRelease() {
        assertTrue(newer("v13.2.2-fix", "13.2.2"));
        assertTrue(newer("v13.2.2-fix2", "13.2.2-fix"));
        assertTrue(newer("v13.2.2-fix10", "13.2.2-fix9"));
        assertFalse(newer("v13.2.2-fix", "13.2.2-fix1")); // "fix" is fix number 1
        assertFalse(newer("v13.2.2", "13.2.2-fix"));
        assertTrue(newer("v13.3.0", "13.2.2-fix5"));
    }

    @Test
    public void sameVersionIsNotNewer() {
        assertFalse(newer("v13.2.2-fix", "13.2.2-fix"));
        assertFalse(newer("13.2.2", "v13.2.2"));
    }

    @Test
    public void unknownVersionsAreNeverNewer() {
        assertFalse(ReleaseVersion.isNewer("nightly", "13.2.2"));
        assertFalse(ReleaseVersion.isNewer("v13.2.3", "dev"));
    }

    @Test
    public void suffixIsCaseInsensitive() {
        ReleaseVersion a = ReleaseVersion.parse("13.2.2-FIX2");
        assertNotNull(a);
        assertEquals(0, a.compareTo(ReleaseVersion.parse("13.2.2-fix2")));
    }

    private static boolean newer(String latest, String current) {
        return ReleaseVersion.isNewer(latest, current);
    }
}
