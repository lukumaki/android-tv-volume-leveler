package org.lukumaki.tvleveler;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class ParamsTest {
    // Rule under test: stepDb = clamp(Math.round(v) + dir); Math.round rounds halves up (-2.5 -> -2).
    @Test
    public void voiceStepSnapsToWholeDb() {
        assertEquals(3f, Params.stepDb(1.5f, 1, 0f, 10f), 0f);   // round(1.5)=2, +1
        assertEquals(1f, Params.stepDb(2.4f, -1, 0f, 10f), 0f);  // round(2.4)=2, -1
        assertEquals(1f, Params.stepDb(0f, 1, 0f, 10f), 0f);
    }

    @Test
    public void voiceStepClampsWithoutWrap() {
        assertEquals(0f, Params.stepDb(0f, -1, 0f, 10f), 0f);
        assertEquals(10f, Params.stepDb(10f, 1, 0f, 10f), 0f);
        assertEquals(10f, Params.stepDb(9.6f, 1, 0f, 10f), 0f);  // round=10, 11 clamps to 10
    }

    @Test
    public void bassStepSnapsAndClamps() {
        assertEquals(-4f, Params.stepDb(-3f, -1, -12f, 6f), 0f);
        assertEquals(-2f, Params.stepDb(-3f, 1, -12f, 6f), 0f);
        assertEquals(-1f, Params.stepDb(-2.5f, 1, -12f, 6f), 0f); // round(-2.5)=-2, +1
        assertEquals(-3f, Params.stepDb(-2.5f, -1, -12f, 6f), 0f); // round(-2.5)=-2, -1
        assertEquals(0f, Params.stepDb(-1f, 1, -12f, 6f), 0f);    // lands on 0 = "off"
        assertEquals(1f, Params.stepDb(0f, 1, -12f, 6f), 0f);     // above off is a boost
        assertEquals(-12f, Params.stepDb(-12f, -1, -12f, 6f), 0f);
        assertEquals(6f, Params.stepDb(6f, 1, -12f, 6f), 0f);
    }

    @Test
    public void compressorBandsAreIdenticalByDefaultAndForEveryPreset() {
        Params p = new Params();
        p.applyPreset(p.preset);
        assertBandsIdentical(p);
        for (int i = 0; i < Params.PRESET_NAMES.length; i++) {
            p.applyPreset(i);
            assertBandsIdentical(p);
        }
    }

    private static void assertBandsIdentical(Params p) {
        float[][] b = Params.mbcBands(p);
        assertEquals(3, b.length);
        float[] want = {p.compAttack, p.compRelease, p.compRatio, p.compThr, p.compMakeup};
        for (float[] band : b) org.junit.Assert.assertArrayEquals(want, band, 0f);
    }

    @Test
    public void voiceAndBassDefaultToZero() {
        Params p = new Params();
        assertEquals(0f, p.lift, 0f);
        assertEquals(0f, p.bassCut, 0f);
        assertEquals(0f, p.bassThrOffset, 0f);
        assertEquals(1f, p.bassRatioMult, 0f);
    }

    @Test
    public void presetsLeaveVoiceAndBassAlone() {
        Params p = new Params();
        p.lift = 7f;
        p.bassCut = -5f;
        for (int i = 0; i < Params.PRESET_NAMES.length; i++) {
            p.applyPreset(i);
            assertEquals(7f, p.lift, 0f);
            assertEquals(-5f, p.bassCut, 0f);
        }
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
