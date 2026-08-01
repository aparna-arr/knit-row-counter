package com.aparna.knitrowcounter

import androidx.compose.ui.window.ComposeUIViewController
import com.aparna.knitrowcounter.data.ActiveProjectStore
import com.aparna.knitrowcounter.data.AppStorageDirFactory
import com.aparna.knitrowcounter.data.CounterRepository
import com.aparna.knitrowcounter.data.DataStoreFactory
import com.aparna.knitrowcounter.data.DatabaseBuilderFactory
import com.aparna.knitrowcounter.data.PatternFileStore
import com.aparna.knitrowcounter.data.ThemeStore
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
    val patternFileStore by lazy { PatternFileStore(AppStorageDirFactory()) }
    val repository by lazy { CounterRepository(database, patternFileStore) }

    private val preferencesDataStore by lazy { DataStoreFactory().create() }
    val activeProjectStore by lazy { ActiveProjectStore(preferencesDataStore) }
    val themeStore by lazy { ThemeStore(preferencesDataStore) }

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
    App(AppContainer.repository, AppContainer.themeStore)
}
