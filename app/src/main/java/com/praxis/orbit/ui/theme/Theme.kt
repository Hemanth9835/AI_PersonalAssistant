package com.praxis.orbit.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val OrbitLightColors = lightColorScheme(
    primary = Color(0xFF1F4E79),
    onPrimary = Color.White,
    secondary = Color(0xFF3E6B89),
    background = Color(0xFFF7F9FC),
    surface = Color.White,
    onBackground = Color(0xFF101828),
    onSurface = Color(0xFF101828)
)

private val OrbitDarkColors = darkColorScheme(
    primary = Color(0xFF8AB4F8),
    onPrimary = Color(0xFF0A1929),
    secondary = Color(0xFF7CA7C9),
    background = Color(0xFF0F141A),
    surface = Color(0xFF18202A),
    onBackground = Color(0xFFE6EDF3),
    onSurface = Color(0xFFE6EDF3)
)

/**
 * Minimal Material 3 theme for Orbit supporting system light and dark modes.
 */
@Composable
fun OrbitTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) OrbitDarkColors else OrbitLightColors
    MaterialTheme(
        colorScheme = colorScheme,
        content = content
    )
}
