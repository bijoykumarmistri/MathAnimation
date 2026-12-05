package com.bkm.mathanimation.ui.theme

import android.os.Build
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

private val FallbackStudioDarkColorScheme = darkColorScheme(
    primary = AccentPrimary,
    onPrimary = Color(0xFF003542),
    primaryContainer = Color(0xFF004E5F),
    onPrimaryContainer = Color(0xFFB8ECFF),
    secondary = Color(0xFFB9B3E8),
    onSecondary = Color(0xFF241E4E),
    secondaryContainer = Color(0xFF3B3566),
    onSecondaryContainer = Color(0xFFE0DCFF),
    tertiary = MathPalette.Teal,
    onTertiary = Color(0xFF00382B),
    tertiaryContainer = Color(0xFF143832),
    onTertiaryContainer = MathPalette.Teal,
    error = MathPalette.Red,
    onError = Color(0xFF2A0503),
    errorContainer = Color(0xFF4B1410),
    onErrorContainer = MathPalette.Red,
    background = Color(0xFF0E1117),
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
    outline = Color(0xFF475061),
    outlineVariant = SubtleDivider
)

@Composable
fun MathAnimationTheme(
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val colorScheme = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        dynamicDarkColorScheme(context)
    } else {
        FallbackStudioDarkColorScheme
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}
