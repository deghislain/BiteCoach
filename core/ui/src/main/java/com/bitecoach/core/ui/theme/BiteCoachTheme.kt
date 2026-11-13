package com.bitecoach.core.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val LightColors = lightColorScheme(
    primary          = Color(0xFF2E7D32),   // green — health / fresh food
    onPrimary        = Color.White,
    primaryContainer = Color(0xFFA5D6A7),
    secondary        = Color(0xFF00695C),
    tertiary         = Color(0xFFF57F17),
    background       = Color(0xFFFAFAFA),
    surface          = Color.White,
)

private val DarkColors = darkColorScheme(
    primary          = Color(0xFF81C784),
    onPrimary        = Color(0xFF1B5E20),
    primaryContainer = Color(0xFF2E7D32),
    secondary        = Color(0xFF4DB6AC),
    tertiary         = Color(0xFFFFCC02),
)

@Composable
fun BiteCoachTheme(
    darkTheme: Boolean = false,
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        content     = content,
    )
}
