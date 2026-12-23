package com.turbogamebooster.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

/** Identité visuelle propre : anthracite profond + accents cyan « turbo » et violet. */
private val TgbColorScheme = darkColorScheme(
    primary = Color(0xFF00E5A8),
    onPrimary = Color(0xFF001B13),
    secondary = Color(0xFF7C4DFF),
    background = Color(0xFF0E0F14),
    surface = Color(0xFF1B1D26),
    surfaceVariant = Color(0xFF242733),
    onBackground = Color(0xFFF2F3F7),
    onSurface = Color(0xFFF2F3F7),
    error = Color(0xFFFF4D6D)
)

@Composable
fun TurboGameBoosterTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = TgbColorScheme,
        typography = Typography(),
        content = content
    )
}
