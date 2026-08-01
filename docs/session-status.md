# Session status — feature build-out

Written 2026-08-01. Companion to the approved plan at
`~/.claude/plans/search-the-internet-and-steady-spindle.md` (has the verbatim feature list,
the 4 user-selected design decisions, and the full phase breakdown).

## Where things stand

All work is committed and pushed to `origin/main`. Latest: `a9494ad`.

| Phase | Status |
|---|---|
| 0 — sample patterns | Done. `samples/` (gitignored) has 2 real Ravelry PDFs + 3 PNG renders. |
| A — application container | Done, verified. |
| B1 — schema v1→v2 | Done, migration test passes on device. |
| B2 — multi-project repo/DAO | Done, verified. |
| B3 — navigation + screens | Done, verified. |
| B4 — theming | Done, verified on device (5 themes, light/dark/system). |
| B5 — reset confirmation | Done, verified on device. |
| Migration tests | Done — `:composeApp:connectedAndroidDeviceTest` passes. |
| C — lock-screen notification | Done, **partially** verified (see caveat below). |
| D1 — schema v2→v3 | Done, builds. **No migration test yet for 2→3.** |
| D2 — Ravelry linking UI | Done, builds. **Not yet run on device.** |
| D3 — PDF abstraction | Not started. |
| D4 — written line tracking | Not started. |
| D5 — chart grid detection | Not started. |

## Verification caveats (things claimed but NOT fully proven)

1. **Lock-screen tap-through is unverified.** The notification posts correctly and renders with
   `−`/`+` actions (confirmed visually + via `dumpsys notification`), but I could not verify that
   tapping those buttons *from the locked keyguard* works without an unlock prompt. Every
   synthetic `adb shell input swipe` on this AVD put the display to sleep instead of revealing
   keyguard notifications — reproduced in every direction/origin, so it's an emulator
   input-injection quirk, not app behavior. Needs a physical device or a different AVD image.
   Fallback if unlock turns out to be required: keyguard-visible Activity
   (`setShowWhenLocked` + `setTurnScreenOn`).
2. **D2 has never been run.** It compiles for both targets, but no Ravelry link/download has been
   exercised on-device through the new UI. The underlying API calls were validated separately via
   `curl` during Phase 0.
3. **No migration test for 2→3.** `MigrationTest.kt` only covers 1→2. Add a 2→3 case before
   trusting the pattern tables on an upgraded install.

## Real bug found and fixed during Phase C

Toggling the lock-screen switch on and granting `POST_NOTIFICATIONS` in the same gesture races:
the first `notify()` is enqueued before the grant lands and is silently **blocked**
(`numBlocked=1`, `numPostedByApp=0` in `dumpsys notification`). The Flow-driven controller
recovers on the next state change, so it self-heals, but the very first post after granting is
lost. Worth revisiting if it feels unresponsive in real use.

## Key facts to not re-derive

- **`download_location`** exists on `GET /patterns/{id}.json` — `{type, free, url}`. When
  `type == "ravelry"` it's a direct authenticated download with **no rate limit**, which sidesteps
  `generate_download_link`'s documented 100/day cap. When `type == "external"` the pattern lives
  off-Ravelry (blog/shop) and can't be fetched via the API at all. This field is *not* in
  `docs/ravelry-api.md` — that doc predates the discovery.
- The Ravelry **access-key username ≠ the account username**. Project/library endpoints need the
  account username (`aarrknits`) in the URL path; it comes back from `/current_user.json` and is
  cached by `RavelrySettingsStore.accountUsername`.
- `navigation-compose` is the JetBrains fork (`org.jetbrains.androidx.navigation:2.9.2`), not the
  AndroidX one. Nav args are read via `backStackEntry.arguments?.read { getLong(...) }` —
  `androidx.savedstate.read`, since plain `getLong` doesn't resolve on iOS.
- Room `MigrationTestHelper` still needs real Instrumentation on Android even though it's
  otherwise commonized, so migration tests live in `androidDeviceTest`, not a host test. Requires
  `withDeviceTestBuilder` in the `androidLibrary` block (AGP9 doesn't wire it by default).
- Anything `androidApp` touches directly must be `api(...)` not `implementation(...)` in
  `composeApp`'s `commonMain` — bit us twice (compose/lifecycle, then datastore).
- `PasswordVisualTransformation` is in `androidx.compose.ui.text.input`, not `material3`.
- Emulator: AVD `medium_phone`, launched with
  `nohup ~/Android/Sdk/emulator/emulator -avd medium_phone -no-snapshot-load &`.

## Next step

D3 — `expect/actual PatternDocument` (pageCount / renderPage / textLines). Android actual backed
by pdfium (`dev.nucleusframework:pdfium`, which gives line-level text rects — the reason it was
chosen over the platform `PdfRenderer`); iOS actual throws, to keep
`:composeApp:compileKotlinIosSimulatorArm64` passing on Linux. That compile check is the guard on
the user's "pdfium on Android, defer iOS" decision and must keep passing.
