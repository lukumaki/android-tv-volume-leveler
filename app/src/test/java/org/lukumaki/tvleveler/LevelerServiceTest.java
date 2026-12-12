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
}
