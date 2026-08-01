package com.aparna.knitrowcounter.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

/** Overrides just the sizes this app actually uses at odd scale (counter label + huge value). */
val KnitTypography = Typography(
    titleMedium = TextStyle(fontSize = 20.sp, fontWeight = FontWeight.Medium),
    displayLarge = TextStyle(fontSize = 64.sp, fontWeight = FontWeight.Bold),
)
