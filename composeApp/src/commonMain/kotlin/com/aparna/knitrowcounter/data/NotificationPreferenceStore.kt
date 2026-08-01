package com.aparna.knitrowcounter.data

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val NOTIFICATIONS_ENABLED_KEY = booleanPreferencesKey("lock_screen_notification_enabled")

/**
 * Whether the lock-screen ongoing-notification counter (Phase C, Android only) is turned on.
 * Lives in commonMain so [com.aparna.knitrowcounter.ui.SettingsScreen] can expose the toggle on
 * both platforms, even though only androidApp acts on it today.
 */
class NotificationPreferenceStore(private val dataStore: DataStore<Preferences>) {

    fun observeEnabled(): Flow<Boolean> = dataStore.data.map { it[NOTIFICATIONS_ENABLED_KEY] ?: false }

    suspend fun setEnabled(enabled: Boolean) {
        dataStore.edit { it[NOTIFICATIONS_ENABLED_KEY] = enabled }
    }
}
