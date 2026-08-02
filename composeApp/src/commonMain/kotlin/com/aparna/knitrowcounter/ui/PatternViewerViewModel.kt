package com.aparna.knitrowcounter.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aparna.knitrowcounter.data.Counter
import com.aparna.knitrowcounter.data.CounterRepository
import com.aparna.knitrowcounter.data.PatternAsset
import com.aparna.knitrowcounter.data.RowMapping
import com.aparna.knitrowcounter.pattern.TextLine
import com.aparna.knitrowcounter.pattern.detectRowMappings
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

data class PatternViewerUiState(
    val asset: PatternAsset? = null,
    val page: Int = 0,
    /** The counter treated as "current row" for highlighting - the first counter named "Row",
     * falling back to the project's first counter if there isn't one. Null if the project has
     * no counters yet. */
    val rowCounter: Counter? = null,
    val rowMappings: List<RowMapping> = emptyList(),
)

@OptIn(ExperimentalCoroutinesApi::class)
class PatternViewerViewModel(
    private val repository: CounterRepository,
    projectId: Long,
    private val assetId: Long,
) : ViewModel() {

    private val page = MutableStateFlow(0)

    private val asset = repository.observePatternAssets(projectId)
        .map { assets -> assets.firstOrNull { it.id == assetId } }

    private val rowCounter = repository.observeCounters(projectId)
        .map { counters -> counters.firstOrNull { it.label.equals("Row", ignoreCase = true) } ?: counters.firstOrNull() }

    private val rowMappings = page.flatMapLatest { p -> repository.observeRowMappings(assetId, p) }

    val uiState: StateFlow<PatternViewerUiState> = combine(asset, page, rowCounter, rowMappings) { a, p, counter, mappings ->
        PatternViewerUiState(asset = a, page = p, rowCounter = counter, rowMappings = mappings)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), PatternViewerUiState())

    fun setPage(index: Int) {
        page.value = index
    }

    /** Called once per (asset, page) after the PDF's text layer is extracted (D3's
     * PdfReaderState.textLines) - scans for row markers and caches them, unless a previous scan
     * already ran (including one that legitimately found zero markers on a chart-only page:
     * chartCalibration.detected tracks that path instead, see D5). */
    fun ensureRowMappingsDetected(pageIndex: Int, lines: List<TextLine>) {
        viewModelScope.launchCatching {
            val existing = repository.getRowMappings(assetId, pageIndex)
            if (existing.isNotEmpty()) return@launchCatching
            val detected = detectRowMappings(assetId, pageIndex, lines)
            // setRowMappings' clear+insert is now one atomic transaction (PatternDao.
            // replaceRowMappings) and the underlying table has a UNIQUE(assetId, page, rowNumber)
            // index (schema v4) - if this method fires twice concurrently for the same page (e.g.
            // rapid page-forward-then-back before the first call's write lands), both calls still
            // pass the "existing.isNotEmpty()" check above, but the second write is now an
            // idempotent no-op/replace rather than a set of duplicate rows.
            if (detected.isNotEmpty()) repository.setRowMappings(assetId, pageIndex, detected)
        }
    }

    fun recordPageCount(pageCount: Int) {
        viewModelScope.launchCatching {
            val current = asset.first()
            if (current != null && current.pageCount != pageCount) {
                repository.updatePatternAssetPageCount(assetId, pageCount)
            }
        }
    }
}
