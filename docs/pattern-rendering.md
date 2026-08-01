# PDF/chart pattern rendering (Phase D3+)

## Library

`dev.nucleusframework:pdfium` (Maven Central, real coordinates verified 2026-08-01 by resolving
against `repo1.maven.org` directly - the version number quoted in the project's own README,
`152.0.7934.0b`, does not exist; the actual latest at the time was `152.0.7961.0`, pinned in
`gradle/libs.versions.toml`). It is genuinely Kotlin Multiplatform - one artifact, Android + iOS +
JVM + Web, no per-platform split needed in `composeApp/build.gradle.kts` (just `commonMain`).

## Deviation from the original plan

The plan (`~/.claude/plans/search-the-internet-and-steady-spindle.md`, Phase D3) sketched:

```kotlin
expect class PatternDocument(path: String) {
    val pageCount: Int
    fun renderPage(index: Int, widthPx: Int): ImageBitmap
    fun textLines(index: Int): List<TextLine>
}
```

The real library doesn't support this shape:

- Its low-level `PdfDocument` (the thing that actually calls into pdfium) is `internal` to the
  `:pdfium` module - not part of the public API at all.
- The public entry point, `PdfReaderState`, has an `internal constructor` - it can only be created
  via the `@Composable rememberPdfReaderState()`, which ties document lifetime to a composition.
- `PdfReaderState.renderPage`/`renderThumbnail` are also `internal`. The only public way to render
  a page is the library's own `PdfPage` / `PdfThumbnail` / `PdfReader` composables.

So there is no non-Composable, plain-class surface to put behind an `expect/actual`. Since the
library is already commonMain-multiplatform, an `expect/actual` split wouldn't buy anything anyway
- there's exactly one implementation, used from both platforms.

## What exists instead

- `composeApp/src/commonMain/.../pattern/PatternPdfReader.kt`:
  - `rememberPatternPdfReader(localPath, fileStore): PdfReaderState` - Composable, reads the file
    via `PatternFileStore.read()` and calls `PdfReaderState.open(bytes)`. `PatternFileStore.read()`
    is a plain blocking `Okio` read, so the read is wrapped in `withContext(Dispatchers.Default)`
    inside the `LaunchedEffect` (added 2026-08-01, code-audit finding) - without it, a large PDF
    read blocks the composition's dispatcher the same way a synchronous bitmap decode did in
    `ChartCalibrationScreen` before that got the equivalent fix during D5 on-device verification.
  - `PdfReaderState.textLines(pageIndex): List<TextLine>` - suspend extension, maps
    `pageTextLayout()`'s rect-indexed accessors into a `List<TextLine>`.
- `composeApp/src/commonMain/.../pattern/TextLine.kt` - `text` + `left/top/right/bottom` in PDF
  points, origin bottom-left (the library's native coordinate space - no conversion applied).
- Page rendering itself (D4/D5 UI) will call the library's `PdfPage`/`PdfThumbnail` composables
  directly, passing the `PdfReaderState` from `rememberPatternPdfReader`, rather than going through
  a wrapper `renderPage()` function - there isn't one to wrap.

## Consequence for the "iOS deferred" decision

The user's decision 2 ("PDF = pdfium on Android, iOS deferred") was originally motivated by
avoiding pdfium's iOS cinterop needing a macOS host. That specific risk doesn't apply here - this
library ships a prebuilt iOS implementation, no cinterop step required, and
`:composeApp:compileKotlinIosSimulatorArm64` compiles clean with it on Linux (verified 2026-08-01).
iOS support is therefore free at the library level. The deferral still holds in every other sense
that mattered: no iOS UI wiring, no on-device iOS testing, no `iosApp/` Xcode project - all still
blocked on Mac access, unchanged.
