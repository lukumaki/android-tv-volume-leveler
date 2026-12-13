# TV Leveler cards screen (2026-12-13)

Approved by the maintainer ("build it this way, without the Movie and Music modes"), from a template image (dark screen, large strength cards, gain bar, D-pad hint). Replaces the five-tile screen of 2026-12-13-polish-design.md.

One 16:9 screen, no scrolling at 1080p (960x540 dp) and 4K. dp/sp only, safe margins about 48 dp sides / 27 dp top and bottom. Dark near-black background.

1. **Header:** wave icon + "TV Leveler". Under it a green-outlined status badge built only from what the app can read: the output name and the leveler state, e.g. "HDMI ARC · Leveling active" ("Off", or the problem, when not active, not green then). Under it one small line: the meter state / "Profile: Auto". Top right: a small "Info" button.
2. **Strength panel** titled "LEVELING STRENGTH": five equal cards: Off, Light, Auto, Night, Dialogue. Each: simple vector icon (drawn in-app or vector drawable, no downloaded assets), name, short truthful description ("Sound passes through unchanged"; then the PRESET_FOR texts). The active card has a teal glowing border and a check mark (not colour alone). Off = enabled false; choosing a profile = that preset and enabled true. Selecting the already active profile changes nothing.
3. **Gain panel** (inside the strength panel, below the cards): "GAIN REDUCTION / BOOST", right side "AGC gain: -2.8 dB" (or why the meter is off), one horizontal bar with 0 dB in the middle filling left (cut) or right (boost), tick labels for -range, -range/2, 0, +range/2, +range of the active profile (6, 12, 20, 12; Off shows an empty bar).
4. **Tone row:** slim, two controls, Voice (0..+10 dB) and Bass (-12..+6 dB), 1 dB steps; OK enters adjust mode, Left/Right change, OK or Back leaves.
5. **Hint line:** "D-pad ◀▶ Select · OK Confirm · BACK Exit".
**Info button:** opens an in-app overlay or dialog with the output lines and the board check lines; Back closes it.
**Focus:** initial focus on the active card. Left/Right along a row (stops at the ends), Down/Up between header Info, cards, tone row. Focus is always visible: 3-4 dp white border and slight scale, distinct from the teal "active" border.
**Not in scope:** Movie/Music modes, Bypass, anything the app cannot measure (sample rate, speaker layout, sub compensation).
