package com.bkm.mathanimation.model

import com.bkm.mathanimation.ui.theme.MathPalette

object SampleProjects {

    val eulerAndSineWave: MathProject = MathProject(
        id = "sample-euler-sine-wave",
        title = "Euler & Sine Wave",
        width = 1920,
        height = 1080,
        fps = 30,
        durationSec = 10f,
        clips = listOf(
            MathClip(
                id = "clip-grid",
                name = "Cartesian Grid",
                trackIndex = 0,
                startTimeSec = 0f,
                durationSec = 10f,
                entryAnim = AnimationType.DRAW_ON,
                entryDurationSec = 1.0f,
                exitAnim = AnimationType.NONE,
                exitDurationSec = 0.5f,
                easing = EasingType.SMOOTH,
                color = MathPalette.BLUE_INT,
                strokeWidthPx = 2.5f,
                mathObject = MathObject.CoordinateGrid(
                    xRange = AxisRange(-7f, 7f),
                    yRange = AxisRange(-4f, 4f),
                    showAxes = true,
                    showSubGrid = true
                )
            ),
            MathClip(
                id = "clip-sine",
                name = "sin(x)",
                trackIndex = 1,
                startTimeSec = 0.8f,
                durationSec = 8.7f,
                entryAnim = AnimationType.DRAW_ON,
                entryDurationSec = 1.6f,
                exitAnim = AnimationType.FADE_IN,
                exitDurationSec = 0.5f,
                easing = EasingType.SMOOTH,
                color = MathPalette.TEAL_INT,
                strokeWidthPx = 5f,
                mathObject = MathObject.FunctionGraph(
                    expression = "sin(x)",
                    xMin = -6f,
                    xMax = 6f,
                    samples = 240,
                    strokeWidthPx = 5f
                )
            ),
            MathClip(
                id = "clip-vector",
                name = "Basis Vector v",
                trackIndex = 2,
                startTimeSec = 2.0f,
                durationSec = 7.0f,
                entryAnim = AnimationType.DRAW_ON,
                entryDurationSec = 0.9f,
                exitAnim = AnimationType.FADE_IN,
                exitDurationSec = 0.5f,
                easing = EasingType.EASE_OUT_BACK,
                color = MathPalette.GREEN_INT,
                strokeWidthPx = 5f,
                mathObject = MathObject.MathVector(
                    startX = 0f,
                    startY = 0f,
                    endX = 2.5f,
                    endY = 1.5f,
                    showLabel = true,
                    label = "v",
                    strokeWidthPx = 5f
                )
            ),
            MathClip(
                id = "clip-euler",
                name = "Euler's Identity",
                trackIndex = 3,
                startTimeSec = 3.0f,
                durationSec = 6.0f,
                entryAnim = AnimationType.FADE_IN,
                entryDurationSec = 1.0f,
                exitAnim = AnimationType.FADE_IN,
                exitDurationSec = 0.6f,
                easing = EasingType.SMOOTH,
                color = MathPalette.YELLOW_INT,
                strokeWidthPx = 3f,
                mathObject = MathObject.LatexEquation(
                    latex = "e^{i\\pi} + 1 = 0",
                    x = 0f,
                    y = 2.5f,
                    fontSizePx = 68f
                )
            )
        )
    )

    fun demo(): MathProject = eulerAndSineWave
}
