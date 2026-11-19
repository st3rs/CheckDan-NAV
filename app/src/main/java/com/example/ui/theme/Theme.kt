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

private val CheckDanDarkScheme = darkColorScheme(
    primary = LuminousEmerald,
    onPrimary = DeepEmerald,
    primaryContainer = EmeraldContainerDark,
    onPrimaryContainer = LuminousEmerald,
    secondary = AlertAmber,
    onSecondary = Color(0xFF2B1900),
    secondaryContainer = AmberContainerDark,
    onSecondaryContainer = AlertAmber,
    tertiary = ElectricCyan,
    onTertiary = Color(0xFF002438),
    tertiaryContainer = CyanContainerDark,
    onTertiaryContainer = ElectricCyan,
    error = CrimsonSignal,
    onError = Color.White,
    errorContainer = CrimsonContainerDark,
    onErrorContainer = Color(0xFFFFB4BC),
    background = MidnightNavy,
    onBackground = IceWhite,
    surface = DeepSlate,
    onSurface = IceWhite,
    surfaceVariant = ElevatedNavy,
    onSurfaceVariant = MutedSlate,
    outline = BorderSlate,
    outlineVariant = Color(0xFF1E2B4D)
)

private val CheckDanLightScheme = lightColorScheme(
    primary = ForestEmerald,
    onPrimary = Color.White,
    primaryContainer = EmeraldContainerLight,
    onPrimaryContainer = Color(0xFF064E3B),
    secondary = DaylightAmber,
    onSecondary = Color.White,
    secondaryContainer = AmberContainerLight,
    onSecondaryContainer = Color(0xFF78350F),
    tertiary = OceanBlue,
    onTertiary = Color.White,
    tertiaryContainer = OceanContainerLight,
    onTertiaryContainer = Color(0xFF0C4A6E),
    error = DaylightCrimson,
    onError = Color.White,
    errorContainer = CrimsonContainerLight,
    onErrorContainer = Color(0xFF7F1D1D),
    background = ArcticCanvas,
    onBackground = InkNavy,
    surface = PureSurface,
    onSurface = InkNavy,
    surfaceVariant = SoftSlateSurface,
    onSurfaceVariant = CharcoalMuted,
    outline = LightBorder,
    outlineVariant = Color(0xFFE2E8F0)
)

val CheckDanShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun CheckDanNavTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) CheckDanDarkScheme else CheckDanLightScheme
    MaterialTheme(
        colorScheme = colorScheme,
        typography = AppTypography,
        shapes = CheckDanShapes,
        content = content
    )
}
