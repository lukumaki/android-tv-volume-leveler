# Tested and known limits

Verified facts are from the maintainer's Tesla TV. Anything not listed under Tested has not been checked.

## Tested

Verified on the test TV (Tesla Q55E655GUS, Google TV on Android 14, MediaTek, HDMI ARC to a soundbar):

- The effect attaches to audio session 0 (1 effect, enabled, seen in `dumpsys media.audio_flinger`).
- It runs as a foreground service (`specialUse`).
- Daily use, 2026-12-13 to 2026-12-18 (5 days): 1.1 (code 3) installed, usage stats show 45 launches, the service is running with the effect registered and enabled on session 0. Heard by ear in daily use: no sudden loud sounds.
- Reboot: after a TV reboot the service came back by itself (service age matched the uptime of 13 h on 2026-12-18). On 2026-12-18 18:53 the TV was updated to the current source (1.1, includes the 2026-12-17 fix that releases the effect while off): 72 unit tests passed, install kept the Auto setting, the effect is registered and enabled on session 0 again. Not yet heard by ear after the update.
- Streaming apps are leveled: YouTube and Nova TV (live stream with commercials) heard by ear with this app.
- Auto profile, confirmed by ear on a speech-then-music clip: no noticeable jump or drop when the music starts.
- Night profile: seen in the service log over a commercial break (the loud start was pulled down within about a second).
- 1.2 release APK on the TV (2026-12-18 20:06, fresh install after removing the debug build): effect attached on session 0, meter running in the log, overlay shows Auto and LEVELING. Not yet heard by ear.
- The 1.1 overlay at 1080p, over the home screen: no cut-off text, focus on the active card, closes by itself.
- Opening the app again while the overlay is open restarts its 8 s timer (tested 2026-12-18 with a second launch 5 s after the first: still open at 10 s, closed by itself afterwards).

Not tested:

- The Light and Dialogue profiles with the current leveling rules.
- The overlay over a playing app (whether YouTube or Nova TV pause), a remote walk of the cards, 4K and large font sizes.
- The noise gate, by ear.
- Operator apps such as Magenta TV and Vodafone TV (not installed on the test TV). Some may play tunneled and bypass the effect.
- Other devices. A Xiaomi TV box and a Nova TV box are not yet tested. The EON box (Amlogic) failed, see Supported devices.
- The TV's own speakers with this effect.
- Remote key mapping (see [controls](controls.md)).
- Effect returns after an app update. Only the reboot case is verified.

## Known limits

- Session-0 effects are deprecated in Android. A firmware update may break them.
- Another app holding the effect conflicts with this one. After 2 failed re-attaches in a row the watchdog waits 60 s instead of 15 s between tries and the badge says "Not working: Another app holds the audio effect"; it returns to 15 s once the effect has control again.
- On Android 13+ the foreground notification may stay hidden: POST_NOTIFICATIONS is declared but not requested at runtime. The service still runs.
- An update that changes the profile table (stored-settings version) replaces stored values with the new profile values once; adb-tuned values are lost then. Otherwise stored values survive an update.
- Profile numbers are starting values, tuned by ear on one TV and soundbar.
- When something loud starts after quiet material, about the first second can play slightly above the target.
- Auto-level needs `RECORD_AUDIO`; without it the app uses the fixed makeup.
