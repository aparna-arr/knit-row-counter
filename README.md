# knit-row-counter

Android + iOS app for tracking rows/repeats while knitting or crocheting, with optional Ravelry
integration for pulling in pattern PDFs and highlighting your current position in them.

Kotlin Multiplatform + Compose Multiplatform. Android builds and runs today; iOS compiles
(`iosArm64`, `iosSimulatorArm64`) but has no Xcode project yet — see [Status](#status).

## Features

- **Multiple named counters per project** (Row, Repeat, Section, or anything else) with
  independent values, step size, and an optional target.
- **Multiple projects**, each with its own counters, persisted via Room (survives rotation,
  process death, and app restart).
- **Color themes** (5 palettes) with light/dark/system mode.
- **Reset confirmation** — no accidental data loss from a stray tap.
- **Lock-screen counter** (Android): an ongoing notification with `−`/`+` actions so you can
  increment a row count without unlocking your phone.
- **Ravelry integration**: link a project to your Ravelry account, pull in the pattern PDF, and
  browse a downloaded pattern's projects/patterns.
- **Pattern viewing with row tracking**:
  - **Written (line-by-line) patterns**: detects row markers ("Row 12:", "Rnd 7", "Row 3-5 (RS):")
    in a PDF's text layer and highlights the line matching your current counter value.
  - **Chart patterns** (lace/cable/colorwork grids), from a PDF page or an imported photo/
    screenshot: attempts automatic grid-line detection, with mandatory manual top/bottom/row-count
    correction as a fallback — charts vary too much (shaded cells, borderless charts, colorwork)
    to trust automatic detection alone.
- **Works without Ravelry**: patterns can also be imported manually as a PDF or photo/screenshot,
  for patterns from elsewhere or accounts without Ravelry access.
- **Real iconography throughout** (Material Icons Extended, Apache 2.0) plus a yarn-ball app icon
  and empty-state illustration — see [Design assets](#design-assets).

## Status

| Area | Status |
|---|---|
| Android | Builds and runs. Core counters, theming, Ravelry linking/download, and pattern viewing are all verified on-device with real data. |
| iOS | Compiles for both Kotlin/Native targets on Linux (no Mac required for that). No `iosApp/` Xcode project yet, no on-device verification — needs a Mac. |
| Ravelry auth | Personal-key Basic Auth (dev/testing). OAuth2 (user grants access via Ravelry's own consent screen, no manual key) is the intended end-user auth, deliberately deferred as the last implementation step. |
| Code audit | Four independent multi-agent review rounds, all findings fixed, nothing deferred, behaviorally verified on-device. Correctness pass found 18 issues; security/efficiency pass fixed all security items plus top efficiency items; a close-out pass fixed the remaining 15 (schema migration v3→v4 included); a fourth round (fresh skeptical security re-review + dependency-hallucination check + cross-project data-scoping audit) found and fixed one real gap (release-build credential bake-in) and confirmed no data-scoping issues exist. See `docs/session-status.md`. |

See `docs/session-status.md` for a detailed, up-to-date log of what's been built and verified, and
`docs/pattern-rendering.md` / `docs/ravelry-api.md` for design rationale on the two more involved
subsystems.

## Design assets

- **UI icons**: `compose.materialIconsExtended` (part of the official JetBrains Compose
  Multiplatform distribution, Apache 2.0) — every action across the app (back, add, delete, edit,
  reset, download, link, etc.) uses a real icon instead of a text-only button.
- **App launcher icon / empty-state illustration**: a scarf (an actual knitted item — deliberately
  not a yarn ball, which reads too close to Ravelry's own logo), derived from Twemoji (CC BY 4.0),
  recolored. The launcher icon is a fixed blue-on-cream asset; the in-app empty-state version is a
  tinted vector that automatically matches whichever of the app's 5 color themes is active.
- See `NOTICE.md` for full attribution and sourcing rationale, including several icon directions
  that were tried and rejected before landing here.

## Stack

- **Kotlin Multiplatform 2.3.20** + **Compose Multiplatform 1.11.1**
- **AGP 9.2.0** — forces a two-module split, see [Project structure](#project-structure)
- **Room 2.8.4** (relational data) + **DataStore Preferences 1.2.1** (settings) for persistence
- **Ktor 3.5.1** + **kotlinx-serialization** for the Ravelry API client
- **`dev.nucleusframework:pdfium`** for in-app PDF rendering and text-layer extraction
- minSdk 26 / targetSdk 36 / compileSdk 37

Full version rationale and every build-toolchain gotcha hit along the way is in
`docs/kmp-toolchain.md`.

## Project structure

AGP 9 forbids `com.android.application` and `org.jetbrains.kotlin.multiplatform` in the same
module, so the app is split in two:

```
composeApp/   KMP library: commonMain (UI, ViewModels, Room schema, Ravelry client, pattern
              rendering/detection) + androidMain + iosMain actuals
androidApp/   Plain com.android.application module: MainActivity, lock-screen notification,
              file pickers. Depends on composeApp.
iosApp/       Not created yet — needs a Mac to scaffold.
```

## Building

```
./gradlew :androidApp:assembleDebug              # Android debug APK
./gradlew :composeApp:compileKotlinIosSimulatorArm64   # iOS compile check (no Mac needed)
./gradlew :composeApp:connectedAndroidDeviceTest # Room migration tests (needs a connected device/emulator)
```

Ravelry credentials for local development go in a gitignored `local.properties`:

```
ravelry.personal.username=<access key>
ravelry.personal.password=<personal key>
```

Get these from `ravelry.com/pro/developer`. See `docs/ravelry-api.md` for what the personal key
grants and why OAuth2 is the eventual (not current) end-user path.

## Docs

- `docs/ravelry-api.md` — Ravelry API integration reference: auth methods, scopes, rate limits,
  endpoints, the OAuth2/PKCE open question.
- `docs/pattern-rendering.md` — why the PDF rendering layer looks the way it does, and where it
  diverges from the original design sketch.
- `docs/kmp-toolchain.md` — every KMP/AGP9 build failure hit during setup and its fix, with version
  pin rationale.
- `docs/session-status.md` — running log of what's implemented and verified, updated per session.
