package com.rundiary.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val Green = Color(0xFF1B7F4E)
private val GreenDark = Color(0xFF4FD48A)
private val TintGreen = Color(0xFFE3F4EB)

private val LightColors = lightColorScheme(
    primary = Green,
    onPrimary = Color.White,
    primaryContainer = TintGreen,
    onPrimaryContainer = Color(0xFF0B3D26),
    secondary = Color(0xFF3A6EA5),
    secondaryContainer = Color(0xFFDCEBFA),
    background = Color(0xFFF8FAF8),
    surface = Color.White,
    surfaceVariant = Color(0xFFECEFEC),
)

private val DarkColors = darkColorScheme(
    primary = GreenDark,
    onPrimary = Color(0xFF05381F),
    primaryContainer = Color(0xFF0E5B37),
    onPrimaryContainer = Color(0xFFCDEEDC),
    secondary = Color(0xFF9CC4F0),
    background = Color(0xFF101412),
    surface = Color(0xFF171C19),
    surfaceVariant = Color(0xFF242A26),
)

@Composable
fun RunDiaryTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = if (isSystemInDarkTheme()) DarkColors else LightColors,
        content = content,
    )
}
