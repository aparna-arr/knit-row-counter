package com.aparna.knitrowcounter.data

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

data class RavelryCredentials(
    val accessKeyUsername: String = "",
    val accessKeyPassword: String = "",
    /** The real Ravelry account username (e.g. "aarrknits") - distinct from the access-key
     * username above. Filled in after the first successful [com.aparna.knitrowcounter.ravelry.RavelryClient.currentUser]
     * call, since project/library endpoints need it in the URL path. */
    val accountUsername: String = "",
) {
    val isConfigured: Boolean get() = accessKeyUsername.isNotBlank() && accessKeyPassword.isNotBlank()
}

private val ACCESS_KEY_USERNAME = stringPreferencesKey("ravelry_access_key_username")
private val ACCESS_KEY_PASSWORD = stringPreferencesKey("ravelry_access_key_password")
private val ACCOUNT_USERNAME = stringPreferencesKey("ravelry_account_username")

/**
 * Real credential storage for Phase D2, replacing the throwaway `local.properties` ->
 * `BuildConfig` wiring the Ravelry proof-of-life used. DataStore Preferences is unencrypted, same
 * caveat as before - acceptable for a single-user local app with no backend (see
 * docs/ravelry-api.md), but worth remembering if this ever changes.
 */
class RavelrySettingsStore(private val dataStore: DataStore<Preferences>) {

    fun observeCredentials(): Flow<RavelryCredentials> = dataStore.data.map { prefs ->
        RavelryCredentials(
            accessKeyUsername = prefs[ACCESS_KEY_USERNAME] ?: "",
            accessKeyPassword = prefs[ACCESS_KEY_PASSWORD] ?: "",
            accountUsername = prefs[ACCOUNT_USERNAME] ?: "",
        )
    }

    suspend fun setAccessKey(username: String, password: String) {
        dataStore.edit {
            it[ACCESS_KEY_USERNAME] = username
            it[ACCESS_KEY_PASSWORD] = password
        }
    }

    suspend fun setAccountUsername(username: String) {
        dataStore.edit { it[ACCOUNT_USERNAME] = username }
    }
}
