package com.saush.pulse.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.material3.darkColorScheme
import androidx.compose.ui.graphics.Color

private val PulseColors = darkColorScheme(
    primary = PulsePeach,
    onPrimary = PulseBackground,
    secondary = PulsePeachStrong,
    background = PulseBackground,
    onBackground = PulseText,
    surface = PulseSurface,
    onSurface = PulseText,
    surfaceVariant = PulseSurfaceElevated,
    onSurfaceVariant = PulseTextSecondary,
    outline = PulseBorder,
    error = PulseEndCall,
    onError = Color.White,
)

@Composable
fun PulseTheme(
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = PulseColors,
        content = content,
    )
}

