package org.transgram.simple;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class SimplePartsTest {
    @Test public void nothingIsHiddenByDefault() {
        for (SimpleParts.Part p : SimpleParts.Part.values()) assertFalse(SimpleParts.hides(0, p));
        assertFalse(SimpleParts.hidesAll(0));
    }

    @Test public void eachPartIsSwitchedOnItsOwn() {
        int mask = SimpleParts.toggle(0, SimpleParts.Part.STORIES);
        assertTrue(SimpleParts.hides(mask, SimpleParts.Part.STORIES));
        assertFalse(SimpleParts.hides(mask, SimpleParts.Part.NEWS));
        assertFalse(SimpleParts.hidesAll(mask));
        assertEquals(0, SimpleParts.toggle(mask, SimpleParts.Part.STORIES));
    }

    @Test public void masterSwitchHidesEverythingThenShowsEverything() {
        int some = SimpleParts.toggle(0, SimpleParts.Part.GIFTS);
        int all = SimpleParts.toggleAll(some); // partly on: the master turns the rest on
        assertTrue(SimpleParts.hidesAll(all));
        assertEquals(0, SimpleParts.toggleAll(all));
    }

    @Test public void fourPartsOnTurnTheMasterOn() {
        int mask = 0;
        for (SimpleParts.Part p : SimpleParts.Part.values()) mask = SimpleParts.toggle(mask, p);
        assertTrue(SimpleParts.hidesAll(mask));
    }

    @Test public void savedBitsNeverMove() {
        // stored in the user's settings: a reorder would hide the wrong thing after an update
        assertEquals(1, SimpleParts.toggle(0, SimpleParts.Part.NEWS));
        assertEquals(2, SimpleParts.toggle(0, SimpleParts.Part.WALLET));
        assertEquals(4, SimpleParts.toggle(0, SimpleParts.Part.GIFTS));
        assertEquals(8, SimpleParts.toggle(0, SimpleParts.Part.STORIES));
    }

    @Test public void unknownBitsFromANewerVersionDoNotCount() {
        assertTrue(SimpleParts.hidesAll(15 | 64));
        assertFalse(SimpleParts.hidesAll(64));
    }
}
