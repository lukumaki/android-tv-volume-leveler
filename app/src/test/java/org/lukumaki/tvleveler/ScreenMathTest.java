package org.lukumaki.tvleveler;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class ScreenMathTest {
    @Test
    public void barIsCentredAtZeroAndSpansTheRange() {
        assertEquals(50, ScreenMath.barPercent(0f, 12f));
        assertEquals(100, ScreenMath.barPercent(12f, 12f));
        assertEquals(0, ScreenMath.barPercent(-12f, 12f));
        assertEquals(75, ScreenMath.barPercent(6f, 12f));
        assertEquals(25, ScreenMath.barPercent(-5f, 10f));
    }

    @Test
    public void barClampsOutsideTheRange() {
        assertEquals(100, ScreenMath.barPercent(30f, 12f));
        assertEquals(0, ScreenMath.barPercent(-30f, 12f));
    }

    @Test
    public void barStaysCentredOnBadInput() {
        assertEquals(50, ScreenMath.barPercent(5f, 0f));
        assertEquals(50, ScreenMath.barPercent(5f, -6f));
        assertEquals(50, ScreenMath.barPercent(Float.NaN, 12f));
        assertEquals(50, ScreenMath.barPercent(3f, Float.NaN));
    }

    @Test
    public void wholeDbRoundsWithoutMinusZero() {
        assertEquals(0, ScreenMath.wholeDb(-0.4));
        assertEquals("+0", String.format("%+d", ScreenMath.wholeDb(-0.4)));
        assertEquals(-37, ScreenMath.wholeDb(-37.4));
        assertEquals(-38, ScreenMath.wholeDb(-37.6));
        assertEquals(12, ScreenMath.wholeDb(11.5));
    }

    @Test
    public void onlyFiniteLoudnessIsAReading() {
        assertTrue(ScreenMath.isReading(-37.0));
        assertFalse(ScreenMath.isReading(Double.NaN));
        assertFalse(ScreenMath.isReading(Double.NEGATIVE_INFINITY));
        assertFalse(ScreenMath.isReading(Double.POSITIVE_INFINITY));
    }

    @Test
    public void barSpanFillsFromTheMiddleTowardsTheValue() {
        assertArrayEquals(new int[] {50, 50}, ScreenMath.barSpan(0f, 12f));
        assertArrayEquals(new int[] {0, 50}, ScreenMath.barSpan(-12f, 12f));
        assertArrayEquals(new int[] {50, 75}, ScreenMath.barSpan(6f, 12f));
        assertArrayEquals(new int[] {25, 50}, ScreenMath.barSpan(-5f, 10f));
        assertArrayEquals(new int[] {50, 100}, ScreenMath.barSpan(30f, 12f));
    }

    @Test
    public void barSpanIsEmptyOnBadInput() {
        assertArrayEquals(new int[] {50, 50}, ScreenMath.barSpan(Float.NaN, 12f));
        assertArrayEquals(new int[] {50, 50}, ScreenMath.barSpan(5f, 0f));
        assertArrayEquals(new int[] {50, 50}, ScreenMath.barSpan(5f, Float.NaN));
    }

    @Test
    public void ticksAreRangeHalfZeroHalfRange() {
        assertArrayEquals(new int[] {-6, -3, 0, 3, 6}, ScreenMath.ticks(6f));
        assertArrayEquals(new int[] {-12, -6, 0, 6, 12}, ScreenMath.ticks(12f));
        assertArrayEquals(new int[] {-20, -10, 0, 10, 20}, ScreenMath.ticks(20f));
    }

    @Test
    public void tenthDbRoundsWithoutMinusZero() {
        assertEquals("+0.0", String.format(java.util.Locale.ROOT, "%+.1f", ScreenMath.tenthDb(-0.04f)));
        assertEquals("-2.8", String.format(java.util.Locale.ROOT, "%+.1f", ScreenMath.tenthDb(-2.76f)));
        assertEquals("+1.5", String.format(java.util.Locale.ROOT, "%+.1f", ScreenMath.tenthDb(1.46f)));
    }

    @Test
    public void badgeIsGreenOnlyWhenOnAndWorking() {
        assertEquals(ScreenMath.Status.OFF, ScreenMath.status(false, true));
        assertEquals(ScreenMath.Status.OFF, ScreenMath.status(false, false));
        assertEquals(ScreenMath.Status.ACTIVE, ScreenMath.status(true, true));
        assertEquals(ScreenMath.Status.PROBLEM, ScreenMath.status(true, false));
    }

    @Test
    public void meterIsLiveOnlyWhenEverythingRuns() {
        assertEquals(ScreenMath.Meter.LIVE, ScreenMath.meter(true, true, true, true));
        assertEquals(ScreenMath.Meter.OFF, ScreenMath.meter(false, true, true, true));
        assertEquals(ScreenMath.Meter.NO_MIC, ScreenMath.meter(true, false, true, true));
        assertEquals(ScreenMath.Meter.SERVICE, ScreenMath.meter(true, true, false, true));
        assertEquals(ScreenMath.Meter.SERVICE, ScreenMath.meter(true, true, true, false));
    }

    @Test
    public void activeCardIsOffOrTheProfile() {
        assertEquals(0, ScreenMath.activeCard(false, 2));
        assertEquals(1, ScreenMath.activeCard(true, 0));
        assertEquals(4, ScreenMath.activeCard(true, 3));
    }

    @Test
    public void cardActionsFollowTheSendContract() {
        // Off card: only enabled=false, and nothing when already off.
        assertEquals(ScreenMath.Action.DISABLE, ScreenMath.cardAction(0, true, 1));
        assertEquals(ScreenMath.Action.NONE, ScreenMath.cardAction(0, false, 1));
        // The active profile again: nothing, so trims and adb-tuned values survive.
        assertEquals(ScreenMath.Action.NONE, ScreenMath.cardAction(2, true, 1));
        // Another profile: preset and enabled=true, whether on or off.
        assertEquals(ScreenMath.Action.PRESET, ScreenMath.cardAction(3, true, 1));
        assertEquals(ScreenMath.Action.PRESET, ScreenMath.cardAction(1, false, 1));
        // The stored profile while off: enabled=true only, the stored trims stay.
        assertEquals(ScreenMath.Action.ENABLE, ScreenMath.cardAction(2, false, 1));
    }
}
