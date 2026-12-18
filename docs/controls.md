# Screen and controls

One panel over the bottom of whatever is playing, with the picture slightly dimmed behind it (laid out for 960x540 dp; checked by eye at 1080p, 4K is computed only).

1. **Countdown line:** the panel closes after 8 seconds without a key press, or with Back.
2. **Top row:** "TV Leveler" and a badge ("LEVELING", "OFF", or in amber "Not working: ..." with the reason) on the left. An amber warning appears next to it when something is wrong: surround not set to Never (no stereo PCM), system sounds on, a second leveler installed. On the right: the output (for example "HDMI ARC"), the gain ("gain -2.8 dB", or why the meter is off) and a bar with 0 dB in the middle, spanning the profile's range.
3. **Five cards:** Off, Light, Auto, Night, Dialogue, each with an icon, name and short description. The active card has a check mark and a filled background; focus has a thick blue edge. Off sends only `enabled=false`; another profile sends `preset` and `enabled=true`; the active card sends nothing, so adb-tuned values stay.

Focus starts on the active card; Left/Right move along the row. Voice and Bass have no controls on screen any more: Dialogue carries its own +4 / -4, and `lift` / `bass_cut` can still be set over adb. Trims stored by 1.0 stay until a different profile is chosen.

The panel opens the same way from the app list or from a remote key that launches the app. On first start the app asks once for the microphone permission (`RECORD_AUDIO`, for the loudness meter); the adb grant above also works.

Remote: the test remote is a Bluetooth "Smart BLE Remote". Its AUDIO button arrives as consumer-control scan code 0x000c00a3 (KEY_UNKNOWN). The vendor key layout is unreadable without root. Reassigning a button needs a launcher or mapper that can launch `org.lukumaki.tvleveler` on that key; not yet tested.
