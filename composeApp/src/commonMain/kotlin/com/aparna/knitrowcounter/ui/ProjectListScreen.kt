package com.aparna.knitrowcounter.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.aparna.knitrowcounter.data.Project
import knit_row_counter.composeapp.generated.resources.Res
import knit_row_counter.composeapp.generated.resources.ic_scarf
import org.jetbrains.compose.resources.vectorResource

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProjectListScreen(
    viewModel: ProjectListViewModel,
    onOpenProject: (Long) -> Unit,
    onOpenSettings: () -> Unit,
) {
    val projects by viewModel.projects.collectAsState()
    val deleteError by viewModel.deleteError.collectAsState()
    var newProjectName by remember { mutableStateOf("") }
    var confirmDeleteProject by remember { mutableStateOf<Project?>(null) }
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(deleteError) {
        deleteError?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearDeleteError()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Your projects") },
                actions = {
                    IconButton(onClick = onOpenSettings) {
                        Icon(Icons.Filled.Settings, contentDescription = "Settings")
                    }
                },
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding).padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedTextField(
                    value = newProjectName,
                    onValueChange = { newProjectName = it },
                    label = { Text("New project name") },
                    modifier = Modifier.weight(1f),
                )
                Button(onClick = {
                    viewModel.createProject(newProjectName)
                    newProjectName = ""
                }) {
                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.padding(end = 4.dp))
                    Text("Add")
                }
            }

            if (projects.isEmpty()) {
                EmptyProjectsState(modifier = Modifier.fillMaxSize().padding(top = 16.dp))
            } else {
                LazyColumn(modifier = Modifier.fillMaxSize().padding(top = 16.dp)) {
                    items(projects, key = { it.id }) { project ->
                        ProjectRow(
                            project = project,
                            onOpen = { onOpenProject(project.id) },
                            onRename = { name -> viewModel.renameProject(project, name) },
                            onDelete = { confirmDeleteProject = project },
                        )
                        HorizontalDivider()
                    }
                }
            }
        }
    }

    // Deleting a project cascades all its counters and pattern assets, and permanently deletes
    // the downloaded/imported PDF/image files from disk (CounterRepository.deleteProject) - the
    // most consequential, least reversible action in this screen, unlike Rename. A stray tap on
    // the trash icon used to delete immediately with no way back.
    confirmDeleteProject?.let { project ->
        AlertDialog(
            onDismissRequest = { confirmDeleteProject = null },
            title = { Text("Delete project?") },
            text = { Text("Delete \"${project.name}\" and all its counters and downloaded patterns? This can't be undone.") },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.deleteProject(project)
                    confirmDeleteProject = null
                }) { Text("Delete") }
            },
            dismissButton = { TextButton(onClick = { confirmDeleteProject = null }) { Text("Cancel") } },
        )
    }
}

@Composable
private fun EmptyProjectsState(modifier: Modifier = Modifier) {
    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            // Scarf silhouette (an actual knitted item, not a yarn ball - see NOTICE.md for why),
            // tinted to the active theme's primary color so it matches all 5 color themes and
            // both light/dark mode, rather than a fixed color baked into the asset.
            Icon(
                imageVector = vectorResource(Res.drawable.ic_scarf),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(64.dp),
            )
            Text(
                "No projects yet",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.padding(top = 12.dp),
            )
            Text(
                "Add one above to start tracking rows",
                style = MaterialTheme.typography.bodyMedium,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 4.dp),
            )
        }
    }
}

@Composable
private fun ProjectRow(
    project: Project,
    onOpen: () -> Unit,
    onRename: (String) -> Unit,
    onDelete: () -> Unit,
) {
    EditableLabelRow(
        label = project.name,
        itemKey = project.id,
        onRename = onRename,
        onDelete = onDelete,
        itemDescription = project.name,
        modifier = Modifier.padding(vertical = 8.dp),
        onLabelClick = onOpen,
    )
}
