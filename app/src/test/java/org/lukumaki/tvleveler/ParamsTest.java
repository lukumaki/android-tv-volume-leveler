package org.lukumaki.tvleveler;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class ParamsTest {
    // Rule under test: snap with Math.round(v / 2) * 2, then add dir * 2, then clamp.
    @Test
    public void voiceStepSnapsToTwoDbGrid() {
        assertEquals(4f, Params.step2(1.5f, 1, 0f, 10f), 0f);  // round(0.75)=1 -> 2, +2
        assertEquals(4f, Params.step2(2f, 1, 0f, 10f), 0f);
        assertEquals(0f, Params.step2(2f, -1, 0f, 10f), 0f);
    }

    @Test
    public void voiceStepClampsWithoutWrap() {
        assertEquals(0f, Params.step2(0f, -1, 0f, 10f), 0f);
        assertEquals(10f, Params.step2(10f, 1, 0f, 10f), 0f);
        assertEquals(10f, Params.step2(9f, 1, 0f, 10f), 0f);   // old max 9 snaps to 10, clamps
    }

    @Test
    public void bassStepSnapsAndClamps() {
        assertEquals(-4f, Params.step2(-3f, -1, -12f, 6f), 0f); // round(-1.5)=-1 -> -2, -2
        assertEquals(0f, Params.step2(-3f, 1, -12f, 6f), 0f);   // lands on 0 = "off"
        assertEquals(-12f, Params.step2(-12f, -1, -12f, 6f), 0f);
        assertEquals(6f, Params.step2(6f, 1, -12f, 6f), 0f);
        assertEquals(2f, Params.step2(0f, 1, -12f, 6f), 0f);    // above off is a boost
    }

    @Test
    public void presetsMatchTable() {
        float[][] rows = {{-20f, 2f, 5f}, {-26f, 3f, 8f}, {-32f, 4f, 12f}, {-38f, 6f, 16f}};
        Params p = new Params();
        for (int i = 0; i < rows.length; i++) {
            p.applyPreset(i);
            assertEquals(i, p.preset);
            assertEquals(rows[i][0], p.compThr, 0f);
            assertEquals(rows[i][1], p.compRatio, 0f);
            assertEquals(rows[i][2], p.compMakeup, 0f);
        }
    }

    @Test
    public void setUpdatesNamedField() {
        Params p = new Params();
        p.set("lift", 4.5f);
        assertEquals(4.5f, p.lift, 0f);
    }

    @Test
    public void setIgnoresUnknownKey() {
        Params p = new Params();
        float before = p.lift;
        p.set("nonsense", 1f);
        assertEquals(before, p.lift, 0f);
    }

    @Test
    public void applyPresetClampsOutOfRange() {
        Params p = new Params();
        p.applyPreset(9);
        assertEquals(3, p.preset);
        assertEquals(-38f, p.compThr, 0f);
        assertEquals(16f, p.compMakeup, 0f);
        p.applyPreset(-5);
        assertEquals(0, p.preset);
        assertEquals(-20f, p.compThr, 0f);
        assertEquals(5f, p.compMakeup, 0f);
    }
}
