# Session Log

## 2026-12-13: version 1.0, repository made public
- **Actions:** cards screen installed and seen on the TV; versionName 1.0; README updated with screenshot; history scanned for identifiers; pushed; visibility set to public at the maintainer's request.
- **Open:** Light/Dialogue unheard, reboot start, other devices, remote mapping, review minors.

## 2026-12-13: Cards screen

- **Date:** 2026-12-13
- **Objective:** replace the five-tile screen with the approved cards design (spec 2026-12-13-cards-ui-design.md).
- **Actions Taken:** tests first for new pure `ScreenMath` helpers (bar span, ticks, 0.1 dB rounding, badge/meter state, active card, card send action); new `MainActivity` (header badge + Info dialog, five strength cards with gain bar, Voice/Bass row, hint); `Tiles` rewritten; `Card`, `cursorStep` and old strings/colours/drawables removed; five vector icons; README screen section.
- **Results:** 71 unit tests, lint (5 old warnings, Card's ViewConstructor gone) and assembleDebug pass. Not run on the TV.
- **Open Issues:** layout, glow and focus walk unseen on a TV; stored profile chosen while Off sends only enabled=true (keeps trims), a reading of the spec.
- **Next Step:** controller installs, walks the focus map by remote, takes a screenshot.

## 2026-12-13: leveling fix confirmed by ear on the TV
- **Objective:** constant level at the ear without flattening a song's own dynamics.
- **Actions:** installed the leveling build (91a9d67..6535a86), replayed the speech-then-music clip on YouTube over HDMI ARC.
- **Results:** maintainer: almost excellent, music did not start louder or lower, "almost a straight line". Profile Auto, lift 1/2, Bass 0, Voice 0, compressor -10 dB 2:1. One clip, one app.
- **Open issues:** Light/Night/Dialogue not heard; Bass -3 tone choice not re-applied; five-tile screen focus not checked; minors from review (gate threshold test, no timer reset on profile change, no lift deadband, README wording); README still lists the new loop as untested; nothing pushed.
- **Next step:** more material (films, ads, other apps), then decide the push.

## 2026-12-13: Leveling fix (full cut, partial and patient lift, peak catcher)

- **Date:** 2026-12-13
- **Objective:** Leveling plan Task 1: keep a song's own dynamics while evening out programme loudness; plus drift to 0 dB after 5 s of silence.
- **Actions Taken:** Tests first. `LoudnessMeter` gained a 3 s gated reading (lower relative gate -10 LU); new pure `AutoLevel` (full cut 0.3 s, lift = fraction x gated gap after 3 s wait with 4 s constant, hold then 4 s drift to 0 after 5 s of silence); `Params` gained `lift_fraction` (0..1), peak-catcher compressor (40/400 ms, -10/2 except Night -16/3), makeup 3/5/8/5, `profiles_v` 3; knee 12 dB; log line adds gated loudness and lift fraction; README. Local commit, not pushed.
- **Results:** Unit tests, lint (same 6 old warnings) and assembleDebug pass. Not run on the TV.
- **Open Issues:** All new behaviour untested on the TV; numbers are guesses to tune by ear; the version bump resets adb-tuned values once.
- **Next Step:** Controller installs and checks the quiet-part/bass-return song and speech with pauses by ear and in the log.

## 2026-12-13: Five-tile centered screen

- **Date:** 2026-12-13
- **Objective:** Polish plan Task 3: replace the six-card grid with five centered tiles and a status strip.
- **Actions Taken:** Pure `ScreenMath` (bar position, whole dB, cursor step) with tests written first; `Tiles` helper (pill rows, ON/OFF switch, Output/Board fill); `Card` gained a header end slot and body slot; tiles are the focus units with an inner chip/Voice-Bass cursor; each control sends only its own extra; mic permission asked once per process, grant sends the new `SYNC_METER` service action. README screen section, spec status line. Local commits, not pushed.
- **Results:** Unit tests, lint (0 errors, same 6 old warnings) and assembleDebug pass. Not run on the TV.
- **Open Issues:** Layout and focus walk unchecked on the TV (1080p/4K, text wrap, switch size); `MainActivity` is about 280 lines; screenshot pending.
- **Next Step:** Controller installs and walks the focus list in the Task 3 report by remote; new screenshot.

## 2026-12-13: Loudness meter and auto-level

- **Date:** 2026-12-13
- **Objective:** Polish plan Task 2: Visualizer loudness meter driving the input gain.
- **Actions Taken:** Pure `LoudnessMeter` (BS.1770 K-weighting at 48 kHz, 8-snapshot window, `nextAdjustment` 0.3 s down / 2 s up, hold below -50 LUFS) with tests written first; service runs the Visualizer on its own thread, 100 ms tick on the main thread, fallback to stored makeup on no permission or error, 1 log line per second; engine input gain = offset + adjustment clamped -30..+25, makeup 0 while metering; `RECORD_AUDIO` in the manifest; README section. Local commit, not pushed.
- **Results:** Unit tests, lint (0 errors, 6 old warnings) and assembleDebug pass. Not run on the TV.
- **Open Issues:** `MEASURES_BEFORE_GAIN` unproven; as-played scaling now set (earlier level readings may have been normalized); opt-out apps hold the last adjustment instead of falling back.
- **Next Step:** Controller's on-TV check of the loop and logs; Task 3 UI.

## 2026-12-13: Four profiles and clearer-speech bands

- **Date:** 2026-12-13
- **Objective:** Polish plan Task 1: Light/Auto/Night/Dialogue profiles and 4-band pre-EQ.
- **Actions Taken:** Replaced the six profiles with the spec table (attack 300, release 2000, `agcRange`, makeup = range), `PRESET_HINTS` became `PRESET_FOR`, `Params.eqGains` and 4-band EQ in `DspEngine` (no neighbour spill), `profiles_v=2` migration in `load()`, tests rewritten, README table. Local commit, not pushed.
- **Results:** Unit tests, lint and assembleDebug pass. Not run on the TV; the load migration has no unit test (needs SharedPreferences).
- **Open Issues:** Numbers untuned by ear. Meter and new UI come in Tasks 2 and 3.
- **Next Step:** Task 2 (loudness meter).

## 2026-12-13: Audit fixes (7 findings)

- **Date:** 2026-12-13
- **Objective:** Fix 7 audit findings in the TV Leveler app.
- **Actions Taken:** Range clamping (set and load; NaN/inf ignored), `Params.applyExtras` extracted from the service, UI push no longer sends comp_* extras, `bass_ratio_mult` removed, hints moved to `Params.PRESET_HINTS`, watchdog backs off to 60 s after 2 failed re-attaches (status "Another app holds the audio effect"), tuner-bypass wording limited to "verified with soundbar on HDMI ARC". Local commits on `main`, not pushed.
- **Results:** Unit tests, lint and assembleDebug run (see audit-fix-report.md). Nothing run on the TV.
- **Open Issues:** Back-off and clamp-on-load not checked on the device.
- **Next Step:** Install and check the Status card, then push when asked.

## 2026-12-12 (rebuild): TV Leveler app built, installed, README rewritten

- **Date:** 2026-12-12
- **Objective:** Replace the old dialogue-mode install with a rebuilt, leveler-focused app.
- **Actions Taken:** Built "TV Leveler" (org.lukumaki.tvleveler) by subagent-driven development on branch `rebuild` (14 commits ahead of `main` after the final fix wave). Old dialogue-mode app uninstalled (user-approved), new APK installed on the test TV. README rewritten, NOTICE now carries both upstream MIT texts in full, identifier scan clean. History of `main` and `rebuild` rewritten (git filter-repo) to replace one absolute home path in docs/tv_sound_settings_map.md with `~`; backups `backup-pre-rewrite` and `backup-pre-rewrite-main` kept until the controller removes them.
- **Results (verified on TV):** Effect attaches to session 0; foreground service runs; Nova TV leveled by ear with TV Leveler (YouTube was confirmed earlier with the upstream dialogue-mode build, same session-0 path); UI confirmed by user. Built-in tuner live TV not covered (tunneled, outside the mixer).
- **Open Issues:** TV-speaker test; remote button mapping (AUDIO key is KEY_UNKNOWN); Magenta/Vodafone apps untested; Xiaomi and Nova boxes untested; profile numbers need ear tuning; repo not pushed.
- **Next Step:** Tune profiles by ear over adb; decide on push and remote repo.

## 2026-12-12 (session 3, last): Auto level settings decoded, compared with dialogue-mode

- **Date:** 2026-12-12
- **Objective:** Decode the TV's Auto Level data and compare it with dialogue-mode.
- **Actions Taken:** Read-only: AiAq filter setters and tables from the library; `Mse_Basic.json` read with `adb shell cat`; dialogue-mode `Params.java` read from GitHub. Nothing written to the TV.
- **Results (static, config only):** The menu's Auto Volume is a target-level gain control at about -33.4 dBFS with no ratio, in `Speaker_MseAvc`. A second table-driven AVC sits in the AiAq library. Comparison table in map section 2j. Corrected an earlier note: attack/release index clamp is 0-7, not 0-3.
- **Open Issues:** Which model folder this TV loads is not confirmed. Step-value units not decoded. Built-in tuner over ARC still unreachable.
- **Next Step:** Choose: hardware compressor, or make the dialogue-mode app usable for mixer sources.

## 2026-12-12 (session 3, later): live-TV chains verified, solution options

- **Date:** 2026-12-12
- **Objective:** Find a way to level live TV over the soundbar.
- **Actions Taken:** Read-only adb only: `dumpsys media.audio_flinger` / `media.audio_policy`, props and settings, `cat` of vendor files, the DVB tuner APK read in scratch. No TV writes.
- **Results (verified):** Live channel is MPEG audio and feeds speaker, SPDIF and ARC chains at once; only the speaker chain has AVC/DRC/EQ. Soundbar is on ARC. Tunneling is hard-coded in the tuner app. Details in map section 2i.
- **Open Issues:** Whether the TV has a headphone/line-out jack and the soundbar an analog input. Nova TV test with the effect. Netflix key now reads 0; `encoded_surround_output` still 1.
- **Next Step:** Choose between the analog path, a mixer-based live-TV app, or a hardware compressor.

## 2026-12-12 (session 3): auto level enable path and chain table decoded

- **Date:** 2026-12-12
- **Objective:** Finish the static reading: the AQ_AVC enable path and the per-input chain table.
- **Actions Taken:** Read-only adb: located and pulled `libaudiopipelinetopology.so` and `libAudioMTKAiAqFilter.so` to scratch, read `ApafPipelineStrategy.conf` with `adb shell cat` (`adb pull` is denied). Disassembled `setAvcParam` in scratch. Nothing written to the TV.
- **Results (static, not run on TV):** `setAvcParam` accepts only the SESpeakerOutput and SEHeadphoneOutput pipelines and sends `Enable` (On=1) to `Speaker_MseAvc` / `Headphone_MseAvc`. The ARC and eARC effect chains are `Mixer, Delay` only, so the TV's Auto Volume has no filter on those outputs. Live-TV decoder chains have no leveller. Details in map section 2h.
- **Runtime (user ear, reported later):** Auto Volume affects the TV speakers with live TV as source and has no effect through the soundbar. Confirms the static reading.
- **Open Issues:** Mapping from output device to SETarget not traced. Effect still disabled; Netflix key still 1; `encoded_surround_output` still Never.
- **Next Step:** Decide where a leveller can act for live TV over eARC (source side or soundbar side), and whether to revert the two surround keys.

## 2026-12-12 (session 2): live-TV route, auto level, second app test

- **Date:** 2026-12-12
- **Objective:** Find why the effect works on YouTube and Nova TV but not on the built-in live TV; test auto level and tone settings.
- **Actions Taken:** Read-only route captures (audio dumpsys, sound DB, logcat). Effect on/off, −40/−60 dB and bass/voice-boost listening tests on YouTube and Nova. Auto volume set On/Off through the sound DB; each DB write crashed the TV sound service and dropped the soundbar link. Installed and removed Steady Volume v0.1.4 (attach failed: "invalid parameter operation"). Static analysis of the TV's audio libraries in scratch only; nothing run on the TV.
- **Results (verified):** Live TV uses a DIRECT + HW_AV_SYNC output that skips the mixer. YouTube and Nova use the mixer, where the effect acts. Auto volume and surround run in the TV's native APAF pipeline, outside the mixer. Soundbar on/off changes only the output device, not the route. Auto level's enable flag and tuning tables are decoded (map section 2h).
- **Results (user ear, not measured):** Effect-off on YouTube felt louder. Effect on: less bass, more treble. Bass cut 0 felt thin. Nova on/off difference heard. Voice boost 0 not yet reported.
- **Open Issues:** Which filter chain serves live TV, and whether auto level applies there: UNTESTED, static reading stopped at the chain table. Process that picks the direct route: not found. Netflix key `nrdp_external_surround_sound_enabled` still 1. `encoded_surround_output` still Never.
- **Next Step:** Approve a runtime test of auto level on live TV (a DB write crashes the sound service, so run it before a listen). Decide whether to revert the Netflix key.

## 2026-12-12 (later): step 1 attached on TV, listening test pending

- **Date:** 2026-12-12
- **Objective:** Step 1 proof of concept: attach the effect on the TV using unchanged `colsonj/dialogue-mode` (MIT).
- **Actions Taken:** Built the APK in scratch (`./build.sh`, not copied into the project). Read-only TV checks, then installed it and started the service at preset 0 (Light) over adb. Opened the app screen, but the capture showed the TV's ambient clock, so no UI reading.
- **Results (verified on TV):** Android 14. Baseline session-0 effects: none before install. After start: one effect, ID 11, registered and enabled. Log says "Attached to global output" with no control warning. `libdynproc.so` is at `/vendor/lib/soundfx/`. Dolby keys are absent (`null`). The global key `encoded_surround_output` is `null`, which is not the AudioManager mode, so surround is unchecked. The active output route is not confirmed: the only active device listed is the TV speaker profile.
- **Results (not verified):** Effect has no audible effect yet. dumpsys alone does not prove it works.
- **Open Issues:** Listening test not done. Output route and surround mode still unknown. Scratch APK and keystore can be wiped. The soundbar powers off when idle, so the TV's default output is its own speakers. The test must run with the output switched to HDMI ARC and a live channel playing (Nova TV), not on the TV speakers. After switching to HDMI ARC with MEGA live, the effect was still attached, enabled, and re-created (ID 11 became 19). `hdmi_arc` shows in the audio routing. "Active tracks" stayed at 0 while live TV played, so dumpsys does not confirm audio is passing through the effect. The main audio strategy's preferred output is `hdmi_earc`, set at 00:48 on 12-12. The TV's sound mode is "Stadium", which the adb search did not find in settings or vendor audio files. Set it to the flat/standard mode for the test, and record the original mode first. Sound settings screen read via UI dump (screencap returns blank on the live video): sound style "Stadium" (Στάδιο), output "eARC", downmix "Stereo", speaker delay 0, "Dolby audio processing" present, one "Automatic" item (which setting it belongs to is not confirmed). TV setting changed: sound style Stadium → Basic (Βασική), via adb key press (DPAD_RIGHT on the style row). Revert: focus the style row and press DPAD_LEFT once, or set it back to Stadium in the menu. Not changed yet: Dolby audio processing (on, but greyed out with the eARC output, so it can't be changed there), surround (Automatic, unclear which row). Verified by UI dump: the Dolby rows and the downmix rows are disabled, while the style, speakers, eARC and "Automatic" rows are enabled. eARC/ARC is the connection method, not a surround setting. The app's Check TV box settings screen (read on TV, 01:0x on 12-12): "Surround sound: Automatic, set None" (warning, read from the TV's surround mode). "System sounds: off" OK. Volume leveller, dialogue enhancer and output format: "check manually" (the app's Dolby keys are absent on this TV). After the user's reset (12-12, later): `encoded_surround_output` is still absent (Android default, Automatic). `nrdp_external_surround_sound_enabled` changed from 0 to 1, the Netflix-facing flag the README warns about. Stadium, output format and Dolby processing have no readable key over adb.

Device: Tesla Smart TV (product Tesla_4K_ATV5, device sepolia, maker Expressluck). Board: MediaTek MT5896 (SoC MT9676), Android 14, build UKN6.260116.046. Sound settings are in the TV's own provider, readable with `adb shell content query --uri content://com.mediatek.tv.agent.sounddb/<table>`. Tables: `sound_style` (per style: User, Standard, Vivid, Sports, Movie, Music, News, Auto) and `input_source` (per input: dtv, atv, hdmi1..4, and common rows such as AQ_DigitalOut, AQ_EARC, AQ_Output_Device, AQ_DownmixMode, AQ_DolbyVolumeLevler). After the reset: AQ_SoundStyle = Standard, AQ_EARC = Auto, AQ_DigitalOut = Auto, AQ_Output_Device = Auto, AQ_DolbyVolumeLevler = Off, AQ_DownmixMode = Stereo. `sound_style` shows AQ_DbxVolume = Normal for Standard, which may be a TV-side leveller. Its meaning is unconfirmed. Writes go through `update_sound_style`; not tested.

Writes (12-12, later), each reverted with the command shown:
- `input_source` `_id=5` `AQ_DigitalOut`: Auto → PCM. Database confirms PCM, but the menu's eARC row still shows "Automatic", so that row may be a different setting. Revert: `adb -s <TV> shell content update --uri content://com.mediatek.tv.agent.sounddb/input_source --bind common:s:Auto --where "_id=5"`
- `sound_style` `_id=15` `AQ_DbxVolume` Standard: Normal → Off. Database confirms it. Revert: `adb -s <TV> shell content update --uri content://com.mediatek.tv.agent.sounddb/sound_style --bind Standard:s:Normal --where "_id=15"`
- Menu now shows the style as "Basic" (Βασικό), which matches the Standard column. Stadium is the Sports column. Dialogue enhancement reads "Inactive" (Ανενεργό).
- Dialogue enhancer: already off. Dolby volume leveller: already off. No change made to either.
- The effect is still disabled (`--ez enabled false`).
- The app's check still read surround as Automatic after the AQ_DigitalOut write. The database write did not change Android's surround mode.
- Android surround mode (AudioManager constants from android-34 android.jar: AUTO=0, NEVER=1, ALWAYS=2, MANUAL=3). Key `encoded_surround_output` was absent (default Automatic). Set to 1 (Never). The audio service logged `FORCE_ENCODED_SURROUND_NEVER` from SettingsObserver. The sound menu still shows "Automatic" on the eARC row, so the menu doesn't reflect it, or it's a separate value. The app's check has not been re-run yet. Revert: `adb -s <TV> shell settings delete global encoded_surround_output` (restores the absent default, Automatic).
- Listening test (12-12, MEGA live, eARC output, surround None): effect on, then off during an ad break. Result by ear: no audible change, and no gap when toggling. Working theory: the session-0 effect is not on the eARC output path. Not yet tested on TV speakers, so this doesn't rule the effect out in general.
- Speaker output test (12-12): effect on and off gave no audible change. Then input gain at −40 dB with the effect on gave no drop in level. Input gain was applied (app log `in=-40.0`). So the session-0 effect does not reach the audible output on this TV, on either eARC or the speakers. Input gain was set back to 0 dB, and the effect is left enabled at Light, which was its state before the test.
- Upstream README read (12-12): Known limitations say it's tested on one device (Google TV Streamer) and other boxes need global effects allowed, which isn't guaranteed. Verifying says the output thread holding an active track should list the effect during playback. Our dumpsys during live TV showed Active tracks 0, so the upstream check isn't met. Remote tuning keys match what was used, including `input_gain`. Saved prefs now: enabled, Light, input 0.
- Second repo read (12-12): `Seigiard/tv-steady-volume` uses the same method, a session-0 `DynamicsProcessing` effect. Its limits say session 0 is deprecated, and apps with AudioAttributes that exclude the mix aren't touched. So it's expected to fail the same way here. Not installed. Other candidates found: Purpose "Auto Volume" (closed source, mechanism not disclosed, Play Store only, not tested). Per-app volume tools such as Shizuku plus Volume Manager don't level dialogue system-wide.
- Auto volume control set to Off (`AQ_AVC`, `_id=9`) while the sounddeck was off and the TV speakers were the output (user report, 12-12). A slight gap, then the output switched to the sounddeck (HDMI ARC). The sounddeck logged "Initiate ARC" requests from its side, and the source stayed live TV. The sound got louder at that moment. That loudness can't be attributed to the auto volume setting, because the output changed from speakers to sounddeck at the same time. Next: a clean on/off test of the auto volume setting with the sounddeck stable and the output unchanged.
- Timeline from logs (12-12): 02:27:51 sounddeck in standby. 02:28:31 the `AQ_AVC` write. In the same second, the TV's sound provider (`com.mediatek.tv.agent`, `SoundProvider.update`) crashed with a NullPointerException (FATAL EXCEPTION in TVAsyncExecutor). 02:28:32 the TV requested ARC termination, and the output dropped to the speakers. 02:28:36 the sounddeck announced itself again (physical address, OSD name, vendor ID). The setting still read Off afterwards. The crash may be linked to the write, but this is not proven.
- Not established: whether the louder moment came from the auto volume setting or from the change from speakers to sounddeck.
- Streaming path test (12-12, user ear check): YouTube playing through the sounddeck (HDMI ARC). With the effect on and input gain −40 dB, the level dropped clearly, and a little sound stayed audible from the sounddeck. This means the session-0 effect does reach a streaming app's audio on this output. Live TV earlier showed no change. Input gain was reset to 0 dB, and the effect is enabled at Light. Open: where the residual sound comes from. Next: test the same with the Nova TV streaming app, which carries live channels.
- Residual check (12-12): a faint treble sound was audible only very close to the sounddeck, with the effect at −40 dB. At −60 dB, nothing was audible. So the residual is the attenuated signal, not a bypass. The effect works on YouTube through the sounddeck. Input gain was reset to 0 dB, effect enabled at Light.
- Effect off test (12-12, YouTube on soundbar, style Basic, auto volume Off): effect disabled via the app's service (enabled=false, effect 139 registered but not enabled). User ear check: a clear change in level, mostly in bass and treble. Direction (louder or quieter with the effect on) not yet confirmed. The effect is currently OFF. Revert: `--ez enabled true` on the same service command. User reports the effect-off level was a little louder than with it on, at night volume. Auto volume control set to On (`AQ_AVC`, `_id=9`, 02:49, user request, CORRECTION: the log did show a provider crash at 02:49:25 (NullPointerException in SoundProvider.update, same as at 02:28:31). The sound agent's services restarted, the TV disabled ARC at 02:49:26, and the output moved to the TV speakers. The soundbar re-linked by 02:49:31 and the output is HDMI ARC again. Each database write through the sound provider has coincided with this crash, so the soundbar on/off is a side effect of the write, not of the setting.) Revert: `--bind common:s:Off --where "_id=9"`. Next: enable the effect and compare on/off at the same volume, with auto volume On.
- Effect on vs off, YouTube concert, auto volume On, style Basic (12-12, user ear check): with the effect on, bass is clearly lower and treble higher. Status line at enable: preset Light, thr −20, ratio 2, makeup 5, bassCut −3, lift +2, lim −2, in 0. Likely cause: the pre-EQ (bass cut below 100 Hz, lift at 1–4 kHz), not the compressor, since a concert has few peaks. Effect is ON now. Revert: `--ez enabled false`.
- Second app test set up (12-12): checked the TV has the stock DynamicsProcessing library (`/vendor/lib/soundfx/libdynproc.so`, present). Downloaded Steady Volume v0.1.4 (Seigiard/tv-steady-volume) to scratch; SHA-256 matched the release digest. Dialogue-mode set to disabled first (one effect on session 0 at a time). Installed with `adb install -r`: package `org.steadyvolume.tv`, version 0.1.4, permissions MODIFY_AUDIO_SETTINGS, FOREGROUND_SERVICE, RECEIVE_BOOT_COMPLETED, POST_NOTIFICATIONS. No effect attached yet: the app attaches only after the user opens it and picks a preset. Revert: `adb shell pm uninstall org.steadyvolume.tv`. Not yet checked: its full manifest (no INTERNET check done, binary manifest not parsed).
- Live TV path, main goal (12-12): the effect works on Nova TV (app `uc.flex.gr.smarttv`, live channels through the app). User heard the on/off difference there. dumpsys shows Nova's stream on the primary mixer (I/O 13) → HDMI ARC, the path the effect reaches. The built-in TV tuner stays on the DIRECT+HW_AV_SYNC output (I/O 3013), which bypasses the mixer. Open: whether the built-in tuner's route can be moved to the mixer; the TV's own auto volume control is the only confirmed processing on the built-in tuner (user heard it change speaker level). Nova's uid not yet matched to the stream.
- Dialogue-mode restored to built-in defaults (12-12, user request: "defaults were tuned by ear for TV speakers"): preset Max (thr −38, ratio 6, makeup +16), voice boost +2, bass cut −3, input gain 0, lim −2, enabled. Effect 195 registered and enabled. Tuning sequence before this (Strong, bass cut −1 → 0 → +3 → +6 → back to −3; voice boost 2 → 0 → back to 2 via the defaults command) was on Nova TV and YouTube by ear; user-reported results so far: at bass cut 0 dB the bass felt missing; the user has not yet reported a listen for voice boost 0 or for +3/+6 bass cut.
- Dialogue-mode set to Strong with bass cut −1 dB, enabled (12-12). Applied: thr −32, ratio 4, makeup +12, lift +2, lim −2. Effect 195 registered and enabled. Revert to previous: `--ei preset 0 --ef bass_cut -3`. The app's built-in default (Max, bass cut −3) is unchanged in code; changing it means editing the scratch source and rebuilding.
- Steady Volume attach FAILED on this TV (12-12, 03:11 and 03:13 retries; user reported nothing changed on screen after the retry). Screen: "Could not attach to the system output, AudioEffect: invalid parameter operation". Stack (log): `DynamicsProcessing.<init>` → `setEngineArchitecture` → `setNumberArray` throws. So the failure is in the effect's engine layout at construction, not in a preset value. Decompiled scratch copy: its config uses 1 MBC band, 6 EQ bands, limiter on, priority 0. Dialogue-mode's config (6 EQ, 3 MBC, limiter) attaches on this TV. Likely cause: the 1-band MBC layout or the variant argument, not confirmed. Fix would mean changing the app's code and rebuilding. Not done. Steady Volume still installed, not attached; dialogue-mode disabled. Decision (user): stop the second-app test and remove Steady Volume. Uninstalled with `pm uninstall org.steadyvolume.tv` (Success; no steady package listed after). Dialogue-mode is the path forward; its effect 195 remains registered, disabled.
- Caution: writes through the sound provider may crash it. Make further changes through the TV menu where possible, and check the provider's error log after each write.
- Open: the TV's own leveller (`AQ_DbxVolume`, now Off for Standard) is a real path that can be tested on/off through the TV's settings. Possible next step, not started. adb taps did not register on the sound screen, and the list scrolls when focus moves, so key navigation is unreliable there.
- **Next Step:** User does the quiet and loud clip A/B test, effect on and off. If it passes, copy the code into the project and record it in the README "Tested on". Undo: `am stopservice`, then `adb uninstall local.dialoguemode`.

## 2026-12-12

- **Date:** 2026-12-12
- **Objective:** Set up the TV volume leveler project and compare the two prior-art repos before writing any code.
- **Actions Taken:** Created the project files from the template. Shallow-cloned `colsonj/dialogue-mode` and `Seigiard/tv-steady-volume` into scratch and read their source (nothing run). Wrote `docs/prior_art_comparison.md`. Added the row to `~/workspace/PROJECTS_INDEX.md`.
- **Results:** Both repos already handle the session-0 attach, re-attach and no-network setup. Recommended forking `dialogue-mode`: closest hardware, route-change re-attach, dialogue-focused compressor. Nothing built or installed on the TV.
- **Open Issues:** Base repo not yet chosen. Soundbar model unknown, which decides how much Dolby/Atmos loss matters. TV checks not yet run: adb connect, output route (`hdmi_arc`), `encoded_surround_output` (currently `null`), `libdynproc.so`. TV address kept out of this log on purpose.
- **Next Step:** Choose the base repo. Run the TV checks over adb (the user is continuing this work from the CLI, where adb commands run directly). Then step 1, the proof of concept on the TV, after the user's OK.
