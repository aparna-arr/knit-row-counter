package com.aparna.knitrowcounter.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aparna.knitrowcounter.data.DarkModePreference
import com.aparna.knitrowcounter.data.NotificationPreferenceStore
import com.aparna.knitrowcounter.data.ThemeSettings
import com.aparna.knitrowcounter.data.ThemeStore
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class SettingsViewModel(
    private val themeStore: ThemeStore,
    private val notificationPreferenceStore: NotificationPreferenceStore?,
    private val onRequestNotificationPermission: () -> Unit,
) : ViewModel() {

    val settings: StateFlow<ThemeSettings> = themeStore.observeSettings()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), ThemeSettings())

    /** Always false, and the toggle stays hidden, when [notificationPreferenceStore] is null
     * (iOS - see plan Phase C, Android-only feature). */
    val notificationsEnabled: StateFlow<Boolean> = notificationPreferenceStore
        ?.observeEnabled()
        ?.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)
        ?: MutableStateFlow(false).asStateFlow()

    val notificationToggleAvailable: Boolean = notificationPreferenceStore != null

    fun setColorTheme(id: String) {
        viewModelScope.launch { themeStore.setColorTheme(id) }
    }

    fun setDarkMode(preference: DarkModePreference) {
        viewModelScope.launch { themeStore.setDarkMode(preference) }
    }

    fun setNotificationsEnabled(enabled: Boolean) {
        val store = notificationPreferenceStore ?: return
        viewModelScope.launch { store.setEnabled(enabled) }
        if (enabled) onRequestNotificationPermission()
    }
}
