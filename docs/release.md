# Release steps

The release APK is signed with the same key as 1.0, so it updates an installed 1.0 or 1.1 release in place. The key and its password file are kept outside the repo (`~/.android-keys/`, never committed; `*.jks` is git-ignored).

1. Bump `versionCode` and `versionName` in `app/build.gradle`. Run `./gradlew testDebugUnitTest`.
2. Build the release with network access: `./gradlew assembleRelease` (without `--offline`; the release lint check needs the `lint-gradle` library). **If the build fails, stop.** The old `app-release-unsigned.apk` stays in `app/build/outputs/apk/release/` and will be signed as if it were new (this happened once, caught only by the file size).
3. Check the file is new: its date is today and `aapt2 dump badging <apk>` shows the new `versionName`.
4. `zipalign -f -p 4 app-release-unsigned.apk aligned.apk`, then `apksigner sign --ks ~/.android-keys/tvleveler.jks --ks-pass file:$HOME/.android-keys/tvleveler.pass --out tv-leveler-<version>.apk aligned.apk`.
5. `apksigner verify --print-certs` must show certificate SHA-256 `25563e54c05ff4e5b7f7eb5cb689433c4afd0767bebc8ce9cf58bc2008403942` (the 1.0 key). No `INTERNET` permission in `aapt2 dump badging`.
6. Tag and upload: `gh release create v<version> tv-leveler-<version>.apk --title "TV Leveler <version>" --notes ...` with the SHA-256 of the file in the notes. Download it again and compare the hash.
7. Update the README download links and `SESSION_LOG.md`.

A debug build has a different signature (debug key). A device with a debug build needs `adb uninstall org.lukumaki.tvleveler` before the release APK goes on; that removes its settings.
