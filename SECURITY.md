# Security

TV Leveler runs as a foreground service on a TV and reads the audio mix to measure loudness. Please report problems privately, not in a public issue.

## How to report

Use GitHub's private vulnerability reporting: open the repository's **Security** tab and choose **Report a vulnerability**. Only the maintainer sees it.

## What counts

- Anything that adds network access: the app has no `INTERNET` permission and must not get one.
- Audio or loudness data leaving the app, or being stored.
- The service (`LevelerService`) accepting commands from something other than adb. It is guarded by the `DUMP` permission, which only the adb shell holds.
- A way to make the effect stay on, loud or distorted after the user chose Off.
- A release APK signed with a different key than the previous release, or a published file whose SHA-256 does not match the release notes.

## What does not count

- Needing adb access: installing and tuning the app is done over adb by design.
- Session-0 audio effects being deprecated in Android: a firmware update may break them. This is listed in the README.
