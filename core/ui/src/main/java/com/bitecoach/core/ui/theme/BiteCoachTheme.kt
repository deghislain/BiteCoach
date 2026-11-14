package com.bitecoach.core.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

// ── Colour schemes ────────────────────────────────────────────────────────────

private val LightColors = lightColorScheme(
    primary          = Color(0xFF2E7D32),   // green — health / fresh food
    onPrimary        = Color.White,
    primaryContainer = Color(0xFFA5D6A7),
    onPrimaryContainer = Color(0xFF002200),
    secondary        = Color(0xFF00695C),
    onSecondary      = Color.White,
    tertiary         = Color(0xFFF57F17),
    onTertiary       = Color.White,
    background       = Color(0xFFFAFAFA),
    onBackground     = Color(0xFF1A1C18),
    surface          = Color.White,
    onSurface        = Color(0xFF1A1C18),
    error            = Color(0xFFB00020),
    onError          = Color.White,
)

private val DarkColors = darkColorScheme(
    primary          = Color(0xFF81C784),
    onPrimary        = Color(0xFF003A00),
    primaryContainer = Color(0xFF2E7D32),
    onPrimaryContainer = Color(0xFFB7F0B1),
    secondary        = Color(0xFF4DB6AC),
    onSecondary      = Color(0xFF003731),
    tertiary         = Color(0xFFFFCC02),
    onTertiary       = Color(0xFF3F2E00),
    background       = Color(0xFF1A1C18),
    onBackground     = Color(0xFFE2E3DC),
    surface          = Color(0xFF1A1C18),
    onSurface        = Color(0xFFE2E3DC),
    error            = Color(0xFFCF6679),
    onError          = Color(0xFF690020),
)

// ── Typography ────────────────────────────────────────────────────────────────

private val BiteCoachTypography = Typography(
    displayLarge = TextStyle(fontSize = 57.sp, fontWeight = FontWeight.Normal, lineHeight = 64.sp),
    headlineLarge = TextStyle(fontSize = 32.sp, fontWeight = FontWeight.SemiBold, lineHeight = 40.sp),
    headlineMedium = TextStyle(fontSize = 28.sp, fontWeight = FontWeight.SemiBold, lineHeight = 36.sp),
    titleLarge = TextStyle(fontSize = 22.sp, fontWeight = FontWeight.Medium, lineHeight = 28.sp),
    titleMedium = TextStyle(fontSize = 16.sp, fontWeight = FontWeight.Medium, lineHeight = 24.sp),
    titleSmall = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.Medium, lineHeight = 20.sp),
    bodyLarge = TextStyle(fontSize = 16.sp, fontWeight = FontWeight.Normal, lineHeight = 24.sp),
    bodyMedium = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.Normal, lineHeight = 20.sp),
    bodySmall = TextStyle(fontSize = 12.sp, fontWeight = FontWeight.Normal, lineHeight = 16.sp),
    labelLarge = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.Medium, lineHeight = 20.sp),
    labelSmall = TextStyle(fontSize = 11.sp, fontWeight = FontWeight.Medium, lineHeight = 16.sp),
)

// ── Theme composable ──────────────────────────────────────────────────────────

/**
 * BiteCoach material theme.
 *
 * Automatically follows the system dark-mode preference unless [darkTheme]
 * is overridden (useful in Compose previews or settings).
 */
@Composable
fun BiteCoachTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        typography  = BiteCoachTypography,
        content     = content,
    )
}
