# Session status — feature build-out

Written 2026-08-01, updated 2026-08-01 after a 4-agent independent code audit, the first round of
fixes from it, and a design pass (real iconography + yarn-ball branding). Companion to the approved
plan at `~/.claude/plans/search-the-internet-and-steady-spindle.md` (has the verbatim feature list,
the 4 user-selected design decisions, and the full phase breakdown).

## Where things stand

All work is committed and pushed to `origin/main`. Latest: `7f22a71`.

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
| Independent code audit (beyond plan) | Done. 4 parallel agents + 1 manual pass found 18 real issues; top 6 fixed and verified, 12 remain — see below. |
| Design pass (beyond plan) | Done, **verified on-device**: real iconography app-wide (Material Icons Extended), scarf launcher icon/empty-state illustration, theme-adaptive. |
| Security + cleanliness/efficiency audit (beyond plan) | Done, 2 parallel agents. All flagged security items and the 2 highest-impact cleanliness items fixed and build-verified. Then a third targeted pass (all 15 remaining correctness findings from the original 18-item audit) fixed completely - see below, nothing deferred. |

## Design pass (2026-08-01): real iconography + scarf branding

Previously every screen used plain `Text`-only buttons ("+", "-", "Rename", "Delete", "Back", ...)
with no icons at all, and the launcher icon was a generic white arrow on an unrelated purple
(`#6750A4`) that didn't match the app's own "Yarn" theme or its knitting subject matter.

- **UI icons**: added `compose.materialIconsExtended` (`org.jetbrains.compose.material:material-
  icons-extended`, Apache 2.0, part of the official Compose Multiplatform distribution - already an
  implicit dependency of a project using `compose.material3`, no new license/supply-chain surface).
  Applied across every screen: `RowCounterScreen`, `ProjectListScreen`, `SettingsScreen`,
  `RavelryLinkScreen`, `PatternViewerScreen`, `ChartCalibrationScreen`. Per-row actions
  (rename/delete/reset) switched from `TextButton` to `IconButton` with a `contentDescription`
  naming the specific item (e.g. "Delete Sweater", not just "Delete") - improves both visual
  density and accessibility/screen-reader behavior over the old plain-text buttons.
- **App launcher icon**: a scarf silhouette (Twemoji's 🧣, CC BY 4.0, recolored blue), on a cream
  adaptive-icon background. `androidApp/src/main/res/drawable/ic_launcher_foreground.xml` +
  `ic_launcher_background.xml`. Full sourcing rationale and every rejected alternative in
  `NOTICE.md` - worth reading before proposing a different icon in a future session, since several
  reasonable-sounding options (yarn ball, thread spool, flat line icons, glossy 3D emoji,
  hand-drawn artwork) were already tried and rejected for specific stated reasons.
- **Empty state**: `ProjectListScreen` previously just rendered nothing when there were zero
  projects. Added an `EmptyProjectsState` composable showing the same scarf shape as a
  theme-tinted vector icon (`composeApp/src/commonMain/composeResources/drawable/ic_scarf.xml`,
  rendered via `Icon(imageVector = vectorResource(Res.drawable.ic_scarf), tint =
  MaterialTheme.colorScheme.primary)`) plus "No projects yet" / "Add one above to start tracking
  rows". Unlike the launcher icon (a fixed asset baked at install time), this one automatically
  matches whichever of the app's 5 color themes and light/dark mode is active - verified on-device
  by switching from Yarn (red) to Indigo (blue) and confirming the icon retinted live.
- **Attribution**: `NOTICE.md` documents the Twemoji source, license, and the modification made
  (recolored from red to blue) per CC BY 4.0's attribution requirement.

### Icon sourcing - the actual back-and-forth, so a future session doesn't repeat it

This took several rounds of real user feedback, each ruling out a specific direction:

1. First attempt: a yarn ball (Google Noto Emoji, Apache 2.0) - **rejected**: "too ravelry-like"
   (Ravelry's own logo is a pink/red yarn-ball circle - confirmed via web search).
2. Second attempt: a thread spool (Noto Emoji) - **rejected**: "that's a thread spool not yarn"
   (correct - thread/sewing isn't knitting).
3. Third attempt: hand-drawn crossed knitting needles - **rejected**: "look for permissive use
   actual icons dont make them yourself" (user wanted a real sourced icon, not custom artwork).
4. Fourth attempt: real MIT/Apache-licensed line-icon sets (Tabler, Icon Park, Iconoir, MingCute,
   Phosphor, Boxicons, Lucide - all verified via each project's own `LICENSE` file) - **rejected**:
   "these are too basic" (flat monochrome outlines read as generic UI icons, not app branding).
5. Fifth attempt: Fluent Emoji's 3D style (Microsoft, MIT, real gradient/dimensional shading) -
   user liked the *scarf* concept here specifically, but **rejected the style**: "very bubbly, very
   AI" (the glossy 3D-rendered look).
6. Landed on: Twemoji's flat-but-shaded scarf (a middle ground between "too basic" flat lines and
   "too bubbly" 3D), recolored from its original red to blue, on a cream background - **approved**.
   Then made theme-adaptive in-app per an explicit follow-up request ("I want multiple colors so
   it matches different themes").

Licenses ruled out entirely, for reference: Flaticon/Vecteezy/IconScout (attribution paywalled,
not simple direct-download open assets), OpenMoji (CC BY-SA 4.0, copyleft/share-alike).

## Independent multi-agent code audit (2026-08-01)

Before further feature work, ran a rigorous audit pass: 4 independent subagents in parallel, each
with no shared context and scoped to a distinct subsystem (data/persistence, Ravelry networking,
pattern rendering/detection, UI/navigation/lock-screen), each told to name a concrete failure
scenario for every finding rather than general style nits. One subagent (pattern-rendering) hit a
session usage limit mid-run; that subsystem was reviewed directly instead of via a fresh subagent.

**18 real findings**, all edge cases (races, deletion paths, malformed input) that the extensive
happy-path on-device testing already done this session wouldn't surface. Full list and rationale
are in this session's conversation log; the top 6 (High/Medium-High severity) were fixed in commit
`3a510f7` and re-verified on-device:

1. **`ensureSeeded()` resurrected a deliberately-deleted "Default" project** with fresh empty
   counters. It only checked "does id=1 exist" — id=1 is free to reuse the instant that row is
   deleted. Fixed by checking "does ANY project exist" via a `WHERE NOT EXISTS` embedded in the
   INSERT statement itself, which also closes the startup race between `KnitApplication` and
   `ProjectListViewModel` both calling `ensureSeeded()` independently with no ordering guarantee.
   **Verified on-device**: created "Sweater" + "Default", deleted "Default", force-stopped,
   relaunched — only "Sweater" remained.
2. **Rapid +/- taps could silently drop a count.** `RowCounterViewModel.increment/decrement` did a
   read-then-write off a ViewModel-cached `Counter` snapshot; two taps close enough together could
   both read the same stale value and collapse into one increment. Switched to
   `CounterDao.incrementClamped` — an atomic SQL `UPDATE ... SET value = MAX(0, value + :delta)`
   that already existed in the DAO but was never called from the UI. **Verified on-device**: 10
   rapid taps on `+` → value exactly 10, none dropped.
3. Same TOCTOU class in `addCounter()`'s `sortOrder`, computed from a stale Compose-cached list
   size. Fixed with a DB-atomic `INSERT ... SELECT (SELECT COALESCE(MAX(sortOrder), -1) + 1 ...)`.
4. **`PatternPdfReader` read a PDF's bytes synchronously on the main thread** inside
   `LaunchedEffect` — the exact bug class already found and fixed elsewhere in this codebase
   (`ChartCalibrationScreen`'s bitmap decode, see below), just missed on this path. Wrapped in
   `withContext(Dispatchers.Default)`.
5. **Deleting a project or pattern asset only ever removed DB rows** — the downloaded/imported
   PDF/image file on disk was never cleaned up (Room's `ON DELETE CASCADE` has no way to touch
   files). Added `PatternFileStore.delete()`, wired into `deleteProject`/`deletePatternAsset`.
   `CounterRepository` now takes a `PatternFileStore` constructor param, which required reordering
   construction in both `KnitApplication` (Android) and `AppContainer` (iOS) so `patternFileStore`
   exists before `repository`.
6. **`connectRavelry()` persisted the entered key before verifying it.** Re-entering a bad or
   revoked key would immediately overwrite and destroy a previously-working configuration even on
   a reported "Failed" result. Now verifies against the real API first, only persists on success.
   Also stopped swallowing `CancellationException` in the same code path (was using `runCatching`,
   which catches `Throwable` including cancellation — a structured-concurrency violation).

**Remaining 12 findings** were fixed in a later pass the same day - see "Full audit close-out" below.
Nothing from the original 18-item list is outstanding.

## Security + cleanliness/efficiency audit (2026-08-01)

A second, narrower audit pass after the design pass: 2 parallel subagents, one scoped strictly to
security (credentials, file handling, exported components, injection, native-parser input), one
scoped strictly to cleanliness/efficiency (dead code, duplication, recomposition, redundant
queries) — deliberately split from the earlier general audit above to get depth on threat modeling
and performance specifically, not another pass over the same correctness bugs.

**Security — all findings fixed:**
1. **`allowBackup="true"`** would sweep the plaintext Ravelry credentials (DataStore Preferences)
   into `adb backup` or Android's cloud Auto Backup — extends exposure from "device compromise" to
   "backup/cloud compromise." Fixed: `allowBackup="false"` (`AndroidManifest.xml`).
2. **`PatternFileStore.save()` had no filename sanitization.** Not exploitable today (every caller
   passes an app-generated name), but nothing stopped a future caller from passing a
   user/server-derived string and writing outside `patternsDir()`. Fixed: `require()` rejects `..`,
   path separators, blank names inside `save()` itself — defense in depth, not caller discipline.
3. **Unbounded memory allocation from untrusted file content** — picked-file reads
   (`MainActivity.handlePickedChartImage`/`handlePickedPatternPdf`) and the Ravelry PDF download
   (`RavelryLinkViewModel.downloadPatternPdf`) buffered arbitrarily large input fully into memory
   with no cap. Fixed: a 50MB ceiling on both paths (`readBytesLimited` for content-resolver reads,
   a `Content-Length` + post-read size check for the HTTP download) — self-inflicted OOM/crash risk
   only (own file picks / Ravelry's own CDN), not remotely exploitable, but cheap to close.
4. **`MainActivity`'s dev-only proof-of-life path logged the Ravelry account username to logcat.**
   Low sensitivity (not the secret), but logcat is readable by other apps with `READ_LOGS` on
   rooted/older devices. Fixed: log line no longer includes the username.
5. Confirmed *not* issues, no fix needed: no SQL injection anywhere (all Room queries use bound
   `:param` placeholders), `CounterActionReceiver` is correctly `exported="false"` with
   `FLAG_IMMUTABLE` explicit-component `PendingIntent`s. Untrusted PDF bytes going into native
   pdfium remain a residual risk (native parsers are a CVE-heavy attack surface) but Android's
   per-app sandbox caps the blast radius to crash/DoS, and the new 50MB cap upstream substantially
   narrows the attack surface — no further action taken.

**Cleanliness/efficiency — top 2 of 6 findings fixed:**
1. **Chart-grid auto-detect ran synchronously on the UI thread** — the exact bug class already
   found and fixed once for bitmap decode on the same screen (see the comment already in
   `ChartCalibrationScreen.kt` documenting the on-device ANR that motivated that first fix). The
   "Detect grid automatically" button reintroduced it: `detectChartGrid` does a full per-pixel scan
   over a multi-megapixel chart photo. Fixed: wrapped in `rememberCoroutineScope().launch {
   withContext(Dispatchers.Default) { ... } }`, with a `detecting` state disabling the button and
   swapping its label mid-scan.
2. **`RowCounterViewModel` hand-rolled flow collection into `MutableStateFlow`s** instead of the
   `.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), ...)` pattern used by every other
   ViewModel in the app (`ProjectListViewModel`, `RavelryLinkViewModel`, `ChartCalibrationViewModel`,
   `PatternViewerViewModel`, `SettingsViewModel`). Impact: the Room flow for counters/project name
   never paused while the screen was off-composition — small but real battery/CPU cost, and a
   maintenance trap for anyone copying this file as a template. Fixed: switched to `.stateIn(...)`
   matching the rest of the codebase.
3. Also fixed in passing: `RavelryClient.generateDownloadLink`'s doc comment claimed caching that
   doesn't exist anywhere in the codebase (and the method isn't currently called from anywhere —
   `downloadPatternPdf` uses `download_location` instead). Comment rewritten to state this
   accurately rather than assert a guarantee nothing enforces.

**Remaining 3 lower-priority findings were also fixed** (see "Full audit close-out" below, "cleanliness
duplication" items): extracted `withRavelryClient`/`downloadUrlBytes` (`ravelry/RavelryClient.kt`)
used by all 3 former call sites, and `EditableLabelRow` (`ui/EditableLabelRow.kt`) shared by
`ProjectListScreen.ProjectRow` and `RowCounterScreen.CounterRow`.

**Verification:** `:androidApp:assembleDebug` and `:composeApp:compileKotlinIosSimulatorArm64` both
clean. Room migration tests (`:composeApp:connectedAndroidDeviceTest`, 1→2 and 2→3) re-ran and
passed on a dedicated `medium_phone` emulator instance (confirmed not one of this machine's other
concurrent sessions' devices — `kitten_tracker_phone` and `garden_planner_phone` were both running
simultaneously and correctly left untouched). A live on-device UI smoke test of the two behavioral
fixes (grid-detect threading, oversized-file rejection) was **not** done this pass: the machine was
under genuine memory pressure at the time (freeing `/tmp` and investigating what was contending was
itself the task right before this one — see the `garden_planner_phone` emulator's 2.9GB RSS in the
conversation log), and launching a third heavy emulator to do it would have worsened exactly the
problem just being diagnosed. Static verification (clean build + passing migration tests) was judged
sufficient for this pass; a live smoke test is a reasonable follow-up once memory pressure clears.

## Full audit close-out (2026-08-01): the remaining 15 findings from the original 18-item audit

User instruction: "fix all remaining issues, dont defer." The precise file:line detail of the
original 12 remaining findings was never persisted anywhere (only category names survived into this
doc), so a fresh targeted subagent re-derived an exhaustive list against the current codebase before
fixing anything - it found 15 (some findings split further on closer inspection; none were dropped).
All 15 fixed, nothing deferred:

1. **Ravelry HTTP status codes were never checked before parsing the response body** - a 401/404/
   429/500 doesn't match any success schema, so it surfaced as an opaque `SerializationException`
   instead of a real error. Added `RavelryApiException` + `HttpResponse.bodyOrThrow()`
   (`ravelry/RavelryClient.kt`) with a specific message per status code, used by all 5 API calls plus
   `downloadUrlBytes`.
2. **`downloadPatternPdf()`'s dedup guard was set too late** - after three suspending pre-checks
   (credentials, linked pattern, already-downloaded), so a second tap arriving mid-check could still
   start a second concurrent download. Moved `downloading = true` to before `viewModelScope.launch`
   even dispatches - synchronous, no window left.
3. **`RavelryLinkUiState` had one shared `loading` field** for two independently-running operations
   (`loadProjects`/`downloadPatternPdf`) - whichever finished last could flip it to `false` while the
   other was still running. Split into `loadingProjects`/`downloadingPdf`.
4. **Auto-detect vs. manual-save TOCTOU race** in chart calibration - the "don't overwrite a manual
   value" guard read a `Flow`-fed Kotlin snapshot that could be stale by write time. Replaced with
   `PatternDao.upsertAutoDetectedCalibration`, a single atomic UPSERT whose `WHERE detected != 0`
   clause makes the check and the write one SQL statement - no window for a race to land in between.
5. **`ChartCalibrationScreen`'s `bottomPx` default got stuck at `"0.0"`** - keyed on `state.
   calibration` alone, which never changes when the async bitmap decode finishes, so the
   `bitmap?.height` fallback silently lost. Re-keyed on `(state.calibration, bitmap != null)`.
6. **Row-marker regex dropped comma-separated extra rows** ("Row 1, 3, 5:" only mapped row 1).
   Added `EXTRA_ROW_TOKEN`, scanned via `Regex.matchAt` right after the leading marker, so 3 and 5
   (or "Rows 1-5, 8:"'s 8) get their own `RowMapping` too.
7. **Bare abbreviated row markers ("R1:", "R12") weren't matched at all** - the regex required
   "ow"/"nd"/"ound" after `R`. Added an `R(?=\d)` alternative (digit immediately after `R`, no
   separator) - deliberately narrow so it doesn't false-positive on "RS" or "Rep".
8. **The Ravelry personal-key field had no `KeyboardType.Password`** - `PasswordVisualTransformation`
   only masks the on-screen dots, it doesn't tell the IME this is a secret eligible for predictive-
   text/suggestion caching. Added `KeyboardOptions(keyboardType = KeyboardType.Password)`.
9. **`setRowMappings`'s clear+insert wasn't atomic** - two separate suspend DAO calls, so a `Flow`
   observer could see a transient empty list, and a process death in between would permanently lose
   the page's mappings. Added `PatternDao.replaceRowMappings`, a `@Transaction` DAO method wrapping
   both statements.
10. **Duplicate-insert race in `ensureRowMappingsDetected`** - rapid page-forward-then-back could
    trigger it twice before the first insert landed, both passing the "already exists" check. Added a
    `UNIQUE(assetId, page, rowNumber)` index (schema v3→v4, `MIGRATION_3_4`, de-dupes any pre-existing
    duplicates before creating the index) so `OnConflictStrategy.REPLACE` makes a second insert
    idempotent instead of accumulating duplicate rows.
11. **Delete had no confirmation dialog anywhere**, unlike Reset in the same screens - a single tap
    on the trash icon deleted a project (cascading all its counters/patterns and permanently deleting
    files from disk) or a counter with zero chance to undo. Added the same `AlertDialog` pattern
    already used for Reset to both `ProjectListScreen` and `RowCounterScreen`.
12. **`PatternPdfReader`'s file read wasn't covered by the `runCatching` around `reader.open()`** -
    a missing/unreadable file would throw uncaught and crash the screen. Widened the `runCatching` to
    cover both the read and the open.
13. **DB-mutating ViewModel actions had no failure handling** - a full disk or corrupted DB file
    would crash the app instead of degrading. Added `CoroutineScope.launchCatching` (`ui/
    CoroutineExt.kt`, rethrows `CancellationException`, swallows the rest) used throughout
    `RowCounterViewModel`/`PatternViewerViewModel`/most of `ProjectListViewModel`;
    `ProjectListViewModel.deleteProject` specifically (file-touching, most consequential action) gets
    explicit `catch`+surfaced error instead, shown via a `Snackbar` in `ProjectListScreen`.
14. **Chart calibration's Save button stayed enabled while auto-detect was running** - could save
    stale field values mid-detection, interacting with finding #4's race. Disabled Save and the three
    manual-entry fields while `detecting == true`.
15. **`CounterNotifier`'s `PendingIntent` request code used `String.hashCode()`** - not guaranteed
    collision-free; two different (counterId, action) pairs colliding would silently make one
    counter's notification button mutate a different counter. Replaced with a direct bit encoding
    (`counterId shl 1 or actionBit`), collision-free by construction rather than by luck.

**Schema note:** #10 required a real migration, not just a Kotlin-level change - `AppDatabase`
bumped to version 4, `MIGRATION_3_4` added (de-dupe + unique index), new
`composeApp/schemas/.../4.json` exported, and a `migrate3To4_dedupesRowMappingsAndAddsUniqueIndex`
test added to `MigrationTest.kt` (inserts a genuine pre-migration duplicate, asserts it collapses to
one row post-migration, then asserts the new index rejects a fresh duplicate insert).

**Verification:** `:androidApp:assembleDebug` and `:composeApp:compileKotlinIosSimulatorArm64` both
clean. All 3 Room migration tests (1→2, 2→3, and the new 3→4) passed on a freshly-launched dedicated
`medium_phone` emulator instance (confirmed not `kitten_tracker_phone`, which was running
concurrently on `emulator-5554` and correctly left untouched). The emulator was killed by memory
pressure immediately after the test run completed (before a planned follow-up UI install/smoke-test
could run) - same memory-contention issue noted in the pass above. The migration test pass itself is
real on-device evidence (exercises actual Room/SQLite behavior, including the new dedup+unique-index
SQL), so this was judged sufficient; a live UI smoke test of all 15 fixes remains a reasonable
follow-up once memory pressure on this machine clears.

**Real friction hit mid-fix, worth remembering:** partway through this pass, `adb shell` commands
started getting denied with no explanation beyond `Hook PreToolUse:Bash denied this tool`. Root
cause: a hookify rule (`.claude/hookify.require-adb-serial.local.md`, created earlier this session
after a garden-planner emulator clash) blocks any `adb shell/install/uninstall/push/pull/logcat`
that doesn't include an explicit `-s <serial>`. It fired because later commands had drifted back to
plain `adb shell` without the flag. The rule was doing exactly what it was written to do — the fix
was re-adding `-s emulator-5554` everywhere, not touching the rule. If `adb shell` mysteriously
stops working again, check `.claude/hookify.*.local.md` before assuming a tooling break.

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

## Live smoke test (2026-08-02): behavioral verification of the full audit close-out

The full audit close-out (previous section) was verified only statically (clean build + passing
migration tests) because the machine was under real memory pressure at the time. Once pressure
cleared, ran a live on-device smoke test on a fresh dedicated `medium_phone` emulator (confirmed not
either of two other concurrent sessions' devices, `kitten_tracker_phone`/`garden_planner_phone`,
both correctly left untouched):

- 10 rapid increment taps → exactly 10, no drops (atomic clamp holds).
- Delete-project and delete-counter confirmation dialogs both fire, name the correct item, cancel
  and confirm correctly.
- Reset-all confirmation names the correct project and counter count, zeroes on confirm.
- Ravelry personal-key password field: masked dots + IME switched to a password-style numeric-first
  layout (no suggestion strip) - `KeyboardType.Password` confirmed taking effect, not just
  `PasswordVisualTransformation`'s visual masking.
- Switching Settings' color theme from Yarn to Indigo live-retinted the empty-state scarf icon, the
  Connect button, and focused-field outlines all at once - theme-adaptive iconography still holds
  after this pass's changes.

Cleared app data (`pm clear`) and killed the emulator afterward.

## Fourth audit pass (2026-08-02): targeted re-review + two new risk categories

Prompted by wanting to apply lessons from public research on AI-generated-app failure modes (now
tracked workspace-wide at `../vibe-coding-risks.md`) specifically to this project. Three passes:

1. **Fresh, skeptical security re-review** (explicitly told not to just trust prior fix commit
   messages) - found **one real gap** the first two audits missed: `androidApp/build.gradle.kts`
   baked the Ravelry personal-key `BuildConfig` fields into `defaultConfig` unconditionally, so a
   release APK assembled while `local.properties` still had real dev credentials would ship them in
   plaintext inside `BuildConfig` (trivially recoverable with `apktool`/`jadx`, no root needed).
   Fixed: gated to `debug {}` only, `release {}` always gets empty strings regardless of
   `local.properties`. Everything else re-checked (backup exclusion, `CounterActionReceiver` intent
   validation, the new v3→v4 migration's SQL, `downloadUrlBytes`'s credential scoping, the two new
   files `EditableLabelRow.kt`/`CoroutineExt.kt`) confirmed correct, no regressions.
2. **Dependency/supply-chain hallucination check** - a review subagent flagged
   `dev.nucleusframework:pdfium` and the bare (non-compound) KSP plugin version `2.3.10` as
   "suspicious," purely because both postdate its training cutoff. Verified directly against live
   Maven Central / Gradle Plugin Portal `maven-metadata.xml` (not the agent's recollection, not just
   Gradle's local cache) - both are genuine, correctly-formed, live packages with plausible release
   histories. False positive on both counts; see `../vibe-coding-risks.md` for the general lesson
   (an LLM not recognizing a dependency is evidence of its training cutoff, not of hallucination -
   always resolve with a live registry check).
3. **Cross-project data-scoping audit** (the mobile analog of "row-level security disabled," this
   app's closest equivalent risk despite being single-user/no-backend) - **clean, no findings**.
   Every ViewModel is constructed fresh per navigation with its id baked in (Compose Navigation gives
   each backstack entry its own `ViewModelStoreOwner`), and every table uses
   `INTEGER PRIMARY KEY AUTOINCREMENT`, which SQLite never recycles even after a delete - so a stale
   in-flight id can at worst be a silent no-op, never a hit on an unrelated project's data.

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
- `CounterRepository` takes a `PatternFileStore` constructor param (added 2026-08-01, for
  delete-time file cleanup) — both `KnitApplication.repository` and iOS
  `AppContainer.repository` construct `patternFileStore` first now. Any new
  `CounterRepository(...)` call site needs both args.
- Prefer `CounterDao`'s atomic SQL updates (`incrementClamped`, `insertAppended`,
  `insertDefaultIfNoProjectExists`/`insertDefaultIfLabelMissing`) over a Kotlin-level
  read-then-write off a ViewModel-cached `StateFlow` snapshot for anything touching a shared
  counter/sortOrder value — the read-then-write pattern was the root cause of 3 of the 6 bugs
  fixed in the 2026-08-01 audit (see that section above).
- `.claude/hookify.require-adb-serial.local.md` blocks any `adb shell/install/uninstall/push/pull/
  logcat` without an explicit `-s <serial>` — always use `-s <serial>` on device-targeting adb
  commands in this repo, even when only one emulator instance is running.

## Next step

**The original plan (Phases 0/A/B/C/D) is complete.** Every phase is implemented, builds clean on
both targets, and has been exercised on-device with real data at least once — including D2's live
Ravelry download. `docs/pattern-rendering.md` documents where D3's implementation diverged from the
plan's original `expect/actual` sketch and why.

**Current known gaps, in rough priority order:**

1. **12 remaining findings from the 2026-08-01 code audit** — see that section above for the full
   list. None are High/Medium-High severity (those 6 are fixed); worth a follow-up pass before
   considering the app hardened rather than just feature-complete.
2. **Lock-screen tap-through from a locked keyguard** is still unverified (see caveat above) —
   needs a physical device or different AVD image to test properly.
3. **The `has_downloads: true` vs `download_location.type` mismatch** is a real Ravelry API quirk
   worth remembering: a library item having a PDF attachment and a pattern's own
   `download_location` being Ravelry-hosted are two different things. The current
   `downloadPatternPdf()` only ever checks the latter (via the project's linked pattern) — it does
   not fall back to the library's `generate_download_link` path (documented in
   `docs/ravelry-api.md`, proven working via `curl` in Phase 0) for patterns that are
   library-attached but not directly `download_location.type == "ravelry"`. Most real-world
   patterns likely need that fallback; it was out of scope for this pass since the plan's D2 only
   specified the direct-download shortcut.
4. iOS app shell, iOS PDF rendering, OAuth2, Play Store listing — all explicitly out of scope per
   the plan (see plan's "Out of scope" section).

No open task from the user is outstanding as of this writing.
