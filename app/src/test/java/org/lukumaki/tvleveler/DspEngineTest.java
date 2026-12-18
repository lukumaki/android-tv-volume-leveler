package org.lukumaki.tvleveler;

import static org.junit.Assert.assertEquals;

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
}
