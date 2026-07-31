package com.aparna.knitrowcounter

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    RowCounterScreen()
                }
            }
        }
    }
}

@Composable
fun RowCounterScreen() {
    var rowCount by remember { mutableIntStateOf(0) }
    var repeatCount by remember { mutableIntStateOf(0) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(text = "Row", fontSize = 20.sp)
        Text(text = "$rowCount", fontSize = 64.sp)
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            Button(onClick = { if (rowCount > 0) rowCount-- }) { Text("-") }
            Button(onClick = { rowCount++ }) { Text("+") }
        }

        androidx.compose.foundation.layout.Spacer(modifier = Modifier.padding(top = 32.dp))

        Text(text = "Repeat", fontSize = 20.sp)
        Text(text = "$repeatCount", fontSize = 40.sp)
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            Button(onClick = { if (repeatCount > 0) repeatCount-- }) { Text("-") }
            Button(onClick = { repeatCount++ }) { Text("+") }
        }

        androidx.compose.foundation.layout.Spacer(modifier = Modifier.padding(top = 32.dp))

        Button(onClick = {
            rowCount = 0
            repeatCount = 0
        }) { Text("Reset all") }
    }
}
