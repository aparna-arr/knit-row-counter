package com.aparna.knitrowcounter.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.NoteAdd
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.aparna.knitrowcounter.data.Counter

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CounterScreen(
    viewModel: RowCounterViewModel,
    onBack: () -> Unit,
    onLinkRavelry: (() -> Unit)? = null,
    onAddChartImage: (() -> Unit)? = null,
    onAddPatternPdf: (() -> Unit)? = null,
) {
    val counters by viewModel.counters.collectAsState()
    val projectName by viewModel.projectName.collectAsState()
    var newCounterLabel by remember { mutableStateOf("") }
    var confirmResetAll by remember { mutableStateOf(false) }
    var confirmResetCounter by remember { mutableStateOf<Counter?>(null) }
    var addPatternMenuExpanded by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Counters") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    // Manual pattern import - lets someone without a Ravelry account (or with a
                    // pattern from elsewhere) still get chart detection / row highlighting, same
                    // as a Ravelry-downloaded PDF would. Not gated on onLinkRavelry.
                    if (onAddChartImage != null || onAddPatternPdf != null) {
                        IconButton(onClick = { addPatternMenuExpanded = true }) {
                            Icon(Icons.AutoMirrored.Filled.NoteAdd, contentDescription = "Add pattern")
                        }
                        DropdownMenu(
                            expanded = addPatternMenuExpanded,
                            onDismissRequest = { addPatternMenuExpanded = false },
                        ) {
                            onAddPatternPdf?.let { onPdf ->
                                DropdownMenuItem(
                                    text = { Text("PDF file") },
                                    onClick = {
                                        addPatternMenuExpanded = false
                                        onPdf()
                                    },
                                )
                            }
                            onAddChartImage?.let { onImage ->
                                DropdownMenuItem(
                                    text = { Text("Photo / screenshot") },
                                    onClick = {
                                        addPatternMenuExpanded = false
                                        onImage()
                                    },
                                )
                            }
                        }
                    }
                    onLinkRavelry?.let {
                        IconButton(onClick = it) {
                            Icon(Icons.Filled.Link, contentDescription = "Link to Ravelry")
                        }
                    }
                },
            )
        },
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding).padding(16.dp)) {
            LazyColumn(modifier = Modifier.weight(1f)) {
                items(counters, key = { it.id }) { counter ->
                    CounterRow(
                        counter = counter,
                        onIncrement = { viewModel.increment(counter) },
                        onDecrement = { viewModel.decrement(counter) },
                        onRename = { label -> viewModel.renameCounter(counter, label) },
                        onDelete = { viewModel.deleteCounter(counter) },
                        onReset = { confirmResetCounter = counter },
                    )
                    HorizontalDivider()
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedTextField(
                    value = newCounterLabel,
                    onValueChange = { newCounterLabel = it },
                    label = { Text("New counter (e.g. \"Section\")") },
                    modifier = Modifier.weight(1f),
                )
                Button(onClick = {
                    viewModel.addCounter(newCounterLabel)
                    newCounterLabel = ""
                }) {
                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.padding(end = 4.dp))
                    Text("Add")
                }
            }

            Button(
                onClick = { confirmResetAll = true },
                modifier = Modifier.fillMaxWidth().padding(top = 16.dp),
            ) {
                Icon(Icons.Filled.RestartAlt, contentDescription = null, modifier = Modifier.padding(end = 4.dp))
                Text("Reset all")
            }
        }
    }

    if (confirmResetAll) {
        val name = projectName.ifBlank { "this project" }
        AlertDialog(
            onDismissRequest = { confirmResetAll = false },
            title = { Text("Reset all counters?") },
            text = { Text("Reset all ${counters.size} counter(s) in \"$name\" to zero? This can't be undone.") },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.resetAll()
                    confirmResetAll = false
                }) { Text("Reset") }
            },
            dismissButton = { TextButton(onClick = { confirmResetAll = false }) { Text("Cancel") } },
        )
    }

    confirmResetCounter?.let { counter ->
        AlertDialog(
            onDismissRequest = { confirmResetCounter = null },
            title = { Text("Reset counter?") },
            text = { Text("Reset \"${counter.label}\" (currently ${counter.value}) to zero? This can't be undone.") },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.resetOne(counter)
                    confirmResetCounter = null
                }) { Text("Reset") }
            },
            dismissButton = { TextButton(onClick = { confirmResetCounter = null }) { Text("Cancel") } },
        )
    }
}

@Composable
private fun CounterRow(
    counter: Counter,
    onIncrement: () -> Unit,
    onDecrement: () -> Unit,
    onRename: (String) -> Unit,
    onDelete: () -> Unit,
    onReset: () -> Unit,
) {
    var editing by remember { mutableStateOf(false) }
    var editedLabel by remember(counter.id) { mutableStateOf(counter.label) }

    Column(modifier = Modifier.fillMaxWidth().padding(vertical = 16.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (editing) {
                OutlinedTextField(
                    value = editedLabel,
                    onValueChange = { editedLabel = it },
                    modifier = Modifier.weight(1f),
                )
                IconButton(onClick = {
                    onRename(editedLabel)
                    editing = false
                }) {
                    Icon(Icons.Filled.Save, contentDescription = "Save name")
                }
            } else {
                Text(text = counter.label, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                IconButton(onClick = { editing = true }) {
                    Icon(Icons.Filled.Edit, contentDescription = "Rename ${counter.label}")
                }
            }
            IconButton(onClick = onDelete) {
                Icon(Icons.Filled.Delete, contentDescription = "Delete ${counter.label}")
            }
        }

        Text(text = "${counter.value}", style = MaterialTheme.typography.displayLarge)

        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            FilledTonalIconButton(onClick = onDecrement) {
                Icon(Icons.Filled.Remove, contentDescription = "Decrement ${counter.label}")
            }
            FilledTonalIconButton(onClick = onIncrement) {
                Icon(Icons.Filled.Add, contentDescription = "Increment ${counter.label}")
            }
            IconButton(onClick = onReset) {
                Icon(Icons.Filled.RestartAlt, contentDescription = "Reset ${counter.label}")
            }
        }
    }
}
