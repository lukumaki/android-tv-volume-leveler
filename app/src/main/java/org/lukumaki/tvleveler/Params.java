package org.lukumaki.tvleveler;

// Adapted from colsonj/dialogue-mode (MIT).

import android.content.Context;
import android.content.SharedPreferences;

/** All tunable DSP parameters, persisted in SharedPreferences. */
final class Params {
    static final String[] PRESET_NAMES = {"Light", "Medium", "Dialogue", "Movie night", "Autolevel", "Live TV"};
    static final String[] FLOAT_KEYS = {
            "comp_thr", "comp_ratio", "comp_makeup", "comp_attack", "comp_release",
            "bass_thr_offset", "bass_ratio_mult", "lift", "bass_cut", "lim_thr", "input_gain"};

    boolean enabled = true;
    int preset = 1; // fresh install: Medium

    // Compressor, identical on all 3 bands so the leveler does not change the tone.
    float compThr;        // dBFS, level above which gain is reduced
    float compRatio;      // N:1
    float compMakeup;     // dB, gain added back after compression (lifts quiet passages)
    float compAttack = 20f;   // ms
    float compRelease = 250f; // ms
    float bassThrOffset = 0f;   // bass band threshold offset; 0 = same as other bands; profiles set it (Dialogue -3)
    float bassRatioMult = 1.0f; // adb tuning only: bass band ratio multiplier; 1 = same as other bands

    float lift = 0f;    // dB, optional tone trim centred on 1-4 kHz (Voice card), UI range 0..+10; profiles set it (0 except Dialogue)
    float bassCut = 0f;   // dB, optional tone trim below 100 Hz (Bass card), UI range -12..+6, 0 = off (flat); profiles set it (0 except Dialogue)
    float limThr = -2f;   // dBFS, final peak limiter
    float inputGain = 0f; // dB

    /** Use-case profiles: full configs. Starting guesses, to be tuned by ear. */
    private static final float[][] PROFILES = {
            // thr, ratio, makeup, attack, release, lift, bassCut, bassThrOffset
            {-20f, 2f, 5f, 20f, 250f, 0f, 0f, 0f},     // Light
            {-26f, 3f, 8f, 20f, 250f, 0f, 0f, 0f},     // Medium
            {-30f, 3f, 10f, 10f, 200f, 3f, -3f, -3f},  // Dialogue
            {-38f, 6f, 16f, 20f, 300f, 0f, 0f, 0f},    // Movie night
            {-24f, 2f, 6f, 150f, 1500f, 0f, 0f, 0f},   // Autolevel
            {-30f, 4f, 8f, 5f, 400f, 0f, 0f, 0f}};     // Live TV

    /** Loads a whole profile (clamped to 0..5), including the Voice/Bass trims and bass threshold offset. */
    void applyPreset(int p) {
        p = Math.max(0, Math.min(PROFILES.length - 1, p));
        preset = p;
        float[] r = PROFILES[p];
        compThr = r[0];
        compRatio = r[1];
        compMakeup = r[2];
        compAttack = r[3];
        compRelease = r[4];
        lift = r[5];
        bassCut = r[6];
        bassThrOffset = r[7];
    }

    /** One 1 dB step: snap to whole dB (Math.round, halves round up), add dir, clamp. No wrap. */
    static float stepDb(float v, int dir, float min, float max) {
        return Math.max(min, Math.min(max, Math.round(v) + dir));
    }

    /** Per MBC band (0 bass, 1 mid, 2 high): {attack, release, ratio, threshold, makeup}. Bands are identical unless the bass offset/multiplier is set (Dialogue, or adb tuning). */
    static float[][] mbcBands(Params p) {
        float[][] b = new float[3][];
        for (int i = 0; i < 3; i++) {
            b[i] = new float[] {p.compAttack, p.compRelease, p.compRatio, p.compThr, p.compMakeup};
        }
        b[0][2] *= p.bassRatioMult;
        b[0][3] += p.bassThrOffset;
        return b;
    }

    static Params load(Context c) {
        SharedPreferences sp = prefs(c);
        Params p = new Params();
        p.applyPreset(sp.getInt("preset", 1));
        p.enabled = sp.getBoolean("enabled", true);
        p.compThr = sp.getFloat("comp_thr", p.compThr);
        p.compRatio = sp.getFloat("comp_ratio", p.compRatio);
        p.compMakeup = sp.getFloat("comp_makeup", p.compMakeup);
        p.compAttack = sp.getFloat("comp_attack", p.compAttack);
        p.compRelease = sp.getFloat("comp_release", p.compRelease);
        p.bassThrOffset = sp.getFloat("bass_thr_offset", p.bassThrOffset);
        p.bassRatioMult = sp.getFloat("bass_ratio_mult", p.bassRatioMult);
        p.lift = sp.getFloat("lift", p.lift);
        p.bassCut = sp.getFloat("bass_cut", p.bassCut);
        p.limThr = sp.getFloat("lim_thr", p.limThr);
        p.inputGain = sp.getFloat("input_gain", p.inputGain);
        return p;
    }

    void save(Context c) {
        prefs(c).edit()
                .putBoolean("enabled", enabled)
                .putInt("preset", preset)
                .putFloat("comp_thr", compThr)
                .putFloat("comp_ratio", compRatio)
                .putFloat("comp_makeup", compMakeup)
                .putFloat("comp_attack", compAttack)
                .putFloat("comp_release", compRelease)
                .putFloat("bass_thr_offset", bassThrOffset)
                .putFloat("bass_ratio_mult", bassRatioMult)
                .putFloat("lift", lift)
                .putFloat("bass_cut", bassCut)
                .putFloat("lim_thr", limThr)
                .putFloat("input_gain", inputGain)
                .apply();
    }

    /** Sets a raw value by its pref key (used for remote tuning over adb). */
    void set(String key, float v) {
        switch (key) {
            case "comp_thr": compThr = v; break;
            case "comp_ratio": compRatio = v; break;
            case "comp_makeup": compMakeup = v; break;
            case "comp_attack": compAttack = v; break;
            case "comp_release": compRelease = v; break;
            case "bass_thr_offset": bassThrOffset = v; break;
            case "bass_ratio_mult": bassRatioMult = v; break;
            case "lift": lift = v; break;
            case "bass_cut": bassCut = v; break;
            case "lim_thr": limThr = v; break;
            case "input_gain": inputGain = v; break;
        }
    }

    @Override
    public String toString() {
        return String.format(java.util.Locale.US,
                "enabled=%b preset=%s thr=%.1f ratio=%.1f makeup=%.1f atk=%.0f rel=%.0f "
                        + "bassThr=%+.1f bassRatio=x%.1f lift=%.1f bassCut=%.1f lim=%.1f in=%.1f",
                enabled, PRESET_NAMES[preset], compThr, compRatio, compMakeup, compAttack,
                compRelease, bassThrOffset, bassRatioMult, lift, bassCut, limThr, inputGain);
    }

    private static SharedPreferences prefs(Context c) {
        return c.getSharedPreferences("dsp", Context.MODE_PRIVATE);
    }
}
