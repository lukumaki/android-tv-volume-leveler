# Contributing

## Most useful: a device report

Tell us whether TV Leveler works or distorts on your TV or box. Use the **Device report** issue form. Say what you checked (effect attached, heard by ear, which app) and what you did not.

## Build and test

Needs the Android SDK and JDK 17+. The Gradle wrapper (8.10.2) is included.

```
./gradlew testDebugUnitTest     # unit tests
./gradlew assembleDebug         # APK: app/build/outputs/apk/debug/app-debug.apk
./gradlew lint
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

Package `org.lukumaki.tvleveler`. Releases are made by the maintainer: [docs/release.md](docs/release.md).

## Rules

- **No INTERNET permission and no analytics.** A pull request that adds either will not be merged.
- **Keep verified and documented facts apart.** In the README and notes, "verified on the TV" means someone read it from a device; everything else is marked as documented or inferred.
- **Keep device identifiers out of the repo:** no IP addresses, serial numbers, MAC addresses, account names or home paths in code, notes, screenshots or logs.
- **State the revert** for any TV setting a change or a test touches.
- **A bug fix or new rule gets a test** where it can run without a device (`app/src/test`). Audio behavior still needs a check by ear on a real TV; say so in the pull request.
- Small, focused pull requests. Do not fold unrelated changes into one.
