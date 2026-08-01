# Purpose

Android + iOS app: knitting row counter + pattern helper.

## Status

Kotlin Multiplatform + Compose Multiplatform scaffold. Android target builds (debug and release);
iOS targets (`iosArm64`, `iosSimulatorArm64`) compile on Linux with no Mac required — actually
running/building an iOS app shell still needs macOS (see Stack below). State persists via Room
(counters survive rotation/process death/restart — verified on-device: incremented Row/Repeat,
force-stopped, relaunched, values held). Ravelry personal-key Basic Auth also verified on-device
against a live account (`GET /current_user.json` succeeded) — see Ravelry section below.

Both verifications used a local Android emulator (AVD `medium_phone`), not yet re-tested on iOS
(no Mac available).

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
- **Networking**: Ktor 3.5.1 (client-core/auth/content-negotiation, `okhttp` engine on Android,
  `darwin` engine on iOS) + kotlinx-serialization 1.11.0 — added for the Ravelry client. Engine
  selection is automatic per-platform via Ktor's own mechanism; `commonMain` code never references
  `okhttp`/`darwin` directly.

## Module layout

AGP 9 forbids `com.android.application` + `org.jetbrains.kotlin.multiplatform` in the same module
(a breaking change from AGP 8.x, discovered while implementing this). Structure is therefore:

```
composeApp/   KMP library: commonMain (UI, ViewModel, Room schema, RavelryClient) + androidMain + iosMain
androidApp/   Plain com.android.application module: MainActivity + a dev-only Ravelry proof-of-life
              call on launch (see Ravelry section below), depends on composeApp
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

## Reference docs

- `docs/ravelry-api.md` — full Ravelry API integration reference: auth methods, scopes, rate
  limits, endpoints, PKCE gap, open unknowns. Read before touching any Ravelry code.
- `docs/kmp-toolchain.md` — why the KMP toolchain looks the way it does: version pins with
  rationale, every build failure hit during the AGP9 restructure and its fix, verification log.
- **Canonical source going forward: `app-dev-toolkit` plugin (`kmp-dev-framework`)** —
  `kmp-gotcha-reference` skill before debugging any build failure, `on-device-verify` before
  marking UI/behavior work done, `data-licensing-audit` before adding a data source,
  `shared-emulator-session` before on-device verification (`../app-dev-toolkit/`).

## Open decisions

- Data model for patterns (plain text vs structured chart/grid) — deliberately deferred.
- When/how to get iOS CI (GitHub Actions macOS runners vs Xcode Cloud vs borrowed Mac) — see plan.
- **Ravelry API integration — decided, phased, v1 proof-of-life done:**
  - **v1 (current plan): personal-key Basic Auth.** Covers everything investigated — pattern
    lookup, linking a local `Project` to the user's own Ravelry project/pattern (`GET
    /projects/{username}/list.json`, `GET /people/{username}/library/search.json`), and PDF
    library downloads (`library-pdf` permission is automatic with a personal key, no scope
    request needed). Full account access by design (Ravelry's own framing: "intended for personal
    projects") — acceptable since the app is single-user with no backend. No OAuth flow, no
    `client_secret` storage problem, no redirect URI to register.
  - **Verified 2026-07-31**: `RavelryClient.currentUser()` (Ktor, `composeApp/.../ravelry/`)
    called `GET /current_user.json` against a live (fresh, empty) Ravelry account with personal-key
    Basic Auth and returned the correct username, confirmed on-device via Toast + logcat. Real
    account, real network call — not mocked.
  - **Current credential wiring is throwaway dev-only**, not the shipped design: keys live in
    `local.properties` (gitignored, never committed) → `BuildConfig` fields → read once in
    `MainActivity`. Real UX still needed: an in-app settings screen storing the key via DataStore
    Preferences (already a dependency, otherwise unused) so the app doesn't require editing a
    local file to use Ravelry features.
  - **Future goal: OAuth2**, only needed if the app ever supports Ravelry accounts other than the
    developer's own. Blocked on an unresolved question, not just unimplemented: Ravelry's OAuth2
    docs never mention PKCE, and a mobile app with no backend is a "public" OAuth client with
    nowhere safe to hold `client_secret`. One real precedent exists (an iOS app using OAuthSwift,
    custom-scheme redirect `appname://oauth-callback/ravelry`, secret embedded in app code, no
    PKCE, no stated concern about it) — that's an accepted-risk approach, not a solved one. Decide
    between accepting that same risk or proxying the token exchange through a backend before
    building this. Full scope/token details in `docs/ravelry-api.md`.
  - Natural data-model fit either way: a `Pattern` table (FK'd to `Project`, see Data model note
    above) storing the Ravelry pattern ID/reference — not yet implemented.
