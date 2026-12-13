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

    private static final float DT = 0.1f;

    /** Runs ticks of 0.1 s with fixed readings; returns the adjustment. */
    private static float run(AutoLevel l, float a, double momentary, double gated, float fraction, float range, int ticks) {
        for (int i = 0; i < ticks; i++) a = l.next(a, momentary, gated, fraction, range, DT);
        return a;
    }

    @Test
    public void holdsBelowMinus50AndOnNaN() {
        assertEquals(5f, new AutoLevel().next(5f, -60, -60, 1f, 12f, 1f), 0f);
        assertEquals(-3f, new AutoLevel().next(-3f, Double.NaN, -30, 1f, 12f, 1f), 0f);
        assertEquals(-3f, new AutoLevel().next(-3f, Double.NEGATIVE_INFINITY, -30, 1f, 12f, 1f), 0f);
    }

    @Test
    public void holdStillClampsToANewSmallerRange() {
        assertEquals(6f, new AutoLevel().next(18f, Double.NaN, Double.NaN, 0.5f, 6f, 0.1f), 0f);
    }

    @Test
    public void liftIsAFractionOfTheGatedGap() {
        assertEquals(3.5f, AutoLevel.desired(-27, -27, 0.5f, 12f), 1e-5f); // gap +7 at 0.5
        assertEquals(3.5f, AutoLevel.desired(-21, -27, 0.5f, 12f), 1e-5f); // lift follows the gated reading
        assertEquals(5.25f, AutoLevel.desired(-27, -27, 0.75f, 12f), 1e-5f);
        assertEquals(0f, AutoLevel.desired(-21, -15, 0.5f, 12f), 0f);      // gated above target: no lift, no cut
        assertEquals(0f, AutoLevel.desired(-25, Double.NaN, 0.5f, 12f), 0f); // no gated reading: no lift
    }

    @Test
    public void cutIsFullAndUsesTheMomentaryReading() {
        assertEquals(-3.5f, AutoLevel.desired(-16.5, -16.5, 0.5f, 12f), 1e-5f);
        assertEquals(-3.5f, AutoLevel.desired(-16.5, -30, 0.5f, 12f), 1e-5f);
        assertEquals(-3.5f, AutoLevel.desired(-16.5, -30, 0f, 12f), 1e-5f);
    }

    @Test
    public void desiredIsClampedToRange() {
        assertEquals(-12f, AutoLevel.desired(5, 5, 0.5f, 12f), 0f);
        assertEquals(12f, AutoLevel.desired(-45, -45, 1f, 12f), 0f);
        assertEquals(6f, AutoLevel.desired(-45, -45, 1f, 6f), 0f);
    }

    @Test
    public void noUpwardMoveDuringATwoSecondDipAfterALoudPart() {
        AutoLevel l = new AutoLevel();
        float a = run(l, 0f, -16.5, -16.5, 0.5f, 12f, 50); // loud part: cut to about -3.5
        assertEquals(-3.5f, a, 0.01f);
        float dip = run(l, a, -27, -27, 0.5f, 12f, 20);    // 2 s quiet dip
        assertEquals(a, dip, 0f);
        a = run(l, dip, -16.5, -16.5, 0.5f, 12f, 5);      // loud again: the dip timer restarts
        assertEquals(a, run(l, a, -27, -27, 0.5f, 12f, 20), 0f);
    }

    @Test
    public void upwardStartsAfterThreeSecondsWithAFourSecondTimeConstant() {
        AutoLevel l = new AutoLevel();
        assertEquals(0f, run(l, 0f, -27, -27, 0.5f, 12f, 29), 0f); // 2.9 s: still waiting
        float a = run(l, 0f, -27, -27, 0.5f, 12f, 3);              // 3.2 s: moving
        assertTrue(a > 0f);
        assertTrue(a < 3.5f * (1 - Math.exp(-0.3 / 4.0)) + 1e-4); // at most 0.3 s of the 4 s constant
        a = run(l, a, -27, -27, 0.5f, 12f, 400);
        assertEquals(3.5f, a, 0.01f);
    }

    @Test
    public void pausesBelowMinus50FreezeTheLiftTimer() {
        AutoLevel l = new AutoLevel();
        float a = run(l, 0f, -27, -27, 0.5f, 12f, 20);  // 2 s waiting
        a = run(l, a, -60, -27, 0.5f, 12f, 20);         // 2 s pause: hold, timer kept
        assertEquals(0f, a, 0f);
        assertTrue(run(l, a, -27, -27, 0.5f, 12f, 12) > 0f); // 1.2 s more: past 3 s in total
    }

    @Test
    public void silenceHoldsFiveSecondsThenDriftsToZeroWithFourSeconds() {
        AutoLevel l = new AutoLevel();
        assertEquals(12f, run(l, 12f, Double.NaN, Double.NaN, 0.5f, 12f, 49), 0f); // 4.9 s: hold
        float a = run(l, 12f, -60, -60, 0.5f, 12f, 3);                              // 5.2 s: drifting
        assertTrue(a < 12f);
        assertTrue(a > 12f * Math.exp(-0.3 / 4.0) - 1e-4); // at most 0.3 s of the 4 s constant
        assertEquals(12f * Math.exp(-10 / 4.0), run(l, 12f, Double.NaN, Double.NaN, 0.5f, 12f, 100), 0.5);
        assertEquals(0f, run(l, a, Double.NaN, Double.NaN, 0.5f, 12f, 600), 0.01f);
        assertEquals(0f, run(new AutoLevel(), -6f, -70, -70, 0.5f, 12f, 600), 0.01f); // a cut drifts back up too
    }

    @Test
    public void aReadingAtMinus50RestartsTheSilenceTimer() {
        AutoLevel l = new AutoLevel();
        float a = run(l, 12f, Double.NaN, Double.NaN, 0.5f, 12f, 40); // 4 s silence
        a = l.next(a, -50, -50, 0.5f, 12f, DT);                       // one reading at -50: normal rules
        assertEquals(12f, a, 0f);                                     // wants +15, clamped: no move
        assertEquals(12f, run(l, a, -50.01, -60, 0.5f, 12f, 40), 0f); // 4 s more silence: still holding
    }

    @Test
    public void zeroDtNeverAdvancesTheSilenceTimer() {
        AutoLevel l = new AutoLevel();
        for (int i = 0; i < 1000; i++) l.next(12f, Double.NaN, Double.NaN, 0.5f, 12f, 0f);
        assertEquals(12f, run(l, 12f, Double.NaN, Double.NaN, 0.5f, 12f, 49), 0f);
    }

    @Test
    public void downwardIsImmediate() {
        float down = new AutoLevel().next(0f, -10, -10, 0.5f, 12f, 0.3f); // wants -10
        assertEquals(-10 * (1 - Math.exp(-1)), down, 0.01); // one time constant of 0.3 s
        AutoLevel l = new AutoLevel();
        float a = run(l, 0f, -27, -27, 0.5f, 12f, 40);       // lifting
        assertTrue(l.next(a, -15, -27, 0.5f, 12f, DT) < a); // first loud tick already goes down
    }

    @Test
    public void convergesAndClampsToRange() {
        assertEquals(6f, run(new AutoLevel(), 0f, -26, -26, 1f, 12f, 600), 0.05f); // full fraction: -20 - (-26)
        float a = run(new AutoLevel(), 0f, -45, -45, 1f, 12f, 600);
        assertEquals(12f, a, 0.01f); // wants +25, clamped (approached exponentially)
        assertTrue(a <= 12f);
        a = run(new AutoLevel(), 0f, 0, 0, 0.5f, 6f, 300);
        assertEquals(-6f, a, 0.01f);
        assertTrue(a >= -6f);
    }

    @Test
    public void neverExceedsRangeEvenWithHugeStepsOrBadDt() {
        for (float dt : new float[] {0f, 0.1f, 5f, 1000f, Float.NaN, -1f}) {
            for (double l : new double[] {-49, -30, -20, 0, 10, 100}) {
                for (float f : new float[] {0f, 0.5f, 1f}) {
                    AutoLevel lev = new AutoLevel();
                    float a = 20f;
                    for (int i = 0; i < 5; i++) a = lev.next(a, l, l - 3, f, 12f, dt);
                    assertTrue(a + " dt=" + dt + " l=" + l, a >= -12f && a <= 12f);
                }
            }
        }
        assertEquals(0f, new AutoLevel().next(Float.NaN, Double.NaN, Double.NaN, 0.5f, 12f, 0.1f), 0f);
    }

    /** n snapshots of a 1 kHz sine at amp, continuous phase from snapshot k0; amp 0 = digital silence. */
    private static void stream(LoudnessMeter m, double amp, int k0, int n) {
        for (int k = k0; k < k0 + n; k++) m.addSnapshot(sine(1000, amp, k * 1024));
    }

    @Test
    public void gatedIgnoresPauses() {
        LoudnessMeter cont = new LoudnessMeter();
        stream(cont, 64, 0, 60);
        LoudnessMeter paused = new LoudnessMeter();
        for (int k = 0; k < 60; k += 10) { // 50% silent: 0.25 s sound, 0.25 s pause
            stream(paused, 64, k, 5);
            stream(paused, 0, k + 5, 5);
        }
        assertEquals(cont.gatedLoudnessLufs(), paused.gatedLoudnessLufs(), 1.0);
        assertEquals(cont.loudnessLufs(), cont.gatedLoudnessLufs(), 0.1);
    }

    @Test
    public void gatedIsNaNWithoutSignalAndForgetsAfterThreeSeconds() {
        assertTrue(Double.isNaN(new LoudnessMeter().gatedLoudnessLufs()));
        LoudnessMeter m = new LoudnessMeter();
        stream(m, 64, 0, 60);
        stream(m, 0, 60, 59);
        assertTrue(!Double.isNaN(m.gatedLoudnessLufs())); // one loud snapshot still inside 3 s
        stream(m, 0, 119, 1);
        assertTrue(Double.isNaN(m.gatedLoudnessLufs()));
        m.reset();
        assertTrue(Double.isNaN(m.gatedLoudnessLufs()));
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
