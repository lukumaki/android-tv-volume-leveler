package org.lukumaki.tvleveler;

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
    public void cursorStepsStopAtTheEnds() {
        assertEquals(1, ScreenMath.cursorStep(0, 1, 4));
        assertEquals(3, ScreenMath.cursorStep(3, 1, 4));
        assertEquals(0, ScreenMath.cursorStep(0, -1, 4));
        assertEquals(2, ScreenMath.cursorStep(3, -1, 4));
        assertEquals(1, ScreenMath.cursorStep(1, 1, 2));
    }
}
