package com.aparna.knitrowcounter.data

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val ACTIVE_PROJECT_ID_KEY = longPreferencesKey("active_project_id")

/** Persists which project was last open, so relaunching the app returns to it. */
class ActiveProjectStore(private val dataStore: DataStore<Preferences>) {

    fun observeActiveProjectId(): Flow<Long?> =
        dataStore.data.map { it[ACTIVE_PROJECT_ID_KEY] }

    suspend fun setActiveProjectId(projectId: Long) {
        dataStore.edit { it[ACTIVE_PROJECT_ID_KEY] = projectId }
    }
}

/** Android needs a `Context` to locate the preferences file; iOS uses `NSHomeDirectory()` — same
 * split as [DatabaseBuilderFactory]. */
expect class DataStoreFactory {
    fun create(): DataStore<Preferences>
}
