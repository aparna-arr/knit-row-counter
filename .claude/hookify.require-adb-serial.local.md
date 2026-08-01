---
name: require-adb-serial
enabled: true
event: bash
action: block
pattern: adb\s+(shell|install|uninstall|push|pull|logcat)(?!.*-s\s+\S+)
---

**Blocked: `adb` command targets a device action without an explicit `-s <serial>`.**

This machine's Android emulator is shared across concurrent Claude Code sessions testing
different apps (knit-row-counter, garden-planner, kitten-tracker, future KMP apps). Relying on
adb's implicit "only device" default has already caused real incidents: a stray tap landing in a
different project's app, and ambiguity about which emulator instance was targeted, when a second
session launched its own emulator instance concurrently (documented in
`garden-planner/.project_notes/STATUS.md`).

**Before running this command:**
1. Run `adb devices` and note the exact serial(s) currently listed.
2. Re-run the command with `-s <serial>` explicitly, e.g. `adb -s emulator-5554 shell ...`.
3. If more than one serial is listed, do not assume which one is "yours" — confirm via
   `adb -s <serial> shell dumpsys activity recents` or a screenshot before proceeding.

See the `app-dev-toolkit` plugin's `shared-emulator-session` skill for the full safe workflow.
