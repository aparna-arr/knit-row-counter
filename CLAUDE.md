# Purpose

Android + iOS app: knitting row counter + pattern helper.

## Status

Kotlin Multiplatform + Compose Multiplatform scaffold. Android target builds (debug and release);
iOS targets (`iosArm64`, `iosSimulatorArm64`) compile on Linux with no Mac required — actually
running/building an iOS app shell still needs macOS (see Stack below). State persists via Room
(counters survive rotation/process death/restart).

**Pending manual verification** (needs a device/emulator, none attached this session): install the
debug APK, increment counters, force-stop, reopen — values must persist.

## Stack

- **Kotlin Multiplatform 2.3.20** + **Compose Multiplatform 1.11.1**. Chosen over
  Android-only Jetpack Compose once iOS support became a requirement — CMP for iOS went Stable in
  1.8.0 (May 2025); Room/DataStore/ViewModel gained official KMP support the same month. See
  memory `android-stack-decision` (superseded) and the search-backed plan this was implemented
  from for full sourcing.
- **AGP 9.2.0** — forces a two-module split (see below); this is a hard requirement as of AGP 9.0,
  not a style choice.
- **Persistence**: Room 2.8.4 (relational — projects/counters) + DataStore Preferences 1.2.1
  (scalar prefs, not yet used). Room's `BundledSQLiteDriver` is pure Kotlin/Native — no cinterop,
  which is why `iosArm64`/`iosSimulatorArm64` compile without Xcode.
- **minSdk 26** / **targetSdk 36** / **compileSdk 37**. minSdk 26 = 96.1% device reach (April 2026
  Statcounter data via apilevels.com) vs 96.6% at the previous minSdk 24 — the 0.5% cost buys
  adaptive icons and modern background/notification behavior. compileSdk had to go to 37 (one
  above targetSdk) because `androidx.lifecycle` 2.11.0's AAR metadata requires it; targetSdk stays
  at 36, which already satisfies Play's post-2026-08-31 requirement.
- `iosX64` (Intel simulator) is intentionally **not** a target — Compose Multiplatform 1.11.1
  dropped Apple x86_64 entirely, ahead of Kotlin's own September 2026 deprecation.

## Module layout

AGP 9 forbids `com.android.application` + `org.jetbrains.kotlin.multiplatform` in the same module
(a breaking change from AGP 8.x, discovered while implementing this). Structure is therefore:

```
composeApp/   KMP library: commonMain (UI, ViewModel, Room schema) + androidMain + iosMain
androidApp/   Plain com.android.application module: MainActivity only, depends on composeApp
iosApp/       NOT created yet — needs a Mac/macOS CI to scaffold, deliberately deferred
```

`composeApp`'s `commonMain` dependencies that `androidApp` calls directly (compose runtime/ui,
lifecycle-viewmodel-compose) are declared `api`, not `implementation` — Gradle doesn't leak
`implementation` deps to consumers of a library module, which broke the initial build.

Known gotcha hit during implementation: `Dispatchers.IO` needs an explicit
`import kotlinx.coroutines.IO` alongside `import kotlinx.coroutines.Dispatchers` on Kotlin/Native
targets, or it resolves to an inaccessible internal member instead of the public extension
(upstream bug, kotlinx.coroutines#3923/#4568). See `composeApp/.../data/AppDatabase.kt`.

## Data model (v1)

Single seeded `Project` (id 1) with two `Counter` rows ("Row", "Repeat") — mirrors the original
single-screen UI, now backed by Room instead of `remember {}`. Schema supports multiple
projects/counters; multi-project UI is not built. Pattern storage (plain text vs structured
chart/grid) remains undecided and out of scope — the user has said feature scope isn't the current
focus; the Room schema leaves room for a future `Pattern` table FK'd to `Project` without
committing to a shape.

## Conventions

Inherits `devel/CLAUDE.md` (parent workspace conventions: GitHub account `aparna-arr`, SSH remotes,
per-project repo).

## Open decisions

- Data model for patterns (plain text vs structured chart/grid) — deliberately deferred.
- When/how to get iOS CI (GitHub Actions macOS runners vs Xcode Cloud vs borrowed Mac) — see plan.
- Ravelry API integration — public API exists (`ravelry.com/pro/developer`), noted only, not
  pursued.
