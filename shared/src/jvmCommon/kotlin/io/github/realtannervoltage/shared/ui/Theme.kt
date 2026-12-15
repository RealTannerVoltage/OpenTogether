package io.github.realtannervoltage.shared.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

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
    background = Color(0xFFF7FBF2),
    onBackground = Color(0xFF181D17),
    surface = Color(0xFFF7FBF2),
    onSurface = Color(0xFF181D17),
    surfaceVariant = Color(0xFFDEE5D9),
    onSurfaceVariant = Color(0xFF424940),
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
    background = Color(0xFF10140F),
    onBackground = Color(0xFFDFE4DB),
    surface = Color(0xFF10140F),
    onSurface = Color(0xFFDFE4DB),
    surfaceVariant = Color(0xFF424940),
    onSurfaceVariant = Color(0xFFC2C9BD),
)

/**
 * One theme for both apps: a grassy green palette, light or dark straight
 * from the system. Lives in shared so neither app carries its own.
 */
@Composable
fun OpenTogetherTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = if (isSystemInDarkTheme()) DarkColors else LightColors,
        content = content,
    )
}
