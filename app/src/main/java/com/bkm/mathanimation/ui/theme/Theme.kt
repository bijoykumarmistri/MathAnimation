package com.bkm.mathanimation.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val StudioDarkColorScheme = darkColorScheme(
    primary = AccentPrimary,
    onPrimary = AccentPrimaryOnDark,
    primaryContainer = Color(0xFF0D3A47),
    onPrimaryContainer = AccentPrimary,
    secondary = MathPalette.Teal,
    onSecondary = Color(0xFF00211B),
    secondaryContainer = Color(0xFF143832),
    onSecondaryContainer = MathPalette.Teal,
    tertiary = MathPalette.Purple,
    onTertiary = Color(0xFF1D0D26),
    tertiaryContainer = Color(0xFF33233D),
    onTertiaryContainer = MathPalette.Purple,
    error = MathPalette.Red,
    onError = Color(0xFF2A0503),
    errorContainer = Color(0xFF4B1410),
    onErrorContainer = MathPalette.Red,
    background = CanvasBackdrop,
    onBackground = TextPrimary,
    surface = StudioSurface,
    onSurface = TextPrimary,
    surfaceVariant = PanelSurface,
    onSurfaceVariant = TextSecondary,
    surfaceContainerLowest = CanvasBackdrop,
    surfaceContainerLow = StudioSurface,
    surfaceContainer = PanelSurface,
    surfaceContainerHigh = CardSurface,
    surfaceContainerHighest = CardSurfaceActive,
    outline = SubtleDivider,
    outlineVariant = SubtleDivider
)

@Composable
fun MathAnimationTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = StudioDarkColorScheme,
        typography = Typography,
        content = content
    )
}
