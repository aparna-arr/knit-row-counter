package com.aparna.knitrowcounter.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import com.aparna.knitrowcounter.data.DarkModePreference

@Composable
fun KnitTheme(
    colorTheme: KnitColorTheme,
    darkModePreference: DarkModePreference,
    content: @Composable () -> Unit,
) {
    val darkMode = when (darkModePreference) {
        DarkModePreference.SYSTEM -> isSystemInDarkTheme()
        DarkModePreference.LIGHT -> false
        DarkModePreference.DARK -> true
    }
    MaterialTheme(
        colorScheme = colorTheme.colorScheme(darkMode),
        typography = KnitTypography,
        content = content,
    )
}
