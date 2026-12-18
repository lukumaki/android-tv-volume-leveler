# TV Leveler

Version 1.1 (overlay). Used daily on the maintainer's Tesla TV since 2026-12-13 with no reports of sudden loud sounds. The 1.1 APK is on the releases page, signed with the same key as 1.0, so it updates a 1.0 install in place.

![TV Leveler 1.0 main screen on a 1080p TV](docs/screenshots/tv-leveler-cards.png)

TV Leveler is a volume leveler ("night mode") for Android TV. It evens out quiet dialogue and loud scenes for apps that play through Android's normal audio mixer. It attaches Android's `DynamicsProcessing` effect to the global output mix (audio session 0). No root, no network permission, no analytics.

## Supported devices

| Device | Status |
|---|---|
| **TV**: Tesla Q55E655GUS, Google TV on Android 14, MediaTek, HDMI ARC to a soundbar | **Works.** This is the only supported target. |
| **TV box**: EON SDSTB02, Android 11, Amlogic | **Does not work. Do not install.** Sound distorts with any leveler build. See below. |
| Other TVs and boxes | Not tested. |

There is one APK and one package. It is built and tuned for the TV row. No separate TV-box build exists.

### TV box: EON SDSTB02 (Amlogic), failed

- Tried 2026-12-14. `DynamicsProcessing` on session 0 distorts by ear on this box in every build tried: multiband, pre-EQ and limiter each on their own, and all stages off. The box without any effect is clean.
- The time-resolution `DynamicsProcessing` variant is refused ("bad parameter value"). Only the frequency-resolution variant attaches.
- The box's own equalizer and AVL attach cleanly but did not lift quiet parts at default settings. System `drc_mode` 0, 1 and 2 changed nothing audible.
- Cause not found; the Amlogic audio effect library is the suspect. Details are in `SESSION_LOG.md` and `docs/eon_sdstb02_map.md`.
- State left on the box: TV Leveler and all test packages removed.

## Download

Get `tv-leveler-1.1.apk` from the [latest release](https://github.com/lukumaki/android-tv-volume-leveler/releases/latest), then install it over adb:

```
adb install tv-leveler-1.1.apk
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
- Daily use, 2026-12-13 to 2026-12-18 (5 days): 1.1 (code 3) installed, usage stats show 45 launches, the service is running with the effect registered and enabled on session 0. Heard by ear in daily use: no sudden loud sounds.
- Reboot: after a TV reboot the service came back by itself (service age matched the uptime of 13 h on 2026-12-18). On 2026-12-18 18:53 the TV was updated to the current source (1.1, includes the 2026-12-17 fix that releases the effect while off): 72 unit tests passed, install kept the Auto setting, the effect is registered and enabled on session 0 again. Not yet heard by ear after the update.
- Streaming apps are leveled: YouTube and Nova TV (live stream with commercials) heard by ear with this app.
- Auto profile, confirmed by ear on a speech-then-music clip: no noticeable jump or drop when the music starts.
- Night profile: seen in the service log over a commercial break (the loud start was pulled down within about a second).
- The 1.1 overlay at 1080p, over the home screen: no cut-off text, focus on the active card, closes by itself.

Not tested:

- The Light and Dialogue profiles with the current leveling rules.
- The overlay over a playing app (whether YouTube or Nova TV pause), a remote walk of the cards, 4K and large font sizes.
- The noise gate, by ear.
- Operator apps such as Magenta TV and Vodafone TV (not installed on the test TV). Some may play tunneled and bypass the effect.
- Other devices. A Xiaomi TV box and a Nova TV box are not yet tested. The EON box (Amlogic) failed, see Supported devices.
- The TV's own speakers with this effect.
- Remote key mapping (see below).
- Effect returns after an app update. Only the reboot case is verified.

## What it cannot level

- Netflix on the test TV. During a movie its audio played on a direct output (PCM stereo, hardware AV sync flag), the mixer holding the effect was idle and the meter read nothing. PCM output, surround set to Never and the Netflix surround flag at 0 did not change that. One title, read from dumpsys, not checked by ear. The app may still show it is leveling.
- Live TV from the built-in tuner. The tuner app plays tunneled and the TV's own audio chain sends it to the outputs without passing Android's mixer. Verified with the soundbar on HDMI ARC (audio topology and by ear); TV-speaker output not tested.
- The TV's own Auto Volume does not work over ARC. It exists only in the speaker and headphone chains (confirmed by ear on the soundbar). For this, the realistic option is a hardware compressor between TV and soundbar.

## Profiles

Fresh-install default: Auto. Numbers are starting values, to be tuned by ear. Limiter: -2 dBFS. The compressor is only a peak catcher; the loudness meter does the leveling. Three identical compressor bands (crossovers 250 Hz and 4 kHz), attack 40 ms, release 400 ms, knee 12 dB for all four. A gentle noise gate (below -60 dBFS plus the current input gain, expander 2:1, a starting value) turns very quiet sound down further in every profile. Makeup is used only when the meter is not running, and is kept below the range so this fallback does not push into the limiter. Lift fraction is the share of the gap to the target that auto-level lifts (cuts are always full). When an update changes the profile table (stored-settings version, now 3), stored values are replaced by the new profile values once, keeping the stored profile index clamped to the four. Auto is confirmed by ear and Night checked in the log; Light and Dialogue are not yet heard.

| Profile | For | Range dB | Threshold dB | Ratio | Makeup dB | Lift fraction | Voice | Bass |
|---|---|---|---|---|---|---|---|---|
| Light | Music and clips | 6 | -10 | 2:1 | 3 | 0.5 | 0 | 0 |
| Auto | Films, YouTube | 12 | -10 | 2:1 | 5 | 0.5 | 0 | 0 |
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

## Screen and controls

One panel over the bottom of whatever is playing, with the picture slightly dimmed behind it (laid out for 960x540 dp; checked by eye at 1080p, 4K is computed only).

1. **Countdown line:** the panel closes after 8 seconds without a key press, or with Back.
2. **Top row:** "TV Leveler" and a badge ("LEVELING", "OFF", or in amber "Not working: ..." with the reason) on the left. An amber warning appears next to it when something is wrong: surround not set to Never (no stereo PCM), system sounds on, a second leveler installed. On the right: the output (for example "HDMI ARC"), the gain ("gain -2.8 dB", or why the meter is off) and a bar with 0 dB in the middle, spanning the profile's range.
3. **Five cards:** Off, Light, Auto, Night, Dialogue, each with an icon, name and short description. The active card has a check mark and a filled background; focus has a thick blue edge. Off sends only `enabled=false`; another profile sends `preset` and `enabled=true`; the active card sends nothing, so adb-tuned values stay.

Focus starts on the active card; Left/Right move along the row. Voice and Bass have no controls on screen any more: Dialogue carries its own +4 / -4, and `lift` / `bass_cut` can still be set over adb. Trims stored by 1.0 stay until a different profile is chosen.

The panel opens the same way from the app list or from a remote key that launches the app. On first start the app asks once for the microphone permission (`RECORD_AUDIO`, for the loudness meter); the adb grant above also works.

Remote: the test remote is a Bluetooth "Smart BLE Remote". Its AUDIO button arrives as consumer-control scan code 0x000c00a3 (KEY_UNKNOWN). The vendor key layout is unreadable without root. Reassigning a button needs a launcher or mapper that can launch `org.lukumaki.tvleveler` on that key; not yet tested.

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
- Another app holding the effect conflicts with this one. After 2 failed re-attaches in a row the watchdog waits 60 s instead of 15 s between tries and the badge says "Not working: Another app holds the audio effect"; it returns to 15 s once the effect has control again.
- On Android 13+ the foreground notification may stay hidden: POST_NOTIFICATIONS is declared but not requested at runtime. The service still runs.
- An update that changes the profile table (stored-settings version) replaces stored values with the new profile values once; adb-tuned values are lost then. Otherwise stored values survive an update.
- The foreground notification says "TV Leveler running" even when leveling is switched off (the service stays up so the effect can be switched back on).
- Profile numbers are starting values, tuned by ear on one TV and soundbar.
- When something loud starts after quiet material, about the first second can play slightly above the target.
- Auto-level needs `RECORD_AUDIO`; without it the app uses the fixed makeup.

## Credits and license

MIT (see NOTICE). The sound engine is adapted from colsonj/dialogue-mode (MIT). The look is inspired by Seigiard/tv-steady-volume (MIT). Prior-art comparison: [docs/prior_art_comparison.md](docs/prior_art_comparison.md).
