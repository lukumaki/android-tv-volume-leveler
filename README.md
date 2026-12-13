# TV Leveler

Version 1.0. Working on the maintainer's TV (one device tested so far).

![TV Leveler main screen on a 1080p TV](docs/screenshots/tv-leveler-cards.png)

TV Leveler is a volume leveler ("night mode") for Android TV. It evens out quiet dialogue and loud scenes for apps that play through Android's normal audio mixer. It attaches Android's `DynamicsProcessing` effect to the global output mix (audio session 0). No root, no network permission, no analytics.

## Download

Get `tv-leveler-1.0.apk` from the [latest release](https://github.com/lukumaki/android-tv-volume-leveler/releases/latest), then install it over adb:

```
adb install tv-leveler-1.0.apk
adb shell pm grant org.lukumaki.tvleveler android.permission.RECORD_AUDIO
adb shell am start -n org.lukumaki.tvleveler/.MainActivity
```

A debug build from source has a different signature: uninstall it first (`adb uninstall org.lukumaki.tvleveler`, which also removes its settings).

## Requirements

- Android TV / Google TV, Android 9 or newer (minSdk 28).
- The TV must output PCM. Dolby passthrough and tunneled audio skip the effect. On the test TV, Digital Audio Out was set to PCM and "Dolby surround output" to Never.
- These are TV settings, not changed by the app. Reverts are listed under "Tuning over adb".

## Tested

Verified on the test TV (Tesla Q55E655GUS, Google TV on Android 14, MediaTek, HDMI ARC to a soundbar):

- The effect attaches to audio session 0 (1 effect, enabled, seen in `dumpsys media.audio_flinger`).
- It runs as a foreground service (`specialUse`).
- Streaming apps are leveled: YouTube and Nova TV (live stream with commercials) heard by ear with this app.
- Auto profile, confirmed by ear on a speech-then-music clip: no noticeable jump or drop when the music starts.
- Night profile: seen in the service log over a commercial break (the loud start was pulled down within about a second).
- The cards screen at 1080p: no cut-off text, focus ring and active-card glow visible.

Not tested:

- The Light and Dialogue profiles with the current leveling rules.
- A full remote walk of every control, the Info dialog, 4K and large font sizes.
- Operator apps such as Magenta TV and Vodafone TV (not installed on the test TV). Some may play tunneled and bypass the effect.
- Other devices (a Xiaomi TV box and a Nova TV box are not yet tested).
- The TV's own speakers with this effect.
- Remote key mapping (see below).
- Effect returns after a reboot or an app update (BOOT_COMPLETED to specialUse foreground service): implemented but not tested on the TV.

## What it cannot level

- Live TV from the built-in tuner. The tuner app plays tunneled and the TV's own audio chain sends it to the outputs without passing Android's mixer. Verified with the soundbar on HDMI ARC (audio topology and by ear); TV-speaker output not tested.
- The TV's own Auto Volume does not work over ARC. It exists only in the speaker and headphone chains (confirmed by ear on the soundbar). For this, the realistic option is a hardware compressor between TV and soundbar.

## Profiles

Fresh-install default: Auto. Numbers are starting values, to be tuned by ear. Limiter: -2 dBFS. The compressor is only a peak catcher; the loudness meter does the leveling. Three identical compressor bands (crossovers 250 Hz and 4 kHz), attack 40 ms, release 400 ms, knee 12 dB for all four. Makeup is used only when the meter is not running, and is kept below the range so this fallback does not push into the limiter. Lift fraction is the share of the gap to the target that auto-level lifts (cuts are always full). When an update changes the profile table (stored-settings version, now 3), stored values are replaced by the new profile values once, keeping the stored profile index clamped to the four. Auto is confirmed by ear and Night checked in the log; Light and Dialogue are not yet heard.

| Profile | For | Range dB | Threshold dB | Ratio | Makeup dB | Lift fraction | Voice | Bass |
|---|---|---|---|---|---|---|---|---|
| Light | Music and clips | 6 | -10 | 2:1 | 3 | 0.5 | 0 | 0 |
| Auto | Films, series, YouTube | 12 | -10 | 2:1 | 5 | 0.5 | 0 | 0 |
| Night | Watching quietly at night, noisy rooms | 20 | -16 | 3:1 | 8 | 0.75 | 0 | 0 |
| Dialogue | Speech first: Auto plus clearer speech | 12 | -10 | 2:1 | 5 | 0.75 | +4 | -4 |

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

## Screen and controls

One dark 16:9 screen, no scrolling, laid out in dp/sp for 960x540 dp (1080p and 4K) with about 48 dp side and 27 dp top and bottom margins. Checked by eye at 1080p; 4K is computed only.

1. **Header:** "TV Leveler", then a status badge with the output and the leveler state, for example "HDMI ARC · Leveling active" (green edge only then), "HDMI ARC · Off" (grey) or "HDMI ARC · Not working: ..." (amber, with the reason). Under it "Profile: Auto", plus the loudness reading while the meter runs. **Info** (top right) opens a dialog with the output lines (what is covered, built-in tuner not covered), the tone trim bands and the board check lines (OK, Check, Unknown; it warns if `local.dialoguemode` or `org.steadyvolume.tv` is installed). Back closes it.
2. **Leveling strength:** five cards, Off, Light, Auto, Night, Dialogue, each with an icon, the name and what it is for. The active card has a teal edge, a teal glow and a check mark. Off sends only `enabled=false`; another profile sends `preset` and `enabled=true`; the active card sends nothing, so Voice/Bass and adb-tuned values stay. Choosing the stored profile while Off sends only `enabled=true`, for the same reason.
3. **Gain reduction / boost** (inside the strength panel): "AGC gain: -2.8 dB" while the meter runs, otherwise why it is off (for example "Level meter off: allow the microphone permission"). One bar with 0 dB in the middle, filling left for a cut and right for a boost, ticks at -range, -range/2, 0, +range/2, +range of the profile (Light 6, Auto 12, Night 20, Dialogue 12 dB). Empty when the meter is not running or leveling is off.
4. **Tone row:** Voice (0 to +10 dB, about 2 to 4 kHz) and Bass (-12 to +6 dB, below 160 Hz), 1 dB steps, default 0. OK enters adjust mode (blue fill, light blue edge, arrows), Left/Right change the value, OK or Back leaves. Each sends only `lift` or `bass_cut`. Optional tone trims; the app is a level-evening leveler, not a dialogue enhancer.
5. **Hint line:** "D-pad ◀▶ Select · OK Confirm · BACK Exit" (in adjust mode: "◀▶ Change · OK or BACK Done").

Focus starts on the active card. Left/Right move along a row and stop at its ends; Up/Down go Info, cards, tone row. Up from the tone row and Down from Info land on the active card. The focused item has a 4 dp white ring and grows 5%, apart from the teal active edge. Back leaves adjust mode first, otherwise closes the app. The screen refreshes once a second while visible.

Long texts: the badge, profile line, gain text and tone labels stay on one line and end in "…"; card descriptions take up to two lines (the longest profile texts need both at font scale 1.0), then end in "…". The vertical budget leaves about 30 dp spare at font scale 1.0 and should still fit at 1.15; at larger font scales the hint line is cut off at the bottom first.

On first start the app asks once for the microphone permission (`RECORD_AUDIO`, for the loudness meter). If it is granted, the meter starts at once; if it is denied, the app does not ask again until it is started anew, and the adb grant above still works.

Remote: the test remote is a Bluetooth "Smart BLE Remote". Its AUDIO button arrives as consumer-control scan code 0x000c00a3 (KEY_UNKNOWN). The vendor key layout is unreadable without root. Reassigning a button needs a mapper app; this is pending.

## Build and install

Needs the Android SDK and JDK 17+. The Gradle wrapper (8.10.2) is included.

```
./gradlew assembleDebug        # APK: app/build/outputs/apk/debug/app-debug.apk
./gradlew testDebugUnitTest
./gradlew lint
adb install -r app/build/outputs/apk/debug/app-debug.apk
adb shell am start -n org.lukumaki.tvleveler/.MainActivity
```

Package `org.lukumaki.tvleveler`, label "TV Leveler", minSdk 28, targetSdk 34. Remove with `adb uninstall org.lukumaki.tvleveler`.

## Tuning over adb

```
adb shell am start-foreground-service -n org.lukumaki.tvleveler/.LevelerService \
  --ei preset 1 --ez enabled true --ef lift 0 --ef bass_cut 0
```

Extras: `preset` (int 0..3, order as in the table), `enabled` (bool), and floats `comp_thr`, `comp_ratio`, `comp_makeup`, `comp_attack`, `comp_release`, `bass_thr_offset`, `lift` (Voice), `bass_cut` (Bass), `lim_thr`, `input_gain`, `lift_fraction`. Values are saved. Values outside these ranges are clamped; NaN and infinite values are ignored (old value kept), and so are values already stored on the device when the app loads them.

| Key | Min | Max |
|---|---|---|
| `comp_thr` | -60 | 0 |
| `comp_ratio` | 1 | 20 |
| `comp_makeup` | 0 | 30 |
| `comp_attack` | 0.1 | 500 |
| `comp_release` | 10 | 5000 |
| `bass_thr_offset` | -12 | 12 |
| `lift` | 0 | 10 |
| `bass_cut` | -12 | 6 |
| `lim_thr` | -20 | 0 |
| `input_gain` | -30 | 10 |
| `lift_fraction` | 0 | 1 |

`input_gain` is an offset: the effect gets `input_gain` plus the auto-level adjustment, clamped to -30..+25 dB.

The app's own profile change sends only `preset` plus Voice/Bass/on-off values. Add `--ez restart true` to rebuild the effect.

Pass float keys with `--ef`. `--ei` also works for whole numbers; an extra of any other type (for example `--es`) is ignored, so it cannot zero a value. Sending `preset` re-applies the whole profile (including attack, release, Voice, Bass and bass threshold offset) before the float extras in the same command. The app's own Voice, Bass and on/off changes do not re-send `preset`, so adb-tuned values survive them.

Reverts:

- App settings: send `--ez enabled false`, or choose another `preset`; `adb shell pm clear org.lukumaki.tvleveler` resets all stored values.
- Digital Audio Out back to Auto (a sounddb write; each write briefly crashed the TV sound service and dropped ARC on the test TV): `adb shell content update --uri content://com.mediatek.tv.agent.sounddb/input_source --bind common:s:Auto --where "_id=5"`
- Surround output back to default: `adb shell settings delete global encoded_surround_output`

## Known limits

- Session-0 effects are deprecated in Android. A firmware update may break them.
- Another app holding the effect conflicts with this one. After 2 failed re-attaches in a row the watchdog waits 60 s instead of 15 s between tries and the status badge says "Not working: Another app holds the audio effect"; it returns to 15 s once the effect has control again.
- On Android 13+ the foreground notification may stay hidden: POST_NOTIFICATIONS is declared but not requested at runtime. The service still runs.
- An update that changes the profile table (stored-settings version) replaces stored values with the new profile values once; adb-tuned values are lost then. Otherwise stored values survive an update.
- The foreground notification says "TV Leveler running" even when leveling is switched off (the service stays up so the effect can be switched back on).
- Profile numbers are starting values, tuned by ear on one TV and soundbar.
- When something loud starts after quiet material, about the first second can play slightly above the target.
- Auto-level needs `RECORD_AUDIO`; without it the app uses the fixed makeup.

## Credits and license

MIT (see NOTICE). The sound engine is adapted from colsonj/dialogue-mode (MIT). The look is inspired by Seigiard/tv-steady-volume (MIT). Prior-art comparison: [docs/prior_art_comparison.md](docs/prior_art_comparison.md).
