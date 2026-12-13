package org.lukumaki.tvleveler;

/** Pure: numbers for the screen (status bar position, rounding, inner cursor). Text lives in strings.xml. */
final class ScreenMath {
    private ScreenMath() {
    }

    /** Bar position 0..100 for an adjustment within +-range; 50 = 0 dB. Bad input stays centred. */
    static int barPercent(float adjDb, float rangeDb) {
        if (!(rangeDb > 0f) || Float.isNaN(adjDb)) return 50;
        float f = (adjDb + rangeDb) / (2f * rangeDb);
        return Math.round(100f * Math.max(0f, Math.min(1f, f)));
    }

    /** Whole dB for display; rounds to int first so -0.4 shows as 0, not -0. */
    static int wholeDb(double v) {
        return (int) Math.round(v);
    }

    /** Silence gives NaN or -infinity: no reading to show. */
    static boolean isReading(double lufs) {
        return !Double.isNaN(lufs) && !Double.isInfinite(lufs);
    }

    /** Moves an inner cursor (chip or control) by dir, stopping at the ends. No wrap. */
    static int cursorStep(int i, int dir, int count) {
        return Math.max(0, Math.min(count - 1, i + dir));
    }
}
