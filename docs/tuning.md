# Tuning over adb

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

## Reverts


- App settings: send `--ez enabled false`, or choose another `preset`; `adb shell pm clear org.lukumaki.tvleveler` resets all stored values.
- Digital Audio Out back to Auto (a sounddb write; each write briefly crashed the TV sound service and dropped ARC on the test TV): `adb shell content update --uri content://com.mediatek.tv.agent.sounddb/input_source --bind common:s:Auto --where "_id=5"`
- Surround output back to default: `adb shell settings delete global encoded_surround_output`
