# EON SDSTB02: audio map

Read-only checks over adb on 2026-12-13 (`settings list`, `dumpsys audio`, `dumpsys media.audio_policy`, `dumpsys media.audio_flinger`, `dumpsys hdmi_control`, `dumpsys display`, `getprop`, and the config files under `/vendor/etc`). Nothing on the box was changed by these checks. The box's address and serial are kept out of this file.

Only the entries marked **verified** were read from the box. Everything else is **inferred** from those reads or from config files, and is marked as such.

## Device

- EON SDSTB02, Amlogic platform `ohm`, 4 cores, ARMv7 (`armeabi-v7a`).
- Android 11 (SDK 30), patch 2025-11-05, kernel 5.4.259. Build `RTT0.211222.001.20251121`, release-keys.
- 1.94 GiB RAM, 1920x1080 display, 50 Hz only.
- Display EDID name `EDLTV`, HDR types 2, 3, 4 (HDR10, HLG, HDR10+ by Android's numbering). **Verified** from `dumpsys display`.

## HDMI and CEC

- Single HDMI-out port (port 0), CEC on, **ARC flag set** in the port info. **Verified.**
- The box is the CEC playback device (type 4). System audio mode is activated in the HDMI state. **Verified.**
- The CEC log at first boot shows the TV or soundbar sending "Set System Audio Mode" and "Give System Audio Mode Status". **Verified.**
- The HDMI sink's audio format list (EDID) was read through the HAL profiles, not decoded byte by byte. **Inferred.**

## Audio output routes

The audio policy (`/vendor/etc/audio_policy_configuration.xml`, the Amlogic HAL) routes these sources to **HDMI Out**:

| Output | Flags | Bypasses the mixer? | Notes |
|---|---|---|---|
| `primary output` | PRIMARY | No | The mixer. Our effect attaches here (session 0). PCM 16-bit, 48 kHz, stereo. **Verified** (output thread `AudioOut_D`, MIXER, device 0x400). |
| `tunnel pcm` | DIRECT, HW_AV_SYNC | **Yes** | Tunneled PCM, like the Netflix path on the Tesla. **Inferred** from the flags. |
| `direct output` | DIRECT | **Yes** | Direct output, no mixer. |
| `compress offload` | DIRECT, COMPRESS_OFFLOAD | **Yes** | Compressed passthrough. Formats: AC3, E-AC3, E-AC3-JOC, DTS, DTS-HD, IEC61937. **Inferred** from the config. |
| `tunnel compress offload` | DIRECT, COMPRESS_OFFLOAD, HW_AV_SYNC | **Yes** | Tunneled compressed passthrough. |
| `mmap_no_irq_out_dynamic` | DIRECT, MMAP | **Yes** | Low-latency MMAP path. |
| `Tuner` (input) | | | Built-in tuner input. Live TV path, as on the Tesla. |

Speaker and headset routes also exist, but the box currently routes to HDMI only.

**Verified** at the time of the dump: the only connected output is `hdmi` (device type 0x400). The mixer output thread is in standby. It holds **0 effect chains**, so no effect is attached right now.

## Formats the HDMI sink accepts (from the HAL profiles)

Dynamic formats, from the sink's EDID. **Inferred** from `dumpsys media.audio_policy` profiles, not decoded from the EDID:

- PCM 16-bit: 48 kHz stereo and 5.1, plus 32–192 kHz stereo.
- MAT 1.0, Dolby TrueHD, AC3, E-AC3, and IEC61937 (carrier for DTS and similar).

So the connected sink advertises Dolby and DTS passthrough. With surround set to Auto, an app that sends compressed audio will bypass the mixer and our effect.

## Decoders (what the box can decode itself)

From `/vendor/etc/media_codecs.xml` and `media_codecs_ext.xml`. **Verified** from the files:

- Audio: AAC, AMR, G.711, ADPCM, Vorbis, ALAC, APE, FLAC, Opus, MP3, MP2 (ffmpeg), and Amlogic hardware decoders for **AC3, E-AC3, DTS, DTS-HD (incl. LBR)**.
- Video: AVC, HEVC, VP9, AV1, MPEG-2/4, VC-1, and others (not audited for this map).

## Sound effects available (library list)

From `dumpsys media.audio_flinger` and `/vendor/etc/audio_effects.xml`. All are **loaded**. **Verified:**

| Library | Effect | Relevance |
|---|---|---|
| `libdynproc.so` | Dynamics Processing (AOSP) | **Our effect.** Attaches to session 0. |
| `libms12v2dapwrapper.so` | Dolby MS12 v2 DAP | Dolby processing. Dolby lib flag is set (`dolby_lib: 1`). Not attached now. |
| `libavl.so` | **Amlogic AVL** (auto volume leveler, by name) | Built-in leveler candidate. Not attached now. **Not tested.** |
| `libdbx.so` | DBX (THAT Corp) | Can include a volume leveler (TruVolume). **Inferred** from the library name; not tested. |
| `libvirtualx.so` | DTS VirtualX | Virtual surround. |
| `libvirtualsurround.so` | Amlogic virtual surround | Virtual surround. |
| `libsrswrapper.so` | SRS TruSurround HD | Virtual surround. |
| `libhpeqwrapper.so` | Amlogic HPEQ | Equalizer. |
| `libtreblebasswrapper.so` | Amlogic TrebleBass | Bass and treble. |
| `libbalance.so` | Amlogic balance | Balance. |
| `libbundlewrapper.so` | AOSP bundle: equalizer, virtualizer, bass boost, volume | Standard. |
| `libldnhncr.so` | Loudness Enhancer | Gain only. |
| `libreverbwrapper.so`, `libdownmix.so`, `libvisualizer.so`, `libaudiopreprocessing.so`, `libeffectproxy.so` | Standard | Not relevant to leveling. |

## Audio settings (verified values)

| Setting | Value | Meaning |
|---|---|---|
| `encoded_surround_output` (global) | `1` on 2026-12-14 (Never) | **Changed since the 2026-12-13 read.** On 2026-12-14 the setting read `1` before any write, so Never was already set. Earlier on 2026-12-13 it read `0` (Auto), per the policy dump (`Force use for encoded surround output: 0`, `FORCE_NONE`). The cause of the change is unknown; this session did not write this setting before 2026-12-14. The 22:51 audio log entries (`FORCE_ENCODED_SURROUND_NEVER`, `MANUAL`) predate it. Earlier message said `0` means "always"; that was wrong. Value 0 is Auto. |
| `encoded_surround_output_enabled_formats` | empty | No formats forced on. |
| `digital_audio_format` | `1` | Digital audio format setting. Meaning not confirmed. |
| `digital_audio_subformat` | empty | No subformat. |
| `db_id_sound_spdif_output_enable` | `0` | S/PDIF out off. |
| `db_id_audio_output_device_hdmi_out_enable` | `0` | Stored HDMI-out flag. The live HDMI path is active regardless. |
| `nrdp_external_surround_sound_enabled` | `0` | Netflix external surround off. |
| `tv_arc_latency` | `-40` | ARC latency setting, in ms. |
| `hdmi_control_one_touch_play_enabled` | `1` | CEC one-touch play on. |
| `audio_safe_volume_state` | `3` | Safe-volume state. |
| `volume_music` | 5 (of 25) | Music stream volume on the default device. |
| `volume_music_hdmi` | 22 (of 25) | Music stream volume on HDMI, the active device. |
| `volume_system` | 7 (of 7) | System volume. |
| `volume_music_headphone` / `headset` | 10 | Not in use. |

Voice and media settings for this box are not in the global or system tables. The Dolby and DTS settings shown in the TV menu were not checked (the box menu was not opened).

## HAL parameters seen in the log (Amlogic)

Last values set, from the `KVP received` lines. **Verified** as logged. Not verified as currently active:

- `hdmi_format`: `5` now. Set to `0` at 22:51:28 during a test and back to `5` at 22:51:33. **Meaning of 0 and 5 not confirmed.**
- `hal_param_spdif_output_enable`: last set `0` at 22:51:01 (was `1` at first boot). So **S/PDIF out is currently off**.
- `hal_param_hdmi_output_enable`: set `true` at 22:50:46, then `false` at 22:50:47.
- `hal_param_force_ddp`: `0`. Dolby Digital Plus forcing off.
- `diaglogue_enhancement` (the HAL's spelling): `0`. Dialogue enhancement off.
- `hal_param_out_dev_delay_time_ms`: `196608` (a large value; the unit or meaning is not confirmed).
- `associate_audio_mixing_enable`: `0`.
- `dolby_lib`: `1`, `build ms12 version: 2`, `ms12 main volume: 0.0`.

**Who changed these at 22:50–22:51 on 2026-12-13:** the log shows the changes but not the source. They came before this session's checks. I did not make them.

## Other checks run

- `dumpsys audio`: audio focus holder is the box's TV app (`com.ug.eon.android.tv`). Safe-volume state is active.
- `pm list features`: 52 features listed (not reviewed in detail).
- Build fingerprint date: 2025-11-21.

## Not checked yet

- **HDMI EDID raw blob: not readable.** `/sys/class/drm/card0-HDMI-A-1/edid` returns "Permission denied" to the adb shell user. Reading it would need root, which is not used here. The audio policy's format list (above) is the HAL's parsed copy.
- **Sink identity (verified):** the display reports itself as `EDLTV` (manufacturer EDL, from `dumpsys display`). So the box's HDMI goes to a TV, not straight to a soundbar. Whether a soundbar sits behind that TV over ARC is not confirmed.
- **Read the box's sound menu** (Dolby, DTS, output format, surround) to confirm what each stored value means in the UI.
- **Test the Netflix path: blocked.** Netflix is not installed on this box (`pm list packages` shows no Netflix package). Installing it needs the user's account, which is theirs to set up. Alternative: YouTube (`com.google.android.youtube.tv`) is installed and goes through the mixer on the Tesla, so it can show the mixer path but not a bypass.
- **Test the AVL and DBX effects** as built-in levelers, by ear and by meter.
- **Confirm the `encoded_surround_output` mapping** on the box's menu.
- The HAL `setParameters` keys that change the outputs. Writing any of them needs a test and a revert first.

## YouTube routing check (2026-12-13, verified)

Done with the leveler already running as a service (pid 4840), YouTube already running in the background, and the launcher in front.

- **Leveler effects on the mixer:** the mixer chain holds 2 effects for session 0. Effect 19 is a Visualizer (the leveler's meter, client pid 4840). Effect 27 is Dynamics Processing, enabled. **Verified.**
- **YouTube track:** a YouTube AudioTrack (USAGE_MEDIA, CONTENT_TYPE_MOVIE) sits on the **MIXER** thread (`AudioOut_D`), not on a DIRECT or OFFLOAD thread. **Verified.**
- **Audio flowing:** the mixer's write count rose from 11608 to 11724 in about 3 seconds, with the last write under 70 ms earlier. So the mixer was writing to HDMI with YouTube audio on it. **Verified.** The mixer had been on standby before the test.
- **Video:** the YouTube screen stayed white in guest mode. Only the audio path was checked.
- **Not checked:** the leveler's gain on this audio, by ear or by meter. The mixer's signal history was stale in the dump, so I did not use it.
- **Revert:** playback paused (`KEYCODE_MEDIA_PAUSE`), home pressed (`KEYCODE_HOME`). Focus back on the launcher. Leveler still running. YouTube left running in the background, as before.
- **Also seen:** a separate audio player from the launcher app (`com.ug.eon.android.tv`) started during the check. Not ours.

## What this means for the leveler

- The leveler works on `primary output` → HDMI, which is the mixer. That path is what `dumpsys` showed the box using.
- Any app that plays through `tunnel pcm`, `direct output`, or a compressed offload route skips the mixer and the leveler. With surround on Auto, apps that send Dolby or DTS will do so, if the sink accepts it.
- If the box's own AVL or DBX leveler works, it may be a simpler path than ours on this box. It needs a test before any decision.
