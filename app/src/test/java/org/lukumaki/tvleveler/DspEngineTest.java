package org.lukumaki.tvleveler;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class DspEngineTest {
    @Test
    public void gateFollowsTheInputGainAndStopsAtTheFloor() {
        assertEquals(-60f, DspEngine.gateThreshold(0f), 0.01f);
        assertEquals(-48f, DspEngine.gateThreshold(12f), 0.01f);
        assertEquals(-70f, DspEngine.gateThreshold(-10f), 0.01f);
        assertEquals(-90f, DspEngine.gateThreshold(-30f), 0.01f);
        assertEquals(-90f, DspEngine.gateThreshold(-40f), 0.01f);
    }

    @Test
    public void gateIsResentOnlyAfterAThreeDbMoveEitherWay() {
        assertFalse(DspEngine.gateNeedsResend(0f, 0f));
        assertFalse(DspEngine.gateNeedsResend(2.9f, 0f));
        assertFalse(DspEngine.gateNeedsResend(-2.9f, 0f));
        assertTrue(DspEngine.gateNeedsResend(3f, 0f));
        assertTrue(DspEngine.gateNeedsResend(-3f, 0f));
        assertTrue(DspEngine.gateNeedsResend(-5f, 4f)); // measured from the last send, not from 0
    }
}
