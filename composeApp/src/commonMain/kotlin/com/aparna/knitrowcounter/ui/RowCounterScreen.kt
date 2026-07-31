package com.aparna.knitrowcounter.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aparna.knitrowcounter.data.Counter

@Composable
fun App(viewModel: RowCounterViewModel) {
    MaterialTheme {
        Surface(modifier = Modifier.fillMaxSize()) {
            RowCounterScreen(viewModel)
        }
    }
}

@Composable
fun RowCounterScreen(viewModel: RowCounterViewModel) {
    val counters by viewModel.counters.collectAsState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        counters.forEach { counter ->
            CounterRow(
                counter = counter,
                onIncrement = { viewModel.increment(counter) },
                onDecrement = { viewModel.decrement(counter) },
            )
            Spacer(modifier = Modifier.padding(top = 32.dp))
        }

        Button(onClick = { viewModel.resetAll() }) { Text("Reset all") }
    }
}

@Composable
private fun CounterRow(counter: Counter, onIncrement: () -> Unit, onDecrement: () -> Unit) {
    Text(text = counter.label, fontSize = 20.sp)
    Text(text = "${counter.value}", fontSize = 64.sp)
    Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
        Button(onClick = onDecrement) { Text("-") }
        Button(onClick = onIncrement) { Text("+") }
    }
}
