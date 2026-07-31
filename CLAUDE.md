# Purpose

Android app: knitting row counter + pattern helper.

## Status

Concept stage — no code yet. Stack decided: Kotlin + Jetpack Compose (see memory `android-stack-decision`; checked against this machine's Arch/AUR + licensing constraints, no override). Dev environment ready — Android Studio installed 2026-07-31 (`devel/android-dev-getting-started.md`), SDK setup wizard still pending (interactive, left to user).

## Intent (initial scope, subject to change)

- Row/round counter: increment/decrement, multiple counters per project (e.g. row counter + repeat counter).
- Pattern helper: store/display pattern text or charts, track current position in pattern.
- Persistence across app restarts (in-progress project state).
- Local-only initially — no account/sync requirement assumed unless decided later.

## Conventions

Inherits `devel/CLAUDE.md` (parent workspace conventions: GitHub account `aparna-arr`, SSH remotes, per-project repo).

## Open decisions

- Data model for patterns (plain text vs structured chart/grid).
- Minimum Android API level / target devices.
