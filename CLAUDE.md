# Project-Specific Rules

- Inherits global rules from ~/.claude/CLAUDE.md.
- Goal: system-wide volume leveler ("night mode") for Android TV. No root.
- Target: Tesla Q55E655GUS, Google TV on Android 14 (MediaTek), HDMI ARC to a soundbar.
- Read `docs/prior_art_comparison.md` before changing the approach.
- Small steps, each verified before the next. Step 1 is a proof of concept: attach the effect, confirm with `adb shell dumpsys media.audio_flinger | grep -A6 "effects for session 0"`, then check by ear on quiet and loud clips. No UI first.
- Run adb commands on the TV yourself over the existing connection; never ask the user to run them. Before any command that changes the TV (a setting write, install, key press), say what it does and give the revert command. Read-only commands need no ask.
- Before any delete, overwrite or hard-to-undo step, warn and give the undo. Every TV setting changed must be reversible, with the revert command stated.
- Keep verified-on-TV facts separate from documented-only facts in notes and README.
- No INTERNET permission and no analytics in the app.
- Git identity: `lukumaki <235595172+lukumaki@users.noreply.github.com>`. Never the real name or Gmail. Commit only when asked.
- Keep TV IP addresses and device identifiers out of committed files.
- Keep `README.md` current: tested devices, the PCM requirement, known limits.

<!-- handoff:learnings:begin -->
## Session Learnings (auto-updated by handoff)

### Implicit Rules
- Stack: Java Android app (minSdk 28, targetSdk 34), Gradle wrapper offline builds with ANDROID_HOME=$HOME/Android/Sdk
- TV adb target: not recorded here (this file is tracked in a public repo); read it from `adb devices`
- Scratchpad for scratch/test builds: /tmp/claude-1000/s/283618817077/scratchpad; not project
- CLAUDE.md: Claude runs adb itself; state each TV-changing command with its revert first; read-only commands need no ask
- CLAUDE.md: commit only when asked; git identity lukumaki noreply; no INTERNET permission; keep device IPs out of committed files
- Revert pattern: settings put global <key> <old>; pm uninstall <pkg>; am start-foreground-service -n org.lukumaki.tvleveler/.LevelerService --ez enabled true
- Leveler intent extras: preset (0 Light, 1 Auto, 2 Night, 3 Dialogue), enabled, restart, lim_thr, comp_*, lift, bass_cut, input_gain
- Session-0 effects on mixer show as registered/enabled columns in dumpsys media.audio_flinger; Visualizer on session 0 is leveler meter

### Key Decisions
- Decision: keep leveler stopped on EON box with settings Auto — Reason: distorts on Light, Dialogue and every test build; clean state is baseline
- Decision: test on same app before uninstall/install — Reason: user chose app2 swap only after same-app tests; later uninstalled all test apps at user request
- Decision: revert box changes stepwise, verify each via settings get or dumpsys — Reason: CLAUDE.md requires reversible TV settings with revert stated
- Decision: test builds use separate package org.lukumaki.tvleveler.mbctest — Reason: keeps installed leveler intact while bisecting
- Decision: treat encoded_surround_output as read-only check after finding 0 vs 1 mismatch — Reason: value changed unexplained between 2026-12-13 and 2026-12-14; doc updated, not overwritten

<!-- handoff:learnings:end -->
