# TV sound settings map

Read 2026-12-12 over adb from a Tesla Smart TV (MediaTek MT5896, Android 14). The TV address is kept out of this file on purpose.

**Verified** means read from the TV. **Written** means changed by us and read back. Anything else is unverified.

## 1. Readable and writable: TV sound database

Access: `adb shell content query --uri content://com.mediatek.tv.agent.sounddb/<table>`
Write: `adb shell content update --uri content://com.mediatek.tv.agent.sounddb/<table> --bind <column>:s:<value> --where "_id=<id>"`

### Table `input_source` (one row per setting)

| _id | Item | Value now | Notes |
|---|---|---|---|
| 1 | AQ_SoundStyle | Standard (per input: dtv, hdmi1–4, mm, etc.) | Selected style. Menu shows it as "Basic" (Βασικό). Stadium is the Sports column |
| 2 | AQ_Speakers | On | TV speaker switch |
| 3 | AQ_SPK_Delay | 0 | Speaker delay, ms |
| 4 | AQ_EARC | Auto | eARC mode |
| 5 | AQ_DigitalOut | **PCM** (was Auto) | Written. Digital output format. Options seen in the agent code: Auto, Bypass, Dolby Digital, Dolby Digital Plus, Dolby MAT, PCM. The menu row still read "Automatic", so it doesn't yet show this value |
| 6 | AQ_SPDIF_Delay | 0 per input | Delay |
| 7 | bt_latency | 280 | Bluetooth latency |
| 8 | AQ_Output_Device | Auto | Output device selection |
| 9 | AQ_AVC | Off | Auto volume control (AVC) |
| 10 | AQ_DownmixMode | Stereo | Downmix mode |
| 11 | AQ_DtsDrc | Off | DTS dynamic range control |
| 12 | AQ_SEP_SonicEmotion | Off | Sound enhancement |
| 13 | AQ_SEP_DialogEnhancer | Off | Dialogue enhancement (menu: "Inactive") |
| 14 | AQ_SEP_BassEnhancer | Off | |
| 15 | AQ_SEP_3DSound | Off | |
| 16 | AQ_DolbyDap | Off | Dolby audio processing |
| 17 | AQ_DolbySoundMode | Standard per input | |
| 18 | AQ_DolbyVolumeLevler | Off per input | Dolby volume leveller |
| 19 | AQ_DolbyDialogEnhancer | 0 | Dolby dialogue enhancer |
| 20 | AQ_DolbyDialogEnhancer_atsc3 | 0 | ATSC 3.0 variant |
| 21 | AQ_DolbySurround | Off per input | |
| 22 | AQ_DolbyAtmos | Off per input | |
| 23–25 | AQ_DTSSS2Enable / Surround / TruVolume | Off | DTS Surround Sound 2 |
| 26 | Source | dtv | Current input |
| 27–28 | AQ_AdSpeakerEnable / AdHeadphoneEnable | On | Audio description |
| 29 | AQ_AdVolume | 100 | |
| 30 | AQ_PanFadeEnable | On | |
| 31 | MS12_FaderControl | Equal | Dolby MS12 fader |
| 32 | AC4_DialogEnhancerGain | Off | |
| 33 | Accessibility_AudioType | 0 | |
| 34 | AQ_DolbyAtmosPopMsgSwitch | On | |
| 35 | AQ_KaraokeMode | Off | |
| 36–38 | AQ_VocalVolume / BtMicVolume / UsbMicVolume | 0 | |
| 39 | AQ_UsbMicSoundEffects | 10 | |

### Table `sound_style` (one row per setting, one column per style)

Columns: User, Standard, Vivid, Sports (menu "Stadium"), Movie, Music, News, Auto.

| _id | Item | User | Standard | Vivid | Sports | Movie | Music | News | Auto |
|---|---|---|---|---|---|---|---|---|---|
| 1 | AQ_Balance | 0 | 0 | 0 | 0 | 0 | 0 | 0 | 0 |
| 2 | AQ_Bass | 50 | 50 | 60 | 70 | 50 | 50 | 50 | 50 |
| 3 | AQ_Treble | 50 | 50 | 60 | 50 | 55 | 60 | 60 | 50 |
| 4 | AQ_SurroundSound | Off | Off | Off | Off | Off | Off | Off | Off |
| 5 | AQ_Equalizer125Hz | 0 | 0 | 10 | 5 | 15 | 20 | 0 | 0 |
| 6 | AQ_Equalizer250Hz | 0 | 0 | 0 | 0 | 0 | 10 | -5 | 0 |
| 7 | AQ_Equalizer500Hz | -15 | -15 | 5 | 0 | -10 | -20 | 0 | 0 |
| 8 | AQ_Equalizer1KHz | 0 | 0 | 0 | 0 | 0 | 0 | 0 | 0 |
| 9 | AQ_Equalizer2KHz | 0 | 0 | 5 | 8 | 10 | 25 | 0 | 0 |
| 10 | AQ_Equalizer4KHz | 0 | 0 | 20 | 25 | 0 | 30 | 40 | 0 |
| 11 | AQ_Equalizer8KHz | 0 | 0 | 20 | 0 | 40 | 30 | 40 | 0 |
| 12 | AQ_DbxTechnology | Off | Off | Off | Off | Off | Off | Off | Off |
| 13 | AQ_DbxSonics_v2 | Standard | Standard | Standard | Standard | Standard | Standard | Standard | Standard |
| 14 | AQ_DbxSonics | On | On | On | On | On | On | On | On |
| 15 | **AQ_DbxVolume** | Normal | **Off** (was Normal) | Night | Off | Off | Off | Normal | Normal |
| 16 | AQ_DbxSurround | Off | Off | Off | On | On | Off | Off | Off |
| 17–24 | AQ_DTS VirtualX / TBHDX / Limiter / TruSurroundX / TruVolumeHD / Dialog / Definition / Height | Off | Off | Off | Off | Off | Off | Off | Off |

**Written:** `AQ_DbxVolume` for the Standard style, Normal → Off. Revert: `--bind Standard:s:Normal --where "_id=15"`.

**Likely relevant to this test:** `AQ_DbxVolume` is a TV-side leveller (its meaning is inferred from the name, not confirmed). `AQ_DbxSurround` is on for Sports and Movie. The EQ rows change per style. The Sports-to-Stadium mapping is inferred from the names, not confirmed.

### Table `query_default_value`

Reading it returns a NullPointerException, so it's unreadable over adb for now.

### Levellers and dialogue: menu name to key

Menu names come from the TV's settings app (`TvSettingsVendor.apk`). The key matches are inferred from the names, and the mapping is not confirmed on screen.

| Menu name | Likely key | Current value | Notes |
|---|---|---|---|
| Auto volume control | `input_source` `AQ_AVC` | **On** (was Off, changed by user in Basic settings, confirmed in DB 12-12) | This is the "auto leveler". Stored in the "common" column, so it applies across inputs. Which output it processes, and where it sits in the chain, is not confirmed. With the soundbar (eARC) as output, the row is editable, not greyed out (user check, 12-12). That makes eARC a possible scope, but it doesn't prove the setting changes the sound. It may stack with our app if both are on |
| Volume leveller | `input_source` `AQ_DolbyVolumeLevler` (Dolby) | Off per input | Greyed out on eARC. Another candidate is `sound_style` `AQ_DbxVolume`, which is Off for Standard after our change |
| Dialogue enhancer | `input_source` `AQ_DolbyDialogEnhancer` / `AQ_SEP_DialogEnhancer` | 0 / Off | Menu shows "Inactive" |
| Dialog clarity | Unknown. Maybe `AC4_DialogEnhancerGain` or `AQ_DolbyDialogEnhancer_atsc3` | Off / 0 | Unconfirmed |

## 2. Android-level audio settings (`settings get/put`)

| Namespace | Key | Value | Notes |
|---|---|---|---|
| global | `encoded_surround_output` | **1 (Never)**, was absent | Written. Constants: AUTO=0, NEVER=1, ALWAYS=2, MANUAL=3. Absent means Automatic. Revert: `settings delete global encoded_surround_output` |
| global | `encoded_surround_output_enabled_formats` | absent | |
| global | `nrdp_external_surround_sound_enabled` | **1**, was 0 | Netflix-facing flag. The README warns this lets apps send Dolby. Not yet reverted |
| global | `dolby_audio_output_format` | absent | Google TV Streamer key, not present here |
| global | `dolby_audio_volume_leveler_enable` | absent | Same |
| global | `dolby_audio_dialogue_enhancer_enable` | absent | Same |
| global | `nrdp_audio_platform_capabilities` | JSON | Reports PCM, DD+, Atmos capability. Atmos is "enabled: false" |
| system | `volume_music_hdmi_arc` / `_earc` | 34 | Volume per output |
| system | `volume_music_speaker` | 9 | |
| system | `AudioService_DeviceVolumeBehavior_hdmi_arc` / `_earc` | 1 | |
| system | `sound_effects_enabled` | 0 | UI sounds off |
| global | `audio_safe_volume_state` | 3 | |

## 2b. Soundbar identity over HDMI-CEC (read-only)

- Read with `adb shell dumpsys hdmi_control`.
- Audio system at logical address 0x05 reports OSD name `PSD400BT-B`, device type 5 (audio system), vendor ID 0x525352 (decodes to "RSR"; not mapped to a brand yet).
- The OSD name is self-reported by the soundbar. Confirm the model on its label or in its own menu before relying on it.
- `query_sad_dd` = 1 and `query_sad_lpcm` = 0 are the TV's own query settings, not a confirmed capability list.
- Model per the PEAQ datasheet (gzhls.at PDF, checked 12-12): PEAQ PSD400BT-B 2.1 sounddeck, 2 x 15 W + 30 W RMS, HDMI IN/OUT port, optical in, aux in, VFD display, Bluetooth/NFC, EQ modes, remote. The datasheet does not state ARC/eARC support or the decodable formats.
- Pasted retailer/review claims not in the datasheet, and not verified: "virtual surround", "no Dolby Atmos or DTS support", and the mid-2010s date.
- User report (memory, not verified on this TV): on optical, with the TV output on Auto rather than PCM, sometimes no sound came out of the sounddeck. That fits a sounddeck that can't decode the Dolby stream the TV sends in Auto mode.
- The datasheet lists three EQ presets: TV, Music, Movie.
- Implication to test: the sounddeck's own EQ mode is applied after the TV. It could mask or replace TV-side changes. Its setting has to be checked on the device itself, since it can't be changed over adb.

## 2d. Soundbar on vs off: what changes (snapshot diff, 12-12)

Snapshots: `tv_snapshot.sh` in scratch, run with the soundbar on, then off. The TV sound database rows did not change between them.

- **Active sink:** HDMI ARC (port 62) with the soundbar on, Speaker (port 1) with it off.
- **Available outputs:** 2 with the soundbar on (Speaker and HDMI ARC), 1 with it off (Speaker only).
- **HDMI system audio force-use:** 12 (enforced) on, 0 off. This is what sends remote volume to the soundbar over CEC.
- **Session-0 effect:** re-created when the output changed (ID 123 became 131), and attached and enabled both times.
- **Unchanged:** the surround force-use value, and the active communication device (Speaker in both states).

Reading: the switch is purely routing. The TV doesn't rewrite its own sound settings when the soundbar turns on or off.

## 2e. Live TV vs YouTube: sound table and routing diff (12-12, verified by dumpsys and content query)

Snapshots in scratch: `snap_soundbar_on.txt` (live TV, soundbar on, auto volume On) and `snap_youtube_on.txt` (YouTube, soundbar on, auto volume Off).

- **Changed in input_source:** `AQ_AVC` On→Off (our write, section 2 above), and `Source` dtv→mm (the input, not a setting).
- **Unchanged in input_source:** every other row, including `AQ_SoundStyle` (Standard on both inputs), `AQ_DolbyVolumeLevler` (Off), and the output and eARC rows.
- **Routing changed (verified):** live TV goes through a DIRECT + HW_AV_SYNC output (I/O handle 3013, port 855) to HDMI ARC. This output skips the audio mixer. YouTube goes through the primary output (I/O handle 13, the mixer) to HDMI ARC. This is the first direct evidence for why the session-0 effect reached YouTube and not live TV.
- **sound_style table:** first read in this snapshot, so there is no live-TV baseline to diff against. The Standard column has `AQ_DbxVolume` Off, `AQ_DbxSurround` Off, Bass 50, Treble 50.
- **Resolved, label mapping (user report, 12-12):** the style was "Stadium" (Greek "Στάδιο", seen in the saved sound-menu dumps) before the settings reset. After the reset it reads "Basic" (Greek "Βασικό"). The database holds `AQ_SoundStyle` = Standard, so the menu label "Basic" maps to the Standard column. Inferred, not checked on screen: "Stadium" maps to the Sports column.
- **What the reset changed (inferred from the mapping):** the style moved from Sports to Standard. In Standard, Bass is 50 (Sports: 70), `AQ_DbxSurround` is Off (Sports: On), and `AQ_DbxVolume` is Off in both.
- **Open:** the table shows Standard for every input, including mm. So the reset appears to have set the style for all inputs, not just live TV. No before-reset reading exists to confirm that.

## 2f. Which sound rows are per input and which are global (12-12, full table read)

- The `input_source` table has 39 rows. Most have one value in the `common` column, which applies to every input.
- Only 6 rows carry values per input: `AQ_SoundStyle`, `AQ_SPDIF_Delay`, `AQ_DolbySoundMode`, `AQ_DolbyVolumeLevler`, `AQ_DolbySurround`, `AQ_DolbyAtmos`.
- At this reading, every per-input value is identical across dtv and mm (Standard, 0, Off). So the current values show no per-input difference.
- `AQ_AVC` is a global row (`common` only). The Off write therefore applies to live TV too, not just YouTube.
- Not established: whether the live-TV reset changed any per-input value. Current values can't show that without a before/after reading on the same input.
- The cleanyourtv notes (`~/workspace/01_active/cleanyourtv`) hold Tesla device notes and mention MediaTek TV packages. They do not document per-source sound settings or the Options key behaviour during playback.

## 2g. Live TV audio route: captured now, and the plan to find the processing (12-12)

Captured with live TV as the source (read-only):
- Live TV audio comes from the TV's own apps: `com.mediatek.tv.oneworld.tvcenter` (uid 10103) and `com.mediatek.tv.agent` (uid 10102).
- It goes to a DIRECT + HW_AV_SYNC output (I/O handle changes each session; 3685 this time), then HDMI ARC. This output skips the mixer.
- The mixer (I/O 13) carries one stream from uid 1000 (system), not the tuner.
- Nova TV (uid 10137) uses the mixer, which is why the effect works there.

Plan, in order (read-only unless marked):
1. **Audio policy config.** Read the vendor audio policy XML on the TV (`/vendor/etc/audio_policy_configuration*.xml`) for the direct HW_AV_SYNC profile. Pull to scratch with adb. Goal: confirm the output's name, format and any tuner-only device. Read-only.
2. **Vendor sound libraries.** Search the vendor sound libraries and the TV agent APK for processing parameter names (AVC, DRC/leveller, surround, DBX). Goal: find which block applies them and whether it sits after the decoder. Read-only.
3. **Who requests the route.** Find the flag or call in the TV apps that selects the HW_AV_SYNC output. Goal: learn whether a setting or app-side option moves live TV to the mixer. Read-only.
4. **Test a move, only with approval.** Any change to the route or to a processing setting needs: a stated revert, a warning that the soundbar may drop (from the earlier database-write crashes), and no listening test running at the same time. Verify with `dumpsys media.audio_flinger` before and after.
5. **Listen.** The effect on/off test on live TV, same volume, once the route is confirmed to pass through the mixer.

Constraints: no root, no writes during a listening test, and every change reversible with its command stated.

Results of steps 1 and 2 (12-12, read-only; files in scratch `tvaudio/`):
- **Step 1, verified.** `primary_audio_policy_configuration.xml` lists a `hw_av_sync output`: DIRECT + HW_AV_SYNC, PCM 16/32-bit, 8k–192k, mono to 7.1, max 2 active. It is a direct PCM output with video sync, not a separate hardware board. Routing from the input to this output is not in the file (it's set at runtime).
- **Step 2, verified by strings, not by running.** `libaudiopipelinetopology.so` contains an "APAF pipeline topology" with per-input-source entries (`InputSource=`, `input source`), `HwAvSync`, `DtvBroadcastStandard`, `ArcOutput`, `EarcOutput`, `DigitalOutputConnected`, `HdmiDownMixInhibitFlag`, and the AQ keys (`AQ_AVC`, `AQ_DolbyVolumeLevler`, `AQ_DolbySurround`, `AQ_DolbyAtmos`, `AQ_DTS_VIRTUALX_PARAMS`, `AQ_DRC_PARAM`, `AQ_OUTPUT_VOL_OFFSET`). `libAudioMTKAiAqFilter.so` holds the AI quality filter (surround and graphic-EQ parameter loaders, `EnableAvc`), which is loaded through the `_MI_APAF_FILTER_*` names.
- **Reading.** The TV's leveller, surround and DBX run as filters in a MediaTek post-processing pipeline (APAF). That pipeline sits between the tuner's decoder and HDMI, outside Android's mixer. This matches the user's board hypothesis: the processing is in the TV's audio pipeline, not in Android. The app's session-0 effect can't reach it.
- **Step 3 result (decompiled scratch copies, read-only).**
  - Live TV audio plays in `TvLivePlayer.apk` (`com.mediatek.tv.oneworld.tvcenter`, uid 10103) through Google's player library. That library uses a tunnel mode with a hardware sync ID (`tunnelingAudioSessionId`, `hw_sync_id`) when it's configured. That's the DIRECT + HW_AV_SYNC route.
  - The MediaTek code in that app never sets tunnel mode itself (no MediaTek file mentions tunnel). The value that enables it comes from outside this app, probably the TV input framework (`com/mediatek/dtv/tvinput`). Not yet searched.
  - `passthroughMode` in the player is declared false and never set true, so the app doesn't choose passthrough on its own.
  - `AQ_DigitalOut` is read by the TV audio manager. It's forced to PCM when Dolby DAP is On and no AV receiver is connected. Options: Auto, Bypass, PCM, DolbyDigitalPlus, DolbyDigital, DolbyMAT. Setting PCM earlier did not move live TV off the direct route, so this setting alone is not the switch.
  - **Next:** search the TV input framework for where the tunnel session ID is set. That's the likely lever for moving live TV onto the mixer.

## 2h. Auto level code path, static disassembly (12-12, scratch copies only)

Tools: capstone (ARM Thumb) in a scratch venv. Nothing run on the TV.

- **Filter state (`libAudioMTKAiAqFilter.so`, 32-bit ARM).**
  - `EnableAvc(ctx, flag)`: stores a 16-bit flag at offset 0 of the filter state. This is the on/off switch.
  - `setAvcThreshold(ctx, idx)`: loads a value from a table at index `idx`, stores at offset 0x8.
  - `setAvcAt(ctx, idx)`: index clamped to 0–7 (`usat #3`; an earlier note said 0–3, which was wrong), table value stored at offset 0xC.
  - `setAvcRt(ctx, idx)`: same 0–7 clamp, table value stored at offset 0x10 (release time).
  - `setAvcBoostGain(ctx, v)`: clamped to 0–3, stored at offset 0x14.
- **Entry from the sound setting (`libaudiopipelinetopology.so`).** `EffectPipelineManager::setAvcParam(Pipeline&, str_parms*)` receives the key/value string (`AQ_AVC=On/Off`, parsed as a string), then calls the filter's functions through a function table (`call r6`). The exact key parse and value mapping are not traced.
- **Enable path, decoded (`EffectPipelineManager::setAvcParam`, `libaudiopipelinetopology.so`).**
  1. The function takes the target pipeline name. It accepts only `SESpeakerOutput` (filter `Speaker_MseAvc`) or `SEHeadphoneOutput` (filter `Headphone_MseAvc`). Any other pipeline name logs an error and returns -22 (EINVAL).
  2. It reads the key `AQ_AVC` from the key/value list. The value is compared with the string `On` (3 bytes, so `On` only). `On` stores 1, anything else stores 0, in a 4-byte field at offset 0x70 of the manager.
  3. It sends that 4-byte value to the filter as the parameter `Enable` through the APAF SetParameter function pointer.
  4. It then reads and sends, if present in the same key/value list: `TargetLevelBand`, `AttackStepdbBand`, `ReleaseStepdbBand`, `RatioBand` (and their `...All` forms). These are the tuning values from the tables above.
- **Chain table, decoded.** It is not in the library. It is a text file on the TV: `/vendor/tvconfig/bsp/chip/mt5873/audio/model_1/apaf_config/Apaf/ApafPipelineStrategy.conf` (13,756 bytes). `adb pull` is denied for it; `adb shell cat` works. Each entry maps conditions (InputSource, DecoderFormat, OutputDevice, PathType, PostMode, DigitalAudioFormat, EncoderFormat, SETarget) to a filter list. The ones that matter here:

| Stage | Condition | Filters, in order |
|---|---|---|
| Decoder, live TV (DTV) PCM | Offload/HwAvSync | `Lpcm, Sync` (AC3 `Ac3, Sync`; AAC `Aac, Sync`; MPEG `Mpeg, Sync`) |
| Decoder, apps (MM) PCM | Primary | `Lpcm, Sync, Delay, Volume` |
| Output, eARC / ARC, PCM | OutputDevice=EarcOutput / ArcOutput | `Mixer, Volume, Delay, EarcOutput` |
| Sound effects, TV speakers | SETarget=SpeakerOutput, PostMode=Mpost | `Mixer, AiVs, Dbxtv, MseInputgain, Speaker_MseAvc, MseTone, Speaker_MseGeq, Speaker_MseNr, Speaker_MsePeq, MseMvs, Speaker_MseBalance, Speaker_MseDrc, MseOutputgain, MseSpectrum, Delay` |
| Sound effects, headphones | SETarget=HeadphoneOutput, PostMode=Mpost | same set with `Headphone_` filters, no AiVs |
| Sound effects, **ARC** | SETarget=ArcOutput | `Mixer, Delay` |
| Sound effects, **eARC** | SETarget=EarcOutput | `Mixer, Delay` |
| Sound effects, SPDIF / line / Bluetooth | SETarget=... | `Mixer, Delay` (Bluetooth adds `Bluetooth_MseBalance`) |

- **Result (static reading, confirmed by the runtime result below).** `Speaker_MseAvc` and `Headphone_MseAvc` appear only in the speaker and headphone effect chains. The ARC and eARC effect chains hold no AVC, DRC, EQ or dialogue filter at all. So the TV's own Auto Volume setting has no filter to act on while the output is ARC/eARC, and `setAvcParam` rejects the call for those pipelines. Live-TV decoder chains (`Lpcm, Sync` and similar) hold no leveller either. This fits the earlier test where the louder moment came from the output switching to the soundbar, not from the `AQ_AVC` write.
- **Runtime result (user ear, not measured):** with live TV as the source, Auto Volume changes the sound on the TV speakers and has no effect through the soundbar. This matches the static reading. Still not traced: which condition sets SETarget (the match to the output device is by name only).
- **What this means for the project.** Neither the TV's own leveller nor the Android effect reaches live TV over eARC. A volume leveller for that path would have to act before the TV (the source) or after it (the soundbar). Not decided.

## 2c. Output routing: what research found (12-12)

- AOSP audio policy docs: multichannel HDMI output can bypass the AudioFlinger mixer. The mixed output and session-0 effects only act on what goes through the mixer. Direct and tunnel outputs skip it.
- AOSP TV audio docs: live TV audio is a tuner audio patch. When switched to HDMI OUT, the TV re-routes that patch to the HDMI port. The docs don't describe it going through the output mixer, so a session-0 effect may not reach live-TV audio on HDMI.
- Google TV Streamer (per the upstream README) works through the box's PCM mix. No public material found on how Google TV routes ARC specifically.
- MediaTek MT5896: no public routing documentation found. The TV's agent code contains a Loostone tuning SDK (MTK build), so TV-side tuning may come from that vendor. Unverified.
- Test to separate the cases: play a non-live source (for example a streaming app) with output PCM, and toggle the effect with the −40 dB input gain test. If the level drops, session-0 works on mixed PCM output, and the problem is that live TV bypasses the mixer.

## 2i. Live TV chains seen on the TV, and why no app-side fix exists (12-12)

**Verified on TV (read-only `dumpsys media.audio_flinger`, live channel playing, soundbar on HDMI ARC):**
- The live channel's decoder is `Decoder_3797`: InputSource=DTV, DecoderFormat=**Mpeg**, PathType=HwAvSync, filters `Mpeg -> Sync`. This channel's audio is MPEG, not AC-3 or AAC.
- It feeds `SrcDecoder_3797` (`Src -> Delay -> Volume`), which fans out to three effect chains at once: `SESpeakerOutput`, `SESpdifOutput`, `SEArcOutput`.
- `SESpeakerOutput` = `Mixer -> AiVs -> Dbxtv -> MseInputgain -> Speaker_MseAvc -> MseTone -> Speaker_MseGeq -> Speaker_MseNr -> Speaker_MsePeq -> MseMvs -> Speaker_MseBalance -> Speaker_MseDrc -> MseOutputgain -> MseSpectrum -> Delay`.
- `SEArcOutput` = `Mixer -> Delay`, then `ArcOutput` = `Mixer -> Volume -> Delay -> ArcOutput`. No AVC, DRC or EQ. `SESpdifOutput` is also `Mixer -> Delay`.
- The soundbar is on **ARC** (audio policy lists "HDMI ARC", not eARC). Earlier notes that said eARC were wrong for the current link.
- This matches the static chain table in 2h, and your ear result (Auto Volume changes the TV speakers only).
- `Decoder_13` (the Android mixer path, `Lpcm -> Sync -> Delay -> Volume`) feeds only `SESpeakerOutput` in this dump (state: stopped, nothing was playing). Not yet captured while YouTube plays.

**How a sound setting reaches the filter, verified on TV (read-only).** The audio HAL keeps a log of every key/value command it receives, shown in `dumpsys media.audio_flinger` as `UID <n>, 1 KVP received: <key>=<value>`. Example: `AQ_AVC=On` from the TV agent's UID when Auto Volume was switched on. The same log shows the TV re-sending the whole sound profile (`AQ_SoundStyle`, `AQ_Bass`, `AQ_Treble`, `AQ_Equalizer*`, ...) each time the live-TV app comes to the foreground. Path: menu -> sound database row -> TV agent -> HAL key/value -> `setAvcParam` -> `Speaker_MseAvc` (speaker chain only). The filter's tuning values (target level, attack, release, ratio) are not exposed live; the lookup tables are static-only and not decoded.

**Static only (decompiled TV app, scratch copy):**
- Tunneled playback for live TV is hard-coded in the DVB tuner app (`com.mediatek.dtv.tvinput.dvbtuner`): it always sets a fresh audio session ID, and tunnels whenever the container is `application/dtv-viewing`, `dvr` or `timeshift`. No setting or property found that turns it off.
- The audio HAL accepts `AQ_DolbyDrcMode`, `AQ_DolbyDrcCut`, `AQ_DolbyDrcBoost`, applied in the decoder before the output chain. They need Dolby/AAC streams that carry DRC data, so they would not help an MPEG-audio channel.
- Audio policy lists an input device "LoopBack In" (the APAF Loopback pipeline hangs off ArcOutput). No known way for a normal app to record from it. Not tested.

**Current TV state read today:** `nrdp_external_surround_sound_enabled` = 0 (earlier notes said 1, so it has changed back since); `encoded_surround_output` = 1 (Never); `AQ_AVC` = On.

**Options, not decided:**
1. ~~Analog headphone/line path~~: ruled out. The user reports the TV has no analogue audio output.
2. A live-TV app that plays through Android's mixer (for example Nova TV), where the session-0 effect works. Effect reaches YouTube (verified); Nova by ear only, not measured.
3. A hardware compressor between TV and soundbar, or a soundbar with its own night mode.

## 2j. Auto level settings decoded, compared with dialogue-mode (12-12)

Two separate AVC implementations exist. Both are static/config reading only; nothing was run on the TV.

**A. The one the sound menu drives: `Speaker_MseAvc` (MSE filter inside `libmi3_audio_hal.so`).** Its settings are in a plain text file on the TV: `/vendor/tvconfig/bsp/chip/mt5873/audio/model_1/apaf_config/MseBasic/Mse_Basic.json`, block `Speaker_MseAvc`. There are 27 model folders; which one this TV loads is not confirmed, so these values are from the `MseBasic` folder only. Values are 24-bit fixed point (0x800000 = 1.0).
- Default and every input (Dtv, Hdmi, Mm, Atv, Analog) hold the same values.
- Bands 1-3: `TargetLevel` 0x800000 (1.0, 0 dBFS), `Ratio` 0, `ProcMode` 0, `PostGain` 0x7FFFFF. Effectively no leveling in these bands.
- Band "All" (the one that matters): `TargetLevel` 0x2bfa7 = 0.0215 = about **-33.4 dBFS**; `AttackStepDB` 0x7fffff (about 1.0); `ReleaseStepDB` 0xc000 (about 0.0059); `Ratio` 0; `ProcMode` 0; `PostGain` 0x7FFFFF.
- Reading (inference, not confirmed): a target-level automatic gain control. It pulls the level toward about -33 dBFS, reacts to loud parts about 170 times faster than it recovers (attack step vs release step), and has no ratio or threshold setting. The units of the step values are not decoded.
- `Speaker_MseDrc` (the TV's compressor) has `enable` 1, band-All `TargetLevel` 0x100000 (0.125, about -18 dBFS), same attack/release step, Ratio 0.

**B. A table-driven AVC inside `libAudioMTKAiAqFilter.so` (the AI sound-quality filter, not in the speaker chain list).** Setters only; the processing code was not found.
- Threshold index 0-15 (no clamp in the setter): -0.21, -0.5, -1.0, then -1.5 ... -7.5 dB in 0.5 dB steps.
- Attack index 0-7 (clamped 0-7): smoothing coefficients 0.8125 ... 0.9985 (about 0.1 ms to 14 ms if applied per sample at 48 kHz; per-sample use is an assumption).
- Release index 0-7: coefficients near 1.0 (about 0.8 s to 2.7 s on the same assumption).
- Boost gain index 0-3 (clamped).
- No evidence that this one is on the live-TV speaker path.

**Comparison with dialogue-mode** (source: `src/local/dialoguemode/Params.java` upstream, read from GitHub):

| | TV `Speaker_MseAvc` (A) | dialogue-mode |
|---|---|---|
| Type | Target-level gain control (inferred) | 3-band compressor with makeup gain, speech-band lift, bass cut, peak limiter |
| Level setting | Target about -33.4 dBFS | Threshold -20 / -26 / -32 / -38 dBFS (Light / Medium / Strong / Max) |
| Ratio | None (0) | 2:1 / 3:1 / 4:1 / 6:1 |
| Makeup | PostGain 1.0 (none) | +5 / +8 / +12 / +16 dB |
| Attack / release | Step values (units not decoded), attack about 170 times faster than release | 20 ms / 250 ms |
| Limiter | None in this filter | -2 dBFS |
| Where it acts | Speaker chain only | Android mixer (session 0) only |

- Closest in spirit: dialogue-mode Strong (-32 dBFS threshold) against the TV's -33 dBFS target. They are different algorithms, so this is a rough match, not a conversion.
- Neither acts on built-in live TV over ARC: the TV's filter is not in that chain, and dialogue-mode never sees the tuner.
- Useful for the app: the TV's own defaults suggest a gentle target around -33 dBFS with fast attack and slow release. dialogue-mode's release (250 ms) is much faster than the slow recovery the TV uses; a longer release is a possible tuning option, not a verified improvement.

## 3. Audio state seen in dumpsys (read-only, not writable)

- `setForceUse(FOR_ENCODED_SURROUND, FORCE_ENCODED_SURROUND_NEVER)`: logged after our surround change.
- Preferred output for the main audio strategy: `hdmi_earc`.
- Active communication device: `Tesla Smart TV` speaker.
- Session 0 effect chain: one effect, Dynamics Processing. Active tracks read 0 during live TV.

## 4. Not mapped yet

- `query_default_value` (see above).
- The sound-style selector itself (which style is active per input): `AQ_SoundStyle` shows Standard.
- Any tables in `com.mediatek.tv.settings`, which requires a permission the shell doesn't have.
- The app-facing Dolby layer: no readable key found, so the three "check manually" items in the app can't be confirmed over adb.
