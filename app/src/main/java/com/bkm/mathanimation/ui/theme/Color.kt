package com.bkm.mathanimation.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb

// Studio surface hierarchy (aligned with StudioTheme tonal tokens)
val StudioBlack = Color(0xFF000000)
val StudioBgChrome = Color(0xFF121218)
val StudioPanelDark = Color(0xFF181820)
val StudioPanelElevated = Color(0xFF181820)
val StudioCard = Color(0xFF21212C)
val StudioKeyCard = Color(0xFF21212C)
val StudioSurfaceHighest = Color(0xFF2B2B3A)
val StudioOutline = Color(0xFF2A2A36)
val StudioOutlineSubtle = Color(0xFF23232E)

// Studio typography colors
val StudioTextPrimary = Color(0xFFF3F4F8)
val StudioTextSecondary = Color(0xFF989AAA)

/**
 * 3Blue1Brown-inspired mathematical color palette.
 */
object MathPalette {
    val Blue = Color(0xFF58C4DD)
    val Yellow = Color(0xFFFFFF00)
    val Green = Color(0xFF83C167)
    val Red = Color(0xFFFC6255)
    val Purple = Color(0xFF9A72AC)
    val Teal = Color(0xFF5CD0B3)
    val White = Color(0xFFFFFFFF)

    const val BLUE_HEX: Long = 0xFF58C4DDL
    const val YELLOW_HEX: Long = 0xFFFFFF00L
    const val GREEN_HEX: Long = 0xFF83C167L
    const val RED_HEX: Long = 0xFFFC6255L
    const val PURPLE_HEX: Long = 0xFF9A72ACL
    const val TEAL_HEX: Long = 0xFF5CD0B3L
    const val WHITE_HEX: Long = 0xFFFFFFFFL

    val BLUE_INT: Int = Blue.toArgb()
    val YELLOW_INT: Int = Yellow.toArgb()
    val GREEN_INT: Int = Green.toArgb()
    val RED_INT: Int = Red.toArgb()
    val PURPLE_INT: Int = Purple.toArgb()
    val TEAL_INT: Int = Teal.toArgb()
    val WHITE_INT: Int = White.toArgb()

    val swatches: List<Color> = listOf(
        Blue,
        Yellow,
        Green,
        Red,
        Purple,
        Teal,
        White
    )

    val allSwatches: List<Int> = swatches.map { it.toArgb() }
}
