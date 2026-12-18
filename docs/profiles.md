# Profiles and auto-level

**Which profile.** Auto for TV, films and series (and the default). Light for music and YouTube. Night for quiet hours. Dialogue for speech first. Only Auto is confirmed by ear on the maintainer's Tesla TV, where it has run since 2026-12-13 (stored `preset` = 1, read from the TV on 2026-12-18); Light has not been heard yet. Light and Auto differ only in range (6 dB against 12 dB) and in the fallback makeup (3 dB against 5 dB, used only when the loudness meter is not running); a loud scene is cut by at most 6 dB in Light, so a sudden loud sound gets through louder.

Fresh-install default: Auto. Numbers are starting values, to be tuned by ear. Limiter: -2 dBFS. The compressor is only a peak catcher; the loudness meter does the leveling. Three identical compressor bands (crossovers 250 Hz and 4 kHz), attack 40 ms, release 400 ms, knee 12 dB for all four. A gentle noise gate (below -60 dBFS plus the current input gain, expander 2:1, a starting value) turns very quiet sound down further in every profile. Makeup is used only when the meter is not running, and is kept below the range so this fallback does not push into the limiter. Lift fraction is the share of the gap to the target that auto-level lifts (cuts are always full). When an update changes the profile table (stored-settings version, now 3), stored values are replaced by the new profile values once, keeping the stored profile index clamped to the four. Auto is confirmed by ear (5 days of daily use on the Tesla TV, and YouTube) and Night checked in the log; Light and Dialogue are not yet heard.

| Profile | For | Range dB | Threshold dB | Ratio | Makeup dB | Lift fraction | Voice | Bass |
|---|---|---|---|---|---|---|---|---|
| Light | Music, YouTube | 6 | -10 | 2:1 | 3 | 0.5 | 0 | 0 |
| Auto | TV, Films, Series | 12 | -10 | 2:1 | 5 | 0.5 | 0 | 0 |
| Night | Quiet night viewing | 20 | -16 | 3:1 | 8 | 0.75 | 0 | 0 |
| Dialogue | Speech first | 12 | -10 | 2:1 | 5 | 0.75 | +4 | -4 |

**For watching TV through a streaming app (YouTube, Nova TV and similar), use Auto.** It is the default, it is the profile confirmed by ear, and it is the one the maintainer's Tesla TV has run since 2026-12-13 (stored `preset` = 1, read from the TV on 2026-12-18). Night is for quiet hours (stronger lift and cut, checked in the log only). Light and Dialogue are not heard yet, so they are not recommended.

Voice and Bass use a 4-band pre-EQ with top edges 160, 2000, 4000 and 20000 Hz: Bass changes only below 160 Hz, Voice only 2 to 4 kHz.

## Auto-level (loudness meter)

The service measures how loud the output mix is and turns the effect's input gain up or down to hold about -20 LUFS, within the profile's range (6, 12, 20 or 12 dB). It reads Android's `Visualizer` on the global mix (session 0) at the maximum rate (about 20 snapshots of 1024 samples per second), K-weights each snapshot (ITU-R BS.1770 filters for 48 kHz) and keeps two readings, updated every 100 ms: momentary (the last 8 snapshots, about 400 ms) and gated (the last 60 snapshots, about 3 s, counting only snapshots no more than 10 LU below the 3 s average, so pauses do not pull it down).

- Cut: when the momentary reading is above the target, the gain goes down by the full difference, at once, with a 0.3 s time constant.
- Lift: otherwise the gain aims at the lift fraction (0.5 or 0.75 by profile) of the gap between the target and the gated reading, never below 0. Raising starts only after that aim has stayed above the current gain for 3 s in a row, then moves with a 4 s time constant. A quiet part of a song is lifted only partly and late, so the song keeps its own dynamics.
- Silence: below -50 LUFS (silence, pauses) the gain stays where it is, so noise is not raised. After 5 s of continuous silence it drifts toward 0 dB with a 4 s time constant, so a loud start after a long silence does not get an old lift. Any reading at -50 LUFS or above restarts the 5 s count.

While the meter runs, the compressor's makeup is 0; without it (no permission, a meter error, or no meter data for 10 s) the gain adjustment is 0 and the makeup is the stored value (see the profile table), the static fallback. The service retries the meter every watchdog tick (15 s).

It needs the `RECORD_AUDIO` permission. The meter only computes a level number; no audio is stored or sent, and the app still has no INTERNET permission. Grant it over adb:

```
adb shell pm grant org.lukumaki.tvleveler android.permission.RECORD_AUDIO
adb shell pm revoke org.lukumaki.tvleveler android.permission.RECORD_AUDIO   # revert
```

While the meter runs, the service logs one line per second under the tag `TVLeveler`: momentary and gated loudness, adjustment, range, lift fraction and applied input gain (`adb logcat -s TVLeveler`).

What it does not do:

- The reading is approximate: 8-bit samples, short snapshots with gaps, a sample rate assumed to be 48 kHz. It is "about" LUFS, not a calibrated meter.
- The Visualizer waveform is a mono downmix, so the reading is about 3 to 6 dB lower than a true stereo BS.1770 loudness; the -20 LUFS target is to be tuned by ear. This is from documentation and analysis, not verified on the TV.
- Built-in tuner audio never reaches the mixer, so it is not measured or leveled.
- Apps that opt out of audio capture may read as silence. The meter then holds the last adjustment for 5 s and then drifts it to 0 dB (it does not fall back to the fixed makeup).
- The meter is assumed to read the mix before this effect's input gain (`MEASURES_BEFORE_GAIN = true` in `LevelerService`). This is indicated on the TV, not proven. If a check shows the meter reads after the gain, set the constant to false: the service then subtracts the applied gain from the reading.

Verified on the test TV (with a throwaway test app, not this app): `new Visualizer(0)` opens with only `RECORD_AUDIO` granted; capture size range 128..1024, maximum capture rate 20 Hz; the waveform is unsigned 8-bit (128 = silence, exactly 128 for digital silence); it followed YouTube over HDMI ARC at about -14 dB RMS with peaks about -6 dB.

Verified on the TV with the previous auto-level loop (before the cut, lift and silence rules above): the meter follows YouTube over HDMI ARC; the adjustment reached +12 dB on quiet speech and about -3 dB on loud music; the reading did not rise with the applied gain (indicated, not proven).

Verified on the TV with the current rules (service log): the full cut, the partial lift, the gain holding through short pauses, and drifting back to 0 dB in long silence.

Not tested on the TV: the fallback, whether the as-played scaling mode changes the levels, and how the reading compares with a real LUFS meter.
