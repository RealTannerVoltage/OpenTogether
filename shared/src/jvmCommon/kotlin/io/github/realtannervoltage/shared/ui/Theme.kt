package io.github.realtannervoltage.shared.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val LightColors = lightColorScheme(
    primary = Color(0xFF2F6B33),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFB2F2B4),
    onPrimaryContainer = Color(0xFF002106),
    secondary = Color(0xFF526352),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFD5E8D3),
    onSecondaryContainer = Color(0xFF101F11),
    tertiary = Color(0xFF38656A),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFBCEBF0),
    onTertiaryContainer = Color(0xFF002023),
    error = Color(0xFFBA1A1A),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFFDAD6),
    onErrorContainer = Color(0xFF410002),
    background = Color(0xFFF7FBF2),
    onBackground = Color(0xFF181D17),
    surface = Color(0xFFF7FBF2),
    onSurface = Color(0xFF181D17),
    surfaceVariant = Color(0xFFDEE5D9),
    onSurfaceVariant = Color(0xFF424940),
    outline = Color(0xFF72796F),
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFF97D799),
    onPrimary = Color(0xFF00390D),
    primaryContainer = Color(0xFF17511D),
    onPrimaryContainer = Color(0xFFB2F2B4),
    secondary = Color(0xFFB9CCB7),
    onSecondary = Color(0xFF243425),
    secondaryContainer = Color(0xFF3A4B3A),
    onSecondaryContainer = Color(0xFFD5E8D3),
    tertiary = Color(0xFFA2CED3),
    onTertiary = Color(0xFF00363B),
    tertiaryContainer = Color(0xFF1F4D52),
    onTertiaryContainer = Color(0xFFBCEBF0),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF93000A),
    onErrorContainer = Color(0xFFFFDAD6),
    background = Color(0xFF10140F),
    onBackground = Color(0xFFDFE4DB),
    surface = Color(0xFF10140F),
    onSurface = Color(0xFFDFE4DB),
    surfaceVariant = Color(0xFF424940),
    onSurfaceVariant = Color(0xFFC2C9BD),
    outline = Color(0xFF8C9388),
)

/**
 * Rounder than stock, because a broadcaster app that looks like a banking
 * app would be sad.
 */
private val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

/**
 * One theme for both apps: light or dark from the system unless the user
 * overrode it in Settings, and on Android 12+ Material You wallpaper
 * colors call the shots. When there is no dynamic palette (desktop, older
 * Android) the grassy green fallback below gets its turn. Lives in shared
 * so neither app carries its own.
 */
@Composable
fun OpenTogetherTheme(content: @Composable () -> Unit) {
    val darkTheme = when (AppPreferences.settings.collectAsState().value.theme) {
        AppSettings.LIGHT -> false
        AppSettings.DARK -> true
        else -> isSystemInDarkTheme()
    }
    val colorScheme = dynamicColorScheme(darkTheme)
        ?: if (darkTheme) DarkColors else LightColors
    MaterialTheme(
        colorScheme = colorScheme,
        shapes = AppShapes,
        content = content,
    )
}

/**
 * The platform's dynamic palette, or null when the platform has none.
 * The Android actual reads Material You from API 31 up; the desktop
 * actual shrugs and lets the static colors through.
 */
@Composable
internal expect fun dynamicColorScheme(darkTheme: Boolean): ColorScheme?
