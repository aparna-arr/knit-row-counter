package com.aparna.knitrowcounter

import androidx.compose.ui.window.ComposeUIViewController
import com.aparna.knitrowcounter.data.CounterRepository
import com.aparna.knitrowcounter.data.DatabaseBuilderFactory
import com.aparna.knitrowcounter.data.buildDatabase
import com.aparna.knitrowcounter.ui.App
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * Process-scoped singleton, mirroring `androidApp`'s `KnitApplication` so both platforms build
 * the database exactly once and from the same code shape. iOS has no `Application` class to hang
 * this off of, so a plain lazy object stands in for it.
 */
object AppContainer {
    val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    val database by lazy { DatabaseBuilderFactory().buildDatabase() }
    val repository by lazy { CounterRepository(database) }

    init {
        applicationScope.launch { repository.ensureSeeded() }
    }
}

/**
 * Shared-code entry point for the (not-yet-created, see plan Phase B) iosApp Xcode project.
 * Exists so `commonMain`'s composables stay wired end-to-end even before a Mac is available to
 * build the actual iOS app shell.
 */
fun MainViewController() = ComposeUIViewController {
    App(AppContainer.repository)
}
