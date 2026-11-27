package dev.seiya.cupline.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val CuplineColors = darkColorScheme(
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

private val CuplineTypography = Typography()

@Composable
fun CuplineTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = CuplineColors,
        typography = CuplineTypography,
        content = content,
    )
}
