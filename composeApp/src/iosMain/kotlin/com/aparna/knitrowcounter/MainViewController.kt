package com.aparna.knitrowcounter

import androidx.compose.ui.window.ComposeUIViewController
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.aparna.knitrowcounter.data.CounterRepository
import com.aparna.knitrowcounter.data.DatabaseBuilderFactory
import com.aparna.knitrowcounter.data.buildDatabase
import com.aparna.knitrowcounter.ui.App
import com.aparna.knitrowcounter.ui.RowCounterViewModel

/**
 * Shared-code entry point for the (not-yet-created, see plan Phase B) iosApp Xcode project.
 * Exists so `commonMain`'s composables stay wired end-to-end even before a Mac is available to
 * build the actual iOS app shell.
 */
fun MainViewController() = ComposeUIViewController {
    val repository = CounterRepository(DatabaseBuilderFactory().buildDatabase())
    val factory = viewModelFactory {
        initializer { RowCounterViewModel(repository) }
    }
    App(viewModel(factory = factory))
}
