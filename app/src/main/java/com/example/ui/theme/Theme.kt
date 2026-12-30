package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp

private val LightColorScheme = lightColorScheme(
    primary = GasGreenPrimary,
    onPrimary = Color.White,
    primaryContainer = GasGreenContainer,
    onPrimaryContainer = GasOnGreenContainer,
    secondary = GasNavySecondary,
    onSecondary = Color.White,
    secondaryContainer = GasNavyContainer,
    onSecondaryContainer = GasOnNavyContainer,
    tertiary = GasAmberAccent,
    onTertiary = Color.White,
    tertiaryContainer = GasAmberContainer,
    onTertiaryContainer = GasOnAmberContainer,
    error = GasDangerRed,
    onError = Color.White,
    errorContainer = GasDangerContainer,
    onErrorContainer = GasOnDangerContainer,
    background = GasSurfaceLight,
    onBackground = GasTextPrimary,
    surface = GasSurfaceWhite,
    onSurface = GasTextPrimary,
    surfaceVariant = GasSurfaceVariant,
    onSurfaceVariant = GasTextSecondary,
    outline = GasOutline
)

private val DarkColorScheme = darkColorScheme(
    primary = GasDarkGreen,
    onPrimary = Color(0xFF003821),
    primaryContainer = Color(0xFF0B5132),
    onPrimaryContainer = GasGreenContainer,
    secondary = GasDarkNavyAccent,
    onSecondary = Color(0xFF09223B),
    secondaryContainer = Color(0xFF1A3A5C),
    onSecondaryContainer = GasNavyContainer,
    tertiary = Color(0xFFFBBF24),
    onTertiary = Color(0xFF422006),
    tertiaryContainer = Color(0xFF78350F),
    onTertiaryContainer = GasAmberContainer,
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF93000A),
    onErrorContainer = GasDangerContainer,
    background = GasDarkBg,
    onBackground = Color(0xFFE6EDF5),
    surface = GasDarkSurface,
    onSurface = Color(0xFFE6EDF5),
    surfaceVariant = GasDarkSurfaceVariant,
    onSurfaceVariant = Color(0xFFB3C3D4),
    outline = Color(0xFF415A75)
)

val AppShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp)
)

@Composable
fun GasBardashtYarTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = AppTypography,
            shapes = AppShapes,
            content = content
        )
    }
}
