package com.aparna.knitrowcounter.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import com.aparna.knitrowcounter.data.PatternFileStore
import com.aparna.knitrowcounter.pattern.decodeImageBitmap
import com.aparna.knitrowcounter.pattern.detectChartGrid
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChartCalibrationScreen(
    viewModel: ChartCalibrationViewModel,
    patternFileStore: PatternFileStore,
    onBack: () -> Unit,
) {
    val state by viewModel.uiState.collectAsState()
    val asset = state.asset
    val coroutineScope = rememberCoroutineScope()
    var detecting by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Chart calibration") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
            )
        },
    ) { padding ->
        if (asset == null) {
            Box(modifier = Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                Text("Loading…")
            }
            return@Scaffold
        }

        // File read + bitmap decode must not run on the composition/main thread - a real chart
        // screenshot is easily 1MB+, and doing this synchronously in `remember` was measured to
        // stall the main thread long enough to trip Android's responsiveness watchdog and get
        // the Activity killed (found via on-device verification 2026-08-01, not simulated).
        var bitmapLoaded by remember(asset.localPath) { mutableStateOf(false) }
        val bitmap: ImageBitmap? by produceState<ImageBitmap?>(initialValue = null, asset.localPath) {
            value = withContext(Dispatchers.Default) {
                runCatching { decodeImageBitmap(patternFileStore.read(asset.localPath)) }.getOrNull()
            }
            bitmapLoaded = true
        }

        // Keyed on (state.calibration, bitmap != null), not state.calibration alone: on an
        // uncalibrated page, first composition runs before produceState's async bitmap decode
        // finishes, so bottomPx's fallback (bitmap?.height) sees null and initializes to "0.0".
        // state.calibration never changes when the bitmap later loads, so a remember keyed only on
        // it would never re-run and bottomPx would stay stuck at "0.0" - the default bottom guide
        // line would draw at the top of the image instead of the image's actual bottom edge.
        // Keying on bitmap-loaded-or-not (a boolean, not the bitmap object itself, so this doesn't
        // re-fire on every recomposition) makes it re-evaluate exactly once when the bitmap first
        // becomes available.
        val bitmapLoadedKey = bitmap != null
        var topPx by remember(state.calibration, bitmapLoadedKey) { mutableStateOf((state.calibration?.gridTopPx ?: 0f).toString()) }
        var bottomPx by remember(state.calibration, bitmapLoadedKey) {
            mutableStateOf((state.calibration?.gridBottomPx ?: bitmap?.height?.toFloat() ?: 0f).toString())
        }
        var rowCount by remember(state.calibration, bitmapLoadedKey) { mutableStateOf((state.calibration?.rowCount ?: 1).toString()) }
        var bottomIsRowOne by remember(state.calibration, bitmapLoadedKey) { mutableStateOf(state.calibration?.bottomIsRowOne ?: true) }

        Column(modifier = Modifier.fillMaxSize().padding(padding).padding(16.dp)) {
            val loadedBitmap = bitmap
            if (loadedBitmap == null) {
                Text(if (bitmapLoaded) "Couldn't decode this image." else "Loading…")
            } else {
                Box(modifier = Modifier.fillMaxWidth().weight(1f)) {
                    Image(
                        bitmap = loadedBitmap,
                        contentDescription = null,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    val top = topPx.toFloatOrNull()
                    val bottom = bottomPx.toFloatOrNull()
                    if (top != null && bottom != null && loadedBitmap.height > 0) {
                        Canvas(modifier = Modifier.fillMaxWidth()) {
                            val scale = size.height / loadedBitmap.height
                            drawLine(
                                color = Color.Red,
                                start = Offset(0f, top * scale),
                                end = Offset(size.width, top * scale),
                                strokeWidth = 3f,
                            )
                            drawLine(
                                color = Color.Cyan,
                                start = Offset(0f, bottom * scale),
                                end = Offset(size.width, bottom * scale),
                                strokeWidth = 3f,
                            )
                        }
                    }
                }

                Text(
                    if (state.calibration?.detected == false) {
                        "Manually corrected - won't be overwritten by auto-detect."
                    } else if (state.calibration?.detected == true) {
                        "Auto-detected. Edit any field below to correct it."
                    } else {
                        "Not calibrated yet."
                    },
                    modifier = Modifier.padding(vertical = 8.dp),
                )

                Button(
                    onClick = {
                        // Same hazard as the bitmap decode above: detectChartGrid does a full
                        // per-pixel scan over a multi-megapixel image and must not run on the
                        // main/composition thread, or it can trip the responsiveness watchdog.
                        detecting = true
                        coroutineScope.launch {
                            val grid = withContext(Dispatchers.Default) { detectChartGrid(loadedBitmap) }
                            detecting = false
                            if (grid != null) {
                                topPx = grid.topPx.toString()
                                bottomPx = grid.bottomPx.toString()
                                rowCount = grid.rowCount.toString()
                                viewModel.runAutoDetect(grid)
                            }
                        }
                    },
                    enabled = !detecting,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.padding(end = 4.dp))
                    Text(if (detecting) "Detecting…" else "Detect grid automatically")
                }

                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedTextField(
                        value = topPx,
                        onValueChange = { topPx = it },
                        label = { Text("Top (px)") },
                        enabled = !detecting,
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedTextField(
                        value = bottomPx,
                        onValueChange = { bottomPx = it },
                        label = { Text("Bottom (px)") },
                        enabled = !detecting,
                        modifier = Modifier.weight(1f),
                    )
                }
                OutlinedTextField(
                    value = rowCount,
                    onValueChange = { rowCount = it },
                    label = { Text("Row count") },
                    enabled = !detecting,
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                )
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text("Row 1 is at the bottom (standard chart reading order)")
                    Switch(checked = bottomIsRowOne, onCheckedChange = { bottomIsRowOne = it }, enabled = !detecting)
                }

                // Disabled while detecting: detectChartGrid runs off-thread and overwrites
                // topPx/bottomPx/rowCount when it completes (see the button above), discarding
                // whatever the user may have typed into these same fields in the meantime. Saving
                // mid-detection would let a save race the in-flight detection result - whichever
                // finishes/lands last silently wins, rather than the user's explicit Save tap.
                Button(
                    onClick = {
                        val top = topPx.toFloatOrNull() ?: return@Button
                        val bottom = bottomPx.toFloatOrNull() ?: return@Button
                        val rows = rowCount.toIntOrNull() ?: return@Button
                        viewModel.saveManual(top, bottom, rows, bottomIsRowOne)
                    },
                    enabled = !detecting,
                    modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
                ) {
                    Icon(Icons.Filled.Save, contentDescription = null, modifier = Modifier.padding(end = 4.dp))
                    Text("Save")
                }
            }
        }
    }
}
