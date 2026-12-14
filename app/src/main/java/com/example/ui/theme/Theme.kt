package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val DarkColorScheme = darkColorScheme(
    primary = NeonOrange,
    onPrimary = Color.Black,
    primaryContainer = NeonAmber,
    onPrimaryContainer = Color.Black,
    secondary = CyberCyan,
    onSecondary = Color.Black,
    tertiary = RetroYellow,
    background = DarkAsphalt,
    onBackground = TextLight,
    surface = RetroPanel,
    onSurface = TextLight,
    surfaceVariant = RoadGrey,
    onSurfaceVariant = TextMuted,
    error = BloodRed,
    onError = Color.White
)

@Composable
fun RoadRashTheme(
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = DarkColorScheme,
        typography = Typography,
        content = content
    )
}

