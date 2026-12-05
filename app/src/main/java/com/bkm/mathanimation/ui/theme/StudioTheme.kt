package com.bkm.mathanimation.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.ui.graphics.Color

/**
 * Unified Dark-Studio Tonal Design Tokens + Material You (M3) surface extensions.
 */
object StudioTheme {
    // Tonal surface hierarchy (deepest backdrop -> elevated cards)
    val CanvasBackdrop = Color(0xFF09090D)
    val StudioSurface = Color(0xFF121218)
    val TimelineAltRow = Color(0xFF15151D)
    val PanelSurface = Color(0xFF181820)
    val CardSurface = Color(0xFF21212C)
    val CardSurfaceActive = Color(0xFF2B2B3A)
    val CanvasBezel = Color(0xFF262632)
    val SubtleDivider = Color(0xFF2A2A36)

    // Accents
    val AccentPrimary = Color(0xFF58C4DD)
    val AccentPrimaryOnDark = Color(0xFF041820)
    val AccentGold = Color(0xFFF5C542)
    val AccentTeal = Color(0xFF14B8A6)
    val AccentRed = Color(0xFFFC6255)
    val AccentGreen = Color(0xFF83C167)

    // Typography hierarchy
    val TextPrimary = Color(0xFFF3F4F8)
    val TextSecondary = Color(0xFF989AAA)
    val TextMuted = Color(0xFF66687A)
}

val ColorScheme.studioSurfaceLow: Color
    get() = surfaceContainerLow

val ColorScheme.studioSurface: Color
    get() = surfaceContainer

val ColorScheme.studioSurfaceHigh: Color
    get() = surfaceContainerHigh

val CanvasBackdrop = StudioTheme.CanvasBackdrop
val StudioSurface = StudioTheme.StudioSurface
val TimelineAltRow = StudioTheme.TimelineAltRow
val PanelSurface = StudioTheme.PanelSurface
val CardSurface = StudioTheme.CardSurface
val CardSurfaceActive = StudioTheme.CardSurfaceActive
val CanvasBezel = StudioTheme.CanvasBezel
val SubtleDivider = StudioTheme.SubtleDivider
val AccentPrimary = StudioTheme.AccentPrimary
val AccentPrimaryOnDark = StudioTheme.AccentPrimaryOnDark
val AccentGold = StudioTheme.AccentGold
val TextPrimary = StudioTheme.TextPrimary
val TextSecondary = StudioTheme.TextSecondary
val TextMuted = StudioTheme.TextMuted
