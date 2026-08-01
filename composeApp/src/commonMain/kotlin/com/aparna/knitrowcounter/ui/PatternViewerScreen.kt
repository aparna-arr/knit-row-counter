package com.aparna.knitrowcounter.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.NavigateBefore
import androidx.compose.material.icons.automirrored.filled.NavigateNext
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.aparna.knitrowcounter.data.PatternFileStore
import com.aparna.knitrowcounter.pattern.rememberPatternPdfReader
import com.aparna.knitrowcounter.pattern.textLines
import dev.nucleusframework.pdfium.PageSize
import dev.nucleusframework.pdfium.PdfPage

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PatternViewerScreen(
    viewModel: PatternViewerViewModel,
    patternFileStore: PatternFileStore,
    onBack: () -> Unit,
) {
    val state by viewModel.uiState.collectAsState()
    val asset = state.asset

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Pattern") },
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

        val reader = rememberPatternPdfReader(asset.localPath, patternFileStore)
        var pageSize by remember { mutableStateOf<PageSize?>(null) }

        LaunchedEffect(reader.pageCount) {
            if (reader.pageCount > 0) viewModel.recordPageCount(reader.pageCount)
        }
        LaunchedEffect(state.page, reader.pageCount) {
            if (reader.pageCount > 0) {
                pageSize = reader.pageSize(state.page)
                viewModel.ensureRowMappingsDetected(state.page, reader.textLines(state.page))
            }
        }

        Column(modifier = Modifier.fillMaxSize().padding(padding)) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TextButton(
                    onClick = { viewModel.setPage(state.page - 1) },
                    enabled = state.page > 0,
                ) {
                    Icon(Icons.AutoMirrored.Filled.NavigateBefore, contentDescription = null, modifier = Modifier.padding(end = 4.dp))
                    Text("Prev")
                }
                Text("Page ${state.page + 1} / ${reader.pageCount.coerceAtLeast(1)}")
                TextButton(
                    onClick = { viewModel.setPage(state.page + 1) },
                    enabled = state.page + 1 < reader.pageCount,
                ) {
                    Text("Next")
                    Icon(Icons.AutoMirrored.Filled.NavigateNext, contentDescription = null, modifier = Modifier.padding(start = 4.dp))
                }
            }

            state.rowCounter?.let { counter ->
                Text(
                    "Tracking \"${counter.label}\" - currently ${counter.value}",
                    modifier = Modifier.padding(horizontal = 8.dp),
                )
            }

            Box(modifier = Modifier.fillMaxWidth().weight(1f).padding(8.dp)) {
                val ratio = pageSize?.aspectRatio ?: 1f
                var boxSize by remember { mutableStateOf(IntSize.Zero) }
                val density = LocalDensity.current

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(ratio)
                        .onSizeChanged { boxSize = it },
                ) {
                    PdfPage(state = reader, pageIndex = state.page, modifier = Modifier.fillMaxWidth())

                    val counterValue = state.rowCounter?.value
                    val ps = pageSize
                    val mapping = if (counterValue != null) {
                        state.rowMappings.firstOrNull { it.rowNumber == counterValue }
                    } else {
                        null
                    }
                    if (mapping != null && ps != null && boxSize.height > 0 && ps.widthPoints > 0f) {
                        // Scale PDF points -> rendered px using the measured box width, then flip
                        // vertically: PDF points have origin bottom-left, Compose y grows down
                        // from the top.
                        val scale = boxSize.width / ps.widthPoints
                        val pageHeightPx = ps.heightPoints * scale
                        val topPx = (pageHeightPx - mapping.lineRectTop * scale)
                            .coerceIn(0f, boxSize.height.toFloat())
                        val bottomPx = (pageHeightPx - mapping.lineRectBottom * scale)
                            .coerceIn(0f, boxSize.height.toFloat())
                        val bandTopPx = minOf(topPx, bottomPx)
                        val bandHeightPx = (maxOf(topPx, bottomPx) - bandTopPx).coerceAtLeast(4f)

                        with(density) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .offset(y = bandTopPx.toDp())
                                    .height(bandHeightPx.toDp())
                                    .background(Color.Yellow.copy(alpha = 0.35f)),
                            )
                        }
                    }
                }
            }

            Button(
                onClick = onBack,
                modifier = Modifier.fillMaxWidth().padding(8.dp),
            ) {
                Icon(Icons.Filled.Close, contentDescription = null, modifier = Modifier.padding(end = 4.dp))
                Text("Close")
            }
        }
    }
}
