package com.example.efootballbooster.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

// Always dark: this is a gaming theme, so we ignore the phone's light mode
private val Colors = darkColorScheme(
    primary = NeonBlue,
    onPrimary = DeepSpaceBlack,
    background = DeepSpaceBlack,
    onBackground = TextPrimary,
    surface = MidnightBlue,
    onSurface = TextPrimary,
    surfaceVariant = MidnightBlue,
    onSurfaceVariant = TextSecondary,
    error = AlertRed
)

@Composable
fun EFootballBoosterTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = Colors, content = content)
}
