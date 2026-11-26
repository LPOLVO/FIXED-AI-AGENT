package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val DarkColorScheme = darkColorScheme(
    primary = DarkPrimary,
    onPrimary = Color(0xFF003820),
    primaryContainer = Color(0xFF0E4D32),
    onPrimaryContainer = Color(0xFFC8F7DF),
    secondary = DarkSecondary,
    onSecondary = Color(0xFF3E2E00),
    secondaryContainer = Color(0xFF4F3B00),
    onSecondaryContainer = Color(0xFFFFF0BD),
    background = DarkBackground,
    onBackground = TextPrimaryDark,
    surface = DarkSurface,
    onSurface = TextPrimaryDark,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = TextSecondaryDark,
    outline = DarkSurfaceBorder,
    outlineVariant = Color(0xFF2C5642)
)

@Composable
fun NoorAlQuranTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    // Locked permanently to Dark Mode even if system is in Light Mode
    MaterialTheme(
        colorScheme = DarkColorScheme,
        typography = Typography,
        content = content
    )
}
