package org.lukumaki.tvleveler;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import org.junit.Test;

public class BoardCheckTest {
    private static BoardCheck.Inputs good() {
        BoardCheck.Inputs in = new BoardCheck.Inputs();
        in.socMaker = "Amlogic";
        in.effectAttached = true;
        in.effectHasControl = true;
        in.surroundMode = 1;
        in.systemSounds = 0;
        in.conflictingPackages = Collections.emptyList();
        return in;
    }

    private static boolean has(List<BoardCheck.Line> l, BoardCheck.Level lv, String sub) {
        for (BoardCheck.Line x : l) {
            if (x.level == lv && x.text.toLowerCase().contains(sub.toLowerCase())) return true;
        }
        return false;
    }

    private static int count(List<BoardCheck.Line> l, BoardCheck.Level lv) {
        int n = 0;
        for (BoardCheck.Line x : l) if (x.level == lv) n++;
        return n;
    }

    @Test
    public void allGoodHasNoWarnOrUnknown() {
        List<BoardCheck.Line> l = BoardCheck.evaluate(good());
        assertEquals(0, count(l, BoardCheck.Level.WARN));
        assertEquals(0, count(l, BoardCheck.Level.UNKNOWN));
    }

    @Test
    public void conflictingPackagesNamed() {
        BoardCheck.Inputs in = good();
        in.conflictingPackages = Arrays.asList("com.a.one", "com.b.two");
        List<BoardCheck.Line> l = BoardCheck.evaluate(in);
        assertTrue(has(l, BoardCheck.Level.WARN, "com.a.one"));
        assertTrue(has(l, BoardCheck.Level.WARN, "com.b.two"));
        assertTrue(has(l, BoardCheck.Level.WARN, "uninstall"));
    }

    @Test
    public void effectStates() {
        BoardCheck.Inputs in = good();
        in.effectAttached = false;
        assertTrue(has(BoardCheck.evaluate(in), BoardCheck.Level.WARN, "not attached"));
        in = good();
        in.effectHasControl = false;
        assertTrue(has(BoardCheck.evaluate(in), BoardCheck.Level.WARN, "control"));
    }

    @Test
    public void surroundModes() {
        BoardCheck.Inputs in = good();
        in.surroundMode = -1;
        assertTrue(has(BoardCheck.evaluate(in), BoardCheck.Level.UNKNOWN, "check manually"));
        in.surroundMode = 0;
        assertTrue(has(BoardCheck.evaluate(in), BoardCheck.Level.WARN, "Never"));
        in.surroundMode = 2;
        assertEquals(1, count(BoardCheck.evaluate(in), BoardCheck.Level.WARN));
        in.surroundMode = 3;
        assertEquals(1, count(BoardCheck.evaluate(in), BoardCheck.Level.WARN));
    }

    @Test
    public void systemSounds() {
        BoardCheck.Inputs in = good();
        in.systemSounds = -1;
        assertEquals(1, count(BoardCheck.evaluate(in), BoardCheck.Level.UNKNOWN));
        in.systemSounds = 1;
        assertTrue(has(BoardCheck.evaluate(in), BoardCheck.Level.WARN, "boosted"));
    }

    @Test
    public void socMaker() {
        BoardCheck.Inputs in = good();
        in.socMaker = null;
        assertEquals(1, count(BoardCheck.evaluate(in), BoardCheck.Level.UNKNOWN));
    }

    @Test
    public void nullConflictingPackagesIsTreatedAsEmpty() {
        BoardCheck.Inputs in = good();
        in.conflictingPackages = null;
        assertEquals(false, has(BoardCheck.evaluate(in), BoardCheck.Level.WARN, "uninstall"));
    }
}
