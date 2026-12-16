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
import com.example.data.AppThemeMode

private val CallMateDarkColorScheme = darkColorScheme(
    primary = ElectricBlue,
    onPrimary = Color.White,
    primaryContainer = Color(0xFF1A2F5E),
    onPrimaryContainer = Color(0xFFE0ECFF),
    secondary = LuminousViolet,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFF2B1E54),
    onSecondaryContainer = Color(0xFFEDE9FE),
    tertiary = AuroraBlue,
    onTertiary = Color(0xFF042F3E),
    tertiaryContainer = Color(0xFF0E344A),
    onTertiaryContainer = Color(0xFFD8F3FF),
    background = MidnightBg,
    onBackground = TextPrimaryDark,
    surface = CharcoalSurface,
    onSurface = TextPrimaryDark,
    surfaceVariant = ElevatedNavy,
    onSurfaceVariant = TextSecondaryDark,
    surfaceContainerLowest = ObsidianBlack,
    surfaceContainerLow = Color(0xFF0A1021),
    surfaceContainer = CharcoalSurface,
    surfaceContainerHigh = ElevatedNavy,
    surfaceContainerHighest = CardSlate,
    outline = BorderNavy,
    outlineVariant = Color(0xFF1F2B4A),
    error = DeclineRed,
    onError = Color.White,
    errorContainer = DeclineRedContainer,
    onErrorContainer = Color(0xFFFEE2E2)
)

private val CallMateLightColorScheme = lightColorScheme(
    primary = ElectricBlueDeep,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFDBEAFE),
    onPrimaryContainer = Color(0xFF1E3A8A),
    secondary = VioletDeep,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFEDE9FE),
    onSecondaryContainer = Color(0xFF4C1D95),
    tertiary = Color(0xFF0284C7),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFE0F2FE),
    onTertiaryContainer = Color(0xFF0C4A6E),
    background = LightBg,
    onBackground = TextPrimaryLight,
    surface = LightSurface,
    onSurface = TextPrimaryLight,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = TextSecondaryLight,
    surfaceContainerLowest = LightSurface,
    surfaceContainerLow = Color(0xFFF8FAFF),
    surfaceContainer = LightSurfaceVariant,
    surfaceContainerHigh = Color(0xFFE2E9F7),
    surfaceContainerHighest = Color(0xFFD7E2F5),
    outline = LightBorder,
    outlineVariant = Color(0xFFE2E8F0),
    error = Color(0xFFDC2626),
    onError = Color.White,
    errorContainer = Color(0xFFFEE2E2),
    onErrorContainer = Color(0xFF7F1D1D)
)

val CallMateShapes = Shapes(
    extraSmall = RoundedCornerShape(10.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun CallMateTheme(
    themeMode: AppThemeMode = AppThemeMode.DARK,
    forceDark: Boolean = false,
    content: @Composable () -> Unit
) {
    val useDark = when {
        forceDark -> true
        themeMode == AppThemeMode.DARK -> true
        themeMode == AppThemeMode.LIGHT -> false
        else -> isSystemInDarkTheme()
    }

    MaterialTheme(
        colorScheme = if (useDark) CallMateDarkColorScheme else CallMateLightColorScheme,
        typography = CallMateTypography,
        shapes = CallMateShapes,
        content = content
    )
}
