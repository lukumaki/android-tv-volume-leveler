package org.lukumaki.tvleveler;

/**
 * Approximate loudness (LUFS, ITU-R BS.1770 style) from Visualizer waveform snapshots: a 400 ms momentary reading
 * and a 3 s gated reading. Pure Java, no Android calls. All access is synchronized: capture thread writes, others read.
 *
 * Limits: the sample rate is assumed 48 kHz (the Visualizer does not report it reliably); samples are 8-bit;
 * snapshots (1024 samples, about 21 ms) are not continuous, so the window is the mean of per-snapshot mean squares.
 */
final class LoudnessMeter {
    /** Snapshots averaged: 8 = about 400 ms at the 20 Hz maximum capture rate. */
    static final int WINDOW = 8;
    /** Snapshots in the gated reading: 60 = about 3 s at 20 Hz. */
    static final int GATE_WINDOW = 60;
    static final double TARGET_LUFS = -20;
    static final double HOLD_BELOW_LUFS = -50;
    private static final double SILENCE_LUFS = -70;
    // Filter state is reset per snapshot; the high-pass stage settles in about 200 samples, so skip them.
    private static final int SETTLE = 256;

    // BS.1770-4 K-weighting biquads for 48 kHz: stage 1 high shelf, stage 2 high pass. a0 = 1.
    private static final double[] B1 = {1.53512485958697, -2.69169618940638, 1.19839281085285};
    private static final double[] A1 = {-1.69065929318241, 0.73248077421585};
    private static final double[] B2 = {1.0, -2.0, 1.0};
    private static final double[] A2 = {-1.99004745483398, 0.99007225036621};

    private final double[] ring = new double[WINDOW];
    private int count; // snapshots stored, up to WINDOW
    private int next;
    private final double[] longRing = new double[GATE_WINDOW];
    private int longCount; // up to GATE_WINDOW
    private int longNext;

    synchronized void addSnapshot(byte[] unsignedWaveform8bit) {
        if (unsignedWaveform8bit == null || unsignedWaveform8bit.length <= SETTLE) return;
        double x1 = 0, x2 = 0, y1 = 0, y2 = 0; // stage 1 state
        double u1 = 0, u2 = 0, z1 = 0, z2 = 0; // stage 2 state
        double sum = 0;
        for (int i = 0; i < unsignedWaveform8bit.length; i++) {
            // Mono downmix: reads about 3 to 6 dB under a true stereo BS.1770 value (analysis, not verified on TV).
            double x = ((unsignedWaveform8bit[i] & 0xFF) - 128) / 128.0;
            double y = B1[0] * x + B1[1] * x1 + B1[2] * x2 - A1[0] * y1 - A1[1] * y2;
            x2 = x1; x1 = x; y2 = y1; y1 = y;
            double z = B2[0] * y + B2[1] * u1 + B2[2] * u2 - A2[0] * z1 - A2[1] * z2;
            u2 = u1; u1 = y; z2 = z1; z1 = z;
            if (i >= SETTLE) sum += z * z;
        }
        double ms = sum / (unsignedWaveform8bit.length - SETTLE);
        ring[next] = ms;
        next = (next + 1) % WINDOW;
        if (count < WINDOW) count++;
        longRing[longNext] = ms;
        longNext = (longNext + 1) % GATE_WINDOW;
        if (longCount < GATE_WINDOW) longCount++;
    }

    synchronized void reset() {
        count = 0;
        next = 0;
        longCount = 0;
        longNext = 0;
    }

    /** -0.691 + 10 log10(mean square of K-weighted samples) over the window; NaN with no data or below -70. */
    synchronized double loudnessLufs() {
        if (count == 0) return Double.NaN;
        double ms = 0;
        for (int i = 0; i < count; i++) ms += ring[i];
        ms /= count;
        return lufs(ms);
    }

    /**
     * Over the last 3 s: mean square of only the snapshots no more than 10 LU below the ungated 3 s mean (a lower
     * relative gate as in BS.1770, so pauses do not count). NaN with no data or below -70.
     */
    synchronized double gatedLoudnessLufs() {
        if (longCount == 0) return Double.NaN;
        double mean = 0;
        for (int i = 0; i < longCount; i++) mean += longRing[i];
        mean /= longCount;
        if (Double.isNaN(lufs(mean))) return Double.NaN;
        double gate = mean * 0.1; // -10 LU
        double ms = 0;
        int n = 0;
        for (int i = 0; i < longCount; i++) {
            if (longRing[i] >= gate) {
                ms += longRing[i];
                n++;
            }
        }
        return lufs(ms / n); // n >= 1: the largest snapshot is always above a tenth of the mean
    }

    private static double lufs(double ms) {
        if (!(ms > 0)) return Double.NaN;
        double lufs = -0.691 + 10 * Math.log10(ms);
        return lufs < SILENCE_LUFS ? Double.NaN : lufs;
    }

    /** Loudness of the source before the input gain. A meter after the gain sees source + gain, so remove it. */
    static double sourceLoudness(double measured, float appliedGainDb, boolean measuresBeforeGain) {
        return measuresBeforeGain ? measured : measured - appliedGainDb;
    }
}
