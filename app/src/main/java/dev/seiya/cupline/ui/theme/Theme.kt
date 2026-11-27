package dev.seiya.cupline.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

private val DarkColors = darkColorScheme(
    primary = Orange,
    onPrimary = Cream,
    primaryContainer = Color(0xFF5A1B08),
    onPrimaryContainer = Cream,
    secondary = Pink,
    onSecondary = Ink,
    secondaryContainer = Color(0xFF3A1F16),
    onSecondaryContainer = Cream,
    tertiary = Coral,
    onTertiary = Ink,
    background = Background,
    onBackground = Cream,
    surface = Surface,
    onSurface = Cream,
    surfaceVariant = SurfaceHigh,
    onSurfaceVariant = Muted,
    outline = Color(0xFF4A342C),
    outlineVariant = Color(0xFF33241E),
    error = ErrorRed,
)

private val LightColors = lightColorScheme(
    primary = Orange,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFFFE3D8),
    onPrimaryContainer = Ink,
    secondary = Color(0xFFC2436E),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFFFD9E2),
    onSecondaryContainer = Ink,
    tertiary = Color(0xFFB84A1F),
    onTertiary = Color.White,
    background = Cream,
    onBackground = Ink,
    surface = Color.White,
    onSurface = Ink,
    surfaceVariant = Color(0xFFF3E7DF),
    onSurfaceVariant = Color(0xFF6B5A52),
    outline = Color(0xFFCDBDB4),
    outlineVariant = Color(0xFFE6D9D0),
    error = Color(0xFFB3261E),
)

@Composable
fun CuplineTheme(mode: String = "dark", content: @Composable () -> Unit) {
    val dark = when (mode) {
        "light" -> false
        "system" -> isSystemInDarkTheme()
        else -> true
    }
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as Activity).window
            WindowCompat.getInsetsController(window, view).apply {
                isAppearanceLightStatusBars = !dark
                isAppearanceLightNavigationBars = !dark
            }
        }
    }
    MaterialTheme(
        colorScheme = if (dark) DarkColors else LightColors,
        typography = Typography(),
        content = content,
    )
}
