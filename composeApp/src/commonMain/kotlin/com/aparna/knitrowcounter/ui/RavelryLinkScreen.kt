package com.aparna.knitrowcounter.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.aparna.knitrowcounter.data.PatternAssetKind

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RavelryLinkScreen(
    viewModel: RavelryLinkViewModel,
    onBack: () -> Unit,
    onViewPattern: ((assetId: Long, kind: PatternAssetKind) -> Unit)? = null,
) {
    val state by viewModel.uiState.collectAsState()
    val assets by viewModel.patternAssets.collectAsState()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Link to Ravelry") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
            )
        },
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding).padding(16.dp)) {
            when {
                state.notConfigured ->
                    Text("Add your Ravelry personal key in Settings first, then come back here.")
                state.loadingProjects -> CircularProgressIndicator()
                state.error != null -> {
                    Text("Error: ${state.error}")
                    Button(
                        onClick = { viewModel.loadProjects() },
                        modifier = Modifier.padding(top = 8.dp),
                    ) {
                        Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.padding(end = 4.dp))
                        Text("Retry")
                    }
                }
                state.projects.isEmpty() ->
                    Text("No Ravelry projects found on your account.")
                else -> {
                    Text("Your Ravelry projects", style = MaterialTheme.typography.titleMedium)
                    LazyColumn(modifier = Modifier.weight(1f).padding(top = 8.dp)) {
                        items(state.projects, key = { it.id }) { summary ->
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { viewModel.link(summary) }
                                    .padding(vertical = 12.dp),
                            ) {
                                Text(summary.name ?: "Untitled project")
                                summary.patternName?.let {
                                    Text(it, style = MaterialTheme.typography.bodySmall)
                                }
                            }
                            HorizontalDivider()
                        }
                    }
                }
            }

            state.message?.let {
                Text(it, modifier = Modifier.padding(top = 8.dp))
            }

            Button(
                onClick = { viewModel.downloadPatternPdf() },
                enabled = !state.downloadingPdf,
                modifier = Modifier.fillMaxWidth().padding(top = 16.dp),
            ) {
                Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.padding(end = 4.dp))
                Text(if (state.downloadingPdf) "Downloading…" else "Download pattern PDF")
            }

            if (assets.isNotEmpty() && onViewPattern != null) {
                Text(
                    "Downloaded patterns",
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(top = 16.dp),
                )
                assets.forEach { asset ->
                    TextButton(
                        onClick = { onViewPattern(asset.id, asset.kind) },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Icon(
                            if (asset.kind == PatternAssetKind.PDF) Icons.Filled.PictureAsPdf else Icons.Filled.Image,
                            contentDescription = null,
                            modifier = Modifier.padding(end = 4.dp),
                        )
                        Text("View: ${asset.localPath.substringAfterLast('/')}")
                    }
                }
            }
        }
    }
}
