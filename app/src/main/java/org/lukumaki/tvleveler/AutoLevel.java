package org.lukumaki.tvleveler;

/**
 * Auto-level step: full cut, partial and patient lift, drift to 0 after long silence. Pure Java, main thread only.
 *
 * Cut (momentary above target) moves down at once with a 0.3 s time constant. Lift is liftFraction of the gap
 * between target and the gated 3 s loudness; it starts only after desired has stayed above the current value for
 * 3 s, then moves with a 4 s time constant. Below -50 LUFS (or NaN) the value holds; after 5 s of continuous
 * silence it drifts toward 0 dB with a 4 s time constant. Always within +-range.
 */
final class AutoLevel {
    private static final float TAU_DOWN_S = 0.3f;
    private static final float TAU_UP_S = 4f;
    private static final float UP_DELAY_S = 3f;
    private static final float SILENCE_HOLD_S = 5f;
    private static final float TAU_SILENCE_S = 4f;

    private float upWaitS;   // desired has stayed above current this long
    private float silenceS;  // continuous readings below -50 (or NaN) this long

    /** Desired adjustment (dB): full cut from the momentary reading, else a partial lift from the gated one. */
    static float desired(double momentary, double gated, float liftFraction, float rangeDb) {
        float range = Float.isNaN(rangeDb) ? 0f : Math.abs(rangeDb);
        double d;
        if (momentary > LoudnessMeter.TARGET_LUFS) {
            d = LoudnessMeter.TARGET_LUFS - momentary;
        } else {
            double lift = (LoudnessMeter.TARGET_LUFS - gated) * liftFraction;
            d = lift > 0 ? lift : 0; // also 0 when gated is NaN, so NaN never reaches the gain
        }
        return clamp((float) d, range);
    }

    float next(float currentDb, double momentary, double gated, float liftFraction, float rangeDb, float dtSeconds) {
        float range = Float.isNaN(rangeDb) ? 0f : Math.abs(rangeDb);
        float cur = Float.isNaN(currentDb) ? 0f : clamp(currentDb, range);
        if (!(dtSeconds > 0)) return cur; // timers untouched: a zero-dt call only applies a new range
        if (Double.isNaN(momentary) || Double.isInfinite(momentary) || momentary < LoudnessMeter.HOLD_BELOW_LUFS) {
            silenceS += dtSeconds;
            if (silenceS <= SILENCE_HOLD_S) return cur; // short pause: hold, lift timer frozen
            upWaitS = 0f; // after long silence a lift waits again
            return clamp(cur - cur * alpha(dtSeconds, TAU_SILENCE_S), range);
        }
        silenceS = 0f;
        float want = desired(momentary, gated, liftFraction, range);
        if (want < cur) {
            upWaitS = 0f;
            return clamp(cur + (want - cur) * alpha(dtSeconds, TAU_DOWN_S), range);
        }
        if (want == cur) {
            upWaitS = 0f;
            return cur;
        }
        upWaitS += dtSeconds;
        if (upWaitS < UP_DELAY_S) return cur;
        return clamp(cur + (want - cur) * alpha(dtSeconds, TAU_UP_S), range);
    }

    void reset() {
        upWaitS = 0f;
        silenceS = 0f;
    }

    private static float alpha(float dt, float tau) {
        return (float) (1 - Math.exp(-dt / tau));
    }

    private static float clamp(float v, float range) {
        return Math.max(-range, Math.min(range, v));
    }
}
