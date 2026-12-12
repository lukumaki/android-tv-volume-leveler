package org.lukumaki.tvleveler;

import java.util.ArrayList;
import java.util.List;

/** Pure: turns system facts into plain checklist lines. */
final class BoardCheck {
    enum Level { OK, WARN, UNKNOWN }

    static final class Line {
        final Level level;
        final String text;

        Line(Level level, String text) {
            this.level = level;
            this.text = text;
        }
    }

    static final class Inputs {
        String socMaker;
        boolean effectAttached;
        boolean effectHasControl;
        int surroundMode = -1;   // AudioManager surround mode, -1 unknown
        int systemSounds = -1;   // Settings.System sound effects, -1 unknown
        List<String> conflictingPackages = new ArrayList<>();
    }

    static List<Line> evaluate(Inputs in) {
        List<Line> l = new ArrayList<>();
        if (in.conflictingPackages != null) for (String pkg : in.conflictingPackages) {
            l.add(new Line(Level.WARN, pkg + " is installed. Uninstall it: two effects would stack."));
        }
        if (!in.effectAttached) {
            l.add(new Line(Level.WARN, "Effect is not attached to the audio output."));
        } else if (!in.effectHasControl) {
            l.add(new Line(Level.WARN, "Effect lost control: another app took the audio effect."));
        } else {
            l.add(new Line(Level.OK, "Effect is attached and in control."));
        }
        switch (in.surroundMode) {
            case 1: l.add(new Line(Level.OK, "Surround is set to Never.")); break;
            case 0: l.add(new Line(Level.WARN, "Surround is Auto. Set it to Never so the soundbar gets stereo PCM.")); break;
            case 2:
            case 3: l.add(new Line(Level.WARN, "Surround is forced on. Set it to Never so the soundbar gets stereo PCM.")); break;
            default: l.add(new Line(Level.UNKNOWN, "Surround mode unknown: check manually.")); break;
        }
        switch (in.systemSounds) {
            case 0: l.add(new Line(Level.OK, "System sounds are off.")); break;
            case 1: l.add(new Line(Level.WARN, "System sounds are on: menu clicks get boosted.")); break;
            default: l.add(new Line(Level.UNKNOWN, "System sounds setting unknown: check manually.")); break;
        }
        if (in.socMaker == null) {
            l.add(new Line(Level.UNKNOWN, "Chip maker unknown."));
        } else {
            l.add(new Line(Level.OK, "Chip maker: " + in.socMaker + "."));
        }
        return l;
    }
}
