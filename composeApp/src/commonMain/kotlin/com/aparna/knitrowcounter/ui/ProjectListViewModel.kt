package com.aparna.knitrowcounter.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aparna.knitrowcounter.data.CounterRepository
import com.aparna.knitrowcounter.data.Project
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class ProjectListViewModel(private val repository: CounterRepository) : ViewModel() {

    val projects: StateFlow<List<Project>> = repository.observeProjects()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _deleteError = MutableStateFlow<String?>(null)

    /** Set if [deleteProject] fails - unlike the other actions here, deletion touches the
     * filesystem (deletes downloaded/imported pattern files) as well as the DB, is the single
     * most consequential and least reversible action in this screen, and has something concrete
     * to tell the user about if it fails ("the file couldn't be deleted") - worth surfacing rather
     * than silently swallowing like [createProject]/[renameProject]. */
    val deleteError: StateFlow<String?> = _deleteError.asStateFlow()

    fun clearDeleteError() {
        _deleteError.value = null
    }

    init {
        // First launch only: no-op once the default project already exists.
        viewModelScope.launchCatching { repository.ensureSeeded() }
    }

    fun createProject(name: String) {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return
        viewModelScope.launchCatching { repository.createProject(trimmed) }
    }

    fun renameProject(project: Project, name: String) {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return
        viewModelScope.launchCatching { repository.renameProject(project.id, trimmed) }
    }

    fun deleteProject(project: Project) {
        viewModelScope.launch {
            try {
                repository.deleteProject(project)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _deleteError.value = e.message ?: "Couldn't delete \"${project.name}\""
            }
        }
    }
}
