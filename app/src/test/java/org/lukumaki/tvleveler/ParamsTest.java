package org.lukumaki.tvleveler;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class ParamsTest {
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
