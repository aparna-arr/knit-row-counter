package com.aparna.knitrowcounter.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color

enum class KnitColorTheme(val displayName: String) {
    YARN("Yarn"),
    WOOL("Wool"),
    INDIGO("Indigo"),
    FOREST("Forest"),
    MONO("Mono"),
}

private val YarnLight = lightColorScheme(
    primary = Color(0xFFB3261E),
    secondary = Color(0xFF775652),
    tertiary = Color(0xFF6D5E0F),
)
private val YarnDark = darkColorScheme(
    primary = Color(0xFFFFB4A9),
    secondary = Color(0xFFE7BDB7),
    tertiary = Color(0xFFDBC66C),
)

private val WoolLight = lightColorScheme(
    primary = Color(0xFF7C5800),
    secondary = Color(0xFF6F5B40),
    tertiary = Color(0xFF51643F),
)
private val WoolDark = darkColorScheme(
    primary = Color(0xFFF9BD3F),
    secondary = Color(0xFFDCC2A0),
    tertiary = Color(0xFFB6CCA1),
)

private val IndigoLight = lightColorScheme(
    primary = Color(0xFF415F91),
    secondary = Color(0xFF565F71),
    tertiary = Color(0xFF705575),
)
private val IndigoDark = darkColorScheme(
    primary = Color(0xFFAAC7FF),
    secondary = Color(0xFFBEC6DC),
    tertiary = Color(0xFFDDBCE0),
)

private val ForestLight = lightColorScheme(
    primary = Color(0xFF3D6836),
    secondary = Color(0xFF53634E),
    tertiary = Color(0xFF386569),
)
private val ForestDark = darkColorScheme(
    primary = Color(0xFFA1D397),
    secondary = Color(0xFFBBCAB4),
    tertiary = Color(0xFFA1CFD3),
)

private val MonoLight = lightColorScheme(
    primary = Color(0xFF5E5E5E),
    secondary = Color(0xFF5D5D5D),
    tertiary = Color(0xFF5A5D52),
)
private val MonoDark = darkColorScheme(
    primary = Color(0xFFC7C7C7),
    secondary = Color(0xFFC6C6C6),
    tertiary = Color(0xFFC3C6BA),
)

fun KnitColorTheme.colorScheme(darkMode: Boolean): ColorScheme = when (this) {
    KnitColorTheme.YARN -> if (darkMode) YarnDark else YarnLight
    KnitColorTheme.WOOL -> if (darkMode) WoolDark else WoolLight
    KnitColorTheme.INDIGO -> if (darkMode) IndigoDark else IndigoLight
    KnitColorTheme.FOREST -> if (darkMode) ForestDark else ForestLight
    KnitColorTheme.MONO -> if (darkMode) MonoDark else MonoLight
}
