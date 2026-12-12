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
    public void bandsIdenticalForEveryProfileExceptDialogueBass() {
        Params p = new Params();
        assertBandsIdentical(p); // defaults before any profile
        for (int i = 0; i < Params.PRESET_NAMES.length; i++) {
            p.applyPreset(i);
            float[][] b = Params.mbcBands(p);
            float[] want = {p.compAttack, p.compRelease, p.compRatio, p.compThr, p.compMakeup};
            org.junit.Assert.assertArrayEquals(want, b[1], 0f);
            org.junit.Assert.assertArrayEquals(want, b[2], 0f);
            if (i == 2) {
                float[] bass = want.clone();
                bass[3] -= 3f; // Dialogue: only the bass threshold is 3 dB lower
                org.junit.Assert.assertArrayEquals(bass, b[0], 0f);
            } else {
                org.junit.Assert.assertArrayEquals(want, b[0], 0f);
            }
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
    }

    private static final float[][] TABLE = {
            // thr, ratio, makeup, attack, release, lift, bassCut, bassThrOffset
            {-20f, 2f, 5f, 20f, 250f, 0f, 0f, 0f},
            {-26f, 3f, 8f, 20f, 250f, 0f, 0f, 0f},
            {-30f, 3f, 10f, 10f, 200f, 3f, -3f, -3f},
            {-38f, 6f, 16f, 20f, 300f, 0f, 0f, 0f},
            {-24f, 2f, 6f, 150f, 1500f, 0f, 0f, 0f},
            {-30f, 4f, 8f, 5f, 400f, 0f, 0f, 0f}};

    private static float[] row(Params p) {
        return new float[] {p.compThr, p.compRatio, p.compMakeup, p.compAttack, p.compRelease,
                p.lift, p.bassCut, p.bassThrOffset};
    }

    @Test
    public void everyProfileSetsExactlyTheTable() {
        assertEquals(TABLE.length, Params.PRESET_NAMES.length);
        org.junit.Assert.assertArrayEquals(new String[] {"Light", "Medium", "Dialogue", "Movie night",
                "Autolevel", "Live TV"}, Params.PRESET_NAMES);
        Params p = new Params();
        for (int i = 0; i < TABLE.length; i++) {
            p.applyPreset(i);
            assertEquals(i, p.preset);
            org.junit.Assert.assertArrayEquals(TABLE[i], row(p), 0f);
            assertEquals(-2f, p.limThr, 0f); // limiter untouched
        }
    }

    @Test
    public void onlyDialogueSetsTrims() {
        Params p = new Params();
        for (int i = 0; i < Params.PRESET_NAMES.length; i++) {
            p.lift = 7f; // stale trims from an earlier profile or the UI get replaced
            p.bassCut = -9f;
            p.bassThrOffset = 5f;
            p.applyPreset(i);
            boolean dialogue = i == 2;
            assertEquals(dialogue ? 3f : 0f, p.lift, 0f);
            assertEquals(dialogue ? -3f : 0f, p.bassCut, 0f);
            assertEquals(dialogue ? -3f : 0f, p.bassThrOffset, 0f);
        }
    }

    @Test
    public void everyFloatKeyReachesAField() {
        for (String key : Params.FLOAT_KEYS) {
            Params p = new Params();
            String before = p.toString();
            p.set(key, 1000000f); // clamps to the key's max
            String atMax = p.toString();
            p.set(key, -1000000f); // clamps to the key's min
            org.junit.Assert.assertTrue(key, !before.equals(atMax) || !before.equals(p.toString()));
        }
    }

    @Test
    public void freshInstallDefaultsToMedium() {
        assertEquals(1, new Params().preset);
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
        assertEquals(5, p.preset);
        org.junit.Assert.assertArrayEquals(TABLE[5], row(p), 0f);
        p.applyPreset(-5);
        assertEquals(0, p.preset);
        org.junit.Assert.assertArrayEquals(TABLE[0], row(p), 0f);
    }

    @Test
    public void everyProfileHasAHint() {
        assertEquals(Params.PRESET_NAMES.length, Params.PRESET_HINTS.length);
        for (String h : Params.PRESET_HINTS) org.junit.Assert.assertFalse(h.trim().isEmpty());
    }

    private static float get(Params p, String key) {
        switch (key) {
            case "comp_thr": return p.compThr;
            case "comp_ratio": return p.compRatio;
            case "comp_makeup": return p.compMakeup;
            case "comp_attack": return p.compAttack;
            case "comp_release": return p.compRelease;
            case "bass_thr_offset": return p.bassThrOffset;
            case "lift": return p.lift;
            case "bass_cut": return p.bassCut;
            case "lim_thr": return p.limThr;
            default: return p.inputGain;
        }
    }

    private static final float[][] LIMITS = {
            {-60f, 0f}, {1f, 20f}, {0f, 30f}, {0.1f, 500f}, {10f, 5000f},
            {-12f, 12f}, {0f, 10f}, {-12f, 6f}, {-20f, 0f}, {-30f, 10f}};

    @Test
    public void setClampsToRangeForEveryKey() {
        assertEquals(LIMITS.length, Params.FLOAT_KEYS.length);
        for (int i = 0; i < LIMITS.length; i++) {
            String k = Params.FLOAT_KEYS[i];
            Params p = new Params();
            p.set(k, LIMITS[i][0] - 1000f);
            assertEquals(k, LIMITS[i][0], get(p, k), 0f);
            p.set(k, LIMITS[i][1] + 1000f);
            assertEquals(k, LIMITS[i][1], get(p, k), 0f);
            float mid = (LIMITS[i][0] + LIMITS[i][1]) / 2f;
            p.set(k, mid);
            assertEquals(k, mid, get(p, k), 0f);
        }
    }

    @Test
    public void setIgnoresNanAndInfinity() {
        for (String k : Params.FLOAT_KEYS) {
            Params p = new Params();
            p.set(k, 1f);
            float before = get(p, k);
            p.set(k, Float.NaN);
            p.set(k, Float.POSITIVE_INFINITY);
            p.set(k, Float.NEGATIVE_INFINITY);
            assertEquals(k, before, get(p, k), 0f);
        }
    }

    @Test
    public void everyProfileIsInsideTheRanges() {
        Params p = new Params();
        for (int i = 0; i < Params.PRESET_NAMES.length; i++) {
            p.applyPreset(i);
            for (int k = 0; k < Params.FLOAT_KEYS.length; k++) {
                float v = get(p, Params.FLOAT_KEYS[k]);
                org.junit.Assert.assertTrue(Params.FLOAT_KEYS[k], v >= LIMITS[k][0] && v <= LIMITS[k][1]);
            }
        }
    }

    private static java.util.Map<String, Object> extras(Object... kv) {
        java.util.Map<String, Object> m = new java.util.LinkedHashMap<>();
        for (int i = 0; i < kv.length; i += 2) m.put((String) kv[i], kv[i + 1]);
        return m;
    }

    @Test
    public void extrasApplyPresetBeforeFloats() {
        Params p = new Params();
        p.applyExtras(extras("lift", 7f, "preset", 2)); // map order must not matter
        assertEquals(2, p.preset);
        assertEquals(7f, p.lift, 0f); // Dialogue lift is 3, the extra wins
        assertEquals(-30f, p.compThr, 0f);
    }

    @Test
    public void extrasIgnoreWrongTypes() {
        Params p = new Params();
        p.applyExtras(extras("lift", "5", "bass_cut", Boolean.TRUE, "preset", "3", "enabled", 1));
        assertEquals(0f, p.lift, 0f);
        assertEquals(0f, p.bassCut, 0f);
        assertEquals(1, p.preset);
        assertEquals(true, p.enabled);
    }

    @Test
    public void extrasAcceptAnyNumberAndEnabledFalse() {
        Params p = new Params();
        p.applyExtras(extras("lift", 4, "bass_cut", -2.5d, "enabled", false, "bogus", 9));
        assertEquals(4f, p.lift, 0f);
        assertEquals(-2.5f, p.bassCut, 0f);
        assertEquals(false, p.enabled);
    }
}
