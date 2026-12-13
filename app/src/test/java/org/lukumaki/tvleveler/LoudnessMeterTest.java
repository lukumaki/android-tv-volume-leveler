package org.lukumaki.tvleveler;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class LoudnessMeterTest {
    /** One Visualizer-style snapshot: 1024 unsigned 8-bit samples of a sine at 48 kHz, peak amp (0..127). */
    private static byte[] sine(double hz, double amp, int phase) {
        byte[] b = new byte[1024];
        for (int i = 0; i < b.length; i++) {
            b[i] = (byte) (128 + Math.round(amp * Math.sin(2 * Math.PI * hz * (i + phase) / 48000.0)));
        }
        return b;
    }

    private static double feed(LoudnessMeter m, double amp) {
        for (int k = 0; k < 10; k++) m.addSnapshot(sine(1000, amp, k * 4800));
        return m.loudnessLufs();
    }

    // Formula under test: -0.691 + 10 log10(mean square of K-weighted samples). Theory says -3.01 for a 0 dBFS 1 kHz sine.
    @Test
    public void fullScaleSineReadsAboutMinus3() {
        assertEquals(-3.7, feed(new LoudnessMeter(), 127), 1.5);
    }

    @Test
    public void tenDbLowerReadsTenDbLower() {
        double full = feed(new LoudnessMeter(), 127);
        double low = feed(new LoudnessMeter(), 127 * Math.pow(10, -0.5));
        assertEquals(full - 10, low, 0.5);
    }

    @Test
    public void silenceAndNoDataAreNaN() {
        assertTrue(Double.isNaN(new LoudnessMeter().loudnessLufs()));
        LoudnessMeter m = new LoudnessMeter();
        byte[] silence = new byte[1024];
        java.util.Arrays.fill(silence, (byte) 128);
        for (int k = 0; k < 10; k++) m.addSnapshot(silence);
        assertTrue(Double.isNaN(m.loudnessLufs()));
    }

    @Test
    public void windowForgetsOldSnapshots() {
        LoudnessMeter m = new LoudnessMeter();
        feed(m, 127);
        byte[] silence = new byte[1024];
        java.util.Arrays.fill(silence, (byte) 128);
        for (int k = 0; k < LoudnessMeter.WINDOW; k++) m.addSnapshot(silence);
        assertTrue(Double.isNaN(m.loudnessLufs()));
    }

    @Test
    public void holdsBelowMinus50AndOnNaN() {
        assertEquals(5f, LoudnessMeter.nextAdjustment(5f, -60, 12f, 1f), 0f);
        assertEquals(-3f, LoudnessMeter.nextAdjustment(-3f, Double.NaN, 12f, 1f), 0f);
        assertEquals(-3f, LoudnessMeter.nextAdjustment(-3f, Double.NEGATIVE_INFINITY, 12f, 1f), 0f);
    }

    @Test
    public void holdStillClampsToANewSmallerRange() {
        assertEquals(6f, LoudnessMeter.nextAdjustment(18f, Double.NaN, 6f, 0.1f), 0f);
    }

    @Test
    public void convergesToTargetAndClampsToRange() {
        float a = 0f;
        for (int i = 0; i < 300; i++) a = LoudnessMeter.nextAdjustment(a, -26, 12f, 0.1f);
        assertEquals(6f, a, 0.05f); // -20 - (-26)
        a = 0f;
        for (int i = 0; i < 300; i++) a = LoudnessMeter.nextAdjustment(a, -45, 12f, 0.1f);
        assertEquals(12f, a, 0.01f); // wants +25, clamped (approached exponentially)
        assertTrue(a <= 12f);
        a = 0f;
        for (int i = 0; i < 300; i++) a = LoudnessMeter.nextAdjustment(a, 0, 6f, 0.1f);
        assertEquals(-6f, a, 0.01f);
        assertTrue(a >= -6f);
    }

    @Test
    public void goesDownFasterThanUp() {
        float down = LoudnessMeter.nextAdjustment(0f, -10, 12f, 0.3f); // wants -10
        float up = LoudnessMeter.nextAdjustment(0f, -30, 12f, 0.3f);   // wants +10
        assertTrue(down < 0 && up > 0);
        assertTrue(-down > up * 3);
        assertEquals(-10 * (1 - Math.exp(-1)), down, 0.01); // one time constant of 0.3 s
    }

    @Test
    public void neverExceedsRangeEvenWithHugeStepsOrBadDt() {
        for (float dt : new float[] {0f, 0.1f, 5f, 1000f, Float.NaN, -1f}) {
            for (double l : new double[] {-49, -30, -20, 0, 10, 100}) {
                float a = LoudnessMeter.nextAdjustment(20f, l, 12f, dt);
                assertTrue(a + " dt=" + dt + " l=" + l, a >= -12f && a <= 12f);
            }
        }
        assertEquals(0f, LoudnessMeter.nextAdjustment(Float.NaN, Double.NaN, 12f, 0.1f), 0f);
    }

    @Test
    public void sourceLoudnessRemovesGainOnlyWhenMeterReadsAfterIt() {
        assertEquals(-10, LoudnessMeter.sourceLoudness(-10, 6f, true), 0);
        assertEquals(-16, LoudnessMeter.sourceLoudness(-10, 6f, false), 1e-9);
        assertTrue(Double.isNaN(LoudnessMeter.sourceLoudness(Double.NaN, 6f, false)));
    }

    @Test
    public void totalInputGainClamps() {
        assertEquals(8f, DspEngine.totalInputGain(-2f, 10f), 0f);
        assertEquals(25f, DspEngine.totalInputGain(10f, 20f), 0f);
        assertEquals(-30f, DspEngine.totalInputGain(-30f, -20f), 0f);
    }

    /** Level of a steady sine fed as a continuous stream of snapshots, so every phase is covered. */
    private static double levelAt(double hz) {
        LoudnessMeter m = new LoudnessMeter();
        for (int k = 0; k < 4 * LoudnessMeter.WINDOW; k++) m.addSnapshot(sine(hz, 64, k * 1024));
        return m.loudnessLufs();
    }

    // K-weighting curve relative to 1 kHz at 48 kHz: high shelf lifts treble, high pass cuts deep bass.
    @Test
    public void kWeightingCurveMatchesBs1770() {
        double ref = levelAt(1000);
        assertEquals(3.3, levelAt(10000) - ref, 0.5);
        assertEquals(-1.8, levelAt(100) - ref, 0.5);
        assertTrue(levelAt(40) < levelAt(100));
    }
}
