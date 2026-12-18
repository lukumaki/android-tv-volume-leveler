# Leveling research notes and next moves (2026-12-13)

Goal (maintainer): a constant loudness at the listener's ear, like normalizing a file, not a louder or flatter wave. The loudness meter plus auto-level is the leveler. The compressor is only a peak catcher.

Sources: the maintainer's pasted research (a static compressor design, speaker EQ arrays, soundbar MOVIE-preset compensation) and the controller's review. None of the EQ numbers were measured; treat them as starting points to judge by ear.

## Verified on the target TV (2026-12-13)
- The meter follows YouTube over HDMI ARC; the auto-level reaches +12 dB for quiet speech and about -3 dB for loud music.
- With the compressor makeup at 0, music read about -18 LUFS and was heard as quieter than speech. Light (-16 dB, 2:1) lowered it less than Auto (-22 dB, 3:1). Heard by the maintainer, backed by the meter log.
- The meter reading did not rise with the applied gain (same dialogue read about -33 LUFS at +12 dB and about -30 at +6 dB): the meter reads before the gain. Indicated, not proven (two moments of one clip).
- YouTube reports CONTENT_TYPE_MOVIE even while playing music (one app, one TV).
- Seen by the maintainer (2026-12-13): videos in the Google TV player report movie; music in the YouTube Music app reports music.
- Netflix (2026-12-13, one movie, test TV): direct PCM output with the HW_AV_SYNC flag, so it skips the session-0 effect; meter NaN.
- Attaching to Netflix's own session is ruled out (checked in Android 14 source, not tried on the TV): AudioFlinger rejects effects on DIRECT threads, MODIFY_AUDIO_ROUTING is signature|privileged|role (no pm grant), and other apps' session ids are hidden. No tunnel property found in getprop on the test TV.

## Take (adopt)
1. Compressor as a peak catcher in all four profiles: ratio about 2:1, attack about 40 ms, release about 400 ms, knee about 12 dB, higher threshold. First test by ear: threshold -10 dB, ratio 2:1, knee 12 dB on Auto.
2. Separate the profiles by auto-level range (Light +-6, Auto +-12, Night +-20). Keep Night's stronger compressor on purpose.
3. Noise floor: the gate/expander idea. The meter already holds the gain below -50 LUFS.
4. Hardware warning: if the external speakers are 4 ohm and the soundbar amp is not rated for that, keep the limiter near -1.5 dB and avoid bass boosts. Not checked (wiring and impedance unknown).
5. Optional "Speaker correction" setting, off by default, filled with values chosen by ear (mids 640 Hz to 2 kHz, treble cut near 10 kHz need new controls). Needs a post-compressor EQ stage the app does not have yet.

## Later, as a hint only
- Music vs film switching via AudioPlaybackCallback content type. Unreliable on this TV (see above).

## Rejected, with reason
- Per-band compressor tilt or a speech-only band: that is the dialogue-enhancer design and made music sound thin. Bands stay identical until the tone is settled. The "separate bass band for the sub" idea falls under this too.
- Static makeup (postGain) as the leveler: cannot level by source loudness.
- "-24 dBFS = -24 LUFS": mixes a threshold unit with a loudness unit.
- Generic ten-band wooden-speaker EQ: unmeasured.

## Soundbar facts given by the maintainer (not verified)
- The soundbar always starts in its MOVIE preset (more bass as a general rule for MOVIE modes).
- Internal speakers disabled; L and R go to external wooden speakers; the soundbar's own sub is still used.
- The sources disagree on where the sub hands off (about 120 to 150 Hz or 160 Hz).

## Order of work
1. Tone test now: Bass -3 and Voice +2 (revert: `--ef bass_cut 0 --ef lift 0`). Soundbar stays on MOVIE.
2. Leveling fix: peak-catcher compressor, tested by ear on the same clip. Setting first, then code with a test.
3. Code: the compressor no longer lowers loud material below the target.
4. Optional later: Speaker correction setting; content-type hint.

## Fix list noticed on the TV
- Adjustment holds at about -1.2 to -1.3 dB during silence (NaN loudness) instead of 0. Harmless, not the design.
- Five-tile screen layout height and focus not yet seen by the maintainer.
- README line "Existing installs keep their stored values" is stale (the migration overrides them once).
