package org.lukumaki.tvleveler;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class LevelerServiceTest {
    @Test
    public void watchdogBacksOffAfterTwoFailures() {
        assertEquals(15_000L, LevelerService.nextWatchdogDelay(0));
        assertEquals(15_000L, LevelerService.nextWatchdogDelay(1));
        assertEquals(60_000L, LevelerService.nextWatchdogDelay(2));
        assertEquals(60_000L, LevelerService.nextWatchdogDelay(50));
    }

    @org.junit.Test
    public void offNeverAttachesAndOnReattachesOnlyWhenNeeded() {
        org.junit.Assert.assertFalse(LevelerService.shouldAttach(false, false, false));
        org.junit.Assert.assertFalse(LevelerService.shouldAttach(false, true, false));
        org.junit.Assert.assertTrue(LevelerService.shouldAttach(true, false, false));
        org.junit.Assert.assertTrue(LevelerService.shouldAttach(true, true, false));
        org.junit.Assert.assertFalse(LevelerService.shouldAttach(true, true, true));
    }
}
