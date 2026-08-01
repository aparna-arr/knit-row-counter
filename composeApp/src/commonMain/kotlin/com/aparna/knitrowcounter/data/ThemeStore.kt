package com.aparna.knitrowcounter.data

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

enum class DarkModePreference { SYSTEM, LIGHT, DARK }

data class ThemeSettings(
    val colorThemeId: String = "YARN",
    val darkMode: DarkModePreference = DarkModePreference.SYSTEM,
)

private val COLOR_THEME_KEY = stringPreferencesKey("color_theme_id")
private val DARK_MODE_KEY = stringPreferencesKey("dark_mode_preference")

/** Persists the user's chosen [com.aparna.knitrowcounter.ui.theme.KnitColorTheme] + dark-mode preference. */
class ThemeStore(private val dataStore: DataStore<Preferences>) {

    fun observeSettings(): Flow<ThemeSettings> = dataStore.data.map { prefs ->
        ThemeSettings(
            colorThemeId = prefs[COLOR_THEME_KEY] ?: "YARN",
            darkMode = prefs[DARK_MODE_KEY]?.let { runCatching { DarkModePreference.valueOf(it) }.getOrNull() }
                ?: DarkModePreference.SYSTEM,
        )
    }

    suspend fun setColorTheme(id: String) {
        dataStore.edit { it[COLOR_THEME_KEY] = id }
    }

    suspend fun setDarkMode(preference: DarkModePreference) {
        dataStore.edit { it[DARK_MODE_KEY] = preference.name }
    }
}
