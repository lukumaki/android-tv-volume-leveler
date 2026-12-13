package org.lukumaki.tvleveler;

// Adapted from colsonj/dialogue-mode (MIT).

import android.media.audiofx.DynamicsProcessing;
import android.media.audiofx.DynamicsProcessing.Eq;
import android.media.audiofx.DynamicsProcessing.EqBand;
import android.media.audiofx.DynamicsProcessing.Limiter;
import android.media.audiofx.DynamicsProcessing.Mbc;
import android.media.audiofx.DynamicsProcessing.MbcBand;
import android.util.Log;

/**
 * Wraps a DynamicsProcessing effect attached to audio session 0 (the global output mix),
 * so it processes audio from every app.
 *
 * A volume leveler, not a dialogue enhancer: the 3 compressor bands share one setting so the tone stays as mixed.
 * Chain: input gain -> optional tone trims (Bass, Voice; flat by default) -> 3-band compressor -> peak limiter.
 */
final class DspEngine {
    static final String TAG = "TVLeveler";
    private static final int CHANNELS = 2;
    // Band split points; every band gets the same compressor settings (Params.mbcBands).
    private static final float[] MBC_CUTOFFS = {250f, 4000f, 20000f};

    // Total input gain limits: the adb offset (-30..+10) plus the auto-level adjustment (up to +-20).
    static final float MIN_TOTAL_GAIN = -30f;
    static final float MAX_TOTAL_GAIN = 25f;

    /** Input gain sent to the effect: adb offset (Params.inputGain) plus auto-level adjustment, clamped. */
    static float totalInputGain(float offsetDb, float adjustmentDb) {
        return Math.max(MIN_TOTAL_GAIN, Math.min(MAX_TOTAL_GAIN, offsetDb + adjustmentDb));
    }

    private DynamicsProcessing dp;
    private String status = "Not started";
    // Auto-level state, applied on top of Params without changing them. Main thread only.
    private Params last;
    private float adjustmentDb;
    private boolean meterActive;

    /** Sets the auto-level adjustment; a meter on/off change re-applies everything (makeup 0 vs fallback). */
    void setAutoLevel(float adjustment, boolean meterOn) {
        boolean modeChanged = meterOn != meterActive;
        adjustmentDb = adjustment;
        meterActive = meterOn;
        if (dp == null || last == null) return;
        if (modeChanged) {
            apply(last);
            return;
        }
        try {
            dp.setInputGainAllChannelsTo(totalInputGain(last.inputGain, adjustmentDb));
        } catch (Throwable t) {
            Log.e(TAG, "input gain failed", t);
        }
    }

    float appliedInputGain() {
        return totalInputGain(last == null ? 0f : last.inputGain, adjustmentDb);
    }

    String status() {
        return status;
    }

    boolean isAttached() {
        return dp != null;
    }

    boolean hasControl() {
        try {
            return dp != null && dp.hasControl();
        } catch (RuntimeException e) {
            return false;
        }
    }

    /** (Re)creates the effect on the global mix and applies the given parameters. */
    void start(Params p) {
        release();
        try {
            DynamicsProcessing.Config cfg = new DynamicsProcessing.Config.Builder(
                    DynamicsProcessing.VARIANT_FAVOR_FREQUENCY_RESOLUTION, CHANNELS,
                    true, Params.EQ_CUTOFFS.length,
                    true, MBC_CUTOFFS.length,
                    false, 0,
                    true)
                    .setPreferredFrameDuration(10f)
                    .build();
            dp = new DynamicsProcessing(Integer.MAX_VALUE, 0, cfg);
            dp.setControlStatusListener((effect, controlGranted) ->
                    Log.i(TAG, "control status: " + controlGranted));
            apply(p);
            status = "Attached to global output" + (dp.hasControl() ? "" : " (no control!)");
            Log.i(TAG, status + " id=" + dp.getId());
        } catch (Throwable t) {
            dp = null;
            status = "Failed to attach: " + t;
            Log.e(TAG, status, t);
        }
    }

    void apply(Params p) {
        last = p;
        if (dp == null) return;
        try {
            dp.setInputGainAllChannelsTo(totalInputGain(p.inputGain, adjustmentDb));

            Eq eq = new Eq(true, true, Params.EQ_CUTOFFS.length);
            float[] eqGain = Params.eqGains(p);
            for (int i = 0; i < Params.EQ_CUTOFFS.length; i++) {
                eq.setBand(i, new EqBand(true, Params.EQ_CUTOFFS[i], eqGain[i]));
            }
            dp.setPreEqAllChannelsTo(eq);

            Mbc mbc = new Mbc(true, true, MBC_CUTOFFS.length);
            float[][] b = Params.mbcBands(p);
            for (int i = 0; i < MBC_CUTOFFS.length; i++) {
                if (meterActive) b[i][4] = 0f; // the meter's input gain does the lifting; stored makeup is the fallback
                mbc.setBand(i, band(MBC_CUTOFFS[i], b[i][0], b[i][1], b[i][2], b[i][3], b[i][4]));
            }
            dp.setMbcAllChannelsTo(mbc);

            // Linked stereo limiter so the image doesn't wander on one-sided peaks.
            dp.setLimiterAllChannelsTo(new Limiter(true, true, 0, 1f, 60f, 10f, p.limThr, 0f));

            dp.setEnabled(p.enabled);
            Log.i(TAG, "applied " + p);
        } catch (Throwable t) {
            status = "Failed to apply: " + t;
            Log.e(TAG, status, t);
        }
    }

    private static MbcBand band(float cutoff, float attack, float release, float ratio,
                                float threshold, float makeup) {
        return new MbcBand(true, cutoff, attack, release, ratio, threshold,
                12f /* knee */, -90f /* gate off */, 1f /* no expander */, 0f, makeup);
    }

    void release() {
        if (dp != null) {
            try {
                dp.setEnabled(false);
                dp.release();
            } catch (Throwable ignored) {
            }
            dp = null;
        }
    }
}
