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
- adb to TV works from terminal (device listed by adb devices); keep address/serial out of committed files; adb pull of vendor files denied, use adb shell cat > file
- Scratch: libs, venv (capstone, pyelftools), armdump.py, decompiled DvbTvInputService in session scratchpad only; may be cleared
- Dumpsys: media.audio_flinger prints APAF pipeline topology, per-pipeline filter lists, and HAL KVP command log; media.audio_policy lists devices
- Chain table file on TV: /vendor/tvconfig/bsp/chip/mt5873/audio/model_1/apaf_config/Apaf/ApafPipelineStrategy.conf
- Revert AQ_DigitalOut to Auto: content update sounddb input_source --bind common:s:Auto --where _id=5; effect on: --ez enabled true on local.dialoguemode .DialogueService; AQ_AVC off: --bind common:s:Off --where _id=9
- Commit only when asked; git identity lukumaki noreply; no INTERNET permission

### Key Decisions
- Decision: treat built-in tuner over ARC as unreachable in software — Reason: ARC/SPDIF effect chains hold no leveller, chain file is root-owned vendor file, tuner app hard-codes tunneling
- Decision: no TV setting changes this session — Reason: user said no reverts/changes unless needed
- Decision: Claude runs adb on the TV itself, never asks user — Reason: user correction twice; project CLAUDE.md line 8 edited
- Decision: record verified-on-TV vs static-only separately in docs 2h/2i — Reason: project rule
- Decision: remaining realistic paths are app-based leveling for mixer sources (YouTube, Nova TV) and hardware compressor between TV and soundbar — Reason: analogue out absent, ARC chain has no leveller

<!-- handoff:learnings:end -->
