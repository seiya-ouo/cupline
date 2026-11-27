package dev.seiya.cupline.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val DarkColors = darkColorScheme(
    primary = Orange,
    onPrimary = Cream,
    primaryContainer = Color(0xFF5A1B08),
    onPrimaryContainer = Cream,
    secondary = Pink,
    onSecondary = Ink,
    background = Background,
    onBackground = Cream,
    surface = Surface,
    onSurface = Cream,
    surfaceVariant = SurfaceHigh,
    onSurfaceVariant = Muted,
    outline = Color(0xFF4A342C),
    error = ErrorRed,
)

private val LightColors = lightColorScheme(
    primary = Orange,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFFFE3D8),
    onPrimaryContainer = Ink,
    secondary = Color(0xFFC2436E),
    onSecondary = Color.White,
    background = Cream,
    onBackground = Ink,
    surface = Color.White,
    onSurface = Ink,
    surfaceVariant = Color(0xFFF3E7DF),
    onSurfaceVariant = Color(0xFF6B5A52),
    outline = Color(0xFFCDBDB4),
    error = Color(0xFFB3261E),
)

@Composable
fun CuplineTheme(mode: String = "dark", content: @Composable () -> Unit) {
    val dark = when (mode) {
        "light" -> false
        "system" -> androidx.compose.foundation.isSystemInDarkTheme()
        else -> true
    }
    MaterialTheme(
        colorScheme = if (dark) DarkColors else LightColors,
        typography = Typography(),
        content = content,
    )
}
