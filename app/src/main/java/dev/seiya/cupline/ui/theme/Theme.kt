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

data class ThemeAccent(
    val key: String,
    val label: String,
    val lightPrimary: Color,
    val lightPrimaryContainer: Color,
    val lightSecondary: Color,
    val lightTertiary: Color,
    val darkPrimary: Color,
    val darkPrimaryContainer: Color,
    val darkSecondary: Color,
    val darkTertiary: Color,
)

val ThemeAccents = listOf(
    ThemeAccent(
        key = "amber",
        label = "琥珀",
        lightPrimary = Color(0xFFB45F32),
        lightPrimaryContainer = Color(0xFFF6E0D2),
        lightSecondary = Color(0xFF8A5A44),
        lightTertiary = Color(0xFF6B7F63),
        darkPrimary = Color(0xFFE3A46B),
        darkPrimaryContainer = Color(0xFF4A2C19),
        darkSecondary = Color(0xFFD3A58C),
        darkTertiary = Color(0xFFA9C2A0),
    ),
    ThemeAccent(
        key = "wine",
        label = "酒红",
        lightPrimary = Color(0xFF963B4B),
        lightPrimaryContainer = Color(0xFFF3DDE0),
        lightSecondary = Color(0xFF7A5A4A),
        lightTertiary = Color(0xFF6E7B5C),
        darkPrimary = Color(0xFFE296A2),
        darkPrimaryContainer = Color(0xFF4A2028),
        darkSecondary = Color(0xFFD4B39A),
        darkTertiary = Color(0xFFB2C09E),
    ),
    ThemeAccent(
        key = "sage",
        label = "青瓷",
        lightPrimary = Color(0xFF5E7A61),
        lightPrimaryContainer = Color(0xFFDFEADF),
        lightSecondary = Color(0xFF8A6A4F),
        lightTertiary = Color(0xFFA35D42),
        darkPrimary = Color(0xFFA6C4A8),
        darkPrimaryContainer = Color(0xFF2E3D2F),
        darkSecondary = Color(0xFFD3B18F),
        darkTertiary = Color(0xFFE0A485),
    ),
)

/** 兼容旧 key：orange→amber、pink→wine、mint→sage */
fun themeAccent(name: String): ThemeAccent = when (name) {
    "wine", "pink" -> ThemeAccents[1]
    "sage", "mint" -> ThemeAccents[2]
    else -> ThemeAccents[0]
}

fun accentSwatch(name: String): Color = themeAccent(name).lightPrimary

fun accentColor(name: String): Color = themeAccent(name).lightPrimary

private fun lightScheme(accent: ThemeAccent) = lightColorScheme(
    primary = accent.lightPrimary,
    onPrimary = Color.White,
    primaryContainer = accent.lightPrimaryContainer,
    onPrimaryContainer = Color(0xFF3A2418),
    secondary = accent.lightSecondary,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFF0DDD2),
    onSecondaryContainer = Color(0xFF3A2418),
    tertiary = accent.lightTertiary,
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFE4EBDD),
    onTertiaryContainer = Color(0xFF243226),
    background = Ivory,
    onBackground = Espresso,
    surface = IvorySurface,
    onSurface = Espresso,
    surfaceVariant = IvoryVariant,
    onSurfaceVariant = EspressoMuted,
    outline = Color(0xFFD6C6B4),
    outlineVariant = Color(0xFFE8DCCD),
    error = Color(0xFFB3261E),
)

private fun darkScheme(accent: ThemeAccent) = darkColorScheme(
    primary = accent.darkPrimary,
    onPrimary = Color(0xFF2A1608),
    primaryContainer = accent.darkPrimaryContainer,
    onPrimaryContainer = Color(0xFFF7E6D8),
    secondary = accent.darkSecondary,
    onSecondary = Color(0xFF2A1414),
    secondaryContainer = Color(0xFF3A241E),
    onSecondaryContainer = Color(0xFFF3E4DC),
    tertiary = accent.darkTertiary,
    onTertiary = Color(0xFF12200F),
    tertiaryContainer = Color(0xFF2E3D2F),
    onTertiaryContainer = Color(0xFFE3EFE0),
    background = EspressoBlack,
    onBackground = CreamText,
    surface = EspressoSurface,
    onSurface = CreamText,
    surfaceVariant = EspressoSurfaceHigh,
    onSurfaceVariant = CreamMuted,
    outline = Color(0xFF4A3A2E),
    outlineVariant = Color(0xFF33261D),
    error = Color(0xFFD98C8C),
)

@Composable
fun CuplineTheme(
    mode: String = "dark",
    accent: String = "amber",
    content: @Composable () -> Unit,
) {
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
    val palette = themeAccent(accent)
    MaterialTheme(
        colorScheme = if (dark) darkScheme(palette) else lightScheme(palette),
        typography = Typography(),
        content = content,
    )
}
