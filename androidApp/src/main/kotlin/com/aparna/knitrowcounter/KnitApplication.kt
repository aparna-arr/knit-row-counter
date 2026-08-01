package com.aparna.knitrowcounter

import android.app.Application
import com.aparna.knitrowcounter.data.ActiveProjectStore
import com.aparna.knitrowcounter.data.AppDatabase
import com.aparna.knitrowcounter.data.CounterRepository
import com.aparna.knitrowcounter.data.DataStoreFactory
import com.aparna.knitrowcounter.data.DatabaseBuilderFactory
import com.aparna.knitrowcounter.data.AppStorageDirFactory
import com.aparna.knitrowcounter.data.NotificationPreferenceStore
import com.aparna.knitrowcounter.data.PatternFileStore
import com.aparna.knitrowcounter.data.RavelrySettingsStore
import com.aparna.knitrowcounter.data.ThemeStore
import com.aparna.knitrowcounter.data.buildDatabase
import com.aparna.knitrowcounter.notification.LockScreenCounterController
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * Application-scoped singletons. Exists so components with no Activity around — the lock-screen
 * notification's BroadcastReceiver (Phase C) chief among them — can reach the database without
 * MainActivity having been created first.
 */
class KnitApplication : Application() {

    val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    val database: AppDatabase by lazy {
        DatabaseBuilderFactory(applicationContext).buildDatabase()
    }

    val patternFileStore: PatternFileStore by lazy {
        PatternFileStore(AppStorageDirFactory(applicationContext))
    }

    val repository: CounterRepository by lazy {
        CounterRepository(database, patternFileStore)
    }

    private val preferencesDataStore by lazy {
        DataStoreFactory(applicationContext).create()
    }

    val activeProjectStore: ActiveProjectStore by lazy { ActiveProjectStore(preferencesDataStore) }

    val themeStore: ThemeStore by lazy { ThemeStore(preferencesDataStore) }

    val notificationPreferenceStore: NotificationPreferenceStore by lazy {
        NotificationPreferenceStore(preferencesDataStore)
    }

    val ravelrySettingsStore: RavelrySettingsStore by lazy {
        RavelrySettingsStore(preferencesDataStore)
    }

    override fun onCreate() {
        super.onCreate()
        // Fire-and-forget: guarantees the default project exists. RowCounterViewModel observes
        // via Flow, so the UI catches up as soon as this commits — no need to block startup on it.
        // Real project selection (Phase B3's ProjectListScreen) supersedes this default.
        applicationScope.launch { repository.ensureSeeded() }

        // Keeps the lock-screen notification (Phase C) in sync with whichever project/counters
        // are active, for as long as the process is alive - not tied to any Activity.
        LockScreenCounterController(this).start(applicationScope)
    }
}
