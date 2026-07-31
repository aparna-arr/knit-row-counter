# Purpose

Android app: knitting row counter + pattern helper.

## Status

Concept stage — no code yet. Stack undecided (Kotlin/Compose vs Flutter — see parent `devel/CLAUDE.md` conventions before deciding).

## Intent (initial scope, subject to change)

- Row/round counter: increment/decrement, multiple counters per project (e.g. row counter + repeat counter).
- Pattern helper: store/display pattern text or charts, track current position in pattern.
- Persistence across app restarts (in-progress project state).
- Local-only initially — no account/sync requirement assumed unless decided later.

## Conventions

Inherits `devel/CLAUDE.md` (parent workspace conventions: GitHub account `aparna-arr`, SSH remotes, per-project repo).

## Open decisions

- Stack: Kotlin + Jetpack Compose vs Flutter.
- Data model for patterns (plain text vs structured chart/grid).
- Minimum Android API level / target devices.
