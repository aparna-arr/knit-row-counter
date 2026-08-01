package com.aparna.knitrowcounter.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aparna.knitrowcounter.data.DarkModePreference
import com.aparna.knitrowcounter.data.NotificationPreferenceStore
import com.aparna.knitrowcounter.data.RavelryCredentials
import com.aparna.knitrowcounter.data.RavelrySettingsStore
import com.aparna.knitrowcounter.data.ThemeSettings
import com.aparna.knitrowcounter.data.ThemeStore
import com.aparna.knitrowcounter.ravelry.RavelryClient
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface RavelryConnectionState {
    data object Idle : RavelryConnectionState
    data object Connecting : RavelryConnectionState
    data class Connected(val username: String) : RavelryConnectionState
    data class Failed(val message: String) : RavelryConnectionState
}

class SettingsViewModel(
    private val themeStore: ThemeStore,
    private val notificationPreferenceStore: NotificationPreferenceStore?,
    private val onRequestNotificationPermission: () -> Unit,
    private val ravelrySettingsStore: RavelrySettingsStore? = null,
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

    val ravelryCredentials: StateFlow<RavelryCredentials> = ravelrySettingsStore
        ?.observeCredentials()
        ?.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), RavelryCredentials())
        ?: MutableStateFlow(RavelryCredentials()).asStateFlow()

    private val _ravelryConnectionState = MutableStateFlow<RavelryConnectionState>(RavelryConnectionState.Idle)
    val ravelryConnectionState: StateFlow<RavelryConnectionState> = _ravelryConnectionState.asStateFlow()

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

    /** Saves the key, then verifies it against the real API and caches the account username
     * that [com.aparna.knitrowcounter.ui.RavelryLinkViewModel] needs for project/library lookups. */
    fun connectRavelry(username: String, password: String) {
        val store = ravelrySettingsStore ?: return
        if (username.isBlank() || password.isBlank()) return
        viewModelScope.launch {
            _ravelryConnectionState.value = RavelryConnectionState.Connecting
            store.setAccessKey(username, password)
            val client = RavelryClient(username, password)
            runCatching { client.currentUser() }
                .onSuccess { response ->
                    store.setAccountUsername(response.user.username)
                    _ravelryConnectionState.value = RavelryConnectionState.Connected(response.user.username)
                }
                .onFailure { error ->
                    _ravelryConnectionState.value = RavelryConnectionState.Failed(error.message ?: "Connection failed")
                }
            client.close()
        }
    }
}
