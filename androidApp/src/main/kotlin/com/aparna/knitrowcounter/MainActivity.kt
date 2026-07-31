package com.aparna.knitrowcounter

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.aparna.knitrowcounter.data.CounterRepository
import com.aparna.knitrowcounter.data.DatabaseBuilderFactory
import com.aparna.knitrowcounter.data.buildDatabase
import com.aparna.knitrowcounter.ui.App
import com.aparna.knitrowcounter.ui.RowCounterViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val repository = CounterRepository(DatabaseBuilderFactory(applicationContext).buildDatabase())
        val factory = viewModelFactory {
            initializer { RowCounterViewModel(repository) }
        }

        setContent {
            App(viewModel(factory = factory))
        }
    }
}
