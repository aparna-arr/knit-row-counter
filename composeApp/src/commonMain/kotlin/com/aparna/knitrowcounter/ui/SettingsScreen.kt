package com.aparna.knitrowcounter.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.aparna.knitrowcounter.data.DarkModePreference
import com.aparna.knitrowcounter.ui.theme.KnitColorTheme

/** The Ravelry personal-key field lands here in Phase D2, replacing the throwaway
 * `local.properties` -> `BuildConfig` wiring. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(viewModel: SettingsViewModel, onBack: () -> Unit) {
    val settings by viewModel.settings.collectAsState()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Settings") },
                navigationIcon = { TextButton(onClick = onBack) { Text("Back") } },
            )
        },
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding).padding(16.dp)) {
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
        }
    }
}
