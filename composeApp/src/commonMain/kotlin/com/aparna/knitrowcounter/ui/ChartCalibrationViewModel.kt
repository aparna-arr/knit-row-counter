package com.aparna.knitrowcounter.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aparna.knitrowcounter.data.ChartCalibration
import com.aparna.knitrowcounter.data.CounterRepository
import com.aparna.knitrowcounter.data.PatternAsset
import com.aparna.knitrowcounter.pattern.DetectedGrid
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class ChartCalibrationUiState(
    val asset: PatternAsset? = null,
    val calibration: ChartCalibration? = null,
)

/**
 * One page of one [PatternAsset]'s chart-grid calibration. [detected] on the stored
 * [ChartCalibration] distinguishes an automatic guess ([runAutoDetect]) from a user-entered/
 * corrected value ([saveManual]) - per the user's decision 3, a manual edit must win permanently
 * and is never silently overwritten by a later detection pass. [runAutoDetect] therefore refuses
 * to run once a manual calibration already exists for this page.
 */
class ChartCalibrationViewModel(
    private val repository: CounterRepository,
    projectId: Long,
    private val assetId: Long,
    private val page: Int,
) : ViewModel() {

    private val asset = repository.observePatternAssets(projectId)
        .map { assets -> assets.firstOrNull { it.id == assetId } }

    val uiState: StateFlow<ChartCalibrationUiState> = combine(
        asset,
        repository.observeChartCalibration(assetId, page),
    ) { a, c -> ChartCalibrationUiState(asset = a, calibration = c) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), ChartCalibrationUiState())

    fun runAutoDetect(grid: DetectedGrid?) {
        if (grid == null) return
        // The "don't overwrite a manual value" guard used to be a Kotlin-level check here
        // (`if (current?.detected == false) return`) against a Flow-fed snapshot that could be
        // stale by the time the write below actually landed - see
        // PatternDao.upsertAutoDetectedCalibration's doc comment for the race this caused and how
        // the atomic SQL WHERE clause on that method closes it. bottomIsRowOne still reads the
        // current snapshot, but only as a fallback default for a brand-new row - it doesn't
        // participate in the manual-vs-auto race, so a stale read here is harmless.
        viewModelScope.launch {
            repository.setAutoDetectedChartCalibration(
                assetId = assetId,
                page = page,
                gridTopPx = grid.topPx,
                gridBottomPx = grid.bottomPx,
                rowCount = grid.rowCount,
                bottomIsRowOne = uiState.value.calibration?.bottomIsRowOne ?: true,
            )
        }
    }

    fun saveManual(topPx: Float, bottomPx: Float, rowCount: Int, bottomIsRowOne: Boolean) {
        viewModelScope.launch {
            repository.setChartCalibration(
                ChartCalibration(
                    assetId = assetId,
                    page = page,
                    gridTopPx = topPx,
                    gridBottomPx = bottomPx,
                    rowCount = rowCount.coerceAtLeast(1),
                    bottomIsRowOne = bottomIsRowOne,
                    detected = false,
                ),
            )
        }
    }
}
