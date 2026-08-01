# Session status — feature build-out

Written 2026-08-01, updated 2026-08-01 after D2's live download path and manual PDF/image import
were completed and verified on-device. Companion to the approved plan at
`~/.claude/plans/search-the-internet-and-steady-spindle.md` (has the verbatim feature list, the 4
user-selected design decisions, and the full phase breakdown).

## Where things stand

All work is committed and pushed to `origin/main`. Latest: `2ccde04`, plus an uncommitted-at-time-
of-writing manual PDF/image import feature (see below) — check `git log` for the actual latest.

**Every phase in the original plan (0/A/B/C/D) is implemented, builds clean on both targets, and
has been exercised on-device at least once — including D2's live Ravelry download, previously the
only unverified piece.** Beyond-plan addition: manual PDF/image import so the app works without a
Ravelry account at all.

| Phase | Status |
|---|---|
| 0 — sample patterns | Done. `samples/` (gitignored) has 2 real Ravelry PDFs + 3 PNG renders. |
| A — application container | Done, verified. |
| B1 — schema v1→v2 | Done, migration test passes on device. |
| B2 — multi-project repo/DAO | Done, verified. |
| B3 — navigation + screens | Done, verified. |
| B4 — theming | Done, verified on device (5 themes, light/dark/system). |
| B5 — reset confirmation | Done, verified on device. |
| Migration tests | Done — `:composeApp:connectedAndroidDeviceTest` passes, both 1→2 and 2→3. |
| C — lock-screen notification | Done, **partially** verified (see caveat below). |
| D1 — schema v2→v3 | Done, verified via migration test + live use. |
| D2 — Ravelry linking UI | Done, **verified on-device with a real account and a real download** — see below. |
| D3 — PDF abstraction | Done, **verified on-device**: pdfium renders `lace_bay_shawlette.pdf`, page count correct. |
| D4 — written line tracking | Done, **verified on-device**: row-marker regex finds "Row 1 (RS):"/"Row 2 (WS):"; highlight band lands exactly on the matching line for the active Row counter value, and correctly shows nothing when no marker matches. |
| D5 — chart grid detection | Done, **verified on-device**: auto-detect correctly returns nothing on a non-grid page (no false positive); manual top/bottom/row-count entry saves with `detected=false` and survives an app relaunch. |
| Manual pattern import (beyond plan) | Done, **verified on-device**: "Add pattern" menu on the Counters screen offers PDF (via `OpenDocument`) or photo/screenshot (existing `PickVisualMedia`), independent of any Ravelry link. |

### D2 live verification (2026-08-01) and the bug it found

Connected live to the real `aarrknits` Ravelry account via the Settings screen (Basic Auth,
personal key) — confirmed "Connected as aarrknits". Linked the account's one real project
("Sunrise Coaster"); its pattern turned out to be externally-hosted, which the app correctly
detected and surfaced as an error (`Pattern is hosted externally (external) — download it in a
browser`) rather than silently failing — that's real, correct handling of a real API response, not
a gap.

To exercise the success path, found a different pattern already in the account's Ravelry
library with a real downloadable PDF (`Sunflower Cup Coasters`, `product_attachment_id 1676612`,
`download_location.type == "ravelry"`) via direct API calls, and pointed the local test project at
it via a DB edit (same `run-as`+`sqlite3` technique used for D3–D5, not a UI action — this does not
touch the live Ravelry account). Tapping "Download pattern PDF" then failed with:

```
CLEARTEXT communication to www.ravelry.com not permitted by network security policy
```

**Real bug, fixed (commit `2ccde04`):** `download_location.url` from Ravelry's own API comes back
as plain `http://`, but Android's default network security config blocks cleartext by default
(targetSdk 28+). Confirmed via `curl -I` that the same path serves `https://` fine and 302s to a
signed download URL — fixed by rewriting the scheme before the request rather than adding a
cleartext exception. Re-tested: downloaded file was exactly 374737 bytes (matches Ravelry's
reported attachment size exactly), and pdfium rendered it correctly in the pattern viewer ("Page 1
/ 3", real pattern content confirmed via screenshot).

This is the only remaining item from the previous "Next step" section, and it is now closed.

### Two real bugs found and fixed during D verification (commit `7247778`)

1. **Crash**: the pattern-asset "View" list always routed to the PDF viewer regardless of asset
   kind. Opening an IMAGE asset fed a PNG into pdfium's native parser, which SIGABRT'd the whole
   process. Fixed by threading `PatternAssetKind` through the navigation callback so IMAGE routes
   to `chart-calibration` and PDF routes to `pattern-viewer`.
2. **Main-thread stall**: `ChartCalibrationScreen` decoded the chart bitmap synchronously inside
   `remember { }`, blocking the main thread long enough (~1MB PNG) to trip Android's responsiveness
   watchdog and force-finish the Activity. Fixed with `produceState` on `Dispatchers.Default`.

Neither bug was catchable by `./gradlew compile*`/`assembleDebug` — both only surfaced running the
actual app on a device.

### How D3–D5 were verified without live Ravelry credentials

Bypassed the Ravelry OAuth/personal-key flow entirely (see memory `ravelry-auth-roadmap` — OAuth2
is deferred; personal-key is dev-only and wasn't worth fighting through ADB for this pass): pulled
the on-device Room DB via `run-as` + `cat`, inserted `PatternAsset` rows for the sample PDFs/PNG
with the host's `sqlite3`, pushed the DB back. Confirms the DB tolerates an external edit + reopen
cleanly, as a side effect.

### Emulator note

Verification ran on a **second, isolated AVD** (`medium_phone_verify`, cloned from `medium_phone`
via `cp -r ~/.android/avd/medium_phone.avd ...` + a hand-edited `.ini`/`config.ini`, since
`avdmanager` isn't installed) on its own port (`5558`), specifically to avoid clashing with another
session driving the primary `medium_phone` AVD concurrently. The clone was deleted and the instance
killed at the end of the session — nothing persists from it.

## Verification caveats (things claimed but NOT fully proven)

1. **Lock-screen tap-through is unverified.** The notification posts correctly and renders with
   `−`/`+` actions (confirmed visually + via `dumpsys notification`), but I could not verify that
   tapping those buttons *from the locked keyguard* works without an unlock prompt. Every
   synthetic `adb shell input swipe` on this AVD put the display to sleep instead of revealing
   keyguard notifications — reproduced in every direction/origin, so it's an emulator
   input-injection quirk, not app behavior. Needs a physical device or a different AVD image.
   Fallback if unlock turns out to be required: keyguard-visible Activity
   (`setShowWhenLocked` + `setTurnScreenOn`).
2. ~~D2 has never been run.~~ **Resolved 2026-08-01** — see "D2 live verification" above. Live
   account, live download, real bug found and fixed.
3. ~~No migration test for 2→3.~~ **Resolved 2026-08-01.** `MigrationTest.kt` now covers both.
   Found and fixed a real test-isolation bug in the process: both test methods used the same
   on-device db filename (`migration-test.db`), and `MigrationTestHelper` doesn't delete a leftover
   file from a prior test — so whichever test ran second inherited the first test's *final* schema
   version and failed with a bogus downgrade error ("migration from 3 to 1 required"). Fixed with a
   `@Before` that deletes the db (`.db`/`-wal`/`-shm`/`-journal`) before each test.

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
  `nohup ~/Android/Sdk/emulator/emulator -avd medium_phone -no-snapshot-load &`. If it's already in
  use by another session, clone it first (see "Emulator note" above) rather than sharing one
  instance — concurrent input on a shared AVD interleaves unpredictably.
- `dev.nucleusframework:pdfium`'s README quotes a version (`152.0.7934.0b`) that doesn't exist on
  Maven Central — resolve the real latest via `curl .../maven-metadata.xml` before trusting a
  version number from that project's docs. The library itself is real and genuinely multiplatform
  (Android/iOS/JVM/Web, one artifact, no per-platform split needed).
- `dev.nucleusframework:pdfium`'s public API is Compose-bound (`rememberPdfReaderState()` is
  `@Composable`; `PdfReaderState`'s constructor and `renderPage` are `internal`) — there is no
  plain-class document object to put behind an `expect/actual`, unlike the plan originally
  sketched. See `docs/pattern-rendering.md` for the full rationale and what got built instead.
- Feeding a non-PDF file into `PdfReaderState.open()` doesn't throw a catchable Kotlin exception —
  it `SIGABRT`s the whole process from native pdfium code. Any code path that opens a `PatternAsset`
  as a PDF must be certain of `kind == PatternAssetKind.PDF` first; there's no recovering from the
  wrong kind at the pdfium layer.
- Decoding a real (~1MB+) bitmap synchronously inside a Composable's `remember { }` is not just
  "a bit janky" — it's large enough to trip Android's main-thread responsiveness watchdog and get
  the Activity force-finished. Always `produceState`/coroutine-dispatch image decode work.
- Ravelry OAuth/personal-key is not worth fighting through for on-device verification of features
  that don't specifically test Ravelry itself — inserting `PatternAsset` rows directly via
  `run-as` + `sqlite3` (pull db, edit, push back) is faster and just as valid for testing D3–D5.

## Next step

**The original plan (Phases 0/A/B/C/D) is complete.** Every phase is implemented, builds clean on
both targets, and has been exercised on-device with real data at least once — including D2's live
Ravelry download, the last unverified piece. `docs/pattern-rendering.md` documents where D3's
implementation diverged from the plan's original `expect/actual` sketch and why.

Remaining known gaps, none blocking, none currently requested:

1. **Lock-screen tap-through from a locked keyguard** is still unverified (see caveat above) —
   needs a physical device or different AVD image to test properly.
2. **The `has_downloads: true` vs `download_location.type` mismatch** is a real Ravelry API quirk
   worth remembering: a library item having a PDF attachment and a pattern's own
   `download_location` being Ravelry-hosted are two different things. The current
   `downloadPatternPdf()` only ever checks the latter (via the project's linked pattern) — it does
   not fall back to the library's `generate_download_link` path (documented in
   `docs/ravelry-api.md`, proven working via `curl` in Phase 0) for patterns that are
   library-attached but not directly `download_location.type == "ravelry"`. Most real-world
   patterns likely need that fallback; it was out of scope for this pass since the plan's D2 only
   specified the direct-download shortcut.
3. iOS app shell, iOS PDF rendering, OAuth2, Play Store listing — all explicitly out of scope per
   the plan (see plan's "Out of scope" section).

No open task from the user is outstanding as of this writing.
