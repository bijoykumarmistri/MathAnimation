package com.bkm.mathanimation.data

import com.bkm.mathanimation.model.AnimationType
import com.bkm.mathanimation.model.AxisRange
import com.bkm.mathanimation.model.CameraKeyframe
import com.bkm.mathanimation.model.EasingType
import com.bkm.mathanimation.model.EquationStage
import com.bkm.mathanimation.model.IntegralStyle
import com.bkm.mathanimation.model.MathClip
import com.bkm.mathanimation.model.MathObject
import com.bkm.mathanimation.model.MathParameter
import com.bkm.mathanimation.model.MathProject
import com.bkm.mathanimation.model.ScalarKeyframe
import com.bkm.mathanimation.model.ShapeCutMode
import com.bkm.mathanimation.model.ShapeType
import com.bkm.mathanimation.model.TextFontStyle
import com.bkm.mathanimation.model.TextMorphStage
import com.bkm.mathanimation.model.TextMorphStyle
import com.bkm.mathanimation.ui.theme.MathPalette
import java.util.UUID

enum class TemplateCategory(val label: String) {
    GEOMETRY("Geometry"),
    CALCULUS("Calculus"),
    LINEAR_ALGEBRA("Linear Algebra"),
    WAVES_3D("3D & Waves")
}

data class SceneTemplate(
    val id: String,
    val title: String,
    val subtitle: String,
    val category: TemplateCategory,
    val is3D: Boolean,
    val durationSec: Float,
    val accentColorHex: Long,
    val buildProject: () -> MathProject
)

object SceneTemplates {

    private fun uid(): String = UUID.randomUUID().toString()

    val all: List<SceneTemplate> = listOf(
        // ---------------------------------------------------------------------
        // 1. Polygon to Circle (GEOMETRY, 2D, 7s)
        // ---------------------------------------------------------------------
        SceneTemplate(
            id = "tpl_polygon_to_circle",
            title = "Polygon to Circle",
            subtitle = "Morph a triangle up to 48 sides with live counter",
            category = TemplateCategory.GEOMETRY,
            is3D = false,
            durationSec = 7f,
            accentColorHex = MathPalette.BLUE_HEX,
            buildProject = {
                MathProject(
                    id = uid(),
                    title = "Polygon to Circle",
                    durationSec = 7f,
                    parameters = listOf(
                        MathParameter(
                            id = uid(),
                            name = "n",
                            defaultValue = 3f,
                            minValue = 3f,
                            maxValue = 64f,
                            keyframes = listOf(
                                ScalarKeyframe(0.5f, 3f, EasingType.SMOOTH),
                                ScalarKeyframe(5.5f, 48f, EasingType.SMOOTH)
                            )
                        )
                    ),
                    clips = listOf(
                        MathClip(
                            id = uid(),
                            name = "Morphing Polygon",
                            trackIndex = 0,
                            startTimeSec = 0f,
                            durationSec = 7f,
                            color = MathPalette.BLUE_INT,
                            entryAnim = AnimationType.DRAW_ON,
                            entryDurationSec = 0.6f,
                            easing = EasingType.SMOOTH,
                            mathObject = MathObject.GeometricShape(
                                shapeType = ShapeType.POLYGON,
                                x = 0f,
                                y = -0.2f,
                                radius = 2.0f,
                                sides = 3,
                                sidesExpr = "n",
                                strokeWidthPx = 5f,
                                fillAlpha = 0.25f
                            )
                        ),
                        MathClip(
                            id = uid(),
                            name = "Polygon -> Circle",
                            trackIndex = 1,
                            startTimeSec = 0f,
                            durationSec = 7f,
                            color = MathPalette.WHITE_INT,
                            entryAnim = AnimationType.FADE_IN,
                            entryDurationSec = 0.5f,
                            mathObject = MathObject.PlainText(
                                text = "Regular Polygon",
                                x = 0f,
                                y = 2.8f,
                                fontSizeSp = 52f,
                                isBold = true,
                                morphStyle = TextMorphStyle.WORD_GLIDE,
                                morphStages = listOf(
                                    TextMorphStage(0f, "Regular Polygon"),
                                    TextMorphStage(3.5f, "Approaching a Circle", morphDurationSec = 0.9f, easing = EasingType.SMOOTH)
                                )
                            )
                        ),
                        MathClip(
                            id = uid(),
                            name = "Side Counter",
                            trackIndex = 2,
                            startTimeSec = 0f,
                            durationSec = 7f,
                            color = MathPalette.YELLOW_INT,
                            entryAnim = AnimationType.FADE_IN,
                            entryDurationSec = 0.4f,
                            mathObject = MathObject.PlainText(
                                text = "Sides: {{n:0}}",
                                x = 0f,
                                y = -2.7f,
                                fontSizeSp = 40f,
                                isBold = true,
                                fontStyle = TextFontStyle.MONOSPACE
                            )
                        )
                    )
                )
            }
        ),

        // ---------------------------------------------------------------------
        // 2. Pie-Slice Area Proof (GEOMETRY, 2D, 7s)
        // ---------------------------------------------------------------------
        SceneTemplate(
            id = "tpl_pie_slice_area",
            title = "Pie-Slice Area Proof",
            subtitle = "Radial 8-slice circle decomposition & formula",
            category = TemplateCategory.GEOMETRY,
            is3D = false,
            durationSec = 7f,
            accentColorHex = MathPalette.PURPLE_HEX,
            buildProject = {
                MathProject(
                    id = uid(),
                    title = "Pie-Slice Area Proof",
                    durationSec = 7f,
                    cameraKeyframes = listOf(
                        CameraKeyframe(timeSec = 0f, centerX = 0f, centerY = 0f, zoom = 1.0f, easingToNext = EasingType.SMOOTH),
                        CameraKeyframe(timeSec = 4.0f, centerX = 0f, centerY = 0f, zoom = 1.25f, easingToNext = EasingType.SMOOTH)
                    ),
                    clips = listOf(
                        MathClip(
                            id = uid(),
                            name = "Sliced Circle",
                            trackIndex = 0,
                            startTimeSec = 0f,
                            durationSec = 7f,
                            color = MathPalette.BLUE_INT,
                            entryAnim = AnimationType.DRAW_ON,
                            entryDurationSec = 1.0f,
                            easing = EasingType.EASE_OUT_CUBIC,
                            mathObject = MathObject.GeometricShape(
                                shapeType = ShapeType.CIRCLE,
                                x = 0f,
                                y = 0f,
                                radius = 2.0f,
                                strokeWidthPx = 4f,
                                fillAlpha = 0.7f,
                                cutMode = ShapeCutMode.RADIAL_SLICES,
                                cutCount = 8,
                                sliceGap = 0.08f,
                                sliceColors = listOf(
                                    MathPalette.BLUE_HEX,
                                    MathPalette.TEAL_HEX,
                                    MathPalette.GREEN_HEX,
                                    MathPalette.YELLOW_HEX,
                                    MathPalette.RED_HEX,
                                    MathPalette.PURPLE_HEX,
                                    MathPalette.BLUE_HEX,
                                    MathPalette.TEAL_HEX
                                )
                            )
                        ),
                        MathClip(
                            id = uid(),
                            name = "Title",
                            trackIndex = 1,
                            startTimeSec = 0f,
                            durationSec = 7f,
                            color = MathPalette.WHITE_INT,
                            entryAnim = AnimationType.FADE_IN,
                            entryDurationSec = 0.6f,
                            mathObject = MathObject.PlainText(
                                text = "Area of a Circle",
                                x = 0f,
                                y = 2.9f,
                                fontSizeSp = 54f,
                                isBold = true
                            )
                        ),
                        MathClip(
                            id = uid(),
                            name = "Area Formula",
                            trackIndex = 2,
                            startTimeSec = 1.5f,
                            durationSec = 5.5f,
                            color = MathPalette.YELLOW_INT,
                            entryAnim = AnimationType.DRAW_ON,
                            entryDurationSec = 1.0f,
                            mathObject = MathObject.LatexEquation(
                                latex = "A = \\pi r^2",
                                x = 0f,
                                y = -2.8f,
                                fontSizePx = 72f
                            )
                        )
                    )
                )
            }
        ),

        // ---------------------------------------------------------------------
        // 3. 2x2 Linear Space Warp (LINEAR_ALGEBRA, 2D, 8s)
        // ---------------------------------------------------------------------
        SceneTemplate(
            id = "tpl_linear_space_warp",
            title = "2×2 Linear Space Warp",
            subtitle = "Grid transformation with tracked i-hat & j-hat",
            category = TemplateCategory.LINEAR_ALGEBRA,
            is3D = false,
            durationSec = 8f,
            accentColorHex = MathPalette.GREEN_HEX,
            buildProject = {
                MathProject(
                    id = uid(),
                    title = "2×2 Linear Space Warp",
                    durationSec = 8f,
                    parameters = listOf(
                        MathParameter(
                            id = uid(),
                            name = "p",
                            defaultValue = 0f,
                            minValue = 0f,
                            maxValue = 1f,
                            keyframes = listOf(
                                ScalarKeyframe(0f, 0f, EasingType.SMOOTH),
                                ScalarKeyframe(5.0f, 1f, EasingType.SMOOTH)
                            )
                        )
                    ),
                    clips = listOf(
                        MathClip(
                            id = uid(),
                            name = "Warping Grid",
                            trackIndex = 0,
                            startTimeSec = 0f,
                            durationSec = 8f,
                            color = MathPalette.BLUE_INT,
                            entryAnim = AnimationType.DRAW_ON,
                            entryDurationSec = 5.0f,
                            easing = EasingType.SMOOTH,
                            strokeWidthPx = 2.5f,
                            mathObject = MathObject.CoordinateGrid(
                                xRange = AxisRange(-7f, 7f),
                                yRange = AxisRange(-4f, 4f),
                                showAxes = true,
                                showSubGrid = true,
                                animateTransform = true,
                                iHatX = 1.5f,
                                iHatY = 0.3f,
                                jHatX = 0.8f,
                                jHatY = 1.2f
                            )
                        ),
                        MathClip(
                            id = uid(),
                            name = "Basis i-hat",
                            trackIndex = 1,
                            startTimeSec = 0f,
                            durationSec = 8f,
                            color = MathPalette.GREEN_INT,
                            entryAnim = AnimationType.NONE,
                            mathObject = MathObject.MathVector(
                                startX = 0f,
                                startY = 0f,
                                endX = 1f,
                                endY = 0f,
                                showLabel = true,
                                label = "i-hat",
                                strokeWidthPx = 6f,
                                endXExpr = "1 + 0.5 * p",
                                endYExpr = "0.3 * p"
                            )
                        ),
                        MathClip(
                            id = uid(),
                            name = "Basis j-hat",
                            trackIndex = 2,
                            startTimeSec = 0f,
                            durationSec = 8f,
                            color = MathPalette.RED_INT,
                            entryAnim = AnimationType.NONE,
                            mathObject = MathObject.MathVector(
                                startX = 0f,
                                startY = 0f,
                                endX = 0f,
                                endY = 1f,
                                showLabel = true,
                                label = "j-hat",
                                strokeWidthPx = 6f,
                                endXExpr = "0.8 * p",
                                endYExpr = "1 + 0.2 * p"
                            )
                        ),
                        MathClip(
                            id = uid(),
                            name = "Matrix A",
                            trackIndex = 3,
                            startTimeSec = 0.2f,
                            durationSec = 7.8f,
                            color = MathPalette.YELLOW_INT,
                            entryAnim = AnimationType.FADE_IN,
                            entryDurationSec = 0.6f,
                            mathObject = MathObject.LatexEquation(
                                latex = "\\begin{bmatrix} 1.5 & 0.8 \\\\ 0.3 & 1.2 \\end{bmatrix}",
                                x = -4.2f,
                                y = 2.4f,
                                fontSizePx = 56f
                            )
                        )
                    )
                )
            }
        ),

        // ---------------------------------------------------------------------
        // 4. Riemann Sum to Integral (CALCULUS, 2D, 8s)
        // ---------------------------------------------------------------------
        SceneTemplate(
            id = "tpl_riemann_to_integral",
            title = "Riemann Sum to Integral",
            subtitle = "Refine 4 -> 64 rectangles under a parabola",
            category = TemplateCategory.CALCULUS,
            is3D = false,
            durationSec = 8f,
            accentColorHex = MathPalette.TEAL_HEX,
            buildProject = {
                val graphClipId = uid()
                MathProject(
                    id = uid(),
                    title = "Riemann Sum to Integral",
                    durationSec = 8f,
                    parameters = listOf(
                        MathParameter(
                            id = uid(),
                            name = "n",
                            defaultValue = 4f,
                            minValue = 1f,
                            maxValue = 100f,
                            keyframes = listOf(
                                ScalarKeyframe(0.5f, 4f, EasingType.SMOOTH),
                                ScalarKeyframe(6.0f, 64f, EasingType.SMOOTH)
                            )
                        )
                    ),
                    clips = listOf(
                        MathClip(
                            id = uid(),
                            name = "Cartesian Grid",
                            trackIndex = 0,
                            startTimeSec = 0f,
                            durationSec = 8f,
                            color = MathPalette.BLUE_INT,
                            entryAnim = AnimationType.DRAW_ON,
                            entryDurationSec = 0.7f,
                            strokeWidthPx = 2.5f,
                            mathObject = MathObject.CoordinateGrid(
                                showAxes = true,
                                showSubGrid = true
                            )
                        ),
                        MathClip(
                            id = uid(),
                            name = "Riemann Rectangles",
                            trackIndex = 1,
                            startTimeSec = 0.5f,
                            durationSec = 7.5f,
                            color = MathPalette.BLUE_INT,
                            entryAnim = AnimationType.DRAW_ON,
                            entryDurationSec = 0.8f,
                            easing = EasingType.SMOOTH,
                            mathObject = MathObject.RiemannIntegral(
                                targetGraphClipId = graphClipId,
                                fallbackExpression = "0.2 * x^2 + 0.6",
                                style = IntegralStyle.RIEMANN_LEFT,
                                xStartExpr = "-3",
                                xEndExpr = "3",
                                subdivisionsExpr = "n",
                                fillAlpha = 0.45f,
                                endColorHex = MathPalette.GREEN_HEX,
                                showOutline = true,
                                showAreaLabel = true
                            )
                        ),
                        MathClip(
                            id = graphClipId,
                            name = "0.2x² + 0.6",
                            trackIndex = 2,
                            startTimeSec = 0.2f,
                            durationSec = 7.8f,
                            color = MathPalette.YELLOW_INT,
                            entryAnim = AnimationType.DRAW_ON,
                            entryDurationSec = 1.0f,
                            easing = EasingType.SMOOTH,
                            mathObject = MathObject.FunctionGraph(
                                expression = "0.2 * x^2 + 0.6",
                                xMin = -4f,
                                xMax = 4f,
                                strokeWidthPx = 5.5f
                            )
                        ),
                        MathClip(
                            id = uid(),
                            name = "Definite Integral",
                            trackIndex = 3,
                            startTimeSec = 0.4f,
                            durationSec = 7.6f,
                            color = MathPalette.WHITE_INT,
                            entryAnim = AnimationType.FADE_IN,
                            entryDurationSec = 0.7f,
                            mathObject = MathObject.LatexEquation(
                                latex = "\\int_{-3}^{3} (0.2x^2 + 0.6)\\,dx",
                                x = 0f,
                                y = 3.0f,
                                fontSizePx = 58f
                            )
                        )
                    )
                )
            }
        ),

        // ---------------------------------------------------------------------
        // 5. Wave Superposition & Morph (WAVES_3D, 2D, 8s)
        // ---------------------------------------------------------------------
        SceneTemplate(
            id = "tpl_wave_superposition",
            title = "Wave Superposition & Morph",
            subtitle = "Traveling waves with animated amplitude & LaTeX morph",
            category = TemplateCategory.WAVES_3D,
            is3D = false,
            durationSec = 8f,
            accentColorHex = MathPalette.BLUE_HEX,
            buildProject = {
                MathProject(
                    id = uid(),
                    title = "Wave Superposition & Morph",
                    durationSec = 8f,
                    parameters = listOf(
                        MathParameter(
                            id = uid(),
                            name = "a",
                            defaultValue = 0.6f,
                            minValue = 0.2f,
                            maxValue = 3.0f,
                            keyframes = listOf(
                                ScalarKeyframe(0f, 0.6f, EasingType.SMOOTH),
                                ScalarKeyframe(4.0f, 2.2f, EasingType.SMOOTH),
                                ScalarKeyframe(7.5f, 1.0f, EasingType.SMOOTH)
                            )
                        )
                    ),
                    clips = listOf(
                        MathClip(
                            id = uid(),
                            name = "Cartesian Grid",
                            trackIndex = 0,
                            startTimeSec = 0f,
                            durationSec = 8f,
                            color = MathPalette.BLUE_INT,
                            entryAnim = AnimationType.DRAW_ON,
                            entryDurationSec = 0.6f,
                            strokeWidthPx = 2.5f,
                            mathObject = MathObject.CoordinateGrid(
                                showAxes = true,
                                showSubGrid = true
                            )
                        ),
                        MathClip(
                            id = uid(),
                            name = "a·sin(x + t)",
                            trackIndex = 1,
                            startTimeSec = 0.2f,
                            durationSec = 7.8f,
                            color = MathPalette.BLUE_INT,
                            entryAnim = AnimationType.DRAW_ON,
                            entryDurationSec = 0.8f,
                            mathObject = MathObject.FunctionGraph(
                                expression = "a * sin(x + t)",
                                xMin = -6.5f,
                                xMax = 6.5f,
                                strokeWidthPx = 5f
                            )
                        ),
                        MathClip(
                            id = uid(),
                            name = "cos(2x - t)",
                            trackIndex = 2,
                            startTimeSec = 0.4f,
                            durationSec = 7.6f,
                            color = MathPalette.YELLOW_INT,
                            entryAnim = AnimationType.DRAW_ON,
                            entryDurationSec = 0.8f,
                            mathObject = MathObject.FunctionGraph(
                                expression = "cos(2*x - t)",
                                xMin = -6.5f,
                                xMax = 6.5f,
                                strokeWidthPx = 5f
                            )
                        ),
                        MathClip(
                            id = uid(),
                            name = "Wave Equation Morph",
                            trackIndex = 3,
                            startTimeSec = 0f,
                            durationSec = 8f,
                            color = MathPalette.WHITE_INT,
                            entryAnim = AnimationType.FADE_IN,
                            entryDurationSec = 0.5f,
                            mathObject = MathObject.LatexEquation(
                                latex = "y = {{a:1}} \\sin(x + t)",
                                x = 0f,
                                y = 2.9f,
                                fontSizePx = 60f,
                                stages = listOf(
                                    EquationStage(0f, "y = | {{a:1}} | \\sin(x + t)"),
                                    EquationStage(
                                        timeOffsetSec = 4.0f,
                                        latex = "y = | {{a:1}} | \\cos(2x - t)",
                                        morphDurationSec = 0.9f,
                                        easing = EasingType.SMOOTH
                                    )
                                )
                            )
                        )
                    )
                )
            }
        ),

        // ---------------------------------------------------------------------
        // 6. 3D Ripple Surface Orbit (WAVES_3D, 3D, 9s)
        // ---------------------------------------------------------------------
        SceneTemplate(
            id = "tpl_3d_ripple_orbit",
            title = "3D Ripple Surface Orbit",
            subtitle = "Orbiting 3D camera around an oscillating wave mesh",
            category = TemplateCategory.WAVES_3D,
            is3D = true,
            durationSec = 9f,
            accentColorHex = MathPalette.RED_HEX,
            buildProject = {
                MathProject(
                    id = uid(),
                    title = "3D Ripple Surface Orbit",
                    durationSec = 9f,
                    is3DMode = true,
                    cameraPitchDeg = 52f,
                    cameraYawDeg = -45f,
                    cameraZoom = 1.0f,
                    cameraKeyframes = listOf(
                        CameraKeyframe(
                            timeSec = 0f,
                            centerX = 0f,
                            centerY = 0f,
                            zoom = 1.0f,
                            pitchDeg = 52f,
                            yawDeg = -45f,
                            easingToNext = EasingType.SMOOTH
                        ),
                        CameraKeyframe(
                            timeSec = 4.5f,
                            centerX = 0f,
                            centerY = 0f,
                            zoom = 1.18f,
                            pitchDeg = 64f,
                            yawDeg = 75f,
                            easingToNext = EasingType.SMOOTH
                        ),
                        CameraKeyframe(
                            timeSec = 8.5f,
                            centerX = 0f,
                            centerY = 0f,
                            zoom = 1.0f,
                            pitchDeg = 45f,
                            yawDeg = 185f,
                            easingToNext = EasingType.SMOOTH
                        )
                    ),
                    clips = listOf(
                        MathClip(
                            id = uid(),
                            name = "3D Axes Grid",
                            trackIndex = 0,
                            startTimeSec = 0f,
                            durationSec = 9f,
                            color = MathPalette.BLUE_INT,
                            entryAnim = AnimationType.DRAW_ON,
                            entryDurationSec = 0.6f,
                            strokeWidthPx = 2.5f,
                            mathObject = MathObject.CoordinateGrid(
                                showAxes = true,
                                showSubGrid = true
                            )
                        ),
                        MathClip(
                            id = uid(),
                            name = "Ripple Surface",
                            trackIndex = 1,
                            startTimeSec = 0f,
                            durationSec = 9f,
                            color = MathPalette.BLUE_INT,
                            entryAnim = AnimationType.DRAW_ON,
                            entryDurationSec = 1.0f,
                            easing = EasingType.SMOOTH,
                            mathObject = MathObject.Surface3D(
                                expression = "sin(sqrt(x^2 + y^2) - 2*t)",
                                gridResolution = 24,
                                endColorHex = MathPalette.RED_HEX,
                                fillAlpha = 0.80f,
                                showWireframe = true
                            )
                        ),
                        MathClip(
                            id = uid(),
                            name = "3D Title",
                            trackIndex = 2,
                            startTimeSec = 0f,
                            durationSec = 9f,
                            z = 2.2f,
                            color = MathPalette.WHITE_INT,
                            entryAnim = AnimationType.FADE_IN,
                            entryDurationSec = 0.6f,
                            mathObject = MathObject.PlainText(
                                text = "3D Wave Equation",
                                x = 0f,
                                y = 0f,
                                fontSizeSp = 50f,
                                isBold = true,
                                billboardIn3D = true
                            )
                        )
                    )
                )
            }
        )
    )
}
