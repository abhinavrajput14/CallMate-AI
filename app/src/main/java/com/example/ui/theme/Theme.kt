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
    primaryContainer = Color(0xFF1D3461),
    onPrimaryContainer = Color(0xFFDBEAFE),
    secondary = LuminousViolet,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFF2D1F54),
    onSecondaryContainer = Color(0xFFEDE9FE),
    tertiary = AcousticCyan,
    onTertiary = Color(0xFF042F2E),
    tertiaryContainer = Color(0xFF0F3545),
    onTertiaryContainer = Color(0xFFCFFAFE),
    background = MidnightBg,
    onBackground = TextPrimaryDark,
    surface = CharcoalSurface,
    onSurface = TextPrimaryDark,
    surfaceVariant = ElevatedNavy,
    onSurfaceVariant = TextSecondaryDark,
    surfaceContainerLowest = MidnightBg,
    surfaceContainerLow = Color(0xFF0C1324),
    surfaceContainer = CharcoalSurface,
    surfaceContainerHigh = ElevatedNavy,
    surfaceContainerHighest = CardSlate,
    outline = BorderNavy,
    outlineVariant = Color(0xFF1E293B),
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
    tertiary = Color(0xFF0891B2),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFCFFAFE),
    onTertiaryContainer = Color(0xFF164E63),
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
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp)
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
