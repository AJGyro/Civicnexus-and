package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val LightColorScheme = lightColorScheme(
    primary = CivicBluePrimary,
    onPrimary = Color.White,
    primaryContainer = CivicBlueContainer,
    onPrimaryContainer = CivicBlueOnContainer,
    secondary = CivicEmeraldSecondary,
    onSecondary = Color.White,
    secondaryContainer = CivicEmeraldContainer,
    onSecondaryContainer = CivicEmeraldOnContainer,
    tertiary = CivicAmberTertiary,
    onTertiary = Color.White,
    tertiaryContainer = CivicAmberContainer,
    onTertiaryContainer = CivicAmberOnContainer,
    background = CivicBackgroundLight,
    onBackground = CivicOnSurfaceLight,
    surface = CivicSurfaceLight,
    onSurface = CivicOnSurfaceLight,
    surfaceVariant = CivicSurfaceVariantLight,
    onSurfaceVariant = CivicOnSurfaceVariantLight,
    outline = CivicOutlineLight,
    error = RiskHighColor,
    onError = Color.White,
    errorContainer = RiskHighBg,
    onErrorContainer = Color(0xFF410002)
)

private val DarkColorScheme = darkColorScheme(
    primary = CivicBlueDark,
    onPrimary = Color(0xFF002E63),
    primaryContainer = CivicBlueContainerDark,
    onPrimaryContainer = Color(0xFFD6E4FF),
    secondary = CivicEmeraldDark,
    onSecondary = Color(0xFF00382C),
    secondaryContainer = CivicEmeraldContainerDark,
    onSecondaryContainer = Color(0xFFC3F2E5),
    tertiary = CivicAmberDark,
    onTertiary = Color(0xFF452300),
    tertiaryContainer = CivicAmberContainerDark,
    onTertiaryContainer = Color(0xFFFFE0B8),
    background = CivicBackgroundDark,
    onBackground = CivicOnSurfaceDark,
    surface = CivicSurfaceDark,
    onSurface = CivicOnSurfaceDark,
    surfaceVariant = CivicSurfaceVariantDark,
    onSurfaceVariant = CivicOnSurfaceVariantDark,
    outline = CivicOutlineDark,
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF93000A),
    onErrorContainer = Color(0xFFFFDAD6)
)

val CivicShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

@Composable
fun CivicNexusTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    MaterialTheme(
        colorScheme = colorScheme,
        typography = CivicTypography,
        shapes = CivicShapes,
        content = content
    )
}
