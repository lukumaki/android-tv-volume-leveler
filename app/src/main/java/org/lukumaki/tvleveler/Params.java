package org.lukumaki.tvleveler;

// Adapted from colsonj/dialogue-mode (MIT).

import android.content.Context;
import android.content.SharedPreferences;

/** All tunable DSP parameters, persisted in SharedPreferences. */
final class Params {
    static final String[] PRESET_NAMES = {"Light", "Auto", "Night", "Dialogue"};
    // Same order as PRESET_NAMES: the undertitle shown under each profile.
    static final String[] PRESET_FOR = {
            "Music and clips",
            "Films, series, YouTube",
            "Watching quietly at night, noisy rooms",
            "Speech first: Auto plus clearer speech"};
    // Pre-EQ band top edges (Hz); gains come from eqGains. Bass only below 160 Hz, Voice only 2 to 4 kHz.
    static final float[] EQ_CUTOFFS = {160f, 2000f, 4000f, 20000f};
    static final String[] FLOAT_KEYS = {
            "comp_thr", "comp_ratio", "comp_makeup", "comp_attack", "comp_release",
            "bass_thr_offset", "lift", "bass_cut", "lim_thr", "input_gain", "lift_fraction"};
    // {min, max} per FLOAT_KEYS entry, same order. Values outside are clamped; NaN/infinity are ignored.
    private static final float[][] RANGES = {
            {-60f, 0f}, {1f, 20f}, {0f, 30f}, {0.1f, 500f}, {10f, 5000f},
            {-12f, 12f}, {0f, 10f}, {-12f, 6f}, {-20f, 0f}, {-30f, 10f}, {0f, 1f}};

    private static final int PROFILES_VERSION = 3;

    boolean enabled = true;
    int preset = 1; // fresh install: Auto

    // Compressor, identical on all 3 bands so the leveler does not change the tone.
    float compThr;        // dBFS, level above which gain is reduced
    float compRatio;      // N:1
    float compMakeup;     // dB, gain added back after compression; used only when the meter is not running
    float compAttack = 40f;    // ms
    float compRelease = 400f;  // ms
    float agcRange = 12f;      // dB, auto-level range (quiet raised / loud lowered by up to this)
    float bassThrOffset = 0f;   // bass band threshold offset; 0 = same as other bands; all four profiles use 0

    float lift = 0f;    // dB, optional tone trim about 2-4 kHz, centre about 2.8 kHz (Voice card), UI range 0..+10; profiles set it (0 except Dialogue)
    float bassCut = 0f;   // dB, optional tone trim below 160 Hz (Bass card), UI range -12..+6, 0 = off (flat); profiles set it (0 except Dialogue)
    float limThr = -2f;   // dBFS, final peak limiter
    float inputGain = 0f; // dB
    float liftFraction = 0.5f; // share of the gap to the target that auto-level lifts (cuts are always full)

    /** Profiles from the leveling plan: the compressor is a peak catcher. Starting values, to be tuned by ear. */
    private static final float[][] PROFILES = {
            // thr, ratio, attack, release, agcRange, lift (Voice), bassCut (Bass), bassThrOffset, makeup, liftFraction
            {-10f, 2f, 40f, 400f, 6f, 0f, 0f, 0f, 3f, 0.5f},      // Light
            {-10f, 2f, 40f, 400f, 12f, 0f, 0f, 0f, 5f, 0.5f},     // Auto
            {-16f, 3f, 40f, 400f, 20f, 0f, 0f, 0f, 8f, 0.75f},    // Night
            {-10f, 2f, 40f, 400f, 12f, 4f, -4f, 0f, 5f, 0.75f}};  // Dialogue

    /** Loads a whole profile (clamped to 0..3). Makeup is the no-meter fallback, kept below the range. */
    void applyPreset(int p) {
        p = Math.max(0, Math.min(PROFILES.length - 1, p));
        preset = p;
        float[] r = PROFILES[p];
        compThr = r[0];
        compRatio = r[1];
        compAttack = r[2];
        compRelease = r[3];
        agcRange = r[4];
        lift = r[5];
        bassCut = r[6];
        bassThrOffset = r[7];
        compMakeup = r[8];
        liftFraction = r[9];
    }

    /** Pre-EQ gains per EQ_CUTOFFS band: Bass below 160 Hz, Voice 2 to 4 kHz, nothing elsewhere. */
    static float[] eqGains(Params p) {
        return new float[] {p.bassCut, 0f, p.lift, 0f};
    }

    /** One 1 dB step: snap to whole dB (Math.round, halves round up), add dir, clamp. No wrap. */
    static float stepDb(float v, int dir, float min, float max) {
        return Math.max(min, Math.min(max, Math.round(v) + dir));
    }

    /** Per MBC band (0 bass, 1 mid, 2 high): {attack, release, ratio, threshold, makeup}. Bands are identical unless the bass threshold offset is set (adb tuning). */
    static float[][] mbcBands(Params p) {
        float[][] b = new float[3][];
        for (int i = 0; i < 3; i++) {
            b[i] = new float[] {p.compAttack, p.compRelease, p.compRatio, p.compThr, p.compMakeup};
        }
        b[0][3] += p.bassThrOffset;
        return b;
    }

    /** Clamps v into the key's range; returns old if v is NaN/infinite or the key is unknown. */
    private static float fit(String key, float v, float old) {
        if (Float.isNaN(v) || Float.isInfinite(v)) return old;
        for (int i = 0; i < FLOAT_KEYS.length; i++) {
            if (FLOAT_KEYS[i].equals(key)) return Math.max(RANGES[i][0], Math.min(RANGES[i][1], v));
        }
        return old;
    }

    static Params load(Context c) {
        return load(prefs(c));
    }

    static Params load(SharedPreferences sp) {
        Params p = new Params();
        p.applyPreset(sp.getInt("preset", 1));
        p.enabled = sp.getBoolean("enabled", true);
        if (sp.getInt("profiles_v", 0) != PROFILES_VERSION) {
            // Older profile table: stored values are replaced by the new defaults once; keep only the clamped index.
            p.save(sp);
            return p;
        }
        p.compThr = fit("comp_thr", sp.getFloat("comp_thr", p.compThr), p.compThr);
        p.compRatio = fit("comp_ratio", sp.getFloat("comp_ratio", p.compRatio), p.compRatio);
        p.compMakeup = fit("comp_makeup", sp.getFloat("comp_makeup", p.compMakeup), p.compMakeup);
        p.compAttack = fit("comp_attack", sp.getFloat("comp_attack", p.compAttack), p.compAttack);
        p.compRelease = fit("comp_release", sp.getFloat("comp_release", p.compRelease), p.compRelease);
        p.bassThrOffset = fit("bass_thr_offset", sp.getFloat("bass_thr_offset", p.bassThrOffset), p.bassThrOffset);
        p.lift = fit("lift", sp.getFloat("lift", p.lift), p.lift);
        p.bassCut = fit("bass_cut", sp.getFloat("bass_cut", p.bassCut), p.bassCut);
        p.limThr = fit("lim_thr", sp.getFloat("lim_thr", p.limThr), p.limThr);
        p.inputGain = fit("input_gain", sp.getFloat("input_gain", p.inputGain), p.inputGain);
        p.liftFraction = fit("lift_fraction", sp.getFloat("lift_fraction", p.liftFraction), p.liftFraction);
        return p;
    }

    void save(Context c) {
        save(prefs(c));
    }

    void save(SharedPreferences sp) {
        sp.edit()
                .putBoolean("enabled", enabled)
                .putInt("preset", preset)
                .putInt("profiles_v", PROFILES_VERSION)
                .putFloat("comp_thr", compThr)
                .putFloat("comp_ratio", compRatio)
                .putFloat("comp_makeup", compMakeup)
                .putFloat("comp_attack", compAttack)
                .putFloat("comp_release", compRelease)
                .putFloat("bass_thr_offset", bassThrOffset)
                .putFloat("lift", lift)
                .putFloat("bass_cut", bassCut)
                .putFloat("lim_thr", limThr)
                .putFloat("input_gain", inputGain)
                .putFloat("lift_fraction", liftFraction)
                .apply();
    }

    /** Sets a raw value by its pref key (used for remote tuning over adb). */
    void set(String key, float v) {
        switch (key) {
            case "comp_thr": compThr = fit(key, v, compThr); break;
            case "comp_ratio": compRatio = fit(key, v, compRatio); break;
            case "comp_makeup": compMakeup = fit(key, v, compMakeup); break;
            case "comp_attack": compAttack = fit(key, v, compAttack); break;
            case "comp_release": compRelease = fit(key, v, compRelease); break;
            case "bass_thr_offset": bassThrOffset = fit(key, v, bassThrOffset); break;
            case "lift": lift = fit(key, v, lift); break;
            case "bass_cut": bassCut = fit(key, v, bassCut); break;
            case "lim_thr": limThr = fit(key, v, limThr); break;
            case "input_gain": inputGain = fit(key, v, inputGain); break;
            case "lift_fraction": liftFraction = fit(key, v, liftFraction); break;
        }
    }

    /** Applies adb-style extras: profile first, then on/off, then float keys. Wrongly typed values are ignored. */
    void applyExtras(java.util.Map<String, Object> extras) {
        Object v = extras.get("preset");
        if (v instanceof Number) applyPreset(((Number) v).intValue());
        v = extras.get("enabled");
        if (v instanceof Boolean) enabled = (Boolean) v;
        for (String key : FLOAT_KEYS) {
            v = extras.get(key);
            if (v instanceof Number) set(key, ((Number) v).floatValue());
        }
    }

    @Override
    public String toString() {
        return String.format(java.util.Locale.US,
                "enabled=%b preset=%s thr=%.1f ratio=%.1f makeup=%.1f atk=%.0f rel=%.0f "
                        + "bassThr=%+.1f lift=%.1f bassCut=%.1f lim=%.1f in=%.1f liftFraction=%.2f",
                enabled, PRESET_NAMES[preset], compThr, compRatio, compMakeup, compAttack,
                compRelease, bassThrOffset, lift, bassCut, limThr, inputGain, liftFraction);
    }

    private static SharedPreferences prefs(Context c) {
        return c.getSharedPreferences("dsp", Context.MODE_PRIVATE);
    }
}
