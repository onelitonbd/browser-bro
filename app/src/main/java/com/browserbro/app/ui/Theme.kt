package com.browserbro.app.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.sp

/**
 * Chrome-exact dark palette (matches Chrome for Android, dark theme).
 */
object ChromeColors {
    val Background = Color(0xFF202124)   // page background
    val Surface = Color(0xFF292A2D)      // toolbar surface
    val Omnibox = Color(0xFF303134)      // omnibox pill
    val OmniboxFocused = Color(0xFF3C4043)
    val Divider = Color(0xFF3C4043)
    val TextPrimary = Color(0xFFE8EAED)
    val TextSecondary = Color(0xFF9AA0A6)
    val TextDisabled = Color(0xFF5F6368)
    val Accent = Color(0xFF8AB4F8)
    val Blue = Color(0xFF8AB4F8)
    val NewTabBg = Color(0xFF202124)
    val Chip = Color(0xFF303134)
}

/** Google brand colours used by the New Tab Page wordmark. */
object GoogleBrand {
    val Blue = Color(0xFF4285F4)
    val Red = Color(0xFFEA4335)
    val Yellow = Color(0xFFFBBC05)
    val Green = Color(0xFF34A853)
}

private val DarkColors = darkColorScheme(
    primary = ChromeColors.Accent,
    onPrimary = Color(0xFF202124),
    primaryContainer = Color(0xFF3C4043),
    onPrimaryContainer = ChromeColors.TextPrimary,
    secondary = ChromeColors.TextSecondary,
    background = ChromeColors.Background,
    onBackground = ChromeColors.TextPrimary,
    surface = ChromeColors.Surface,
    onSurface = ChromeColors.TextPrimary,
    surfaceVariant = ChromeColors.Omnibox,
    onSurfaceVariant = ChromeColors.TextSecondary,
    outline = ChromeColors.Divider
)

private val LightColors = lightColorScheme(
    primary = Color(0xFF1A73E8),
    onPrimary = Color.White,
    background = Color(0xFFFFFFFF),
    onBackground = Color(0xFF202124),
    surface = Color(0xFFF8F9FA),
    onSurface = Color(0xFF202124),
    surfaceVariant = Color(0xFFF1F3F4),
    onSurfaceVariant = Color(0xFF5F6368),
    outline = Color(0xFFDADCE0)
)

private val ChromeTypography = Typography(
    bodyLarge = TextStyle(fontSize = 16.sp),
    bodyMedium = TextStyle(fontSize = 14.sp),
    bodySmall = TextStyle(fontSize = 12.sp)
)

/**
 * The app is Chrome-dark by design (like the reference screenshot), so we force
 * the dark scheme regardless of the system setting.
 */
@Composable
fun BrowserBroTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        typography = ChromeTypography,
        content = content
    )
}
