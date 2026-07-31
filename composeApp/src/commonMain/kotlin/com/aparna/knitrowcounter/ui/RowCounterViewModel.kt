package com.aparna.knitrowcounter.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aparna.knitrowcounter.data.Counter
import com.aparna.knitrowcounter.data.CounterRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class RowCounterViewModel(private val repository: CounterRepository) : ViewModel() {

    private val _counters = MutableStateFlow<List<Counter>>(emptyList())
    val counters: StateFlow<List<Counter>> = _counters.asStateFlow()

    init {
        viewModelScope.launch {
            repository.ensureSeeded()
            repository.observeCounters().collect { _counters.value = it }
        }
    }

    fun increment(counter: Counter) = setValue(counter, counter.value + 1)

    fun decrement(counter: Counter) {
        if (counter.value > 0) setValue(counter, counter.value - 1)
    }

    fun resetAll() {
        viewModelScope.launch {
            counters.value.forEach { repository.setValue(it.id, 0) }
        }
    }

    private fun setValue(counter: Counter, value: Int) {
        viewModelScope.launch { repository.setValue(counter.id, value) }
    }
}
