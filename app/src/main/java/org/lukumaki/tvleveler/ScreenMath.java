package org.lukumaki.tvleveler;

/** Pure: numbers for the screen (gain bar, ticks, rounding, badge and card choices). Text lives in strings.xml. */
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

    /** Gain bar fill as {from, to} in percent: from the 0 dB middle (50) towards the value. Bad input: empty. */
    static int[] barSpan(float adjDb, float rangeDb) {
        int p = barPercent(adjDb, rangeDb);
        return new int[] {Math.min(50, p), Math.max(50, p)};
    }

    /** Tick values under the bar: -range, -range/2, 0, +range/2, +range (whole dB). */
    static int[] ticks(float rangeDb) {
        int r = Math.round(rangeDb), h = Math.round(rangeDb / 2f);
        return new int[] {-r, -h, 0, h, r};
    }

    /** Rounds to 0.1 dB for display; -0.04 becomes 0.0, never -0.0. */
    static float tenthDb(float v) {
        return Math.round(v * 10f) / 10f;
    }

    enum Status { OFF, ACTIVE, PROBLEM }

    /** Badge: green ACTIVE only while on with the effect attached and in control. */
    static Status status(boolean enabled, boolean working) {
        return !enabled ? Status.OFF : working ? Status.ACTIVE : Status.PROBLEM;
    }

    enum Meter { LIVE, OFF, NO_MIC, SERVICE }

    /** What the gain row shows: a live reading, or why not (SERVICE: the service's own meter status). */
    static Meter meter(boolean enabled, boolean mic, boolean working, boolean meterOn) {
        if (enabled && mic && working && meterOn) return Meter.LIVE;
        return !enabled ? Meter.OFF : !mic ? Meter.NO_MIC : Meter.SERVICE;
    }

    /** Card index: 0 = Off, 1.. = profile index + 1. */
    static int activeCard(boolean enabled, int preset) {
        return enabled ? preset + 1 : 0;
    }

    enum Action { NONE, DISABLE, ENABLE, PRESET }

    /**
     * What choosing a card sends. Off: enabled=false. Another profile: preset and enabled=true.
     * The active one: nothing. The stored profile while off: enabled=true only, so its trims stay.
     */
    static Action cardAction(int card, boolean enabled, int preset) {
        if (card == 0) return enabled ? Action.DISABLE : Action.NONE;
        if (card - 1 != preset) return Action.PRESET;
        return enabled ? Action.NONE : Action.ENABLE;
    }
}
