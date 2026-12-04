package com.bkm.mathanimation.model

import com.bkm.mathanimation.ui.theme.MathPalette
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.pow
import kotlin.math.sin

@Serializable
data class MathProject(
    val id: String,
    val title: String,
    val width: Int = 1920,
    val height: Int = 1080,
    val fps: Int = 30,
    val durationSec: Float = 10f,
    val clips: List<MathClip> = emptyList(),
    val cameraKeyframes: List<CameraKeyframe> = emptyList(),
    val parameters: List<MathParameter> = emptyList(),
    val cameraCenterX: Float = 0f,
    val cameraCenterY: Float = 0f,
    val cameraZoom: Float = 1f,
    val is3DMode: Boolean = false,
    val cameraPitchDeg: Float = 55f,
    val cameraYawDeg: Float = -45f,
    val cameraPerspectiveStrength: Float = 14f,
    val audioClips: List<AudioClip> = emptyList()
)

@Serializable
data class AudioClip(
    val id: String,
    val name: String,
    val localFilePath: String,
    val startTimeSec: Float = 0f,
    val trimStartSec: Float = 0f,
    val durationSec: Float,
    val sourceDurationSec: Float,
    val volume: Float = 1f,
    val isMuted: Boolean = false,
    val waveformPeaks: List<Float> = emptyList()
)

@Serializable
enum class EasingType {
    LINEAR,
    SMOOTH,
    EASE_IN_OUT_CUBIC,
    EASE_OUT_CUBIC,
    ELASTIC_OUT,
    EASE_OUT_BACK,
    SPRING_SOFT
}

fun applyEasing(t: Float, type: EasingType): Float {
    val x = t.coerceIn(0f, 1f)
    return when (type) {
        EasingType.LINEAR -> x
        EasingType.SMOOTH,
        EasingType.EASE_IN_OUT_CUBIC -> {
            if (x < 0.5f) {
                4f * x * x * x
            } else {
                val u = -2f * x + 2f
                1f - (u * u * u) / 2f
            }
        }
        EasingType.EASE_OUT_CUBIC -> {
            val xm1 = 1f - x
            1f - xm1 * xm1 * xm1
        }
        EasingType.ELASTIC_OUT -> {
            when {
                x <= 0f -> 0f
                x >= 1f -> 1f
                else -> {
                    val c4 = (2.0 * PI / 3.0)
                    (2.0.pow(-10.0 * x) * sin((x * 10.0 - 0.75) * c4) + 1.0).toFloat()
                }
            }
        }
        EasingType.EASE_OUT_BACK -> {
            val c1 = 1.70158f
            val c3 = c1 + 1f
            val xm1 = x - 1f
            1f + c3 * xm1 * xm1 * xm1 + c1 * xm1 * xm1
        }
        EasingType.SPRING_SOFT -> {
            when {
                x <= 0f -> 0f
                x >= 1f -> 1f
                else -> 1f - exp(-7f * x) * cos(3.5f * PI.toFloat() * x)
            }
        }
    }
}

@Serializable
enum class AnimationType {
    DRAW_ON,
    FADE_IN,
    SCALE_POP,
    NONE
}

typealias AnimationStyle = AnimationType

@Serializable
data class TransformKeyframe(
    val timeOffsetSec: Float,
    val x: Float,
    val y: Float,
    val scale: Float = 1f,
    val rotationDeg: Float = 0f,
    val easingToNext: EasingType = EasingType.SMOOTH
)

@Serializable
data class CameraKeyframe(
    val timeSec: Float,
    val centerX: Float = 0f,
    val centerY: Float = 0f,
    val zoom: Float = 1f,
    val pitchDeg: Float = 55f,
    val yawDeg: Float = -45f,
    val perspectiveStrength: Float = 14f,
    val easingToNext: EasingType = EasingType.SMOOTH
)

@Serializable
data class ScalarKeyframe(
    val timeSec: Float,
    val value: Float,
    val easingToNext: EasingType = EasingType.SMOOTH
)

@Serializable
data class MathParameter(
    val id: String,
    val name: String,
    val defaultValue: Float = 1f,
    val minValue: Float = -5f,
    val maxValue: Float = 5f,
    val keyframes: List<ScalarKeyframe> = emptyList()
)

@Serializable
data class EquationStage(
    val timeOffsetSec: Float,
    val latex: String,
    val morphDurationSec: Float = 0.8f,
    val easing: EasingType = EasingType.SMOOTH
)

@Serializable
data class MathClip(
    val id: String,
    val name: String,
    val trackIndex: Int = 0,
    val startTimeSec: Float = 0f,
    val durationSec: Float = 3f,
    val entryAnim: AnimationType = AnimationType.DRAW_ON,
    val entryDurationSec: Float = 0.8f,
    val exitAnim: AnimationType = AnimationType.NONE,
    val exitDurationSec: Float = 0.5f,
    val easing: EasingType = EasingType.SMOOTH,
    val x: Float = 0f,
    val y: Float = 0f,
    val z: Float = 0f,
    val scale: Float = 1f,
    val rotationDeg: Float = 0f,
    val color: Int = MathPalette.BLUE_INT,
    val strokeWidthPx: Float = 4f,
    val keyframes: List<TransformKeyframe> = emptyList(),
    val mathObject: MathObject,
    val parentClipId: String = "",
    val isLocked: Boolean = false,
    val isVisible: Boolean = true,
    val zOrder: Int = 0,
    val followPathClipId: String = "",
    val pathProgressExpr: String = "",
    val pathEasing: EasingType = EasingType.SMOOTH,
    val alignToPathTangent: Boolean = false
) {
    val startSec: Float
        get() = startTimeSec

    val endSec: Float
        get() = startTimeSec + durationSec
}

@Serializable
data class AxisRange(
    val min: Float,
    val max: Float
) {
    fun toClosedRange(): ClosedFloatingPointRange<Float> = min..max
}

@Serializable
enum class ShapeType {
    CIRCLE,
    RECTANGLE,
    POLYGON,
    STAR,
    LINE,
    ARROW
}

@Serializable
enum class ShapeCutMode {
    NONE,
    RADIAL_SLICES,
    VERTICAL_STRIPS,
    HORIZONTAL_STRIPS,
    ANGLE_SPLIT
}

@Serializable
data class ShapeMorphStage(
    val timeOffsetSec: Float,
    val shapeType: ShapeType,
    val paramA: Float = 1.5f,
    val paramB: Float = 1.5f,
    val sides: Int = 6,
    val colorHex: Long = 0xFF58C4DD,
    val morphDurationSec: Float = 1.0f,
    val easing: EasingType = EasingType.SMOOTH
)

@Serializable
enum class TextFontStyle {
    SANS,
    SERIF,
    MONOSPACE
}

@Serializable
enum class TextMorphStyle {
    WORD_GLIDE,
    CHAR_GLIDE,
    CROSSFADE_SLIDE
}

@Serializable
data class TextMorphStage(
    val timeOffsetSec: Float,
    val text: String,
    val morphDurationSec: Float = 0.8f,
    val easing: EasingType = EasingType.SMOOTH
)

@Serializable
enum class NumberLineUnitFormat {
    INTEGER,
    DECIMAL,
    PI_MULTIPLES
}

@Serializable
data class NumberLinePointer(
    val id: String = java.util.UUID.randomUUID().toString(),
    val valueExpr: String = "0",
    val label: String = "",
    val colorHex: Long = 0xFFFFFF00,
    val showValueBadge: Boolean = true,
    val showAbove: Boolean = true
)

@Serializable
data class NumberLineInterval(
    val id: String = java.util.UUID.randomUUID().toString(),
    val startExpr: String = "-2",
    val endExpr: String = "2",
    val includeStart: Boolean = true,
    val includeEnd: Boolean = false,
    val colorHex: Long = 0xFF83C167,
    val label: String = ""
)

@Serializable
enum class MatrixBracketStyle {
    SQUARE,
    ROUND,
    DETERMINANT,
    TABLE
}

@Serializable
enum class MatrixRevealMode(val label: String) {
    ALL_AT_ONCE("All"),
    ROW_BY_ROW("By Row"),
    COL_BY_COL("By Col"),
    CELL_BY_CELL("By Cell")
}

@Serializable
enum class DerivativeMode {
    TANGENT,
    SECANT
}

@Serializable
enum class IntegralStyle {
    RIEMANN_LEFT,
    RIEMANN_RIGHT,
    RIEMANN_MIDPOINT,
    SMOOTH_AREA
}

@Serializable
enum class ConnectorStyle(val label: String) {
    ARROW("Arrow"),
    DOUBLE_ARROW("Double"),
    DASHED_LINE("Dashed"),
    SPRING("Spring"),
    CURLY_BRACE("Brace")
}

@Serializable
enum class InkBrushStyle {
    SMOOTH_INK,
    CHALK,
    HIGHLIGHTER
}

@Serializable
enum class DrawToolMode {
    FREEHAND,
    STRAIGHT_LINE,
    ARROW,
    ERASER
}

@Serializable
data class InkStroke(
    val id: String = java.util.UUID.randomUUID().toString(),
    val points: List<Float> = emptyList(),
    val colorHex: Long = 0xFFFFFF00L,
    val widthScale: Float = 1.0f,
    val brushStyle: InkBrushStyle = InkBrushStyle.SMOOTH_INK,
    val hasArrowHead: Boolean = false
)

@Serializable
enum class Solid3DType(val label: String) {
    CUBE("Cube"),
    SPHERE("Sphere"),
    DIAMOND("Diamond"),
    PYRAMID("Pyramid"),
    CONE("Cone"),
    CYLINDER("Cylinder"),
    PRISM("Prism"),
    TORUS("Torus")
}

@Serializable
sealed class MathObject {

    @Serializable
    @SerialName("coordinate_grid")
    data class CoordinateGrid(
        val xRange: AxisRange = AxisRange(-7f, 7f),
        val yRange: AxisRange = AxisRange(-4f, 4f),
        val showAxes: Boolean = true,
        val showSubGrid: Boolean = true,
        val iHatX: Float = 1f,
        val iHatY: Float = 0f,
        val jHatX: Float = 0f,
        val jHatY: Float = 1f,
        val animateTransform: Boolean = false,
        val matrixAExpr: String = "",
        val matrixBExpr: String = "",
        val matrixCExpr: String = "",
        val matrixDExpr: String = ""
    ) : MathObject()

    @Serializable
    @SerialName("function_graph")
    data class FunctionGraph(
        val expression: String = "sin(x)",
        val xMin: Float = -6f,
        val xMax: Float = 6f,
        val samples: Int = 240,
        val strokeWidthPx: Float = 5f
    ) : MathObject()

    @Serializable
    @SerialName("math_vector")
    data class MathVector(
        val startX: Float = 0f,
        val startY: Float = 0f,
        val startZ: Float = 0f,
        val endX: Float = 2f,
        val endY: Float = 1f,
        val endZ: Float = 0f,
        val showLabel: Boolean = true,
        val label: String = "v",
        val strokeWidthPx: Float = 6f,
        val startXExpr: String = "",
        val startYExpr: String = "",
        val startZExpr: String = "",
        val endXExpr: String = "",
        val endYExpr: String = "",
        val endZExpr: String = ""
    ) : MathObject()

    @Serializable
    @SerialName("latex_equation")
    data class LatexEquation(
        val latex: String = "e^{i\\pi} + 1 = 0",
        val x: Float = 0f,
        val y: Float = 0f,
        val fontSizePx: Float = 64f,
        val billboardIn3D: Boolean = true,
        val stages: List<EquationStage> = emptyList()
    ) : MathObject()

    @Serializable
    @SerialName("plain_text")
    data class PlainText(
        val text: String = "New Text",
        val x: Float = 0f,
        val y: Float = 0f,
        val fontSizeSp: Float = 52f,
        val isBold: Boolean = true,
        val isItalic: Boolean = false,
        val fontStyle: TextFontStyle = TextFontStyle.SANS,
        val morphStyle: TextMorphStyle = TextMorphStyle.WORD_GLIDE,
        val billboardIn3D: Boolean = true,
        val morphStages: List<TextMorphStage> = emptyList()
    ) : MathObject()

    @Serializable
    @SerialName("geometric_shape")
    data class GeometricShape(
        val shapeType: ShapeType = ShapeType.CIRCLE,
        val x: Float = 0f,
        val y: Float = 0f,
        val radius: Float = 1.5f,
        val width: Float = 2.4f,
        val height: Float = 1.6f,
        val sides: Int = 6,
        val sidesExpr: String = "",
        val strokeWidthPx: Float = 5f,
        val fillAlpha: Float = 0.25f,
        val morphStages: List<ShapeMorphStage> = emptyList(),
        val cutMode: ShapeCutMode = ShapeCutMode.NONE,
        val cutCount: Int = 2,
        val cutAngleDeg: Float = 0f,
        val sliceGap: Float = 0f,
        val sliceColors: List<Long> = emptyList()
    ) : MathObject()

    @Serializable
    @SerialName("tangent_secant_line")
    data class TangentSecantLine(
        val targetGraphClipId: String = "",
        val fallbackExpression: String = "sin(x)",
        val mode: DerivativeMode = DerivativeMode.TANGENT,
        val xExpr: String = "0",
        val dxExpr: String = "1.5",
        val lineLength: Float = 4.5f,
        val showPoints: Boolean = true,
        val showSlopeTriangle: Boolean = true,
        val showSlopeLabel: Boolean = true
    ) : MathObject()

    @Serializable
    @SerialName("riemann_integral")
    data class RiemannIntegral(
        val targetGraphClipId: String = "",
        val fallbackExpression: String = "sin(x)",
        val style: IntegralStyle = IntegralStyle.RIEMANN_LEFT,
        val xStartExpr: String = "0",
        val xEndExpr: String = "3.14",
        val subdivisionsExpr: String = "8",
        val fillAlpha: Float = 0.45f,
        val endColorHex: Long = 0xFF83C167,
        val showOutline: Boolean = true,
        val showAreaLabel: Boolean = true
    ) : MathObject()

    @Serializable
    @SerialName("surface_3d")
    data class Surface3D(
        val expression: String = "sin(sqrt(x^2 + y^2) - t)",
        val xMin: Float = -3.5f,
        val xMax: Float = 3.5f,
        val yMin: Float = -3.5f,
        val yMax: Float = 3.5f,
        val gridResolution: Int = 26,
        val endColorHex: Long = 0xFFFC6255,
        val fillAlpha: Float = 0.78f,
        val showWireframe: Boolean = true
    ) : MathObject()

    @Serializable
    @SerialName("dynamical_system")
    data class DynamicalSystem(
        val dxDtExpr: String = "10 * (y - x)",
        val dyDtExpr: String = "x * (28 - z) - y",
        val dzDtExpr: String = "x * y - (8/3) * z",
        val x0: Float = 0.1f,
        val y0: Float = 0f,
        val z0: Float = 0f,
        val scaleFactor: Float = 0.12f,
        val timeScale: Float = 1.5f,
        val dt: Float = 0.01f,
        val maxTrailPoints: Int = 1800,
        val showParticle: Boolean = true,
        val showVelocityVector: Boolean = false,
        val endColorHex: Long = 0xFFFC6255
    ) : MathObject()

    @Serializable
    @SerialName("vector_field")
    data class VectorField(
        val fxExpr: String = "-y",
        val fyExpr: String = "x",
        val xMin: Float = -5f,
        val xMax: Float = 5f,
        val yMin: Float = -3.5f,
        val yMax: Float = 3.5f,
        val gridSpacing: Float = 0.9f,
        val maxArrowLength: Float = 0.65f,
        val showArrows: Boolean = true,
        val showStreamlines: Boolean = true,
        val particleCount: Int = 36,
        val flowSpeed: Float = 0.8f,
        val colorByMagnitude: Boolean = true
    ) : MathObject()

    @Serializable
    @SerialName("wave_interference_field")
    data class WaveInterferenceField(
        val slitCount: Int = 2,
        val slitSeparationExpr: String = "1.8",
        val wavelengthExpr: String = "0.75",
        val waveSpeed: Float = 2.5f,
        val barrierX: Float = -3.2f,
        val screenX: Float = 3.8f,
        val showBarrier: Boolean = true,
        val showDetectorScreen: Boolean = true,
        val positiveColorHex: Long = 0xFF58C4DD,
        val negativeColorHex: Long = 0xFF1A2A4A
    ) : MathObject()

    @Serializable
    @SerialName("smart_connector")
    data class SmartConnector(
        val fromClipId: String = "",
        val toClipId: String = "",
        val startX: Float = -2f,
        val startY: Float = 0f,
        val endX: Float = 2f,
        val endY: Float = 0f,
        val style: ConnectorStyle = ConnectorStyle.ARROW,
        val endPadding: Float = 0.25f,
        val coilCount: Int = 8,
        val coilAmplitude: Float = 0.22f,
        val labelText: String = "",
        val showLiveDistance: Boolean = false,
        val strokeWidthPx: Float = 4f
    ) : MathObject()

    @Serializable
    @SerialName("parametric_curve")
    data class ParametricCurve(
        val xExpr: String = "2.2 * cos(u)",
        val yExpr: String = "2.2 * sin(u)",
        val zExpr: String = "0",
        val uMinExpr: String = "0",
        val uMaxExpr: String = "6.2832",
        val samples: Int = 200,
        val endColorHex: Long = 0xFF83C167,
        val showTracingDot: Boolean = false,
        val strokeWidthPx: Float = 5f
    ) : MathObject()

    @Serializable
    @SerialName("angle_arc")
    data class AngleArc(
        val vectorAClipId: String = "",
        val vectorBClipId: String = "",
        val angleADeg: Float = 0f,
        val angleBDeg: Float = 45f,
        val arcRadius: Float = 0.75f,
        val useReflexAngle: Boolean = false,
        val showRightAngleBox: Boolean = true,
        val showLabel: Boolean = true,
        val useRadians: Boolean = false,
        val customLabel: String = "",
        val fillAlpha: Float = 0.22f,
        val strokeWidthPx: Float = 4f
    ) : MathObject()

    @Serializable
    @SerialName("number_line")
    data class NumberLine(
        val minVal: Float = -5f,
        val maxVal: Float = 5f,
        val tickStep: Float = 1f,
        val minorSubdivisions: Int = 2,
        val visualLength: Float = 9.0f,
        val showArrows: Boolean = true,
        val showLabels: Boolean = true,
        val unitFormat: NumberLineUnitFormat = NumberLineUnitFormat.INTEGER,
        val pointers: List<NumberLinePointer> = emptyList(),
        val intervals: List<NumberLineInterval> = emptyList()
    ) : MathObject()

    @Serializable
    @SerialName("math_matrix_table")
    data class MathMatrixTable(
        val rows: Int = 2,
        val cols: Int = 2,
        val cells: List<String> = listOf("1", "0", "0", "1"),
        val bracketStyle: MatrixBracketStyle = MatrixBracketStyle.SQUARE,
        val revealMode: MatrixRevealMode = MatrixRevealMode.ROW_BY_ROW,
        val highlightedRows: List<Int> = emptyList(),
        val highlightedCols: List<Int> = emptyList(),
        val highlightColorHex: Long = 0xFF58C4DD,
        val highlightAlpha: Float = 0.28f,
        val showHeaderRow: Boolean = false,
        val colorBasisColumns: Boolean = false,
        val cellWidth: Float = 1.25f,
        val cellHeight: Float = 0.85f,
        val fontSizeSp: Float = 40f
    ) : MathObject()

    @Serializable
    @SerialName("freehand_drawing")
    data class FreehandDrawing(
        val strokes: List<InkStroke> = emptyList(),
        val sequentialReplay: Boolean = true,
        val smoothingStrength: Float = 0.6f
    ) : MathObject()

    @Serializable
    @SerialName("solid_3d")
    data class Solid3D(
        val solidType: Solid3DType = Solid3DType.CUBE,
        val radius: Float = 1.35f,
        val height: Float = 2.0f,
        val secondaryParam: Float = 0.45f,
        val segments: Int = 16,
        val rotXDeg: Float = 0f,
        val rotYDeg: Float = 0f,
        val rotZDeg: Float = 0f,
        val autoSpinSpeedDeg: Float = 25f,
        val fillAlpha: Float = 0.85f,
        val showWireframe: Boolean = true,
        val wireframeColorHex: Long = 0xFFFFFFFFL,
        val enableLighting: Boolean = true
    ) : MathObject()
}
