# Android TV volume leveler

**Status:** planning. No code yet. Base repo not chosen. See [docs/prior_art_comparison.md](docs/prior_art_comparison.md).

Evens out quiet dialogue and loud scenes for every app on the TV. It attaches Android's `DynamicsProcessing` effect to the global output mix (audio session 0). No root, no network permission, no analytics.

## Requirements

- Android TV with `libdynproc.so` present. Checked on the target TV.
- **The TV must output PCM.** Dolby passthrough and tunneled audio skip the effect.

## Tested on

- Nothing yet. Target: Tesla Q55E655GUS, Google TV Android 14, HDMI ARC to a soundbar.

## Known limits

- Session-0 effects are deprecated in Android. A firmware update may break them.
- Another app holding the effect can conflict with this one.
