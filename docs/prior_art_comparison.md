# Prior art: dialogue-mode vs tv-steady-volume

Read 2026-12-12 from shallow clones in scratch. Nothing was run or built.

Both are MIT-licensed. Both attach `DynamicsProcessing` to session 0, run as a foreground service, restart after boot, and request no network permission.

| | dialogue-mode (colsonj) | tv-steady-volume (Seigiard) |
|---|---|---|
| Device testing | Author tested on Google TV Streamer, Android 14 | README says Android 9–14; device not named. ADR mentions an Allwinner Android 11 projector test (capture approach, not the effect) |
| DSP chain | Input gain, pre-EQ, 3-band compressor (<250 Hz, 250 Hz–4 kHz, >4 kHz), linked limiter | One full-band compressor, three presets (Light/Auto/Night), limiter at -2 dB |
| Speech | Voice lift 1–4 kHz and bass cut, both adjustable | Fixed: -4 dB below 160 Hz, +4 dB at 2–4 kHz, on/off |
| Re-attach | Watchdog every 15 s, plus re-attach after audio route changes | Re-attach after the system takes control or disables the effect. No watchdog, no route-change handling |
| Status | One text string | Off / Running / Failed with reason |
| Tests | None in repo | Unit tests (`PresetTest`, `SettingsTest`) and CI |
| Build | Raw SDK tools (`build.sh`), no Gradle | Gradle |
| Soundbar guidance | Written, with settings tables. Not stated as tested | None |
| TV settings | Documents Surround sound **None** and Output **PCM stereo**, and checks them in-app | Not covered |

## Recommendation

**Fork dialogue-mode** as the base.

- It is tuned for the same TV family as yours, and documents the PCM and Surround-sound settings you need.
- Its 3-band compressor and voice lift target the dialogue-versus-explosions problem directly.
- Its route-change re-attach matters on ARC, where switching inputs can drop session-0 effects.

Take from **tv-steady-volume**:
- The Off / Running / Failed-with-reason status model. This is your success criterion.
- Its unit-test approach for the plain logic (presets, settings).

Do not write from scratch. Both repos already handle the hard parts: session-0 attach, re-attach, and keeping the effect alive.

**Alternative:** fork tv-steady-volume if you want the cleaner code and tests. You would then add route-change re-attach yourself.

## Open questions

- Soundbar model. dialogue-mode says Dolby-decoding soundbars (Atmos) lose out when the box sends stereo PCM. Your model decides how much that matters.
- Quickest real-TV check: install the released dialogue-mode APK on your TV before writing any code. This tests the session-0 path on your hardware. It needs your OK to download.

## Licence notes

Forking keeps the MIT licence and copyright notice of the base repo.
