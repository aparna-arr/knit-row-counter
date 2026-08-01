package com.aparna.knitrowcounter.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aparna.knitrowcounter.data.Counter
import com.aparna.knitrowcounter.data.CounterRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * Counters for a single project. `projectId` is fixed for the lifetime of this ViewModel —
 * switching projects means navigating to a new instance (see plan Phase B3's `ProjectListScreen`
 * / navigation graph), not mutating this one in place.
 */
class RowCounterViewModel(
    private val repository: CounterRepository,
    private val projectId: Long,
) : ViewModel() {

    private val _counters = MutableStateFlow<List<Counter>>(emptyList())
    val counters: StateFlow<List<Counter>> = _counters.asStateFlow()

    private val _projectName = MutableStateFlow("")
    val projectName: StateFlow<String> = _projectName.asStateFlow()

    init {
        viewModelScope.launch {
            repository.touchLastOpened(projectId)
            repository.observeCounters(projectId).collect { _counters.value = it }
        }
        viewModelScope.launch {
            repository.observeProject(projectId).collect { _projectName.value = it?.name ?: "" }
        }
    }

    // Atomic DB-level +/-, not read-then-write off a ViewModel-cached Counter snapshot: two rapid
    // taps could otherwise both read the same stale value and both compute the same new value,
    // silently dropping one of the two taps. incrementClamped also clamps at 0 in SQL, so a rapid
    // decrement below 0 can't race past the floor either.
    fun increment(counter: Counter) = adjust(counter, counter.step)

    fun decrement(counter: Counter) = adjust(counter, -counter.step)

    private fun adjust(counter: Counter, delta: Int) {
        viewModelScope.launch { repository.incrementClamped(counter.id, delta) }
    }

    fun addCounter(label: String) {
        viewModelScope.launch { repository.addCounter(projectId, label) }
    }

    fun deleteCounter(counter: Counter) {
        viewModelScope.launch { repository.deleteCounter(counter) }
    }

    fun renameCounter(counter: Counter, label: String) {
        viewModelScope.launch { repository.renameCounter(counter.id, label) }
    }

    /** Caller is expected to have already confirmed with the user (see plan Phase B5). */
    fun resetAll() {
        viewModelScope.launch { repository.resetProject(projectId) }
    }

    /** Caller is expected to have already confirmed with the user (see plan Phase B5). */
    fun resetOne(counter: Counter) {
        viewModelScope.launch { repository.resetCounter(counter.id) }
    }

}
