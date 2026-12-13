# TV Leveler polish: design (2026-12-13)

**Status:** requested by the maintainer with a template image (a browser-extension popup: stacked wide rows, a segmented control, a toggle, a meter strip). Rulings the controller made where the request was silent are marked **Ruling**. Tasks 1 to 3 (profiles, meter, five-tile screen) are built; the screen is not yet tested on the TV.

## Intent
The same app, tidier to use with a remote, and a leveler that follows loudness (like the Steady Volume browser extension) instead of fixed numbers only. Still no INTERNET permission, no analytics.

## Layout
One screen: a centered column, about 64% of the screen width, of **five wide tiles stacked top to bottom**, 12 dp apart, then a slim status strip under them. The column does not touch the screen edges. Text never overlaps: tile text wraps inside its tile, the column scrolls if a screen is too short. dp/sp only (1080p and 4K).
Look: keep the dark glass look already confirmed on the TV (**Ruling**: the template's cream/orange colours are not copied, ON is green as requested). Focus cursor unchanged: 4 dp white border, about 4% scale, other tiles dimmed to 70%.

1. **Title tile:** "TV Leveler" with a small subtitle, and the ON/OFF switch on the right. ON is green, OFF is grey. Select toggles. Focusable.
2. **Output tile:** the output device name (Output card logic, e.g. "HDMI ARC") plus the two coverage lines. **Not focusable.**
3. **Profile tile:** four chips in one row: Light, Auto, Night, Dialogue. Left/Right moves between chips, Select applies. The selected chip is filled. Under the chips, an undertitle with the selected profile's "for" text.
4. **Tone tile:** two small controls side by side: Voice and Bass. Left/Right moves between them. Select on one enters adjust mode (accent border, visible arrows); Left/Right then change the value, Back or Select leaves. Voice 0..+10 dB, Bass -12..+6 dB, 1 dB steps.
5. **Board check tile:** the existing check lines (text markers, not colour only). Focusable, read-only.
Status strip: "Processing. Loudness -37 LUFS, adjustment +12 dB" with a thin bar (like the template), or "Level meter off: allow the microphone permission" when the meter is not running.
Up/Down moves between tiles (and between the two rows inside a tile if any). Back leaves adjust mode first, otherwise the normal Back.

## Profiles (starting values from the maintainer's tables, to be tuned by ear)
Default profile on a fresh install: **Auto**, enabled.
| Profile | For (undertitle) | Auto-level range (quiet raised up to / loud lowered by up to) | Compressor threshold | Ratio | Voice | Bass |
|---|---|---|---|---|---|---|
| Light | Music and clips | +6 / -6 dB | -16 dB | 2:1 | 0 | 0 |
| Auto | Films, series, YouTube | +12 / -12 dB | -22 dB | 3:1 | 0 | 0 |
| Night | Watching quietly at night, noisy rooms | +20 / -20 dB | -28 dB | 6:1 | 0 | 0 |
| Dialogue | Speech first: Auto plus clearer speech | +12 / -12 dB | -22 dB | 3:1 | +4 | -4 |
**Ruling:** Dialogue = Auto plus the "Clearer speech" values the maintainer gave. Compressor attack 300 ms, release 2000 ms, knee 6 dB for all four (the extension's timings). The earlier profiles Medium, Movie night, Autolevel and Live TV are removed (the maintainer listed four). Existing installs: a stored profile index is clamped; saved values are overridden by the new defaults once (see plan Task 1).
**Clearer speech tone bands:** pre-EQ bands with top edges 160 Hz, 2000 Hz, 4000 Hz, 20000 Hz and gains {Bass, 0, Voice, 0}: Bass changes only below 160 Hz and Voice only 2 to 4 kHz (centre about 2.8 kHz). The old neighbouring-band spill is removed. Dialogue's -4 dB / +4 dB equals the maintainer's "-4 dB below 160 Hz and +4 dB around 2.8 kHz".

## Auto-level (the Visualizer in the background)
- A `Visualizer` on the global mix (session 0), enabled by the service, captures the waveform at the maximum rate (about 20 per second, 1024 samples). Verified on the target TV: opens with only the RECORD_AUDIO permission, follows YouTube over HDMI ARC; the level did not change when the effect was switched off and on (so it reads before the effect; indicated, not proven).
- Loudness estimate: K-weighted mean square (ITU-R BS.1770 style filters) over the last 400 ms, updated every 100 ms, reported as LUFS (approximate: 8-bit samples, discontinuous snapshots; label it approximate in the docs, show it as "about").
- Target -20 LUFS. Adjustment = clamp(target - loudness, -range, +range) where range is the profile's auto-level range. Gain goes down with a time constant of 0.3 s and up with 2 s. Below -50 LUFS the adjustment stays where it is (silence and noise are not raised).
- The adjustment is applied as the effect's input gain (dB), ahead of the compressor. With the meter running the compressor's makeup is 0.
- **Fallback (no permission, Visualizer error, or no signal for 10 s after an error):** adjustment 0 and the compressor's makeup equals the profile's range (6 / 12 / 20 / 12 dB), i.e. the old static behaviour; the status strip says why.
- Needs the RECORD_AUDIO permission: requested at first launch (a normal dialog) and documented for adb: `adb shell pm grant org.lukumaki.tvleveler android.permission.RECORD_AUDIO` (revert `pm revoke`). The README states the new permission and that the app has no INTERNET permission.
- Not covered: built-in tuner audio (never reaches the mixer), apps that opt out of capture may read silence (the app then falls back).

## Open for the maintainer after seeing it
The key behaviour of the chips, the exact look, the target level and the Dialogue numbers.
