package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val FocusDarkColorScheme = darkColorScheme(
    primary = ElectricBlue,
    onPrimary = Color.White,
    primaryContainer = DeepCobalt,
    onPrimaryContainer = Color.White,
    secondary = EmeraldFocus,
    onSecondary = Color(0xFF042F16),
    secondaryContainer = Color(0xFF14532D),
    onSecondaryContainer = MintTint,
    tertiary = AmberPause,
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFF451A03),
    onTertiaryContainer = WarmGold,
    error = CrimsonAlert,
    onError = Color.White,
    errorContainer = Color(0xFF7F1D1D),
    onErrorContainer = Color(0xFFFEE2E2),
    background = MidnightCanvas,
    onBackground = CrispSnowText,
    surface = DeepSlateSurface,
    onSurface = CrispSnowText,
    surfaceVariant = ElevatedSlateCard,
    onSurfaceVariant = SoftSlateText,
    outline = SlateBorder,
    outlineVariant = Color(0xFF1E293B)
)

private val AppShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

@Composable
fun ALFocusTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = FocusDarkColorScheme,
        typography = AppTypography,
        shapes = AppShapes,
        content = content
    )
}
