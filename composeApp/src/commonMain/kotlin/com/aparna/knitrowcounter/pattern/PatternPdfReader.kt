package com.aparna.knitrowcounter.pattern

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import com.aparna.knitrowcounter.data.PatternFileStore
import dev.nucleusframework.pdfium.PdfReaderState
import dev.nucleusframework.pdfium.rememberPdfReaderState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Loads a [com.aparna.knitrowcounter.data.PatternAsset.localPath] into a pdfium PdfReaderState,
 * hoisted for the composable's lifetime. Page rendering uses the library's own PdfPage /
 * PdfThumbnail composables directly (see docs/pattern-rendering.md for why this doesn't follow
 * the original plan's `expect/actual PatternDocument(pageCount/renderPage/textLines)` shape -
 * PdfReaderState's constructor and renderPage are `internal`, so the public surface is this
 * Compose-bound state holder, not a plain data class we can wrap in expect/actual).
 */
@Composable
fun rememberPatternPdfReader(localPath: String, fileStore: PatternFileStore): PdfReaderState {
    val reader = rememberPdfReaderState()
    LaunchedEffect(localPath) {
        // fileStore.read() is a plain blocking file read (Okio FileSystem.read), not dispatched
        // off-thread on its own. LaunchedEffect runs on the composition's dispatcher (effectively
        // main), so without this withContext a large PDF read blocks the UI thread the same way a
        // synchronous bitmap decode did elsewhere in this codebase (see ChartCalibrationScreen,
        // fixed after tripping Android's responsiveness watchdog) - same bug class, different file
        // type, found in review rather than on-device this time.
        val bytes = withContext(Dispatchers.Default) { fileStore.read(localPath) }
        // A manually-imported or Ravelry-downloaded file could be a corrupt/truncated/non-PDF
        // file (wrong file picked, interrupted download). Uncaught, pdfium's open() throwing here
        // would crash the LaunchedEffect's coroutine and take the screen down with it. Swallow and
        // leave the reader unopened instead - PatternViewerScreen/ChartCalibrationScreen already
        // treat `pageCount == 0` as "nothing to show yet" throughout, so this degrades to that
        // same already-handled state rather than a new one.
        runCatching { reader.open(bytes) }
    }
    return reader
}

/** Line-level text runs of [pageIndex], in PDF-point coordinates (origin bottom-left). */
suspend fun PdfReaderState.textLines(pageIndex: Int): List<TextLine> {
    val layout = pageTextLayout(pageIndex) ?: return emptyList()
    return (0 until layout.rectCount).map { i ->
        TextLine(
            text = layout.text(i),
            left = layout.left(i),
            top = layout.top(i),
            right = layout.right(i),
            bottom = layout.bottom(i),
        )
    }
}
