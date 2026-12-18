# TV Leveler

[![Release](https://img.shields.io/github/v/release/lukumaki/android-tv-volume-leveler?style=flat)](https://github.com/lukumaki/android-tv-volume-leveler/releases/latest)
[![License: MIT](https://img.shields.io/badge/license-MIT-blue?style=flat)](NOTICE)

**A volume leveler for Android/Google TV or TV Boxes. No root, no network permission, no analytics.** It evens out quiet dialogue and loud scenes so you stop reaching for the remote when an ad or a scene gets loud. It works only for apps that play through Android's normal audio mixer. Live TV and Netflix use internal hardware decoding, so volume leveling cannot be applied to them.

![TV Leveler 1.2 overlay on a 1080p TV](docs/screenshots/tv-leveler-overlay.png)

Version 1.2. Tested on Tesla TV since 2026-12-13, with no reported sudden loud sounds.

## Start here

| You have | Go to |
|---|---|
| **An Android TV or Google TV** (MediaTek, including the tested Tesla model) | [Quick start](#quick-start): one APK, three adb commands. |
| **A TV box** (for example Amlogic) | [Supported devices](#supported-devices): the tested EON box experienced audio distortion. Do not install. |
| **A TV with the built-in tuner, or Netflix** | [What it cannot level](#what-it-cannot-level). |
| **Want to tune it, or know what was tested** | [Tuning over adb](docs/tuning.md), [Tested and known limits](docs/tested.md). |

[How it works](#how-it-works) · [Quick start](#quick-start) · [What you get](#what-you-get) · [Supported devices](#supported-devices) · [What it cannot level](#what-it-cannot-level) · [Questions](#questions-people-ask) · [Restoring](#restoring-your-tv) · [Contributing](#contributing)

## How it works

| Step | What happens |
|---|---|
| **Attach** | One Android `DynamicsProcessing` effect on the global output mix (audio session 0), so it processes every app that uses the mixer. |
| **Measure** | A loudness meter (a `Visualizer` on the same mix) estimates how loud the sound is. It only computes a number; no audio is stored or sent. |
| **Level** | Loud scenes are cut at once, quiet speech is lifted gently and patiently, and a limiter catches peaks. A noise gate turns very quiet sound down further. |

Details: [Profiles and auto-level](docs/profiles.md).

## Quick start

You need adb access to the TV (Developer options, USB or network debugging), and the TV must output PCM: Dolby passthrough and tunneled audio skip the effect. On the tested TV, Digital Audio Out was set to PCM and "Dolby surround output" to Never. Android 9 or newer (minSdk 28).

Get `tv-leveler-1.2.apk` from the [latest release](https://github.com/lukumaki/android-tv-volume-leveler/releases/latest), then:

```
adb install tv-leveler-1.2.apk
adb shell pm grant org.lukumaki.tvleveler android.permission.RECORD_AUDIO
adb shell am start -n org.lukumaki.tvleveler/.MainActivity
```

The release is signed with the same key as 1.0, so it updates a 1.0 install in place. A debug build from source has a different signature: uninstall first (`adb uninstall org.lukumaki.tvleveler`, which also removes its settings). To build from source, see [CONTRIBUTING.md](CONTRIBUTING.md).

## What you get

One panel over the bottom of whatever is playing: five cards (Off, Light, Auto, Night, Dialogue), a status badge, the output route (for example HDMI ARC), the current gain and a gain bar. It closes by itself after 8 seconds. Full description: [Screen and controls](docs/controls.md).

| Profile | For | Range |
|---|---|---|
| **Light** | Music, YouTube | 6 dB |
| **Auto** (default) | TV, Films, Series | 12 dB |
| **Night** | Quiet night viewing | 20 dB |
| **Dialogue** | Speech first | 12 dB |

Auto is the default profile and the one confirmed through testing. Light and Auto differ only in range and fallback makeup. More in [Profiles and auto-level](docs/profiles.md).

## Supported devices

| Device | Status |
|---|---|
| **TV**: Tesla Q55E655GUS, Google TV on Android 14, MediaTek, HDMI ARC to a soundbar | **Works.** This is the currently supported target. |
| **TV box**: EON SDSTB02, Android 11, Amlogic | **Does not work. Do not install.** Sound distorts with any leveler build. See [TV box: EON SDSTB02](#tv-box-eon-sdstb02-amlogic-failed). |
| Other TVs and boxes | Not tested. |

There is one APK and one package. The current build is designed and tuned for the supported TV configuration. No separate TV-box build exists.

### TV box: EON SDSTB02 (Amlogic), failed

- Tested on 2026-12-14. `DynamicsProcessing` on session 0 produces audible distortion on this box in every tested build: multiband, pre-EQ and limiter each on their own, and all stages off. The box produces clean sound without any effect.
- The time-resolution `DynamicsProcessing` variant is refused ("bad parameter value"). Only the frequency-resolution variant attaches.
- The box's own equalizer and AVL attach cleanly but did not lift quiet parts at default settings. System `drc_mode` 0, 1 and 2 changed nothing audible.
- Cause not found; the Amlogic audio effect library is the suspect. Details are in `SESSION_LOG.md` and `docs/eon_sdstb02_map.md`.
- After testing, TV Leveler and all test packages were removed from the box.

## What it cannot level

- **Netflix on the tested TV.** During a movie its audio played on a direct output (PCM stereo, hardware AV sync flag), while the mixer holding the effect was idle and the meter read nothing. PCM output, surround set to Never and the Netflix surround flag at 0 did not change that. This was observed for one title through dumpsys; audible behavior was not independently verified. The app may still show that it is leveling.
- **Live TV from the built-in tuner.** The tuner app uses tunneled playback, and the TV's own audio chain sends it to the outputs without passing through Android's mixer. This was verified with the soundbar on HDMI ARC (audio topology and audible behavior); TV-speaker output has not been tested.
- **The TV's own Auto Volume does not work over ARC.** It is available only in the speaker and headphone chains, not the soundbar output. For this configuration, the realistic option is a hardware compressor between the TV and soundbar.

## Questions people ask

| Question | Answer |
|---|---|
| **Which profile for watching TV?** | Auto. It is the default and the profile confirmed through testing. |
| **Does it send any data?** | No. No INTERNET permission, no analytics. The microphone permission (`RECORD_AUDIO`) is only for the Visualizer that measures loudness; nothing is recorded. |
| **Will a firmware update break it?** | Possibly. Session-0 effects are deprecated in Android. See [known limits](docs/tested.md#known-limits). |
| **What has actually been tested?** | [docs/tested.md](docs/tested.md). Verified-on-TV facts are kept apart from documented-only ones. |
| **How do I make a release?** | [docs/release.md](docs/release.md). |

## Restoring your TV

The app changes no TV setting by itself. To remove it: `adb uninstall org.lukumaki.tvleveler` (this also removes its stored settings). To switch the effect off without uninstalling, choose Off on the panel or send `--ez enabled false`. Reverts for the TV settings changed during testing are in [Tuning over adb](docs/tuning.md#reverts).

## Contributing

Device reports (a TV or box where it works or distorts) help most: open a [device report](../../issues/new/choose). Rules and build steps are in [CONTRIBUTING.md](CONTRIBUTING.md). Security issues: [SECURITY.md](SECURITY.md).

## Credits and license

MIT (see NOTICE). The sound engine is adapted from colsonj/dialogue-mode (MIT). The look is inspired by Seigiard/tv-steady-volume (MIT). Prior-art comparison: [docs/prior_art_comparison.md](docs/prior_art_comparison.md).
