package com.aparna.knitrowcounter.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aparna.knitrowcounter.data.Counter
import com.aparna.knitrowcounter.data.CounterRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

/**
 * Counters for a single project. `projectId` is fixed for the lifetime of this ViewModel —
 * switching projects means navigating to a new instance (see plan Phase B3's `ProjectListScreen`
 * / navigation graph), not mutating this one in place.
 */
class RowCounterViewModel(
    private val repository: CounterRepository,
    private val projectId: Long,
) : ViewModel() {

    val counters: StateFlow<List<Counter>> = repository.observeCounters(projectId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val projectName: StateFlow<String> = repository.observeProject(projectId)
        .map { it?.name ?: "" }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "")

    init {
        viewModelScope.launchCatching { repository.touchLastOpened(projectId) }
    }

    // Atomic DB-level +/-, not read-then-write off a ViewModel-cached Counter snapshot: two rapid
    // taps could otherwise both read the same stale value and both compute the same new value,
    // silently dropping one of the two taps. incrementClamped also clamps at 0 in SQL, so a rapid
    // decrement below 0 can't race past the floor either.
    fun increment(counter: Counter) = adjust(counter, counter.step)

    fun decrement(counter: Counter) = adjust(counter, -counter.step)

    private fun adjust(counter: Counter, delta: Int) {
        viewModelScope.launchCatching { repository.incrementClamped(counter.id, delta) }
    }

    fun addCounter(label: String) {
        viewModelScope.launchCatching { repository.addCounter(projectId, label) }
    }

    fun deleteCounter(counter: Counter) {
        viewModelScope.launchCatching { repository.deleteCounter(counter) }
    }

    fun renameCounter(counter: Counter, label: String) {
        viewModelScope.launchCatching { repository.renameCounter(counter.id, label) }
    }

    /** Caller is expected to have already confirmed with the user (see plan Phase B5). */
    fun resetAll() {
        viewModelScope.launchCatching { repository.resetProject(projectId) }
    }

    /** Caller is expected to have already confirmed with the user (see plan Phase B5). */
    fun resetOne(counter: Counter) {
        viewModelScope.launchCatching { repository.resetCounter(counter.id) }
    }

}
