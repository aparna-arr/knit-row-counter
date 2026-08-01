package com.aparna.knitrowcounter.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aparna.knitrowcounter.data.DarkModePreference
import com.aparna.knitrowcounter.data.ThemeSettings
import com.aparna.knitrowcounter.data.ThemeStore
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class SettingsViewModel(private val themeStore: ThemeStore) : ViewModel() {

    val settings: StateFlow<ThemeSettings> = themeStore.observeSettings()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), ThemeSettings())

    fun setColorTheme(id: String) {
        viewModelScope.launch { themeStore.setColorTheme(id) }
    }

    fun setDarkMode(preference: DarkModePreference) {
        viewModelScope.launch { themeStore.setDarkMode(preference) }
    }
}
