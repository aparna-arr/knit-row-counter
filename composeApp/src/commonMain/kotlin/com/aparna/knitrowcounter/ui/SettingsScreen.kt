package com.aparna.knitrowcounter.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Link
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.aparna.knitrowcounter.data.DarkModePreference
import com.aparna.knitrowcounter.ui.theme.KnitColorTheme

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(viewModel: SettingsViewModel, onBack: () -> Unit) {
    val settings by viewModel.settings.collectAsState()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Settings") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(padding).padding(16.dp)
                .verticalScroll(rememberScrollState()),
        ) {
            Text("Color theme")
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 24.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                KnitColorTheme.entries.forEach { theme ->
                    FilterChip(
                        selected = settings.colorThemeId == theme.name,
                        onClick = { viewModel.setColorTheme(theme.name) },
                        label = { Text(theme.displayName) },
                    )
                }
            }

            Text("Appearance")
            Column(modifier = Modifier.padding(top = 8.dp)) {
                DarkModePreference.entries.forEach { preference ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .selectable(
                                selected = settings.darkMode == preference,
                                onClick = { viewModel.setDarkMode(preference) },
                            )
                            .padding(vertical = 8.dp),
                    ) {
                        RadioButton(selected = settings.darkMode == preference, onClick = null)
                        Text(
                            text = preference.name.lowercase().replaceFirstChar { it.uppercase() },
                            modifier = Modifier.padding(start = 8.dp),
                        )
                    }
                }
            }

            if (viewModel.notificationToggleAvailable) {
                val notificationsEnabled by viewModel.notificationsEnabled.collectAsState()
                HorizontalDivider(modifier = Modifier.padding(vertical = 24.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Lock screen counter")
                        Text("Show the last-opened project's counter on the lock screen, with +/- buttons.")
                    }
                    Switch(
                        checked = notificationsEnabled,
                        onCheckedChange = { viewModel.setNotificationsEnabled(it) },
                    )
                }
            }

            val credentials by viewModel.ravelryCredentials.collectAsState()
            val connectionState by viewModel.ravelryConnectionState.collectAsState()
            var keyUsername by remember(credentials.accessKeyUsername) {
                mutableStateOf(credentials.accessKeyUsername)
            }
            var keyPassword by remember(credentials.accessKeyPassword) {
                mutableStateOf(credentials.accessKeyPassword)
            }

            HorizontalDivider(modifier = Modifier.padding(vertical = 24.dp))
            Text("Ravelry account")
            Text("Personal API key from ravelry.com/pro/developer. Grants full access to your own account.")
            OutlinedTextField(
                value = keyUsername,
                onValueChange = { keyUsername = it },
                label = { Text("Access key (username)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
            )
            OutlinedTextField(
                value = keyPassword,
                onValueChange = { keyPassword = it },
                label = { Text("Personal key (password)") },
                singleLine = true,
                visualTransformation = PasswordVisualTransformation(),
                // PasswordVisualTransformation only masks the on-screen dots - it doesn't tell
                // the IME this is a secret. Without an explicit Password keyboard type, this key
                // (which grants full Ravelry account access) stays eligible for the IME's
                // predictive-text/suggestion caching.
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
            )
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Button(
                    onClick = { viewModel.connectRavelry(keyUsername, keyPassword) },
                    enabled = connectionState !is RavelryConnectionState.Connecting,
                ) {
                    Icon(Icons.Filled.Link, contentDescription = null, modifier = Modifier.padding(end = 4.dp))
                    Text("Connect")
                }
                val isConnected = connectionState is RavelryConnectionState.Connected ||
                    (connectionState is RavelryConnectionState.Idle && credentials.accountUsername.isNotBlank())
                if (isConnected) {
                    Icon(
                        Icons.Filled.CheckCircle,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(end = 4.dp),
                    )
                }
                Text(
                    when (val state = connectionState) {
                        RavelryConnectionState.Idle ->
                            if (credentials.accountUsername.isNotBlank()) {
                                "Linked to ${credentials.accountUsername}"
                            } else {
                                "Not connected"
                            }
                        RavelryConnectionState.Connecting -> "Connecting…"
                        is RavelryConnectionState.Connected -> "Connected as ${state.username}"
                        is RavelryConnectionState.Failed -> "Failed: ${state.message}"
                    },
                )
            }
        }
    }
}
