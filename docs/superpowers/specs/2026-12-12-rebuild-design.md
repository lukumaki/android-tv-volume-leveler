# Rebuild: TV Leveler (design)

Status: approved and implemented on branch `rebuild` (installed on the test TV). Date: 2026-12-12.

## Intent
A non-root, system-wide "night mode" leveler for Android TV that tells the truth about where it works. The first version (an unchanged build of `colsonj/dialogue-mode`) proved the effect reaches streaming apps on a MediaTek board (Tesla Q55E655GUS, Android 14, MT5896) but gave no sign of what it covers, used Google TV Streamer checks that return nothing here, and had a flat grey menu with no visible cursor.

## Goals
- One screen, glass cards, one per section, with an unmistakable cursor.
- Detect the active output route and the state of the effect, and show them in plain words.
- Say clearly when audio is NOT covered (the built-in tuner on this board), instead of showing "ON".
- A volume leveler, not a dialogue enhancer: keep dialogue-mode's engine (3-band compressor, limiter, input gain) but with identical settings on all three bands so the tone stays as mixed. Voice and Bass are optional EQ trims, flat by default. (User direction after the first listen on the TV: music sounded thin with the upstream unequal bands.)
- New repo `lukumaki/android-tv-volume-leveler`, MIT, credits to both upstream authors.

## Non-goals
- Leveling the built-in tuner over ARC/eARC/SPDIF. Verified impossible in software with the soundbar on HDMI ARC; TV-speaker output not tested (see `docs/tv_sound_settings_map.md` 2h, 2i).
- Capturing and replaying audio; root; writing any TV setting (sound database writes crashed the TV sound service).
- Quick panel over video (Seigiard's mic-button panel), release/attack controls, new DSP. Possible later.

## Anti-goals
- Reporting "ON" while the user's source is not being processed.
- Any INTERNET permission, analytics, or TV setting writes.

## Approaches considered
1. Fork dialogue-mode on GitHub: free history and credit, but stays a labelled fork with its raw-SDK build script.
2. **New repo: dialogue-mode engine + Seigiard-style structure and look (chosen by the user).** Clean history, Gradle, tests, CI, ADRs; both licences kept in NOTICE.
3. Start from tv-steady-volume: best look and layout, but a single full-band compressor; the 3-band engine would be ported back.

## The screen (one screen, 2 rows x 3 cards, D-pad navigable)
```
[ Status ]    [ Output ]     [ Profile ]
[ Voice  ]    [ Bass   ]     [ Board check ]
```
- **Status:** big ON/OFF toggle (Select toggles). Line below: "Effect attached, control granted" or the failure text.
- **Output:** active route read from `AudioManager.getDevices(GET_DEVICES_OUTPUTS)` (TV speakers / HDMI ARC / HDMI eARC / SPDIF / Bluetooth / USB). Below it a coverage line: apps through Android's mixer: covered; on a MediaTek board, built-in tuner channels: not covered.
- **Profile:** six use-case leveler profiles; Left/Right in adjust mode steps 0..5 (no wrap); the detail line shows the profile's hint. Each profile is a full config: it also sets the Voice and Bass trims and the bass threshold offset (0 except Dialogue). Limiter stays -2 dBFS. Values are starting guesses, to be tuned by ear (user request, replaces the 4 dialogue-mode presets):
  | # | Profile | thr dB | ratio | makeup dB | attack ms | release ms | Voice | Bass | bass thr offset | hint |
  |---|---|---|---|---|---|---|---|---|---|---|
  | 0 | Light | -20 | 2 | 5 | 20 | 250 | 0 | 0 | 0 | Mild leveling for music |
  | 1 | Medium | -26 | 3 | 8 | 20 | 250 | 0 | 0 | 0 | Everyday leveling |
  | 2 | Dialogue | -30 | 3 | 10 | 10 | 200 | +3 | -3 | -3 | Speech forward, bass trimmed |
  | 3 | Movie night | -38 | 6 | 16 | 20 | 300 | 0 | 0 | 0 | Strongest, quiet late-night viewing |
  | 4 | Autolevel | -24 | 2 | 6 | 150 | 1500 | 0 | 0 | 0 | Slow, evens out songs and autoplay |
  | 5 | Live TV | -30 | 4 | 8 | 5 | 400 | 0 | 0 | 0 | Fast, catches loud ads and jingles |

- **Voice:** optional tone trim centred on 1-4 kHz, 0 to +10 dB in 1 dB steps, default 0 (user request after the first TV look; upstream used 0 to 9 in 1.5).
- **Bass:** optional tone trim below 100 Hz, -12 to +6 dB in 1 dB steps, default 0 = off (user request; upstream cut only, 0 to -12 in 3). Choosing a profile resets Voice and Bass to the profile's values.
- **Board check:** read-only checks that work without the Streamer's Dolby keys: SoC maker, effect library visible, session-0 attach and control, surround mode (public API, Android 12+), system sounds. Items it cannot read say "check manually".
- **Cursor:** focused card gets a 4 dp white border, scales up about 4%, brighter glass; unfocused cards dim. Selected value shown by text and a filled accent, never by colour alone.
- **Glass (my call):** translucent fill, 1 dp light edge, soft top highlight, over a dark blue-teal gradient. No real background blur (not reliable on TV firmware).

## Constraints
- minSdk 28, targetSdk 34, compileSdk 34. The foreground service is declared `specialUse` (FOREGROUND_SERVICE_SPECIAL_USE, POST_NOTIFICATIONS, subtype property). Why: targetSdk 30 failed lint (`ExpiredTargetSdkVersion`), and upstream dialogue-mode uses this same setup and runs on the Android 14 TV. Controller ruling, Task 4 fix round 1.
- No INTERNET permission, no dependencies, small APK.
- Same remote tuning over adb as upstream (extras `enabled`, `input_gain`, ...), so listening tests stay scriptable.
- Boot receiver + foreground service kept (effect returns after reboot).
- Repo hygiene: git identity `lukumaki <235595172+lukumaki@users.noreply.github.com>`; no TV IP addresses, serials or device identifiers in committed files; README lists tested devices, the PCM requirement and known limits, with verified-on-TV separate from documented-only.

## Build and test
- Gradle, JDK 21 here, Android SDK at `~/Android/Sdk` (platform 34, build-tools 35/36).
- Unit tests for presets/params and for the route-to-verdict function (pure function: list of device types + SoC maker -> status text).
- On-TV check, small steps: install the APK (revert: `adb uninstall`), confirm one effect on session 0 with `dumpsys media.audio_flinger`, then ear-check on YouTube. Uninstall the old `local.dialoguemode` app first so two effects do not stack.

## Repo plan (my calls, user can change)
- Name `lukumaki/android-tv-volume-leveler`, created **private**; the user makes it public.
- Existing `docs/` research notes move into the repo only after they are checked for device identifiers.
- First commit only after the user asks.
- Package id `org.lukumaki.tvleveler`, app label "TV Leveler" (builder may rename).

## Left to the builder
Exact colours and spacing, focus animation timing, card sizes for 1080p vs 4K, strings (English; Greek menu text is the TV's, not the app's), icon/banner art.
