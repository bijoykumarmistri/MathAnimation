package com.bkm.mathanimation.engine

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.DashPathEffect
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PathMeasure
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import com.bkm.mathanimation.model.AnimationType
import com.bkm.mathanimation.model.ConnectorStyle
import com.bkm.mathanimation.model.DerivativeMode
import com.bkm.mathanimation.model.InkBrushStyle
import com.bkm.mathanimation.model.InkStroke
import com.bkm.mathanimation.model.IntegralStyle
import com.bkm.mathanimation.model.MathClip
import com.bkm.mathanimation.model.MathObject
import com.bkm.mathanimation.model.MathProject
import com.bkm.mathanimation.model.MatrixBracketStyle
import com.bkm.mathanimation.model.MatrixRevealMode
import com.bkm.mathanimation.model.ShapeCutMode
import com.bkm.mathanimation.model.ShapeMorphStage
import com.bkm.mathanimation.model.ShapeType
import com.bkm.mathanimation.model.TextFontStyle
import com.bkm.mathanimation.model.TextMorphStage
import com.bkm.mathanimation.model.TextMorphStyle
import com.bkm.mathanimation.model.applyEasing
import com.bkm.mathanimation.ui.theme.MathPalette
import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tanh

class MathSceneRenderer(
    private val latexCache: LatexBitmapCache = LatexBitmapCache(),
    private val expressionCache: ExpressionCache = ExpressionCache()
) {
    private val calculusMath = CalculusMath(expressionCache)

    // Reusable drawing primitives to avoid per-frame allocations at 60 fps
    private val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
    private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }
    private val bitmapPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    private val labelTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        textAlign = Paint.Align.CENTER
        typeface = Typeface.MONOSPACE
    }
    private val dashedPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
    }
    private val plainTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        textAlign = Paint.Align.CENTER
    }
    private val dividerStrokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
    }

    private val workPath = Path()
    private val partialPath = Path()
    private val arrowPath = Path()
    private val pieceClipPath = Path()
    private val pathMeasure = PathMeasure()
    private val clipMatrix = Matrix()

    private val pStart = FloatArray(2)
    private val pEnd = FloatArray(2)
    private val srcRect = Rect()
    private val dstRect = RectF()
    private val shapeBoundsRect = RectF()
    private val sliceOvalRect = RectF()

    private val plainTextTypefaces: Array<Typeface> = Array(12) { idx ->
        val base = when (idx / 4) {
            0 -> Typeface.SANS_SERIF
            1 -> Typeface.SERIF
            else -> Typeface.MONOSPACE
        }
        Typeface.create(base, idx % 4)
    }

    private var cachedDashOn = -1f
    private var cachedDashOff = -1f
    private var cachedDashEffect: DashPathEffect? = null

    private var surfGridCap = 0
    private var surfScreenX = FloatArray(0)
    private var surfScreenY = FloatArray(0)
    private var surfDepth = FloatArray(0)
    private var surfVisible = BooleanArray(0)
    private var surfRawZ = FloatArray(0)

    private var quadCap = 0
    private var quadCoords = FloatArray(0)
    private var quadAvgDepth = FloatArray(0)
    private var quadAvgZ = FloatArray(0)
    private var quadOrder = IntArray(0)
    private val quadWirePts = FloatArray(16)

    // Physics & Simulation renderers/buffers (zero per-frame GC)
    private val waveInterferenceRenderer = WaveInterferenceRenderer()
    private val bitmapFilterPaint = Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG)
    private val simStrokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
    private val simFillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }
    private val simPath = Path()
    private val streamlineBuffer = FloatArray((VectorFieldEngine.STREAMLINE_STEPS + 1) * 2)
    private val fieldScratch = DoubleArray(2)

    // Reusable buffers for FreehandDrawing & Solid3D (zero per-frame allocations)
    private var inkPtCap = 0
    private var inkScreenX = FloatArray(0)
    private var inkScreenY = FloatArray(0)

    private data class RenderFace3D(
        val indices: IntArray,
        val avgDepth: Float,
        val shade: Float
    )

    private var solidVertCap = 0
    private var solidWorldX = FloatArray(0)
    private var solidWorldY = FloatArray(0)
    private var solidWorldZ = FloatArray(0)
    private var solidProjX = FloatArray(0)
    private var solidProjY = FloatArray(0)
    private var solidProjDepth = FloatArray(0)
    private var solidProjVis = BooleanArray(0)
    private val solidVisibleFaces = ArrayList<RenderFace3D>(128)

    private fun ensureInkCapacity(count: Int) {
        if (count <= inkPtCap) return
        val newCap = max(count, 256)
        inkPtCap = newCap
        inkScreenX = FloatArray(newCap)
        inkScreenY = FloatArray(newCap)
    }

    private fun ensureSolidCapacity(vertCount: Int) {
        if (vertCount <= solidVertCap) return
        val newCap = max(vertCount, 256)
        solidVertCap = newCap
        solidWorldX = FloatArray(newCap)
        solidWorldY = FloatArray(newCap)
        solidWorldZ = FloatArray(newCap)
        solidProjX = FloatArray(newCap)
        solidProjY = FloatArray(newCap)
        solidProjDepth = FloatArray(newCap)
        solidProjVis = BooleanArray(newCap)
    }

    fun releaseScratch() {
        waveInterferenceRenderer.release()
        solidVisibleFaces.clear()
    }

    fun release() {
        releaseScratch()
        latexCache.clear()
        expressionCache.clear()
    }

    /**
     * Renders a single frame of [project] at [timeSec] onto any standard [android.graphics.Canvas].
     */
    fun renderFrame(
        canvas: Canvas,
        width: Int,
        height: Int,
        project: MathProject,
        timeSec: Float,
        backgroundColorHex: Long = 0xFF000000L,
        surface3DDetailCap: Int? = null,
        draftClipId: String? = null,
        draftStroke: InkStroke? = null
    ) {
        if (width <= 0 || height <= 0) return

        // 1. Configurable studio background (default Pure Black)
        canvas.drawColor(backgroundColorHex.toInt())

        val params = ParameterEngine.evaluateParameters(project.parameters, timeSec)
        val camera = KeyframeEvaluator.evaluateCamera(
            project.cameraKeyframes,
            timeSec,
            CameraState(
                centerX = project.cameraCenterX,
                centerY = project.cameraCenterY,
                zoom = project.cameraZoom,
                pitchDeg = project.cameraPitchDeg,
                yawDeg = project.cameraYawDeg,
                perspectiveStrength = project.cameraPerspectiveStrength
            )
        )
        val mapper = WorldCoordinateMapper(width, height, camera, is3DMode = project.is3DMode)

        // 2. Filter active visible clips, resolve parent-child hierarchy, and sort by depth/zOrder
        val clipMap = project.clips.associateBy { it.id }
        val visibleActiveClips = project.clips.filter { clip ->
            clip.isVisible &&
                timeSec >= clip.startTimeSec &&
                timeSec <= clip.startTimeSec + clip.durationSec
        }
        val resolvedTransforms = visibleActiveClips.associate { clip ->
            clip.id to HierarchyResolver.resolveWorldTransform(
                clip = clip,
                clipMap = clipMap,
                timeSec = timeSec,
                t = timeSec.toDouble(),
                params = params,
                expressionCache = expressionCache
            )
        }

        val sortedClips = if (mapper.is3DMode) {
            visibleActiveClips.sortedWith(
                compareBy<MathClip> { if (it.mathObject is MathObject.CoordinateGrid) 0 else 1 }
                    .thenByDescending { clip ->
                        val t = resolvedTransforms.getValue(clip.id)
                        mapper.project3D(t.x, t.y, t.z).depth
                    }
                    .thenBy { it.zOrder }
                    .thenBy { it.trackIndex }
            )
        } else {
            visibleActiveClips.sortedWith(
                compareBy<MathClip> { if (it.mathObject is MathObject.CoordinateGrid) 0 else 1 }
                    .thenBy { it.zOrder }
                    .thenBy { it.trackIndex }
            )
        }

        for (clip in sortedClips) {
            val rawIn = if (clip.entryDurationSec <= 0f) {
                1f
            } else {
                ((timeSec - clip.startSec) / clip.entryDurationSec).coerceIn(0f, 1f)
            }
            val inP = applyEasing(rawIn, clip.easing)

            val rawOut = if (clip.exitDurationSec <= 0f) {
                0f
            } else {
                ((timeSec - (clip.endSec - clip.exitDurationSec)) / clip.exitDurationSec).coerceIn(0f, 1f)
            }
            val outP = applyEasing(rawOut, clip.easing)

            val entryAlpha = when (clip.entryAnim) {
                AnimationType.FADE_IN -> inP
                else -> 1f
            }
            val exitAlpha = when (clip.exitAnim) {
                AnimationType.NONE -> 1f
                else -> 1f - outP
            }
            val alpha = (entryAlpha * exitAlpha).coerceIn(0f, 1f)
            if (alpha <= 0.001f) continue

            val popInScale = if (clip.entryAnim == AnimationType.SCALE_POP) inP.coerceAtLeast(0.001f) else 1f
            val popOutScale = if (clip.exitAnim == AnimationType.SCALE_POP) (1f - outP).coerceAtLeast(0.001f) else 1f

            val clipTimeSec = (timeSec - clip.startSec).coerceAtLeast(0f)
            val resolved = resolvedTransforms[clip.id] ?: continue
            val transform = resolved.toEvaluatedTransform()
            val effectiveClip = if (resolved.z != clip.z) clip.copy(z = resolved.z) else clip
            val effectiveScale = transform.scale * popInScale * popOutScale

            val isWorldSpaceObject = clip.mathObject is MathObject.SmartConnector ||
                clip.mathObject is MathObject.AngleArc
            val saveCount = canvas.save()
            if (!mapper.is3DMode && !isWorldSpaceObject) {
                val pivotX = mapper.worldToScreenX(transform.x)
                val pivotY = mapper.worldToScreenY(transform.y)
                val translatePxX = transform.x * mapper.pixelsPerUnit
                val translatePxY = -transform.y * mapper.pixelsPerUnit

                canvas.translate(translatePxX, translatePxY)
                if (transform.rotationDeg != 0f || effectiveScale != 1f) {
                    canvas.rotate(transform.rotationDeg, pivotX - translatePxX, pivotY - translatePxY)
                    canvas.scale(effectiveScale, effectiveScale, pivotX - translatePxX, pivotY - translatePxY)
                }
            }

            val worldTransform = if (mapper.is3DMode) transform else IDENTITY_TRANSFORM
            val worldScale = if (mapper.is3DMode) effectiveScale else 1f

            try {
                when (val obj = effectiveClip.mathObject) {
                    is MathObject.CoordinateGrid -> renderCoordinateGrid(
                        canvas, mapper, obj, effectiveClip, inP, alpha, timeSec, params, worldTransform, worldScale
                    )
                    is MathObject.FunctionGraph -> renderFunctionGraph(
                        canvas, mapper, obj, effectiveClip, inP, alpha, clipTimeSec, params, worldTransform, worldScale
                    )
                    is MathObject.MathVector -> renderMathVector(
                        canvas, mapper, obj, effectiveClip, inP, alpha, timeSec, params, worldTransform, worldScale
                    )
                    is MathObject.LatexEquation -> renderLatexEquation(
                        canvas, mapper, obj, effectiveClip, clipTimeSec, inP, alpha, params, worldTransform, worldScale
                    )
                    is MathObject.PlainText -> renderPlainText(
                        canvas, mapper, obj, effectiveClip, clipTimeSec, inP, alpha, params, worldTransform, worldScale
                    )
                    is MathObject.GeometricShape -> renderGeometricShape(
                        canvas, mapper, obj, effectiveClip, clipTimeSec, inP, alpha, timeSec, params, worldTransform, worldScale
                    )
                    is MathObject.TangentSecantLine -> renderTangentSecantLine(
                        canvas, mapper, project, obj, effectiveClip, inP, alpha, timeSec, params, worldTransform, worldScale
                    )
                    is MathObject.RiemannIntegral -> renderRiemannIntegral(
                        canvas, mapper, project, obj, effectiveClip, inP, alpha, timeSec, params, worldTransform, worldScale
                    )
                    is MathObject.Surface3D -> renderSurface3D(
                        canvas, mapper, obj, effectiveClip, inP, alpha, timeSec, params, transform, effectiveScale, surface3DDetailCap
                    )
                    is MathObject.DynamicalSystem -> drawDynamicalSystem(
                        canvas, obj, effectiveClip, clipTimeSec, (alpha * 255f).roundToInt().coerceIn(0, 255),
                        params, mapper, worldTransform, worldScale
                    )
                    is MathObject.VectorField -> drawVectorField(
                        canvas, obj, effectiveClip, clipTimeSec, (alpha * 255f).roundToInt().coerceIn(0, 255),
                        params, mapper, worldTransform, worldScale
                    )
                    is MathObject.WaveInterferenceField -> drawWaveInterferenceField(
                        canvas, obj, effectiveClip, clipTimeSec, (alpha * 255f).roundToInt().coerceIn(0, 255),
                        params, mapper, worldTransform, worldScale, isExportMode = (surface3DDetailCap == null)
                    )
                    is MathObject.SmartConnector -> drawSmartConnector(
                        canvas = canvas,
                        clip = effectiveClip,
                        connector = obj,
                        worldZ = resolved.z,
                        clipMap = clipMap,
                        timeSec = timeSec,
                        inP = inP,
                        alpha = alpha,
                        mapper = mapper,
                        params = params
                    )
                    is MathObject.ParametricCurve -> renderParametricCurve(
                        canvas = canvas,
                        mapper = mapper,
                        curve = obj,
                        clip = effectiveClip,
                        inP = inP,
                        alpha = alpha,
                        timeSec = timeSec,
                        params = params,
                        transform = worldTransform,
                        effectiveScale = worldScale
                    )
                    is MathObject.AngleArc -> renderAngleArc(
                        canvas = canvas,
                        mapper = mapper,
                        arc = obj,
                        clip = effectiveClip,
                        resolved = resolved,
                        clipMap = clipMap,
                        timeSec = timeSec,
                        inP = inP,
                        alpha = alpha,
                        params = params
                    )
                    is MathObject.NumberLine -> drawNumberLine(
                        canvas = canvas,
                        clip = effectiveClip,
                        nl = obj,
                        worldTransform = worldTransform,
                        effectiveScale = worldScale,
                        timeSec = timeSec,
                        inP = inP,
                        isDrawOn = effectiveClip.entryAnim == AnimationType.DRAW_ON,
                        alpha = alpha,
                        mapper = mapper,
                        params = params,
                        canvasBackgroundHex = backgroundColorHex
                    )
                    is MathObject.MathMatrixTable -> drawMathMatrixTable(
                        canvas = canvas,
                        clip = effectiveClip,
                        mat = obj,
                        worldTransform = worldTransform,
                        effectiveScale = worldScale,
                        timeSec = timeSec,
                        inP = inP,
                        isDrawOn = effectiveClip.entryAnim == AnimationType.DRAW_ON,
                        alpha = alpha,
                        mapper = mapper,
                        params = params
                    )
                    is MathObject.FreehandDrawing -> drawFreehandDrawing(
                        canvas = canvas,
                        clip = effectiveClip,
                        drawing = obj,
                        worldTransform = worldTransform,
                        worldScale = worldScale,
                        inP = inP,
                        isDrawOn = effectiveClip.entryAnim == AnimationType.DRAW_ON,
                        clipAlpha = (alpha * 255f).roundToInt().coerceIn(0, 255),
                        mapper = mapper,
                        draftStroke = if (effectiveClip.id == draftClipId) draftStroke else null
                    )
                    is MathObject.Solid3D -> drawSolid3D(
                        canvas = canvas,
                        clip = effectiveClip,
                        solid = obj,
                        worldTransform = worldTransform,
                        worldScale = worldScale,
                        clipLocalTimeSec = clipTimeSec,
                        inP = inP,
                        isDrawOn = effectiveClip.entryAnim == AnimationType.DRAW_ON,
                        clipAlpha = (alpha * 255f).roundToInt().coerceIn(0, 255),
                        mapper = mapper
                    )
                }
            } finally {
                canvas.restoreToCount(saveCount)
            }
        }
    }

    // -------------------------------------------------------------------------
    // CoordinateGrid
    // -------------------------------------------------------------------------
    private fun renderCoordinateGrid(
        canvas: Canvas,
        mapper: WorldCoordinateMapper,
        grid: MathObject.CoordinateGrid,
        clip: MathClip,
        inP: Float,
        alpha: Float,
        timeSec: Float,
        params: Map<String, Double>,
        transform: EvaluatedTransform,
        effectiveScale: Float
    ) {
        val transformP = if (grid.animateTransform) inP else 0f
        val drawP = if (clip.entryAnim == AnimationType.DRAW_ON && !grid.animateTransform) inP else 1f

        val iHatX = resolveExpr(grid.matrixAExpr, grid.iHatX, timeSec, params)
        val iHatY = resolveExpr(grid.matrixCExpr, grid.iHatY, timeSec, params)
        val jHatX = resolveExpr(grid.matrixBExpr, grid.jHatX, timeSec, params)
        val jHatY = resolveExpr(grid.matrixDExpr, grid.jHatY, timeSec, params)

        val pad = if (grid.animateTransform) 12 else if (mapper.is3DMode) 4 else 2
        val minX = if (mapper.is3DMode) grid.xRange.min.toInt().coerceAtMost(-6) else floor(mapper.visibleMinX).toInt() - pad
        val maxX = if (mapper.is3DMode) grid.xRange.max.toInt().coerceAtLeast(6) else ceil(mapper.visibleMaxX).toInt() + pad
        val minY = if (mapper.is3DMode) grid.yRange.min.toInt().coerceAtMost(-6) else floor(mapper.visibleMinY).toInt() - pad
        val maxY = if (mapper.is3DMode) grid.yRange.max.toInt().coerceAtLeast(6) else ceil(mapper.visibleMaxY).toInt() + pad

        // 1. Subtle dark-grey sub-grid (0.5 unit increments)
        if (grid.showSubGrid) {
            strokePaint.color = withAlpha(SUB_GRID_COLOR, alpha)
            strokePaint.strokeWidth = mapper.pxAt1080p(1.2f)

            var x = minX + 0.5f
            while (x <= maxX) {
                drawTransformedSegment(
                    canvas, mapper,
                    x, minY.toFloat(), x, maxY.toFloat(),
                    iHatX, iHatY, jHatX, jHatY, transformP, drawP,
                    transform, effectiveScale, clip.z
                )
                x += 1f
            }
            var y = minY + 0.5f
            while (y <= maxY) {
                drawTransformedSegment(
                    canvas, mapper,
                    minX.toFloat(), y, maxX.toFloat(), y,
                    iHatX, iHatY, jHatX, jHatY, transformP, drawP,
                    transform, effectiveScale, clip.z
                )
                y += 1f
            }
        }

        // 2. Crisp blue-tinted main grid lines (integer increments)
        strokePaint.color = withAlpha(MAIN_GRID_COLOR, alpha)
        strokePaint.strokeWidth = mapper.pxAt1080p(2.0f)

        for (x in minX..maxX) {
            if (grid.showAxes && x == 0) continue
            drawTransformedSegment(
                canvas, mapper,
                x.toFloat(), minY.toFloat(), x.toFloat(), maxY.toFloat(),
                iHatX, iHatY, jHatX, jHatY, transformP, drawP,
                transform, effectiveScale, clip.z
            )
        }
        for (y in minY..maxY) {
            if (grid.showAxes && y == 0) continue
            drawTransformedSegment(
                canvas, mapper,
                minX.toFloat(), y.toFloat(), maxX.toFloat(), y.toFloat(),
                iHatX, iHatY, jHatX, jHatY, transformP, drawP,
                transform, effectiveScale, clip.z
            )
        }

        // 3. White X and Y axes (plus Z-axis in 3D mode) with arrowheads
        if (grid.showAxes) {
            strokePaint.color = withAlpha(AXIS_COLOR, alpha)
            strokePaint.strokeWidth = mapper.pxAt1080p(3.2f)

            val axisXMin = if (mapper.is3DMode) minX.toFloat() else mapper.visibleMinX + 0.15f
            val axisXMax = if (mapper.is3DMode) maxX.toFloat() else mapper.visibleMaxX - 0.15f
            val axisYMin = if (mapper.is3DMode) minY.toFloat() else mapper.visibleMinY + 0.15f
            val axisYMax = if (mapper.is3DMode) maxY.toFloat() else mapper.visibleMaxY - 0.15f

            drawTransformedSegment(
                canvas, mapper,
                axisXMin, 0f, axisXMax, 0f,
                iHatX, iHatY, jHatX, jHatY, transformP, drawP,
                transform, effectiveScale, clip.z
            )
            drawTransformedSegment(
                canvas, mapper,
                0f, axisYMin, 0f, axisYMax,
                iHatX, iHatY, jHatX, jHatY, transformP, drawP,
                transform, effectiveScale, clip.z
            )

            if (drawP > 0.15f) {
                val headSize = mapper.pxAt1080p(14f)
                fillPaint.color = withAlpha(AXIS_COLOR, alpha)

                val midX = (axisXMin + axisXMax) * 0.5f
                val tipX = midX + (axisXMax - midX) * drawP
                projectTransformedWorldPoint(mapper, 0f, 0f, 0f, iHatX, iHatY, jHatX, jHatY, transformP, transform, effectiveScale, clip.z, pStart)
                projectTransformedWorldPoint(mapper, tipX, 0f, 0f, iHatX, iHatY, jHatX, jHatY, transformP, transform, effectiveScale, clip.z, pEnd)
                if (pStart[0].isFinite() && pEnd[0].isFinite()) {
                    drawArrowHead(canvas, pStart[0], pStart[1], pEnd[0], pEnd[1], headSize)
                }

                val midY = (axisYMin + axisYMax) * 0.5f
                val tipY = midY + (axisYMax - midY) * drawP
                projectTransformedWorldPoint(mapper, 0f, tipY, 0f, iHatX, iHatY, jHatX, jHatY, transformP, transform, effectiveScale, clip.z, pEnd)
                if (pStart[0].isFinite() && pEnd[0].isFinite()) {
                    drawArrowHead(canvas, pStart[0], pStart[1], pEnd[0], pEnd[1], headSize)
                }
            }

            if (mapper.is3DMode) {
                val zMin = -3.5f * drawP
                val zMax = 3.5f * drawP
                val pZ0 = projectWorldPoint(mapper, 0f, 0f, zMin, transform, effectiveScale, clip.z)
                val pZ1 = projectWorldPoint(mapper, 0f, 0f, zMax, transform, effectiveScale, clip.z)
                if (pZ0.isVisible && pZ1.isVisible) {
                    val zColor = withAlpha(0xFFB8ECFF.toInt(), alpha * 0.9f)
                    strokePaint.color = zColor
                    strokePaint.strokeWidth = mapper.pxAt1080p(2.8f)
                    canvas.drawLine(pZ0.screenX, pZ0.screenY, pZ1.screenX, pZ1.screenY, strokePaint)
                    if (drawP > 0.15f) {
                        fillPaint.color = zColor
                        drawArrowHead(canvas, pZ0.screenX, pZ0.screenY, pZ1.screenX, pZ1.screenY, mapper.pxAt1080p(13f))
                    }
                }
            }
        }
    }

    private fun drawTransformedSegment(
        canvas: Canvas,
        mapper: WorldCoordinateMapper,
        wx0: Float,
        wy0: Float,
        wx1: Float,
        wy1: Float,
        iHatX: Float,
        iHatY: Float,
        jHatX: Float,
        jHatY: Float,
        transformP: Float,
        drawP: Float,
        transform: EvaluatedTransform,
        effectiveScale: Float,
        clipZ: Float
    ) {
        if (drawP >= 0.999f) {
            projectTransformedWorldPoint(mapper, wx0, wy0, 0f, iHatX, iHatY, jHatX, jHatY, transformP, transform, effectiveScale, clipZ, pStart)
            projectTransformedWorldPoint(mapper, wx1, wy1, 0f, iHatX, iHatY, jHatX, jHatY, transformP, transform, effectiveScale, clipZ, pEnd)
        } else {
            val midX = (wx0 + wx1) * 0.5f
            val midY = (wy0 + wy1) * 0.5f
            val curX0 = midX + (wx0 - midX) * drawP
            val curY0 = midY + (wy0 - midY) * drawP
            val curX1 = midX + (wx1 - midX) * drawP
            val curY1 = midY + (wy1 - midY) * drawP
            projectTransformedWorldPoint(mapper, curX0, curY0, 0f, iHatX, iHatY, jHatX, jHatY, transformP, transform, effectiveScale, clipZ, pStart)
            projectTransformedWorldPoint(mapper, curX1, curY1, 0f, iHatX, iHatY, jHatX, jHatY, transformP, transform, effectiveScale, clipZ, pEnd)
        }

        if (pStart[0].isFinite() && pEnd[0].isFinite()) {
            canvas.drawLine(pStart[0], pStart[1], pEnd[0], pEnd[1], strokePaint)
        }
    }

    // -------------------------------------------------------------------------
    // FunctionGraph
    // -------------------------------------------------------------------------
    private fun renderFunctionGraph(
        canvas: Canvas,
        mapper: WorldCoordinateMapper,
        graph: MathObject.FunctionGraph,
        clip: MathClip,
        inP: Float,
        alpha: Float,
        tSec: Float,
        params: Map<String, Double>,
        transform: EvaluatedTransform,
        effectiveScale: Float
    ) {
        val xMin = if (mapper.is3DMode) graph.xMin else graph.xMin.coerceAtLeast(mapper.visibleMinX - 1f)
        val xMax = if (mapper.is3DMode) graph.xMax else graph.xMax.coerceAtMost(mapper.visibleMaxX + 1f)
        if (xMax <= xMin) return

        val sampleCount = ((xMax - xMin) * mapper.pixelsPerUnit / 2.5f)
            .roundToInt()
            .coerceIn(120, 1200)
        val dx = (xMax - xMin) / sampleCount
        val discontinuityLimit = mapper.worldHeight * 2.5f

        workPath.reset()
        var hasOpenContour = false
        var prevY = 0f

        for (i in 0..sampleCount) {
            val wx = xMin + i * dx
            val wyDouble = expressionCache.evaluate(graph.expression, wx.toDouble(), tSec.toDouble(), params)
            if (wyDouble == null) {
                hasOpenContour = false
                continue
            }

            val wy = wyDouble.toFloat()
            if (abs(wy) > mapper.worldHeight * 8f) {
                hasOpenContour = false
                continue
            }

            val pt = projectWorldPoint(mapper, wx, wy, 0f, transform, effectiveScale, clip.z)
            if (!pt.isVisible) {
                hasOpenContour = false
                continue
            }
            val sx = pt.screenX
            val sy = pt.screenY

            if (!hasOpenContour || abs(wy - prevY) > discontinuityLimit) {
                workPath.moveTo(sx, sy)
                hasOpenContour = true
            } else {
                workPath.lineTo(sx, sy)
            }
            prevY = wy
        }

        strokePaint.color = withAlpha(clip.color, alpha)
        strokePaint.strokeWidth = mapper.pxAt1080p(graph.strokeWidthPx)

        if (clip.entryAnim == AnimationType.DRAW_ON && inP < 0.999f) {
            extractPathProgress(workPath, inP, partialPath)
            canvas.drawPath(partialPath, strokePaint)
        } else {
            canvas.drawPath(workPath, strokePaint)
        }
    }

    // -------------------------------------------------------------------------
    // MathVector
    // -------------------------------------------------------------------------
    private fun renderMathVector(
        canvas: Canvas,
        mapper: WorldCoordinateMapper,
        vec: MathObject.MathVector,
        clip: MathClip,
        inP: Float,
        alpha: Float,
        timeSec: Float,
        params: Map<String, Double>,
        transform: EvaluatedTransform,
        effectiveScale: Float
    ) {
        val lengthFactor = if (clip.entryAnim == AnimationType.DRAW_ON) inP else 1f
        if (lengthFactor <= 0.001f) return

        val startX = resolveExpr(vec.startXExpr, vec.startX, timeSec, params)
        val startY = resolveExpr(vec.startYExpr, vec.startY, timeSec, params)
        val startZ = if (mapper.is3DMode) resolveExpr(vec.startZExpr, vec.startZ, timeSec, params) else 0f
        val endX = resolveExpr(vec.endXExpr, vec.endX, timeSec, params)
        val endY = resolveExpr(vec.endYExpr, vec.endY, timeSec, params)
        val endZ = if (mapper.is3DMode) resolveExpr(vec.endZExpr, vec.endZ, timeSec, params) else 0f

        val curEndX = startX + (endX - startX) * lengthFactor
        val curEndY = startY + (endY - startY) * lengthFactor
        val curEndZ = startZ + (endZ - startZ) * lengthFactor

        val p0 = projectWorldPoint(mapper, startX, startY, startZ, transform, effectiveScale, clip.z)
        val p1 = projectWorldPoint(mapper, curEndX, curEndY, curEndZ, transform, effectiveScale, clip.z)
        if (!p0.isVisible || !p1.isVisible) return

        val sx0 = p0.screenX
        val sy0 = p0.screenY
        val sx1 = p1.screenX
        val sy1 = p1.screenY

        val dx = sx1 - sx0
        val dy = sy1 - sy0
        val pixelLen = hypot(dx, dy)
        if (pixelLen < 1f) return

        val perspAvg = ((p0.scaleFactor + p1.scaleFactor) * 0.5f).coerceIn(0.4f, 2.5f)
        val strokePx = mapper.pxAt1080p(vec.strokeWidthPx) * (if (mapper.is3DMode) perspAvg else 1f)
        val headSize = (mapper.pxAt1080p(22f) * (if (mapper.is3DMode) p1.scaleFactor else 1f))
            .coerceAtMost(pixelLen * 0.45f)

        val trim = (headSize * 0.72f).coerceAtMost(pixelLen)
        val shaftEndX = sx1 - (dx / pixelLen) * trim
        val shaftEndY = sy1 - (dy / pixelLen) * trim

        val colorWithAlpha = withAlpha(clip.color, alpha)
        strokePaint.color = colorWithAlpha
        strokePaint.strokeWidth = strokePx
        canvas.drawLine(sx0, sy0, shaftEndX, shaftEndY, strokePaint)

        fillPaint.color = colorWithAlpha
        drawArrowHead(canvas, sx0, sy0, sx1, sy1, headSize)

        if (vec.showLabel && vec.label.isNotBlank() && lengthFactor > 0.4f) {
            val midX = (sx0 + sx1) * 0.5f
            val midY = (sy0 + sy1) * 0.5f
            val nx = -dy / pixelLen
            val ny = dx / pixelLen
            val offsetPx = mapper.pxAt1080p(24f)
            val lx = midX + nx * offsetPx
            val ly = midY + ny * offsetPx
            labelTextPaint.textSize = mapper.pxAt1080p(30f)
            labelTextPaint.color = colorWithAlpha
            if (mapper.is3DMode && abs(perspAvg - 1f) > 1e-3f) {
                val sSave = canvas.save()
                canvas.scale(perspAvg, perspAvg, lx, ly)
                canvas.drawText(vec.label, lx, ly, labelTextPaint)
                canvas.restoreToCount(sSave)
            } else {
                canvas.drawText(vec.label, lx, ly, labelTextPaint)
            }
        }
    }

    // -------------------------------------------------------------------------
    // LatexEquation (static & morphing stages)
    // -------------------------------------------------------------------------
    private fun renderLatexEquation(
        canvas: Canvas,
        mapper: WorldCoordinateMapper,
        eq: MathObject.LatexEquation,
        clip: MathClip,
        clipLocalTimeSec: Float,
        inP: Float,
        alpha: Float,
        params: Map<String, Double>,
        transform: EvaluatedTransform,
        effectiveScale: Float
    ) {
        val pt = projectWorldPoint(mapper, eq.x, eq.y, 0f, transform, effectiveScale, clip.z)
        if (!pt.isVisible) return

        val scale3D = if (mapper.is3DMode) (effectiveScale * pt.scaleFactor).coerceIn(0.25f, 4f) else 1f
        val saveCount = canvas.save()
        try {
            if (mapper.is3DMode && !eq.billboardIn3D) {
                val cosPitch = cos(Math.toRadians(mapper.camera.pitchDeg.toDouble())).toFloat()
                    .coerceIn(0.18f, 1f)
                canvas.scale(1f, cosPitch, pt.screenX, pt.screenY)
                canvas.rotate(-mapper.camera.yawDeg, pt.screenX, pt.screenY)
            }

            if (eq.stages.isNotEmpty()) {
                drawMorphingLatex(canvas, mapper, eq, clip, clipLocalTimeSec, inP, alpha, params, pt.screenX, pt.screenY, scale3D)
                return
            }

            val resolved = ParameterEngine.substituteLatexParameters(eq.latex, params)
            val scaledFontPx = mapper.pxAt1080p(eq.fontSizePx) * scale3D
            renderSingleLatexBitmap(canvas, mapper, resolved, scaledFontPx, pt.screenX, pt.screenY, clip, inP, alpha)
        } finally {
            canvas.restoreToCount(saveCount)
        }
    }

    private fun renderSingleLatexBitmap(
        canvas: Canvas,
        mapper: WorldCoordinateMapper,
        latex: String,
        scaledFontPx: Float,
        cx: Float,
        cy: Float,
        clip: MathClip,
        inP: Float,
        alpha: Float
    ) {
        val (bmp, bmpScale) = latexCache.getOrRenderScaled(latex, scaledFontPx, clip.color)
        val drawW = bmp.width * bmpScale
        val drawH = bmp.height * bmpScale
        val halfW = drawW * 0.5f
        val halfH = drawH * 0.5f

        val isDrawOn = clip.entryAnim == AnimationType.DRAW_ON
        val verticalSlideOffset = if (isDrawOn) (1f - inP) * mapper.pxAt1080p(24f) else 0f
        val revealFraction = if (isDrawOn) inP else 1f
        val effectiveAlpha = if (isDrawOn) alpha * (0.25f + 0.75f * inP) else alpha

        val left = cx - halfW
        val top = cy - halfH + verticalSlideOffset
        val right = cx + halfW
        val bottom = cy + halfH + verticalSlideOffset

        srcRect.set(0, 0, bmp.width, bmp.height)
        dstRect.set(left, top, right, bottom)
        bitmapPaint.alpha = (effectiveAlpha * 255f).roundToInt().coerceIn(0, 255)

        if (isDrawOn && revealFraction < 0.999f) {
            val saveCount = canvas.save()
            canvas.clipRect(left, top, left + drawW * revealFraction, bottom)
            canvas.drawBitmap(bmp, srcRect, dstRect, bitmapPaint)
            canvas.restoreToCount(saveCount)
        } else {
            canvas.drawBitmap(bmp, srcRect, dstRect, bitmapPaint)
        }
    }

    private data class TokenLayout(
        val token: String,
        val bitmap: android.graphics.Bitmap,
        val bmpScale: Float,
        val centerX: Float,
        val centerY: Float
    )

    private fun drawMorphingLatex(
        canvas: Canvas,
        mapper: WorldCoordinateMapper,
        eq: MathObject.LatexEquation,
        clip: MathClip,
        clipLocalTimeSec: Float,
        inP: Float,
        alpha: Float,
        params: Map<String, Double>,
        cx: Float,
        cy: Float,
        scale3D: Float = 1f
    ) {
        val stages = eq.stages.sortedBy { it.timeOffsetSec }
        if (stages.isEmpty()) return

        val scaledFontPx = mapper.pxAt1080p(eq.fontSizePx) * scale3D

        var activeIdx = 0
        for (i in stages.indices) {
            if (clipLocalTimeSec >= stages[i].timeOffsetSec) activeIdx = i else break
        }

        val currentStage = stages[activeIdx]
        val prevStage = if (activeIdx > 0) stages[activeIdx - 1] else null
        val morphEnd = currentStage.timeOffsetSec + currentStage.morphDurationSec

        if (prevStage == null || currentStage.morphDurationSec <= 1e-4f || clipLocalTimeSec >= morphEnd) {
            val resolved = ParameterEngine.substituteLatexParameters(currentStage.latex, params)
                .replace("|", " ")
            renderSingleLatexBitmap(canvas, mapper, resolved, scaledFontPx, cx, cy, clip, inP, alpha)
            return
        }

        val u = ((clipLocalTimeSec - currentStage.timeOffsetSec) / currentStage.morphDurationSec)
            .coerceIn(0f, 1f)
        val p = applyEasing(u, currentStage.easing)

        val fromTokens = LatexTokenizer.tokenize(
            ParameterEngine.substituteLatexParameters(prevStage.latex, params)
        )
        val toTokens = LatexTokenizer.tokenize(
            ParameterEngine.substituteLatexParameters(currentStage.latex, params)
        )

        val gapPx = scaledFontPx * 0.14f
        val fromLayout = layoutTokenRow(fromTokens, scaledFontPx, clip.color, cx, cy, gapPx)
        val toLayout = layoutTokenRow(toTokens, scaledFontPx, clip.color, cx, cy, gapPx)

        val matchedToIndices = HashSet<Int>()
        val matchedPairs = mutableListOf<Pair<TokenLayout, TokenLayout>>()
        val unmatchedFrom = mutableListOf<TokenLayout>()

        for (fromItem in fromLayout) {
            val matchIdx = toLayout.indices.firstOrNull { idx ->
                idx !in matchedToIndices && toLayout[idx].token == fromItem.token
            }
            if (matchIdx != null) {
                matchedToIndices.add(matchIdx)
                matchedPairs.add(fromItem to toLayout[matchIdx])
            } else {
                unmatchedFrom.add(fromItem)
            }
        }
        val unmatchedTo = toLayout.filterIndexed { idx, _ -> idx !in matchedToIndices }

        val outProgress = (p / 0.6f).coerceIn(0f, 1f)
        val outAlpha = alpha * (1f - outProgress)
        if (outAlpha > 0.005f) {
            val outScale = 1f - 0.15f * outProgress
            for (item in unmatchedFrom) {
                drawTokenBitmap(canvas, item.bitmap, item.centerX, item.centerY, outScale * item.bmpScale, outAlpha)
            }
        }

        val inProgress = ((p - 0.4f) / 0.6f).coerceIn(0f, 1f)
        val inAlpha = alpha * inProgress
        if (inAlpha > 0.005f) {
            val inScale = 0.85f + 0.15f * inProgress
            for (item in unmatchedTo) {
                drawTokenBitmap(canvas, item.bitmap, item.centerX, item.centerY, inScale * item.bmpScale, inAlpha)
            }
        }

        val maxArcPx = mapper.pxAt1080p(60f)
        for ((fromItem, toItem) in matchedPairs) {
            val curX = fromItem.centerX + (toItem.centerX - fromItem.centerX) * p
            val travel = abs(toItem.centerX - fromItem.centerX)
            val arcHeight = (travel * 0.18f).coerceAtMost(maxArcPx)
            val liftY = -sin(p * PI).toFloat() * arcHeight
            val curY = fromItem.centerY + (toItem.centerY - fromItem.centerY) * p + liftY
            drawTokenBitmap(canvas, toItem.bitmap, curX, curY, toItem.bmpScale, alpha)
        }
    }

    private fun layoutTokenRow(
        tokens: List<String>,
        fontSizePx: Float,
        colorInt: Int,
        rowCenterX: Float,
        rowCenterY: Float,
        gapPx: Float
    ): List<TokenLayout> {
        if (tokens.isEmpty()) return emptyList()
        val bitmaps = tokens.map { latexCache.getOrRenderScaled(it, fontSizePx, colorInt) }
        var totalWidth = gapPx * (bitmaps.size - 1).coerceAtLeast(0)
        for (sb in bitmaps) {
            totalWidth += sb.bitmap.width * sb.scale
        }
        var cursorX = rowCenterX - totalWidth * 0.5f

        return tokens.mapIndexed { idx, token ->
            val sb = bitmaps[idx]
            val drawW = sb.bitmap.width * sb.scale
            val itemCx = cursorX + drawW * 0.5f
            cursorX += drawW + gapPx
            TokenLayout(token = token, bitmap = sb.bitmap, bmpScale = sb.scale, centerX = itemCx, centerY = rowCenterY)
        }
    }

    private fun drawTokenBitmap(
        canvas: Canvas,
        bmp: android.graphics.Bitmap,
        cx: Float,
        cy: Float,
        scale: Float,
        alpha: Float
    ) {
        val hw = bmp.width * 0.5f * scale
        val hh = bmp.height * 0.5f * scale
        srcRect.set(0, 0, bmp.width, bmp.height)
        dstRect.set(cx - hw, cy - hh, cx + hw, cy + hh)
        bitmapPaint.alpha = (alpha * 255f).roundToInt().coerceIn(0, 255)
        canvas.drawBitmap(bmp, srcRect, dstRect, bitmapPaint)
    }

    private fun resolvePlainTextTypeface(
        fontStyle: TextFontStyle,
        isBold: Boolean,
        isItalic: Boolean
    ): Typeface {
        val baseIdx = when (fontStyle) {
            TextFontStyle.SANS -> 0
            TextFontStyle.SERIF -> 1
            TextFontStyle.MONOSPACE -> 2
        }
        val styleIdx = (if (isBold) 1 else 0) or (if (isItalic) 2 else 0)
        return plainTextTypefaces[baseIdx * 4 + styleIdx]
    }

    // -------------------------------------------------------------------------
    // PlainText (static & morphing stages)
    // -------------------------------------------------------------------------
    private fun renderPlainText(
        canvas: Canvas,
        mapper: WorldCoordinateMapper,
        obj: MathObject.PlainText,
        clip: MathClip,
        clipLocalTimeSec: Float,
        inP: Float,
        alpha: Float,
        params: Map<String, Double>,
        transform: EvaluatedTransform,
        effectiveScale: Float
    ) {
        val pt = projectWorldPoint(mapper, obj.x, obj.y, 0f, transform, effectiveScale, clip.z)
        if (!pt.isVisible) return

        val scale3D = if (mapper.is3DMode) (effectiveScale * pt.scaleFactor).coerceIn(0.25f, 4f) else 1f
        plainTextPaint.typeface = resolvePlainTextTypeface(obj.fontStyle, obj.isBold, obj.isItalic)
        plainTextPaint.textSize = mapper.pxAt1080p(obj.fontSizeSp)
        plainTextPaint.textAlign = Paint.Align.CENTER

        val saveCount = canvas.save()
        try {
            if (mapper.is3DMode && !obj.billboardIn3D) {
                val cosPitch = cos(Math.toRadians(mapper.camera.pitchDeg.toDouble())).toFloat()
                    .coerceIn(0.18f, 1f)
                canvas.scale(1f, cosPitch, pt.screenX, pt.screenY)
                canvas.rotate(-mapper.camera.yawDeg, pt.screenX, pt.screenY)
            }
            if (mapper.is3DMode && abs(scale3D - 1f) > 1e-3f) {
                canvas.scale(scale3D, scale3D, pt.screenX, pt.screenY)
            }

            if (obj.morphStages.isEmpty()) {
                val resolved = ParameterEngine.substituteLatexParameters(obj.text, params)
                drawSinglePlainText(canvas, mapper, resolved, pt.screenX, pt.screenY, clip, inP, alpha)
                return
            }

            val stages = obj.morphStages.sortedBy { it.timeOffsetSec }
            if (clipLocalTimeSec < stages[0].timeOffsetSec) {
                val resolved = ParameterEngine.substituteLatexParameters(obj.text, params)
                drawSinglePlainText(canvas, mapper, resolved, pt.screenX, pt.screenY, clip, inP, alpha)
                return
            }

            var activeIdx = 0
            for (i in stages.indices) {
                if (clipLocalTimeSec >= stages[i].timeOffsetSec) activeIdx = i else break
            }
            val currentStage = stages[activeIdx]
            val prevStage = when {
                activeIdx > 0 -> stages[activeIdx - 1]
                stages[0].timeOffsetSec > 1e-4f -> TextMorphStage(0f, obj.text)
                else -> null
            }
            val morphEnd = currentStage.timeOffsetSec + currentStage.morphDurationSec

            if (prevStage == null || currentStage.morphDurationSec <= 1e-4f || clipLocalTimeSec >= morphEnd) {
                val resolved = ParameterEngine.substituteLatexParameters(currentStage.text, params)
                drawSinglePlainText(canvas, mapper, resolved, pt.screenX, pt.screenY, clip, inP, alpha)
                return
            }

            val u = ((clipLocalTimeSec - currentStage.timeOffsetSec) / currentStage.morphDurationSec)
                .coerceIn(0f, 1f)
            val p = applyEasing(u, currentStage.easing)

            val fromText = ParameterEngine.substituteLatexParameters(prevStage.text, params)
            val toText = ParameterEngine.substituteLatexParameters(currentStage.text, params)
            drawMorphingPlainText(
                canvas = canvas,
                mapper = mapper,
                fromText = fromText,
                toText = toText,
                morphStyle = obj.morphStyle,
                progress = p,
                cx = pt.screenX,
                cy = pt.screenY,
                color = clip.color,
                alpha = alpha
            )
        } finally {
            canvas.restoreToCount(saveCount)
        }
    }

    private fun drawSinglePlainText(
        canvas: Canvas,
        mapper: WorldCoordinateMapper,
        text: String,
        cx: Float,
        cy: Float,
        clip: MathClip,
        inP: Float,
        alpha: Float
    ) {
        if (text.isEmpty()) return
        val isDrawOn = clip.entryAnim == AnimationType.DRAW_ON
        val verticalSlide = if (isDrawOn) (1f - inP) * mapper.pxAt1080p(20f) else 0f
        val effectiveAlpha = if (isDrawOn) alpha * (0.25f + 0.75f * inP) else alpha

        val lines = text.split('\n')
        val fm = plainTextPaint.fontMetrics
        val lineHeight = (fm.descent - fm.ascent) * 1.15f
        val totalHeight = lineHeight * lines.size
        val maxLineWidth = lines.maxOfOrNull { plainTextPaint.measureText(it) } ?: 0f

        plainTextPaint.color = withAlpha(clip.color, effectiveAlpha)
        plainTextPaint.textAlign = Paint.Align.CENTER

        val saveCount = if (isDrawOn && inP < 0.999f) {
            canvas.save().also {
                val left = cx - maxLineWidth * 0.5f - 8f
                val revealRight = left + (maxLineWidth + 16f) * inP
                canvas.clipRect(
                    left,
                    cy - totalHeight * 0.6f + verticalSlide,
                    revealRight,
                    cy + totalHeight * 0.6f + verticalSlide
                )
            }
        } else -1

        try {
            val startCy = cy - totalHeight * 0.5f + lineHeight * 0.5f + verticalSlide
            lines.forEachIndexed { idx, line ->
                val lineCy = startCy + idx * lineHeight
                val baseline = lineCy - (fm.ascent + fm.descent) * 0.5f
                canvas.drawText(line, cx, baseline, plainTextPaint)
            }
        } finally {
            if (saveCount >= 0) canvas.restoreToCount(saveCount)
        }
    }

    private data class PlainTextTokenLayout(
        val token: String,
        val centerX: Float,
        val centerY: Float,
        val isWhitespace: Boolean
    )

    private fun drawMorphingPlainText(
        canvas: Canvas,
        mapper: WorldCoordinateMapper,
        fromText: String,
        toText: String,
        morphStyle: TextMorphStyle,
        progress: Float,
        cx: Float,
        cy: Float,
        color: Int,
        alpha: Float
    ) {
        val fm = plainTextPaint.fontMetrics
        val baselineOffset = -(fm.ascent + fm.descent) * 0.5f

        if (morphStyle == TextMorphStyle.CROSSFADE_SLIDE) {
            val slideDist = mapper.pxAt1080p(28f)
            val outAlpha = alpha * (1f - progress)
            if (outAlpha > 0.005f) {
                plainTextPaint.color = withAlpha(color, outAlpha)
                plainTextPaint.textAlign = Paint.Align.CENTER
                canvas.drawText(fromText, cx, cy - slideDist * progress + baselineOffset, plainTextPaint)
            }
            val inAlpha = alpha * progress
            if (inAlpha > 0.005f) {
                plainTextPaint.color = withAlpha(color, inAlpha)
                plainTextPaint.textAlign = Paint.Align.CENTER
                canvas.drawText(toText, cx, cy + slideDist * (1f - progress) + baselineOffset, plainTextPaint)
            }
            return
        }

        val fromTokens = tokenizePlainText(fromText, morphStyle)
        val toTokens = tokenizePlainText(toText, morphStyle)

        val fromLayout = layoutPlainTextTokens(fromTokens, cx, cy)
        val toLayout = layoutPlainTextTokens(toTokens, cx, cy)

        val matchedToIndices = HashSet<Int>()
        val matchedPairs = mutableListOf<Pair<PlainTextTokenLayout, PlainTextTokenLayout>>()
        val unmatchedFrom = mutableListOf<PlainTextTokenLayout>()

        for (fromItem in fromLayout) {
            if (fromItem.isWhitespace) continue
            val matchIdx = toLayout.indices.firstOrNull { idx ->
                idx !in matchedToIndices && !toLayout[idx].isWhitespace && toLayout[idx].token == fromItem.token
            }
            if (matchIdx != null) {
                matchedToIndices.add(matchIdx)
                matchedPairs.add(fromItem to toLayout[matchIdx])
            } else {
                unmatchedFrom.add(fromItem)
            }
        }
        val unmatchedTo = toLayout.filterIndexed { idx, item -> !item.isWhitespace && idx !in matchedToIndices }

        plainTextPaint.textAlign = Paint.Align.CENTER

        val outProgress = (progress / 0.6f).coerceIn(0f, 1f)
        val outAlpha = alpha * (1f - outProgress)
        if (outAlpha > 0.005f) {
            val outScale = 1f - 0.15f * outProgress
            plainTextPaint.color = withAlpha(color, outAlpha)
            for (item in unmatchedFrom) {
                val sSave = canvas.save()
                canvas.scale(outScale, outScale, item.centerX, item.centerY)
                canvas.drawText(item.token, item.centerX, item.centerY + baselineOffset, plainTextPaint)
                canvas.restoreToCount(sSave)
            }
        }

        val inProgress = ((progress - 0.4f) / 0.6f).coerceIn(0f, 1f)
        val inAlpha = alpha * inProgress
        if (inAlpha > 0.005f) {
            val inScale = 0.85f + 0.15f * inProgress
            plainTextPaint.color = withAlpha(color, inAlpha)
            for (item in unmatchedTo) {
                val sSave = canvas.save()
                canvas.scale(inScale, inScale, item.centerX, item.centerY)
                canvas.drawText(item.token, item.centerX, item.centerY + baselineOffset, plainTextPaint)
                canvas.restoreToCount(sSave)
            }
        }

        val maxArcPx = mapper.pxAt1080p(48f)
        plainTextPaint.color = withAlpha(color, alpha)
        for ((fromItem, toItem) in matchedPairs) {
            val curX = fromItem.centerX + (toItem.centerX - fromItem.centerX) * progress
            val travel = abs(toItem.centerX - fromItem.centerX)
            val arcHeight = (travel * 0.16f).coerceAtMost(maxArcPx)
            val liftY = -sin(progress * PI).toFloat() * arcHeight
            val curY = fromItem.centerY + (toItem.centerY - fromItem.centerY) * progress + liftY
            canvas.drawText(toItem.token, curX, curY + baselineOffset, plainTextPaint)
        }
    }

    private fun tokenizePlainText(text: String, style: TextMorphStyle): List<String> {
        val clean = text.replace('\n', ' ')
        return when (style) {
            TextMorphStyle.WORD_GLIDE -> WORD_TOKEN_REGEX.findAll(clean).map { it.value }.toList()
            TextMorphStyle.CHAR_GLIDE -> clean.map { it.toString() }
            TextMorphStyle.CROSSFADE_SLIDE -> listOf(clean)
        }
    }

    private fun layoutPlainTextTokens(
        tokens: List<String>,
        rowCenterX: Float,
        rowCenterY: Float
    ): List<PlainTextTokenLayout> {
        if (tokens.isEmpty()) return emptyList()
        val widths = FloatArray(tokens.size) { idx -> plainTextPaint.measureText(tokens[idx]) }
        val totalWidth = widths.sum()
        var cursorX = rowCenterX - totalWidth * 0.5f
        return tokens.mapIndexed { idx, token ->
            val w = widths[idx]
            val itemCx = cursorX + w * 0.5f
            cursorX += w
            PlainTextTokenLayout(
                token = token,
                centerX = itemCx,
                centerY = rowCenterY,
                isWhitespace = token.isBlank()
            )
        }
    }

    // -------------------------------------------------------------------------
    // GeometricShape (morphing, fractional polygon sides, and multi-color slicing)
    // -------------------------------------------------------------------------
    private fun renderGeometricShape(
        canvas: Canvas,
        mapper: WorldCoordinateMapper,
        shape: MathObject.GeometricShape,
        clip: MathClip,
        clipLocalTimeSec: Float,
        inP: Float,
        alpha: Float,
        timeSec: Float,
        params: Map<String, Double>,
        transform: EvaluatedTransform,
        effectiveScale: Float
    ) {
        val isDrawOn = clip.entryAnim == AnimationType.DRAW_ON

        if (shape.morphStages.isEmpty() &&
            (shape.shapeType == ShapeType.LINE || shape.shapeType == ShapeType.ARROW)
        ) {
            val progress = if (isDrawOn) inP else 1f
            if (progress <= 0.001f) return
            val halfLen = shape.radius * 0.5f
            val x0 = shape.x - halfLen
            val x1 = x0 + shape.radius * progress
            val p0 = projectWorldPoint(mapper, x0, shape.y, 0f, transform, effectiveScale, clip.z)
            val p1 = projectWorldPoint(mapper, x1, shape.y, 0f, transform, effectiveScale, clip.z)
            if (!p0.isVisible || !p1.isVisible) return
            val colorWithAlpha = withAlpha(clip.color, alpha)
            strokePaint.color = colorWithAlpha
            strokePaint.strokeWidth = mapper.pxAt1080p(shape.strokeWidthPx)
            canvas.drawLine(p0.screenX, p0.screenY, p1.screenX, p1.screenY, strokePaint)
            if (shape.shapeType == ShapeType.ARROW && progress > 0.1f) {
                fillPaint.color = colorWithAlpha
                drawArrowHead(canvas, p0.screenX, p0.screenY, p1.screenX, p1.screenY, mapper.pxAt1080p(20f))
            }
            return
        }

        val (points, activeColor) = resolveShapePointsAndColor(
            shape = shape,
            clip = clip,
            clipLocalTimeSec = clipLocalTimeSec,
            timeSec = timeSec,
            params = params
        )
        if (points.isEmpty()) return

        workPath.reset()
        var started = false
        for ((lx, ly) in points) {
            val pt = projectWorldPoint(mapper, shape.x + lx, shape.y + ly, 0f, transform, effectiveScale, clip.z)
            if (!pt.isVisible) continue
            if (!started) {
                workPath.moveTo(pt.screenX, pt.screenY)
                started = true
            } else {
                workPath.lineTo(pt.screenX, pt.screenY)
            }
        }
        if (!started) return
        workPath.close()

        val fillProgress = if (isDrawOn) ((inP - 0.35f) / 0.65f).coerceIn(0f, 1f) else 1f
        strokePaint.strokeWidth = mapper.pxAt1080p(shape.strokeWidthPx)

        if (shape.cutMode == ShapeCutMode.NONE) {
            if (shape.fillAlpha > 0f) {
                fillPaint.color = withAlpha(activeColor, alpha * shape.fillAlpha * fillProgress)
                canvas.drawPath(workPath, fillPaint)
            }
            strokePaint.color = withAlpha(activeColor, alpha)
            if (isDrawOn && inP < 0.999f) {
                extractPathProgress(workPath, inP, partialPath)
                canvas.drawPath(partialPath, strokePaint)
            } else {
                canvas.drawPath(workPath, strokePaint)
            }
            return
        }

        // Cut / Multi-Color Slicing
        workPath.computeBounds(shapeBoundsRect, true)
        val centerPt = projectWorldPoint(mapper, shape.x, shape.y, 0f, transform, effectiveScale, clip.z)
        val cx = if (centerPt.isVisible) centerPt.screenX else shapeBoundsRect.centerX()
        val cy = if (centerPt.isVisible) centerPt.screenY else shapeBoundsRect.centerY()

        val pieceCount = if (shape.cutMode == ShapeCutMode.ANGLE_SPLIT) 2 else shape.cutCount.coerceIn(2, 12)
        val maxExtent = max(shapeBoundsRect.width(), shapeBoundsRect.height()).coerceAtLeast(100f) * 2f
        val gapPx = if (shape.sliceGap > 0f) {
            val gapScale = if (mapper.is3DMode) effectiveScale * centerPt.scaleFactor else 1f
            mapper.worldLengthToPx(shape.sliceGap) * gapScale
        } else 0f

        val strokePath = if (isDrawOn && inP < 0.999f) {
            extractPathProgress(workPath, inP, partialPath)
            partialPath
        } else {
            workPath
        }

        dividerStrokePaint.strokeWidth = mapper.pxAt1080p((shape.strokeWidthPx * 0.6f).coerceAtLeast(1.5f))
        dividerStrokePaint.color = withAlpha(Color.WHITE, alpha * 0.72f * fillProgress)

        for (i in 0 until pieceCount) {
            val pieceColor = shape.sliceColors.getOrNull(i)?.toInt() ?: defaultSliceColor(i)
            pieceClipPath.reset()
            var dirX = 0f
            var dirY = 0f

            when (shape.cutMode) {
                ShapeCutMode.RADIAL_SLICES -> {
                    val sweepDeg = 360f / pieceCount
                    val startDeg = shape.cutAngleDeg + i * sweepDeg
                    val midRad = Math.toRadians((startDeg + sweepDeg * 0.5f).toDouble())
                    dirX = cos(midRad).toFloat()
                    dirY = sin(midRad).toFloat()

                    sliceOvalRect.set(cx - maxExtent, cy - maxExtent, cx + maxExtent, cy + maxExtent)
                    pieceClipPath.moveTo(cx, cy)
                    pieceClipPath.arcTo(sliceOvalRect, startDeg, sweepDeg, false)
                    pieceClipPath.close()
                }

                ShapeCutMode.VERTICAL_STRIPS -> {
                    val leftBound = shapeBoundsRect.left
                    val width = shapeBoundsRect.width().coerceAtLeast(2f)
                    val x0 = if (i == 0) leftBound - maxExtent else leftBound + width * (i.toFloat() / pieceCount)
                    val x1 = if (i == pieceCount - 1) shapeBoundsRect.right + maxExtent else leftBound + width * ((i + 1).toFloat() / pieceCount)
                    val y0 = shapeBoundsRect.top - maxExtent
                    val y1 = shapeBoundsRect.bottom + maxExtent
                    pieceClipPath.addRect(x0, y0, x1, y1, Path.Direction.CW)
                    if (abs(shape.cutAngleDeg) > 1e-3f) {
                        clipMatrix.reset()
                        clipMatrix.setRotate(shape.cutAngleDeg, cx, cy)
                        pieceClipPath.transform(clipMatrix)
                    }
                    val angleRad = Math.toRadians(shape.cutAngleDeg.toDouble())
                    val offsetFactor = i - (pieceCount - 1) * 0.5f
                    dirX = cos(angleRad).toFloat() * offsetFactor
                    dirY = sin(angleRad).toFloat() * offsetFactor
                }

                ShapeCutMode.HORIZONTAL_STRIPS -> {
                    val topBound = shapeBoundsRect.top
                    val height = shapeBoundsRect.height().coerceAtLeast(2f)
                    val y0 = if (i == 0) topBound - maxExtent else topBound + height * (i.toFloat() / pieceCount)
                    val y1 = if (i == pieceCount - 1) shapeBoundsRect.bottom + maxExtent else topBound + height * ((i + 1).toFloat() / pieceCount)
                    val x0 = shapeBoundsRect.left - maxExtent
                    val x1 = shapeBoundsRect.right + maxExtent
                    pieceClipPath.addRect(x0, y0, x1, y1, Path.Direction.CW)
                    if (abs(shape.cutAngleDeg) > 1e-3f) {
                        clipMatrix.reset()
                        clipMatrix.setRotate(shape.cutAngleDeg, cx, cy)
                        pieceClipPath.transform(clipMatrix)
                    }
                    val angleRad = Math.toRadians(shape.cutAngleDeg.toDouble())
                    val offsetFactor = i - (pieceCount - 1) * 0.5f
                    dirX = -sin(angleRad).toFloat() * offsetFactor
                    dirY = cos(angleRad).toFloat() * offsetFactor
                }

                ShapeCutMode.ANGLE_SPLIT -> {
                    val y0 = if (i == 0) cy - maxExtent else cy
                    val y1 = if (i == 0) cy else cy + maxExtent
                    pieceClipPath.addRect(cx - maxExtent, y0, cx + maxExtent, y1, Path.Direction.CW)
                    if (abs(shape.cutAngleDeg) > 1e-3f) {
                        clipMatrix.reset()
                        clipMatrix.setRotate(shape.cutAngleDeg, cx, cy)
                        pieceClipPath.transform(clipMatrix)
                    }
                    val angleRad = Math.toRadians(shape.cutAngleDeg.toDouble())
                    val sign = if (i == 0) -1f else 1f
                    dirX = -sin(angleRad).toFloat() * sign
                    dirY = cos(angleRad).toFloat() * sign
                }

                ShapeCutMode.NONE -> Unit
            }

            val pieceSave = canvas.save()
            try {
                if (gapPx > 0.01f) {
                    canvas.translate(dirX * gapPx, dirY * gapPx)
                }
                canvas.clipPath(pieceClipPath)
                if (shape.fillAlpha > 0f) {
                    fillPaint.color = withAlpha(pieceColor, alpha * shape.fillAlpha * fillProgress)
                    canvas.drawPath(workPath, fillPaint)
                }
                strokePaint.color = withAlpha(pieceColor, alpha)
                canvas.drawPath(strokePath, strokePaint)

                // Draw crisp cut divider lines strictly inside the shape boundary
                canvas.clipPath(workPath)
                when (shape.cutMode) {
                    ShapeCutMode.RADIAL_SLICES -> {
                        val sweepDeg = 360f / pieceCount
                        val a0 = Math.toRadians((shape.cutAngleDeg + i * sweepDeg).toDouble())
                        val a1 = Math.toRadians((shape.cutAngleDeg + (i + 1) * sweepDeg).toDouble())
                        canvas.drawLine(
                            cx, cy,
                            cx + (maxExtent * cos(a0)).toFloat(),
                            cy + (maxExtent * sin(a0)).toFloat(),
                            dividerStrokePaint
                        )
                        canvas.drawLine(
                            cx, cy,
                            cx + (maxExtent * cos(a1)).toFloat(),
                            cy + (maxExtent * sin(a1)).toFloat(),
                            dividerStrokePaint
                        )
                    }
                    ShapeCutMode.VERTICAL_STRIPS -> {
                        val leftBound = shapeBoundsRect.left
                        val width = shapeBoundsRect.width().coerceAtLeast(2f)
                        val lineSave = canvas.save()
                        canvas.rotate(shape.cutAngleDeg, cx, cy)
                        if (i > 0) {
                            val lx = leftBound + width * (i.toFloat() / pieceCount)
                            canvas.drawLine(lx, shapeBoundsRect.top - maxExtent, lx, shapeBoundsRect.bottom + maxExtent, dividerStrokePaint)
                        }
                        if (i < pieceCount - 1) {
                            val rx = leftBound + width * ((i + 1).toFloat() / pieceCount)
                            canvas.drawLine(rx, shapeBoundsRect.top - maxExtent, rx, shapeBoundsRect.bottom + maxExtent, dividerStrokePaint)
                        }
                        canvas.restoreToCount(lineSave)
                    }
                    ShapeCutMode.HORIZONTAL_STRIPS -> {
                        val topBound = shapeBoundsRect.top
                        val height = shapeBoundsRect.height().coerceAtLeast(2f)
                        val lineSave = canvas.save()
                        canvas.rotate(shape.cutAngleDeg, cx, cy)
                        if (i > 0) {
                            val ty = topBound + height * (i.toFloat() / pieceCount)
                            canvas.drawLine(shapeBoundsRect.left - maxExtent, ty, shapeBoundsRect.right + maxExtent, ty, dividerStrokePaint)
                        }
                        if (i < pieceCount - 1) {
                            val by = topBound + height * ((i + 1).toFloat() / pieceCount)
                            canvas.drawLine(shapeBoundsRect.left - maxExtent, by, shapeBoundsRect.right + maxExtent, by, dividerStrokePaint)
                        }
                        canvas.restoreToCount(lineSave)
                    }
                    ShapeCutMode.ANGLE_SPLIT -> {
                        val lineSave = canvas.save()
                        canvas.rotate(shape.cutAngleDeg, cx, cy)
                        canvas.drawLine(cx - maxExtent, cy, cx + maxExtent, cy, dividerStrokePaint)
                        canvas.restoreToCount(lineSave)
                    }
                    ShapeCutMode.NONE -> Unit
                }
            } finally {
                canvas.restoreToCount(pieceSave)
            }
        }
    }

    private fun resolveShapePointsAndColor(
        shape: MathObject.GeometricShape,
        clip: MathClip,
        clipLocalTimeSec: Float,
        timeSec: Float,
        params: Map<String, Double>
    ): Pair<List<Pair<Float, Float>>, Int> {
        val baseParamA = if (shape.shapeType == ShapeType.RECTANGLE) shape.width * 0.5f else shape.radius
        val baseParamB = if (shape.shapeType == ShapeType.RECTANGLE) shape.height * 0.5f else shape.radius
        val effectiveSides = if (shape.sidesExpr.isNotBlank()) {
            resolveExpr(shape.sidesExpr, shape.sides.toFloat(), timeSec, params).coerceIn(3f, 64f)
        } else {
            shape.sides.coerceIn(3, 64).toFloat()
        }

        if (shape.morphStages.isEmpty()) {
            val pts = ShapeGeometry.sampleClosedShapePoints(
                shapeType = shape.shapeType,
                paramA = baseParamA,
                paramB = baseParamB,
                sides = effectiveSides
            )
            return pts to clip.color
        }

        val stages = shape.morphStages.sortedBy { it.timeOffsetSec }
        if (clipLocalTimeSec < stages[0].timeOffsetSec) {
            val pts = ShapeGeometry.sampleClosedShapePoints(
                shapeType = shape.shapeType,
                paramA = baseParamA,
                paramB = baseParamB,
                sides = effectiveSides
            )
            return pts to clip.color
        }

        var activeIdx = 0
        for (i in stages.indices) {
            if (clipLocalTimeSec >= stages[i].timeOffsetSec) activeIdx = i else break
        }
        val currentStage = stages[activeIdx]
        val prevStage = when {
            activeIdx > 0 -> stages[activeIdx - 1]
            stages[0].timeOffsetSec > 1e-4f -> ShapeMorphStage(
                timeOffsetSec = 0f,
                shapeType = shape.shapeType,
                paramA = baseParamA,
                paramB = baseParamB,
                sides = effectiveSides.roundToInt(),
                colorHex = clip.color.toLong() and 0xFFFFFFFFL
            )
            else -> null
        }

        val morphEnd = currentStage.timeOffsetSec + currentStage.morphDurationSec
        if (prevStage == null || currentStage.morphDurationSec <= 1e-4f || clipLocalTimeSec >= morphEnd) {
            val pts = ShapeGeometry.sampleClosedShapePoints(
                shapeType = currentStage.shapeType,
                paramA = currentStage.paramA,
                paramB = currentStage.paramB,
                sides = currentStage.sides.toFloat()
            )
            return pts to currentStage.colorHex.toInt()
        }

        val u = ((clipLocalTimeSec - currentStage.timeOffsetSec) / currentStage.morphDurationSec)
            .coerceIn(0f, 1f)
        val p = applyEasing(u, currentStage.easing)
        val fromPts = ShapeGeometry.sampleClosedShapePoints(
            shapeType = prevStage.shapeType,
            paramA = prevStage.paramA,
            paramB = prevStage.paramB,
            sides = prevStage.sides.toFloat()
        )
        val toPts = ShapeGeometry.sampleClosedShapePoints(
            shapeType = currentStage.shapeType,
            paramA = currentStage.paramA,
            paramB = currentStage.paramB,
            sides = currentStage.sides.toFloat()
        )
        val blendedPts = ShapeGeometry.lerpPoints(fromPts, toPts, p)
        val blendedColor = lerpArgb(prevStage.colorHex.toInt(), currentStage.colorHex.toInt(), p)
        return blendedPts to blendedColor
    }

    private fun defaultSliceColor(index: Int): Int =
        DEFAULT_SLICE_COLORS[index % DEFAULT_SLICE_COLORS.size]

    // -------------------------------------------------------------------------
    // TangentSecantLine
    // -------------------------------------------------------------------------
    private fun resolveGraphExpression(
        project: MathProject,
        targetGraphClipId: String,
        fallbackExpression: String
    ): String {
        if (targetGraphClipId.isNotBlank()) {
            val target = project.clips.firstOrNull { it.id == targetGraphClipId }
            val graph = target?.mathObject as? MathObject.FunctionGraph
            if (graph != null && graph.expression.isNotBlank()) {
                return graph.expression
            }
        }
        return fallbackExpression
    }

    private fun renderTangentSecantLine(
        canvas: Canvas,
        mapper: WorldCoordinateMapper,
        project: MathProject,
        obj: MathObject.TangentSecantLine,
        clip: MathClip,
        inP: Float,
        alpha: Float,
        timeSec: Float,
        params: Map<String, Double>,
        transform: EvaluatedTransform,
        effectiveScale: Float
    ) {
        val expr = resolveGraphExpression(project, obj.targetGraphClipId, obj.fallbackExpression)
        val t = timeSec.toDouble()
        val x0 = calculusMath.evalScalar(obj.xExpr, t, params, fallback = 0.0)
        val y0 = calculusMath.evalY(expr, x0, t, params) ?: return
        val dx = calculusMath.evalScalar(obj.dxExpr, t, params, fallback = 1.5)

        val drawFactor = if (clip.entryAnim == AnimationType.DRAW_ON) inP else 1f
        if (drawFactor <= 0.001f) return

        val lineColor = withAlpha(clip.color, alpha)
        val isTangent = obj.mode == DerivativeMode.TANGENT || abs(dx) < 1e-4

        val slope: Double
        val xA: Double
        val yA: Double
        val xB: Double
        val yB: Double
        var secondPoint: Pair<Double, Double>? = null

        if (isTangent) {
            slope = calculusMath.numericalDerivative(expr, x0, t, params) ?: return
            val invNorm = 1.0 / hypot(1.0, slope)
            val halfLen = (obj.lineLength * 0.5) * drawFactor
            xA = x0 - invNorm * halfLen
            yA = y0 - slope * invNorm * halfLen
            xB = x0 + invNorm * halfLen
            yB = y0 + slope * invNorm * halfLen
        } else {
            val x1 = x0 + dx
            val y1 = calculusMath.evalY(expr, x1, t, params) ?: return
            slope = (y1 - y0) / dx
            if (!slope.isFinite()) return

            secondPoint = x1 to y1
            val segLen = hypot(x1 - x0, y1 - y0)
            if (segLen < 1e-6) return
            val ux = (x1 - x0) / segLen
            val uy = (y1 - y0) / segLen
            val ext = maxOf(0.8, obj.lineLength * 0.25)
            val midX = (x0 + x1) * 0.5
            val midY = (y0 + y1) * 0.5
            val halfTotal = (segLen * 0.5 + ext) * drawFactor
            xA = midX - ux * halfTotal
            yA = midY - uy * halfTotal
            xB = midX + ux * halfTotal
            yB = midY + uy * halfTotal
        }

        if (obj.showSlopeTriangle) {
            val run = if (isTangent) {
                if (abs(slope) > 2.5) (2.5 / abs(slope)).coerceAtLeast(0.25) else 1.0
            } else {
                dx
            }
            val rise = slope * run
            val tp0 = projectWorldPoint(mapper, x0.toFloat(), y0.toFloat(), 0f, transform, effectiveScale, clip.z)
            val tpCorner = projectWorldPoint(mapper, (x0 + run * drawFactor).toFloat(), y0.toFloat(), 0f, transform, effectiveScale, clip.z)
            val tp1 = projectWorldPoint(mapper, (x0 + run * drawFactor).toFloat(), (y0 + rise * drawFactor).toFloat(), 0f, transform, effectiveScale, clip.z)

            if (tp0.isVisible && tpCorner.isVisible && tp1.isVisible) {
                val dashOn = mapper.pxAt1080p(10f)
                val dashOff = mapper.pxAt1080p(7f)
                if (cachedDashEffect == null || cachedDashOn != dashOn || cachedDashOff != dashOff) {
                    cachedDashOn = dashOn
                    cachedDashOff = dashOff
                    cachedDashEffect = DashPathEffect(floatArrayOf(dashOn, dashOff), 0f)
                }
                dashedPaint.color = withAlpha(clip.color, alpha * 0.65f)
                dashedPaint.strokeWidth = mapper.pxAt1080p(2.4f)
                dashedPaint.pathEffect = cachedDashEffect
                canvas.drawLine(tp0.screenX, tp0.screenY, tpCorner.screenX, tpCorner.screenY, dashedPaint)
                canvas.drawLine(tpCorner.screenX, tpCorner.screenY, tp1.screenX, tp1.screenY, dashedPaint)
                dashedPaint.pathEffect = null
            }
        }

        val pA = projectWorldPoint(mapper, xA.toFloat(), yA.toFloat(), 0f, transform, effectiveScale, clip.z)
        val pB = projectWorldPoint(mapper, xB.toFloat(), yB.toFloat(), 0f, transform, effectiveScale, clip.z)
        if (pA.isVisible && pB.isVisible) {
            strokePaint.color = lineColor
            strokePaint.strokeWidth = mapper.pxAt1080p(clip.strokeWidthPx.coerceAtLeast(3.5f))
            canvas.drawLine(pA.screenX, pA.screenY, pB.screenX, pB.screenY, strokePaint)
        }

        val p0 = projectWorldPoint(mapper, x0.toFloat(), y0.toFloat(), 0f, transform, effectiveScale, clip.z)
        if (obj.showPoints) {
            val dotRadius = mapper.pxAt1080p(8.5f)
            if (p0.isVisible) {
                drawPointDot(canvas, p0.screenX, p0.screenY, dotRadius, lineColor, alpha)
            }
            secondPoint?.let { (x1, y1) ->
                val p1 = projectWorldPoint(mapper, x1.toFloat(), y1.toFloat(), 0f, transform, effectiveScale, clip.z)
                if (p1.isVisible) {
                    drawPointDot(canvas, p1.screenX, p1.screenY, dotRadius, lineColor, alpha)
                }
            }
        }

        if (obj.showSlopeLabel && p0.isVisible) {
            val label = if (isTangent) {
                String.format(Locale.US, "f'(x) = %.2f", slope)
            } else {
                String.format(Locale.US, "m = %.2f", slope)
            }
            val bx = p0.screenX
            val by = p0.screenY - mapper.pxAt1080p(42f)
            drawReadoutPill(canvas, mapper, label, bx, by, lineColor, alpha)
        }
    }

    // -------------------------------------------------------------------------
    // RiemannIntegral
    // -------------------------------------------------------------------------
    private fun renderRiemannIntegral(
        canvas: Canvas,
        mapper: WorldCoordinateMapper,
        project: MathProject,
        obj: MathObject.RiemannIntegral,
        clip: MathClip,
        inP: Float,
        alpha: Float,
        timeSec: Float,
        params: Map<String, Double>,
        transform: EvaluatedTransform,
        effectiveScale: Float
    ) {
        val expr = resolveGraphExpression(project, obj.targetGraphClipId, obj.fallbackExpression)
        val t = timeSec.toDouble()
        val xStart = calculusMath.evalScalar(obj.xStartExpr, t, params, fallback = 0.0)
        val xEnd = calculusMath.evalScalar(obj.xEndExpr, t, params, fallback = 3.14)
        val n = calculusMath.evalScalar(obj.subdivisionsExpr, t, params, fallback = 8.0)
            .roundToInt()
            .coerceIn(1, 180)

        val revealFraction = if (clip.entryAnim == AnimationType.DRAW_ON) inP else 1f
        if (revealFraction <= 0.001f) return

        val startColor = clip.color
        val endColor = obj.endColorHex.toInt()

        var totalArea = 0.0
        var centroidX = (xStart + xEnd) * 0.5
        var centroidY = 0.6

        if (obj.style == IntegralStyle.SMOOTH_AREA) {
            val effectiveEnd = xStart + (xEnd - xStart) * revealFraction
            val (points, area) = calculusMath.computeSmoothArea(expr, xStart, effectiveEnd, 160, t, params)
            totalArea = area
            if (points.size >= 2) {
                workPath.reset()
                val firstPt = projectWorldPoint(mapper, points.first().first.toFloat(), 0f, 0f, transform, effectiveScale, clip.z)
                val lastPt = projectWorldPoint(mapper, points.last().first.toFloat(), 0f, 0f, transform, effectiveScale, clip.z)
                if (firstPt.isVisible && lastPt.isVisible) {
                    workPath.moveTo(firstPt.screenX, firstPt.screenY)
                    var sumY = 0.0
                    for ((px, py) in points) {
                        val pt = projectWorldPoint(mapper, px.toFloat(), py.toFloat(), 0f, transform, effectiveScale, clip.z)
                        if (pt.isVisible) {
                            workPath.lineTo(pt.screenX, pt.screenY)
                        }
                        sumY += py
                    }
                    workPath.lineTo(lastPt.screenX, lastPt.screenY)
                    workPath.close()

                    centroidX = (points.first().first + points.last().first) * 0.5
                    centroidY = (sumY / points.size) * 0.5

                    val pGrad0 = projectWorldPoint(mapper, minOf(xStart, xEnd).toFloat(), 0f, 0f, transform, effectiveScale, clip.z)
                    val pGrad1 = projectWorldPoint(mapper, maxOf(xStart, xEnd).toFloat(), 0f, 0f, transform, effectiveScale, clip.z)
                    val c0 = withAlpha(startColor, obj.fillAlpha * alpha)
                    val c1 = withAlpha(endColor, obj.fillAlpha * alpha)

                    try {
                        if (pGrad0.isVisible && pGrad1.isVisible && abs(pGrad1.screenX - pGrad0.screenX) >= 1f) {
                            fillPaint.shader = LinearGradient(
                                pGrad0.screenX, pGrad0.screenY, pGrad1.screenX, pGrad1.screenY, c0, c1, Shader.TileMode.CLAMP
                            )
                        } else {
                            fillPaint.color = c0
                        }
                        canvas.drawPath(workPath, fillPaint)
                    } finally {
                        fillPaint.shader = null
                    }

                    if (obj.showOutline) {
                        strokePaint.color = withAlpha(startColor, alpha * 0.85f)
                        strokePaint.strokeWidth = mapper.pxAt1080p(2.0f)
                        canvas.drawPath(workPath, strokePaint)
                    }
                }
            }
        } else {
            val result = calculusMath.computeRiemannRectangles(expr, xStart, xEnd, n, obj.style, t, params)
            totalArea = result.area
            val visibleCount = ceil(result.rects.size * revealFraction).toInt()
                .coerceIn(0, result.rects.size)

            if (visibleCount > 0) {
                var sumY = 0.0
                val denom = maxOf(1, result.rects.size - 1).toFloat()

                for (i in 0 until visibleCount) {
                    val rect = result.rects[i]
                    val frac = i / denom
                    val baseRgb = lerpArgb(startColor, endColor, frac)

                    val x0 = rect.x0.toFloat()
                    val x1 = rect.x1.toFloat()
                    val h = rect.height.toFloat()

                    val b0 = projectWorldPoint(mapper, x0, 0f, 0f, transform, effectiveScale, clip.z)
                    val t0 = projectWorldPoint(mapper, x0, h, 0f, transform, effectiveScale, clip.z)
                    val t1 = projectWorldPoint(mapper, x1, h, 0f, transform, effectiveScale, clip.z)
                    val b1 = projectWorldPoint(mapper, x1, 0f, 0f, transform, effectiveScale, clip.z)
                    if (!b0.isVisible || !t0.isVisible || !t1.isVisible || !b1.isVisible) {
                        sumY += rect.height
                        continue
                    }

                    workPath.reset()
                    workPath.moveTo(b0.screenX, b0.screenY)
                    workPath.lineTo(t0.screenX, t0.screenY)
                    workPath.lineTo(t1.screenX, t1.screenY)
                    workPath.lineTo(b1.screenX, b1.screenY)
                    workPath.close()

                    fillPaint.color = withAlpha(baseRgb, obj.fillAlpha * alpha)
                    canvas.drawPath(workPath, fillPaint)

                    if (obj.showOutline) {
                        strokePaint.color = withAlpha(baseRgb, alpha * 0.9f)
                        strokePaint.strokeWidth = mapper.pxAt1080p(1.5f)
                        canvas.drawPath(workPath, strokePaint)
                    }
                    sumY += rect.height
                }
                centroidY = (sumY / visibleCount) * 0.5
            }
        }

        if (obj.showAreaLabel) {
            val label = String.format(Locale.US, "Area = %.2f", totalArea)
            val lp = projectWorldPoint(mapper, centroidX.toFloat(), centroidY.toFloat(), 0f, transform, effectiveScale, clip.z)
            if (lp.isVisible) {
                drawReadoutPill(canvas, mapper, label, lp.screenX, lp.screenY, withAlpha(startColor, alpha), alpha)
            }
        }
    }

    // -------------------------------------------------------------------------
    // Surface3D (Painter's Algorithm 3D Mesh with zero per-frame allocations)
    // -------------------------------------------------------------------------
    private fun ensureSurfaceCapacity(gridSize: Int, maxQuads: Int) {
        if (gridSize > surfGridCap) {
            surfGridCap = gridSize
            surfScreenX = FloatArray(gridSize)
            surfScreenY = FloatArray(gridSize)
            surfDepth = FloatArray(gridSize)
            surfVisible = BooleanArray(gridSize)
            surfRawZ = FloatArray(gridSize)
        }
        if (maxQuads > quadCap) {
            quadCap = maxQuads
            quadCoords = FloatArray(maxQuads * 8)
            quadAvgDepth = FloatArray(maxQuads)
            quadAvgZ = FloatArray(maxQuads)
            quadOrder = IntArray(maxQuads)
        }
    }

    private fun sortQuadsDescendingByDepth(lo: Int, hi: Int) {
        if (hi - lo <= 16) {
            for (i in (lo + 1)..hi) {
                val keyIdx = quadOrder[i]
                val keyDepth = quadAvgDepth[keyIdx]
                var j = i - 1
                while (j >= lo && quadAvgDepth[quadOrder[j]] < keyDepth) {
                    quadOrder[j + 1] = quadOrder[j]
                    j--
                }
                quadOrder[j + 1] = keyIdx
            }
            return
        }
        val mid = (lo + hi) ushr 1
        val pivot = quadAvgDepth[quadOrder[mid]]
        var i = lo
        var j = hi
        while (i <= j) {
            while (quadAvgDepth[quadOrder[i]] > pivot) i++
            while (quadAvgDepth[quadOrder[j]] < pivot) j--
            if (i <= j) {
                val tmp = quadOrder[i]
                quadOrder[i] = quadOrder[j]
                quadOrder[j] = tmp
                i++
                j--
            }
        }
        if (lo < j) sortQuadsDescendingByDepth(lo, j)
        if (i < hi) sortQuadsDescendingByDepth(i, hi)
    }

    private fun renderSurface3D(
        canvas: Canvas,
        mapper: WorldCoordinateMapper,
        surface: MathObject.Surface3D,
        clip: MathClip,
        inP: Float,
        alpha: Float,
        timeSec: Float,
        params: Map<String, Double>,
        transform: EvaluatedTransform,
        effectiveScale: Float,
        detailCap: Int? = null
    ) {
        val rawResolution = surface.gridResolution.coerceIn(10, 42)
        val n = if (detailCap != null) {
            minOf(rawResolution, detailCap.coerceIn(10, 42))
        } else {
            rawResolution
        }
        val xMin = minOf(surface.xMin, surface.xMax)
        val xMax = maxOf(surface.xMin, surface.xMax)
        val yMin = minOf(surface.yMin, surface.yMax)
        val yMax = maxOf(surface.yMin, surface.yMax)
        val dx = (xMax - xMin) / n
        val dy = (yMax - yMin) / n
        if (dx <= 1e-5f || dy <= 1e-5f) return

        val zScale = if (clip.entryAnim == AnimationType.DRAW_ON) inP else 1f
        val t = timeSec.toDouble()

        val cols = n + 1
        val gridCount = cols * cols
        ensureSurfaceCapacity(gridCount, n * n)

        var minZ = Float.POSITIVE_INFINITY
        var maxZ = Float.NEGATIVE_INFINITY

        for (iy in 0..n) {
            val wy = yMin + iy * dy
            for (ix in 0..n) {
                val wx = xMin + ix * dx
                val idx = iy * cols + ix
                val zDouble = expressionCache.evaluate(surface.expression, wx.toDouble(), wy.toDouble(), t, params)
                if (zDouble == null || !zDouble.isFinite() || abs(zDouble) > 50.0) {
                    surfVisible[idx] = false
                    continue
                }

                val rawZ = zDouble.toFloat()
                surfRawZ[idx] = rawZ
                if (rawZ < minZ) minZ = rawZ
                if (rawZ > maxZ) maxZ = rawZ

                val pt = projectWorldPoint(mapper, wx, wy, rawZ * zScale, transform, effectiveScale, clip.z)
                if (pt.isVisible) {
                    surfVisible[idx] = true
                    surfScreenX[idx] = pt.screenX
                    surfScreenY[idx] = pt.screenY
                    surfDepth[idx] = pt.depth
                } else {
                    surfVisible[idx] = false
                }
            }
        }

        val zSpan = (maxZ - minZ).takeIf { it.isFinite() && it > 1e-4f } ?: 1f
        var quadCount = 0

        for (iy in 0 until n) {
            for (ix in 0 until n) {
                val i00 = iy * cols + ix
                val i10 = i00 + 1
                val i11 = (iy + 1) * cols + ix + 1
                val i01 = (iy + 1) * cols + ix

                if (!surfVisible[i00] || !surfVisible[i10] || !surfVisible[i11] || !surfVisible[i01]) continue

                val qIdx = quadCount
                val base = qIdx * 8
                quadCoords[base] = surfScreenX[i00]
                quadCoords[base + 1] = surfScreenY[i00]
                quadCoords[base + 2] = surfScreenX[i10]
                quadCoords[base + 3] = surfScreenY[i10]
                quadCoords[base + 4] = surfScreenX[i11]
                quadCoords[base + 5] = surfScreenY[i11]
                quadCoords[base + 6] = surfScreenX[i01]
                quadCoords[base + 7] = surfScreenY[i01]

                quadAvgDepth[qIdx] = (surfDepth[i00] + surfDepth[i10] + surfDepth[i11] + surfDepth[i01]) * 0.25f
                quadAvgZ[qIdx] = (surfRawZ[i00] + surfRawZ[i10] + surfRawZ[i11] + surfRawZ[i01]) * 0.25f
                quadOrder[qIdx] = qIdx
                quadCount++
            }
        }

        if (quadCount == 0) return

        // Painter's algorithm: farthest quads first
        if (quadCount > 1) {
            sortQuadsDescendingByDepth(0, quadCount - 1)
        }

        val lowColor = clip.color
        val highColor = surface.endColorHex.toInt()
        val wireColor = withAlpha(Color.BLACK, alpha * 0.45f)
        strokePaint.strokeWidth = mapper.pxAt1080p(1.1f)
        strokePaint.color = wireColor

        for (k in 0 until quadCount) {
            val qIdx = quadOrder[k]
            val base = qIdx * 8
            val x0 = quadCoords[base]
            val y0 = quadCoords[base + 1]
            val x1 = quadCoords[base + 2]
            val y1 = quadCoords[base + 3]
            val x2 = quadCoords[base + 4]
            val y2 = quadCoords[base + 5]
            val x3 = quadCoords[base + 6]
            val y3 = quadCoords[base + 7]

            val normZ = ((quadAvgZ[qIdx] - minZ) / zSpan).coerceIn(0f, 1f)
            val quadRgb = lerpArgb(lowColor, highColor, normZ)

            workPath.reset()
            workPath.moveTo(x0, y0)
            workPath.lineTo(x1, y1)
            workPath.lineTo(x2, y2)
            workPath.lineTo(x3, y3)
            workPath.close()

            fillPaint.color = withAlpha(quadRgb, surface.fillAlpha * alpha)
            canvas.drawPath(workPath, fillPaint)

            if (surface.showWireframe) {
                quadWirePts[0] = x0; quadWirePts[1] = y0; quadWirePts[2] = x1; quadWirePts[3] = y1
                quadWirePts[4] = x1; quadWirePts[5] = y1; quadWirePts[6] = x2; quadWirePts[7] = y2
                quadWirePts[8] = x2; quadWirePts[9] = y2; quadWirePts[10] = x3; quadWirePts[11] = y3
                quadWirePts[12] = x3; quadWirePts[13] = y3; quadWirePts[14] = x0; quadWirePts[15] = y0
                canvas.drawLines(quadWirePts, 0, 16, strokePaint)
            }
        }
    }

    // -------------------------------------------------------------------------
    // Physics & Simulations (DynamicalSystem, VectorField, WaveInterferenceField)
    // -------------------------------------------------------------------------
    private fun drawDynamicalSystem(
        canvas: Canvas,
        obj: MathObject.DynamicalSystem,
        clip: MathClip,
        clipLocalTimeSec: Float,
        clipAlpha: Int,
        params: Map<String, Double>,
        mapper: WorldCoordinateMapper,
        worldTransform: EvaluatedTransform,
        worldScale: Float
    ) {
        val dt = obj.dt.coerceIn(0.002f, 0.05f)
        val maxTrail = obj.maxTrailPoints.coerceIn(100, 4000)
        val simTime = (clipLocalTimeSec * obj.timeScale).coerceAtLeast(0f)
        val currentStep = (simTime / dt).toInt()

        val clipDurationSec = clip.durationSec.coerceAtLeast(1f)
        val totalSteps = max(currentStep + 1, ((clipDurationSec * obj.timeScale) / dt).toInt())
            .coerceIn(maxTrail, 12000)

        val data = OdeTrajectoryCache.getOrCompute(
            dxDtExpr = obj.dxDtExpr,
            dyDtExpr = obj.dyDtExpr,
            dzDtExpr = obj.dzDtExpr,
            x0 = obj.x0,
            y0 = obj.y0,
            z0 = obj.z0,
            rawDt = dt,
            totalSteps = totalSteps,
            params = params
        )
        if (data.validPointCount < 1) return

        val headIdx = currentStep.coerceIn(0, data.validPointCount - 1)
        val startIdx = (headIdx - maxTrail).coerceAtLeast(0)
        val drawnCount = headIdx - startIdx + 1

        val scale = obj.scaleFactor
        val startColor = clip.color
        val endColor = obj.endColorHex.toInt()

        if (drawnCount >= 2) {
            val bands = 24
            val stepPerBand = max(1, (drawnCount - 1) / bands)
            simStrokePaint.strokeWidth = mapper.pxAt1080p(3.2f * (clip.strokeWidthPx / 4f).coerceIn(0.5f, 4f))

            var segStart = startIdx
            while (segStart < headIdx) {
                val segEnd = min(headIdx, segStart + stepPerBand)
                val frac = (segEnd - startIdx).toFloat() / max(1, headIdx - startIdx)
                val bandColor = lerpColor(startColor, endColor, frac)
                val fadeIn = (frac * 1.4f).coerceIn(0.25f, 1f)
                simStrokePaint.color = bandColor
                simStrokePaint.alpha = (clipAlpha * fadeIn).toInt()

                simPath.reset()
                var moved = false
                for (i in segStart..segEnd) {
                    val base = i * 3
                    val lx = data.points[base] * scale
                    val ly = data.points[base + 1] * scale
                    val lz = data.points[base + 2] * scale
                    val pt = projectWorldPoint(mapper, lx, ly, lz, worldTransform, worldScale, clip.z)
                    if (!pt.isVisible) continue
                    if (!moved) {
                        simPath.moveTo(pt.screenX, pt.screenY)
                        moved = true
                    } else {
                        simPath.lineTo(pt.screenX, pt.screenY)
                    }
                }
                if (moved) canvas.drawPath(simPath, simStrokePaint)
                segStart = segEnd
            }
        }

        val hBase = headIdx * 3
        val hx = data.points[hBase]
        val hy = data.points[hBase + 1]
        val hz = data.points[hBase + 2]
        val localHx = hx * scale
        val localHy = hy * scale
        val localHz = hz * scale
        val headScreen = projectWorldPoint(mapper, localHx, localHy, localHz, worldTransform, worldScale, clip.z)
        if (!headScreen.isVisible) return

        if (obj.showVelocityVector) {
            val vel = OdeTrajectoryCache.evaluateVelocity(
                obj.dxDtExpr, obj.dyDtExpr, obj.dzDtExpr,
                hx.toDouble(), hy.toDouble(), hz.toDouble(),
                (headIdx * dt).toDouble(), params
            )
            val vMag = sqrt(vel[0] * vel[0] + vel[1] * vel[1] + vel[2] * vel[2])
            if (vMag > 1e-4f) {
                val arrowWorldLen = (0.9f * tanh((vMag * 0.08f).toDouble())).toFloat().coerceAtLeast(0.25f)
                val inv = arrowWorldLen / vMag
                val tipScreen = projectWorldPoint(
                    mapper,
                    localHx + vel[0] * inv,
                    localHy + vel[1] * inv,
                    localHz + vel[2] * inv,
                    worldTransform,
                    worldScale,
                    clip.z
                )
                if (tipScreen.isVisible) {
                    drawScreenArrow(
                        canvas,
                        headScreen.screenX,
                        headScreen.screenY,
                        tipScreen.screenX,
                        tipScreen.screenY,
                        color = 0xFFFFD166.toInt(),
                        alpha = clipAlpha,
                        strokeWidth = mapper.pxAt1080p(3.5f)
                    )
                }
            }
        }

        if (obj.showParticle) {
            val rOuter = mapper.pxAt1080p(16f)
            val rMid = mapper.pxAt1080p(9f)
            val rCore = mapper.pxAt1080p(4.5f)

            simFillPaint.color = endColor
            simFillPaint.alpha = (clipAlpha * 0.25f).toInt()
            canvas.drawCircle(headScreen.screenX, headScreen.screenY, rOuter, simFillPaint)

            simFillPaint.alpha = (clipAlpha * 0.55f).toInt()
            canvas.drawCircle(headScreen.screenX, headScreen.screenY, rMid, simFillPaint)

            simFillPaint.color = Color.WHITE
            simFillPaint.alpha = clipAlpha
            canvas.drawCircle(headScreen.screenX, headScreen.screenY, rCore, simFillPaint)
        }
    }

    private fun drawVectorField(
        canvas: Canvas,
        obj: MathObject.VectorField,
        clip: MathClip,
        clipLocalTimeSec: Float,
        clipAlpha: Int,
        params: Map<String, Double>,
        mapper: WorldCoordinateMapper,
        worldTransform: EvaluatedTransform,
        worldScale: Float
    ) {
        val field = VectorFieldEngine.compile(obj.fxExpr, obj.fyExpr, params) ?: return
        val t = clipLocalTimeSec.toDouble()
        val xMin = min(obj.xMin, obj.xMax)
        val xMax = max(obj.xMin, obj.xMax)
        val yMin = min(obj.yMin, obj.yMax)
        val yMax = max(obj.yMin, obj.yMax)

        if (obj.showArrows) {
            val spacing = obj.gridSpacing.coerceIn(0.4f, 2.0f)
            val maxLen = obj.maxArrowLength.coerceIn(0.15f, 2.0f)
            val baseColor = clip.color
            val arrowStroke = mapper.pxAt1080p(2.6f)

            var gx = xMin
            while (gx <= xMax + 0.001f) {
                var gy = yMin
                while (gy <= yMax + 0.001f) {
                    if (field.eval(gx.toDouble(), gy.toDouble(), t, fieldScratch)) {
                        val fx = fieldScratch[0]
                        val fy = fieldScratch[1]
                        val mag = hypot(fx, fy)
                        if (mag > 1e-4) {
                            val len = (maxLen * tanh(mag * 0.5)).toFloat()
                            val ux = (fx / mag).toFloat()
                            val uy = (fy / mag).toFloat()

                            val p0 = projectWorldPoint(mapper, gx, gy, 0f, worldTransform, worldScale, clip.z)
                            val p1 = projectWorldPoint(
                                mapper,
                                gx + ux * len,
                                gy + uy * len,
                                0f,
                                worldTransform,
                                worldScale,
                                clip.z
                            )
                            if (p0.isVisible && p1.isVisible) {
                                val col = if (obj.colorByMagnitude) {
                                    VectorFieldEngine.magnitudeToColor(mag)
                                } else {
                                    baseColor
                                }
                                drawScreenArrow(
                                    canvas,
                                    p0.screenX,
                                    p0.screenY,
                                    p1.screenX,
                                    p1.screenY,
                                    color = col,
                                    alpha = (clipAlpha * 0.85f).toInt(),
                                    strokeWidth = arrowStroke
                                )
                            }
                        }
                    }
                    gy += spacing
                }
                gx += spacing
            }
        }

        if (obj.showStreamlines) {
            val count = obj.particleCount.coerceIn(8, 80)
            val period = VectorFieldEngine.STREAMLINE_CYCLE_SEC
            val xSpan = (xMax - xMin).coerceAtLeast(0.5f)
            val ySpan = (yMax - yMin).coerceAtLeast(0.5f)
            val steps = VectorFieldEngine.STREAMLINE_STEPS
            val baseColor = clip.color

            simStrokePaint.strokeWidth = mapper.pxAt1080p(3.2f)
            val dotRadius = mapper.pxAt1080p(3.2f)

            for (i in 0 until count) {
                val sx = xMin + VectorFieldEngine.seedX(i) * xSpan
                val sy = yMin + VectorFieldEngine.seedY(i) * ySpan
                val phase = VectorFieldEngine.seedPhase(i)
                val rawCycle = (clipLocalTimeSec * obj.flowSpeed + phase) % period
                val cycleTime = if (rawCycle < 0f) rawCycle + period else rawCycle

                val env = when {
                    cycleTime < 0.35f -> cycleTime / 0.35f
                    cycleTime > period - 0.45f -> ((period - cycleTime) / 0.45f).coerceAtLeast(0f)
                    else -> 1f
                }
                if (env <= 0.02f) continue

                val ptsCount = VectorFieldEngine.traceStreamlineRk2(
                    field = field,
                    startX = sx.toDouble(),
                    startY = sy.toDouble(),
                    simTime = t,
                    cycleTime = cycleTime.toDouble(),
                    steps = steps,
                    outPoints = streamlineBuffer,
                    scratch = fieldScratch
                )
                if (ptsCount < 2) continue

                val headWx = streamlineBuffer[(ptsCount - 1) * 2].toDouble()
                val headWy = streamlineBuffer[(ptsCount - 1) * 2 + 1].toDouble()
                val streamColor = if (obj.colorByMagnitude && field.eval(headWx, headWy, t, fieldScratch)) {
                    VectorFieldEngine.magnitudeToColor(hypot(fieldScratch[0], fieldScratch[1]))
                } else {
                    baseColor
                }

                for (s in 0 until ptsCount - 1) {
                    val p0 = projectWorldPoint(
                        mapper,
                        streamlineBuffer[s * 2],
                        streamlineBuffer[s * 2 + 1],
                        0f,
                        worldTransform,
                        worldScale,
                        clip.z
                    )
                    if (!p0.isVisible) continue
                    val p1 = projectWorldPoint(
                        mapper,
                        streamlineBuffer[(s + 1) * 2],
                        streamlineBuffer[(s + 1) * 2 + 1],
                        0f,
                        worldTransform,
                        worldScale,
                        clip.z
                    )
                    if (!p1.isVisible) continue
                    val tailFrac = (s + 1).toFloat() / (ptsCount - 1)
                    simStrokePaint.color = streamColor
                    simStrokePaint.alpha = (clipAlpha * env * tailFrac * tailFrac).toInt()
                    canvas.drawLine(p0.screenX, p0.screenY, p1.screenX, p1.screenY, simStrokePaint)
                }

                val headScreen = projectWorldPoint(
                    mapper,
                    headWx.toFloat(),
                    headWy.toFloat(),
                    0f,
                    worldTransform,
                    worldScale,
                    clip.z
                )
                if (headScreen.isVisible) {
                    simFillPaint.color = Color.WHITE
                    simFillPaint.alpha = (clipAlpha * env * 0.9f).toInt()
                    canvas.drawCircle(headScreen.screenX, headScreen.screenY, dotRadius, simFillPaint)
                }
            }
        }
    }

    private fun drawWaveInterferenceField(
        canvas: Canvas,
        obj: MathObject.WaveInterferenceField,
        clip: MathClip,
        clipLocalTimeSec: Float,
        clipAlpha: Int,
        params: Map<String, Double>,
        mapper: WorldCoordinateMapper,
        worldTransform: EvaluatedTransform,
        worldScale: Float,
        isExportMode: Boolean
    ) {
        val slitCount = obj.slitCount.coerceIn(1, 4)
        val slitSep = evalScalarExpr(obj.slitSeparationExpr, params, 1.8f).coerceIn(0.2f, 5.0f)
        val wavelength = evalScalarExpr(obj.wavelengthExpr, params, 0.75f).coerceIn(0.2f, 3.0f)

        val bx = obj.barrierX
        val sx = obj.screenX
        val yMin = WaveInterferenceRenderer.WORLD_Y_MIN
        val yMax = WaveInterferenceRenderer.WORLD_Y_MAX

        val waveBmp = waveInterferenceRenderer.renderWaveBitmap(
            slitCount = slitCount,
            slitSeparation = slitSep,
            wavelength = wavelength,
            waveSpeed = obj.waveSpeed,
            barrierX = obj.barrierX,
            screenX = obj.screenX,
            timeSec = clipLocalTimeSec,
            positiveColorHex = obj.positiveColorHex,
            negativeColorHex = obj.negativeColorHex,
            isExportMode = isExportMode
        )

        val topLeft = projectWorldPoint(mapper, bx, yMax, 0f, worldTransform, worldScale, clip.z)
        val bottomRight = projectWorldPoint(mapper, sx, yMin, 0f, worldTransform, worldScale, clip.z)
        if (topLeft.isVisible && bottomRight.isVisible) {
            dstRect.set(
                min(topLeft.screenX, bottomRight.screenX),
                min(topLeft.screenY, bottomRight.screenY),
                max(topLeft.screenX, bottomRight.screenX),
                max(topLeft.screenY, bottomRight.screenY)
            )
            bitmapFilterPaint.alpha = clipAlpha
            canvas.drawBitmap(waveBmp, null, dstRect, bitmapFilterPaint)
        }

        if (obj.showBarrier) {
            val slitHalfGap = if (slitCount == 1) (slitSep * 0.5f).coerceIn(0.15f, 0.8f) else 0.16f
            val halfSpan = (slitCount - 1) * 0.5f
            val slitCenters = FloatArray(slitCount) { i ->
                if (slitCount == 1) 0f else (i - halfSpan) * slitSep
            }.sortedArray()

            simStrokePaint.color = 0xFFE2E8F0.toInt()
            simStrokePaint.alpha = clipAlpha
            simStrokePaint.strokeWidth = mapper.pxAt1080p(7f)

            var curY = yMin
            for (c in slitCenters) {
                val gapBot = (c - slitHalfGap).coerceIn(yMin, yMax)
                val gapTop = (c + slitHalfGap).coerceIn(yMin, yMax)
                if (gapBot > curY) {
                    val p0 = projectWorldPoint(mapper, bx, curY, 0f, worldTransform, worldScale, clip.z)
                    val p1 = projectWorldPoint(mapper, bx, gapBot, 0f, worldTransform, worldScale, clip.z)
                    if (p0.isVisible && p1.isVisible) {
                        canvas.drawLine(p0.screenX, p0.screenY, p1.screenX, p1.screenY, simStrokePaint)
                    }
                }
                curY = max(curY, gapTop)
            }
            if (curY < yMax) {
                val p0 = projectWorldPoint(mapper, bx, curY, 0f, worldTransform, worldScale, clip.z)
                val p1 = projectWorldPoint(mapper, bx, yMax, 0f, worldTransform, worldScale, clip.z)
                if (p0.isVisible && p1.isVisible) {
                    canvas.drawLine(p0.screenX, p0.screenY, p1.screenX, p1.screenY, simStrokePaint)
                }
            }
        }

        if (obj.showDetectorScreen) {
            val samples = 120
            val ySpan = yMax - yMin
            val graphMaxWidth = 1.45f
            val posColor = obj.positiveColorHex.toInt()
            val fringeWidth = mapper.pxAt1080p(12f)

            simPath.reset()
            var pathStarted = false

            for (i in 0..samples) {
                val frac = i.toFloat() / samples
                val worldY = yMin + frac * ySpan
                val intensity = waveInterferenceRenderer.computePhasorIntensity(
                    wy = worldY,
                    barrierX = obj.barrierX,
                    screenX = obj.screenX,
                    slitCount = slitCount,
                    slitSeparation = slitSep,
                    wavelength = wavelength
                )

                if (i < samples) {
                    val nextWorldY = worldY + (ySpan / samples)
                    val p0 = projectWorldPoint(mapper, sx, worldY, 0f, worldTransform, worldScale, clip.z)
                    val p1 = projectWorldPoint(mapper, sx, nextWorldY, 0f, worldTransform, worldScale, clip.z)
                    if (p0.isVisible && p1.isVisible) {
                        val fringeColor = lerpColor(0xFF090D16.toInt(), posColor, intensity)
                        simStrokePaint.color = fringeColor
                        simStrokePaint.alpha = clipAlpha
                        simStrokePaint.strokeWidth = fringeWidth
                        canvas.drawLine(p0.screenX, p0.screenY, p1.screenX, p1.screenY, simStrokePaint)
                    }
                }

                val curvePt = projectWorldPoint(
                    mapper,
                    sx + 0.18f + intensity * graphMaxWidth,
                    worldY,
                    0f,
                    worldTransform,
                    worldScale,
                    clip.z
                )
                if (curvePt.isVisible) {
                    if (!pathStarted) {
                        simPath.moveTo(curvePt.screenX, curvePt.screenY)
                        pathStarted = true
                    } else {
                        simPath.lineTo(curvePt.screenX, curvePt.screenY)
                    }
                }
            }

            val baseBot = projectWorldPoint(mapper, sx + 0.18f, yMin, 0f, worldTransform, worldScale, clip.z)
            val baseTop = projectWorldPoint(mapper, sx + 0.18f, yMax, 0f, worldTransform, worldScale, clip.z)
            if (baseBot.isVisible && baseTop.isVisible) {
                simStrokePaint.color = 0xFF64748B.toInt()
                simStrokePaint.alpha = (clipAlpha * 0.6f).toInt()
                simStrokePaint.strokeWidth = mapper.pxAt1080p(2f)
                canvas.drawLine(baseBot.screenX, baseBot.screenY, baseTop.screenX, baseTop.screenY, simStrokePaint)
            }

            if (pathStarted) {
                simStrokePaint.color = 0xFFFFD166.toInt()
                simStrokePaint.alpha = clipAlpha
                simStrokePaint.strokeWidth = mapper.pxAt1080p(3.5f)
                canvas.drawPath(simPath, simStrokePaint)
            }
        }
    }

    private fun drawScreenArrow(
        canvas: Canvas,
        x0: Float,
        y0: Float,
        x1: Float,
        y1: Float,
        color: Int,
        alpha: Int,
        strokeWidth: Float
    ) {
        val dx = x1 - x0
        val dy = y1 - y0
        val len = hypot(dx.toDouble(), dy.toDouble()).toFloat()
        if (len < 2f) return

        simStrokePaint.color = color
        simStrokePaint.alpha = alpha
        simStrokePaint.strokeWidth = strokeWidth
        canvas.drawLine(x0, y0, x1, y1, simStrokePaint)

        val headLen = (len * 0.32f).coerceIn(5f, 13f)
        val ux = dx / len
        val uy = dy / len
        val px = -uy
        val py = ux

        val bx = x1 - ux * headLen
        val by = y1 - uy * headLen
        val wing = headLen * 0.48f

        simPath.reset()
        simPath.moveTo(x1, y1)
        simPath.lineTo(bx + px * wing, by + py * wing)
        simPath.lineTo(bx - px * wing, by - py * wing)
        simPath.close()

        simFillPaint.color = color
        simFillPaint.alpha = alpha
        canvas.drawPath(simPath, simFillPaint)
    }

    // -------------------------------------------------------------------------
    // SmartConnector (Arrows, Double Arrows, Dashed Lines, Springs, Curly Braces)
    // -------------------------------------------------------------------------
    private fun drawSmartConnector(
        canvas: Canvas,
        clip: MathClip,
        connector: MathObject.SmartConnector,
        worldZ: Float,
        clipMap: Map<String, MathClip>,
        timeSec: Float,
        inP: Float,
        alpha: Float,
        mapper: WorldCoordinateMapper,
        params: Map<String, Double>
    ) {
        val drawP = if (clip.entryAnim == AnimationType.DRAW_ON) inP.coerceIn(0f, 1f) else 1f
        if (drawP <= 0.001f || alpha <= 0.001f) return

        val fromTransform = connector.fromClipId.takeIf { it.isNotBlank() }
            ?.let { clipMap[it] }
            ?.let {
                HierarchyResolver.resolveWorldTransform(
                    clip = it,
                    clipMap = clipMap,
                    timeSec = timeSec,
                    t = timeSec.toDouble(),
                    params = params,
                    expressionCache = expressionCache
                )
            }
        val toTransform = connector.toClipId.takeIf { it.isNotBlank() }
            ?.let { clipMap[it] }
            ?.let {
                HierarchyResolver.resolveWorldTransform(
                    clip = it,
                    clipMap = clipMap,
                    timeSec = timeSec,
                    t = timeSec.toDouble(),
                    params = params,
                    expressionCache = expressionCache
                )
            }

        val x1 = fromTransform?.x ?: connector.startX
        val y1 = fromTransform?.y ?: connector.startY
        val z1 = fromTransform?.z ?: worldZ

        val x2 = toTransform?.x ?: connector.endX
        val y2 = toTransform?.y ?: connector.endY
        val z2 = toTransform?.z ?: worldZ

        val dx = x2 - x1
        val dy = y2 - y1
        val dz = z2 - z1
        val rawDist = hypot(dx.toDouble(), dy.toDouble()).toFloat()
        val fullDist3D = sqrt((dx * dx + dy * dy + dz * dz).toDouble()).toFloat()
        if (rawDist < 1e-4f && abs(dz) < 1e-4f) return

        val ux = if (rawDist > 1e-4f) dx / rawDist else 1f
        val uy = if (rawDist > 1e-4f) dy / rawDist else 0f

        val pad = connector.endPadding.coerceAtLeast(0f)
        val safePad = if (rawDist <= pad * 2.2f) rawDist * 0.2f else pad

        val ax = x1 + ux * safePad
        val ay = y1 + uy * safePad
        val az = if (rawDist > 1e-4f) z1 + dz * (safePad / rawDist) else z1

        val bxFull = x2 - ux * safePad
        val byFull = y2 - uy * safePad
        val bzFull = if (rawDist > 1e-4f) z2 - dz * (safePad / rawDist) else z2

        val bx = ax + (bxFull - ax) * drawP
        val by = ay + (byFull - ay) * drawP
        val bz = az + (bzFull - az) * drawP

        val strokeWidthPx = mapper.pxAt1080p(connector.strokeWidthPx.coerceAtLeast(1.5f))
        val strokeCol = withAlpha(clip.color, alpha)

        val nx = -uy
        val ny = ux
        val amp = connector.coilAmplitude.coerceIn(0.05f, 1.5f)

        val pA = mapper.project3D(ax, ay, az)
        val pB = mapper.project3D(bx, by, bz)
        if (!pA.isVisible || !pB.isVisible) return

        when (connector.style) {
            ConnectorStyle.ARROW, ConnectorStyle.DOUBLE_ARROW -> {
                strokePaint.color = strokeCol
                strokePaint.strokeWidth = strokeWidthPx
                canvas.drawLine(pA.screenX, pA.screenY, pB.screenX, pB.screenY, strokePaint)

                fillPaint.color = strokeCol
                val headSize = mapper.pxAt1080p((connector.strokeWidthPx * 3.4f).coerceIn(12f, 32f))
                drawArrowHead(canvas, pA.screenX, pA.screenY, pB.screenX, pB.screenY, headSize)
                if (connector.style == ConnectorStyle.DOUBLE_ARROW && drawP > 0.15f) {
                    drawArrowHead(canvas, pB.screenX, pB.screenY, pA.screenX, pA.screenY, headSize)
                }
            }

            ConnectorStyle.DASHED_LINE -> {
                val dashOn = mapper.pxAt1080p(18f)
                val dashOff = mapper.pxAt1080p(12f)
                if (cachedDashEffect == null || cachedDashOn != dashOn || cachedDashOff != dashOff) {
                    cachedDashOn = dashOn
                    cachedDashOff = dashOff
                    cachedDashEffect = DashPathEffect(floatArrayOf(dashOn, dashOff), 0f)
                }
                dashedPaint.color = strokeCol
                dashedPaint.strokeWidth = strokeWidthPx
                dashedPaint.pathEffect = cachedDashEffect
                canvas.drawLine(pA.screenX, pA.screenY, pB.screenX, pB.screenY, dashedPaint)
                dashedPaint.pathEffect = null
            }

            ConnectorStyle.SPRING -> {
                val coils = connector.coilCount.coerceIn(3, 20)
                val leadFrac = 0.08f
                workPath.reset()
                workPath.moveTo(pA.screenX, pA.screenY)

                val leadStart = mapper.project3D(
                    ax + (bx - ax) * leadFrac,
                    ay + (by - ay) * leadFrac,
                    az + (bz - az) * leadFrac
                )
                if (leadStart.isVisible) {
                    workPath.lineTo(leadStart.screenX, leadStart.screenY)
                }

                val bodySpan = 1f - 2f * leadFrac
                val halfSteps = coils * 2
                for (i in 0 until halfSteps) {
                    val t = leadFrac + bodySpan * ((i + 0.5f) / halfSteps)
                    val sign = if (i % 2 == 0) 1f else -1f
                    val wx = ax + (bx - ax) * t + nx * amp * sign
                    val wy = ay + (by - ay) * t + ny * amp * sign
                    val wz = az + (bz - az) * t
                    val pt = mapper.project3D(wx, wy, wz)
                    if (pt.isVisible) {
                        workPath.lineTo(pt.screenX, pt.screenY)
                    }
                }

                val leadEnd = mapper.project3D(
                    ax + (bx - ax) * (1f - leadFrac),
                    ay + (by - ay) * (1f - leadFrac),
                    az + (bz - az) * (1f - leadFrac)
                )
                if (leadEnd.isVisible) {
                    workPath.lineTo(leadEnd.screenX, leadEnd.screenY)
                }
                workPath.lineTo(pB.screenX, pB.screenY)

                strokePaint.color = strokeCol
                strokePaint.strokeWidth = strokeWidthPx
                canvas.drawPath(workPath, strokePaint)
            }

            ConnectorStyle.CURLY_BRACE -> {
                val spanX = bx - ax
                val spanY = by - ay
                val spanZ = bz - az

                val mx = (ax + bx) * 0.5f
                val my = (ay + by) * 0.5f
                val mz = (az + bz) * 0.5f

                val tip = mapper.project3D(mx + nx * amp, my + ny * amp, mz)
                val c1 = mapper.project3D(
                    ax + spanX * 0.05f + nx * (amp * 0.75f),
                    ay + spanY * 0.05f + ny * (amp * 0.75f),
                    az + spanZ * 0.05f
                )
                val c2 = mapper.project3D(
                    mx - spanX * 0.15f + nx * (amp * 0.25f),
                    my - spanY * 0.15f + ny * (amp * 0.25f),
                    mz - spanZ * 0.15f
                )
                val c3 = mapper.project3D(
                    mx + spanX * 0.15f + nx * (amp * 0.25f),
                    my + spanY * 0.15f + ny * (amp * 0.25f),
                    mz + spanZ * 0.15f
                )
                val c4 = mapper.project3D(
                    bx - spanX * 0.05f + nx * (amp * 0.75f),
                    by - spanY * 0.05f + ny * (amp * 0.75f),
                    bz - spanZ * 0.05f
                )

                if (tip.isVisible && c1.isVisible && c2.isVisible && c3.isVisible && c4.isVisible) {
                    workPath.reset()
                    workPath.moveTo(pA.screenX, pA.screenY)
                    workPath.cubicTo(c1.screenX, c1.screenY, c2.screenX, c2.screenY, tip.screenX, tip.screenY)
                    workPath.cubicTo(c3.screenX, c3.screenY, c4.screenX, c4.screenY, pB.screenX, pB.screenY)
                    strokePaint.color = strokeCol
                    strokePaint.strokeWidth = strokeWidthPx
                    canvas.drawPath(workPath, strokePaint)
                }
            }
        }

        if ((connector.labelText.isNotBlank() || connector.showLiveDistance) && drawP > 0.35f) {
            val rawTemplate = connector.labelText.ifBlank { "d = {{dist:2}}" }
            val distValue = if (mapper.is3DMode) fullDist3D else rawDist
            val formatted = formatConnectorLabel(rawTemplate, distValue, params)

            val extraOffset = when (connector.style) {
                ConnectorStyle.SPRING, ConnectorStyle.CURLY_BRACE -> amp + 0.38f
                else -> 0.38f
            }
            val midX = (ax + bxFull) * 0.5f + nx * extraOffset
            val midY = (ay + byFull) * 0.5f + ny * extraOffset
            val midZ = (az + bzFull) * 0.5f
            val labelPt = mapper.project3D(midX, midY, midZ)
            if (labelPt.isVisible) {
                labelTextPaint.isFakeBoldText = true
                drawReadoutPill(
                    canvas = canvas,
                    mapper = mapper,
                    text = formatted,
                    cx = labelPt.screenX,
                    cy = labelPt.screenY,
                    borderColor = clip.color,
                    alpha = alpha
                )
                labelTextPaint.isFakeBoldText = false
            }
        }
    }

    private fun formatConnectorLabel(
        template: String,
        rawDist: Float,
        params: Map<String, Double>
    ): String {
        var result = template
            .replace("{{dist:1}}", String.format(Locale.US, "%.1f", rawDist))
            .replace("{{dist:2}}", String.format(Locale.US, "%.2f", rawDist))
            .replace("{{dist}}", String.format(Locale.US, "%.2f", rawDist))
        for ((key, value) in params) {
            result = result
                .replace("{{$key:1}}", String.format(Locale.US, "%.1f", value))
                .replace("{{$key:2}}", String.format(Locale.US, "%.2f", value))
                .replace("{{$key}}", String.format(Locale.US, "%.2f", value))
        }
        return result
    }

    // -------------------------------------------------------------------------
    // ParametricCurve
    // -------------------------------------------------------------------------
    private fun renderParametricCurve(
        canvas: Canvas,
        mapper: WorldCoordinateMapper,
        curve: MathObject.ParametricCurve,
        clip: MathClip,
        inP: Float,
        alpha: Float,
        timeSec: Float,
        params: Map<String, Double>,
        transform: EvaluatedTransform,
        effectiveScale: Float
    ) {
        val drawP = if (clip.entryAnim == AnimationType.DRAW_ON) inP.coerceIn(0f, 1f) else 1f
        if (drawP <= 0.001f || alpha <= 0.001f) return

        val t = timeSec.toDouble()
        val uMin = expressionCache.evaluateParametric(curve.uMinExpr, u = 0.0, t = t, params = params)
            ?.takeIf { it.isFinite() } ?: 0.0
        val uMax = expressionCache.evaluateParametric(curve.uMaxExpr, u = 0.0, t = t, params = params)
            ?.takeIf { it.isFinite() } ?: (2.0 * PI)
        val uEnd = uMin + (uMax - uMin) * drawP.toDouble()

        val totalSamples = curve.samples.coerceIn(32, 480)
        val activeSamples = max(2, (totalSamples * drawP).roundToInt()).coerceAtMost(totalSamples)
        val startColor = clip.color
        val endColor = curve.endColorHex.toInt()
        val hasGradient = (startColor and 0x00FFFFFF) != (endColor and 0x00FFFFFF)

        strokePaint.strokeWidth = mapper.pxAt1080p(curve.strokeWidthPx.coerceAtLeast(1.5f))

        var hasLastDot = false
        var lastDotX = 0f
        var lastDotY = 0f

        if (!hasGradient) {
            workPath.reset()
            var hasOpenContour = false
            for (i in 0..activeSamples) {
                val u = uMin + (uEnd - uMin) * (i.toDouble() / activeSamples)
                val wx = expressionCache.evaluateParametric(curve.xExpr, u = u, t = t, params = params)?.toFloat()
                val wy = expressionCache.evaluateParametric(curve.yExpr, u = u, t = t, params = params)?.toFloat()
                val wz = if (curve.zExpr.isBlank()) {
                    0f
                } else {
                    expressionCache.evaluateParametric(curve.zExpr, u = u, t = t, params = params)?.toFloat() ?: 0f
                }
                if (wx == null || wy == null || !wx.isFinite() || !wy.isFinite() || !wz.isFinite() ||
                    abs(wx) > 50f || abs(wy) > 50f || abs(wz) > 50f
                ) {
                    hasOpenContour = false
                    continue
                }
                val pt = projectWorldPoint(mapper, wx, wy, wz, transform, effectiveScale, clip.z)
                if (!pt.isVisible) {
                    hasOpenContour = false
                    continue
                }
                if (!hasOpenContour) {
                    workPath.moveTo(pt.screenX, pt.screenY)
                    hasOpenContour = true
                } else {
                    workPath.lineTo(pt.screenX, pt.screenY)
                }
                lastDotX = pt.screenX
                lastDotY = pt.screenY
                hasLastDot = true
            }
            strokePaint.color = withAlpha(startColor, alpha)
            canvas.drawPath(workPath, strokePaint)
        } else {
            val bands = 24
            val stepPerBand = max(1, activeSamples / bands)
            var segStart = 0
            while (segStart < activeSamples) {
                val segEnd = min(activeSamples, segStart + stepPerBand)
                val frac = ((segEnd.toFloat() / activeSamples) * drawP).coerceIn(0f, 1f)
                strokePaint.color = withAlpha(lerpArgb(startColor, endColor, frac), alpha)

                workPath.reset()
                var hasOpenContour = false
                for (i in segStart..segEnd) {
                    val u = uMin + (uEnd - uMin) * (i.toDouble() / activeSamples)
                    val wx = expressionCache.evaluateParametric(curve.xExpr, u = u, t = t, params = params)?.toFloat()
                    val wy = expressionCache.evaluateParametric(curve.yExpr, u = u, t = t, params = params)?.toFloat()
                    val wz = if (curve.zExpr.isBlank()) {
                        0f
                    } else {
                        expressionCache.evaluateParametric(curve.zExpr, u = u, t = t, params = params)?.toFloat() ?: 0f
                    }
                    if (wx == null || wy == null || !wx.isFinite() || !wy.isFinite() || !wz.isFinite() ||
                        abs(wx) > 50f || abs(wy) > 50f || abs(wz) > 50f
                    ) {
                        hasOpenContour = false
                        continue
                    }
                    val pt = projectWorldPoint(mapper, wx, wy, wz, transform, effectiveScale, clip.z)
                    if (!pt.isVisible) {
                        hasOpenContour = false
                        continue
                    }
                    if (!hasOpenContour) {
                        workPath.moveTo(pt.screenX, pt.screenY)
                        hasOpenContour = true
                    } else {
                        workPath.lineTo(pt.screenX, pt.screenY)
                    }
                    lastDotX = pt.screenX
                    lastDotY = pt.screenY
                    hasLastDot = true
                }
                if (hasOpenContour) {
                    canvas.drawPath(workPath, strokePaint)
                }
                segStart = segEnd
            }
        }

        if (curve.showTracingDot && hasLastDot) {
            val dotBaseColor = lerpArgb(startColor, endColor, drawP)
            val rOuter = mapper.pxAt1080p(15f)
            val rMid = mapper.pxAt1080p(8.5f)
            val rCore = mapper.pxAt1080p(4f)

            fillPaint.color = withAlpha(dotBaseColor, alpha * 0.25f)
            canvas.drawCircle(lastDotX, lastDotY, rOuter, fillPaint)

            fillPaint.color = withAlpha(dotBaseColor, alpha * 0.55f)
            canvas.drawCircle(lastDotX, lastDotY, rMid, fillPaint)

            fillPaint.color = withAlpha(Color.WHITE, alpha)
            canvas.drawCircle(lastDotX, lastDotY, rCore, fillPaint)
        }
    }

    // -------------------------------------------------------------------------
    // AngleArc (Live Vector Angle or Custom Arc + 90° Right-Angle Square)
    // -------------------------------------------------------------------------
    private fun renderAngleArc(
        canvas: Canvas,
        mapper: WorldCoordinateMapper,
        arc: MathObject.AngleArc,
        clip: MathClip,
        resolved: ResolvedWorldTransform,
        clipMap: Map<String, MathClip>,
        timeSec: Float,
        inP: Float,
        alpha: Float,
        params: Map<String, Double>
    ) {
        val drawP = if (clip.entryAnim == AnimationType.DRAW_ON) inP.coerceIn(0f, 1f) else 1f
        if (drawP <= 0.001f || alpha <= 0.001f) return

        val vecA = arc.vectorAClipId.takeIf { it.isNotBlank() }?.let { clipMap[it] }
            ?.takeIf { it.mathObject is MathObject.MathVector }
        val vecB = arc.vectorBClipId.takeIf { it.isNotBlank() }?.let { clipMap[it] }
            ?.takeIf { it.mathObject is MathObject.MathVector }

        val endA = vecA?.let { resolveVectorWorldEndpoints(it, clipMap, timeSec, params) }
        val endB = vecB?.let { resolveVectorWorldEndpoints(it, clipMap, timeSec, params) }

        val vx: Float
        val vy: Float
        val vz: Float
        val radA: Double
        val radB: Double

        when {
            endA != null && endB != null -> {
                vx = endA.sx
                vy = endA.sy
                vz = endA.sz
                val dxA = (endA.ex - endA.sx).toDouble()
                val dyA = (endA.ey - endA.sy).toDouble()
                val dxB = (endB.ex - endB.sx).toDouble()
                val dyB = (endB.ey - endB.sy).toDouble()
                if (hypot(dxA, dyA) < 1e-4 || hypot(dxB, dyB) < 1e-4) return
                radA = atan2(dyA, dxA)
                radB = atan2(dyB, dxB)
            }
            endA != null -> {
                vx = endA.sx
                vy = endA.sy
                vz = endA.sz
                val dxA = (endA.ex - endA.sx).toDouble()
                val dyA = (endA.ey - endA.sy).toDouble()
                if (hypot(dxA, dyA) < 1e-4) return
                radA = atan2(dyA, dxA)
                radB = Math.toRadians((arc.angleBDeg - resolved.rotationDeg).toDouble())
            }
            endB != null -> {
                vx = endB.sx
                vy = endB.sy
                vz = endB.sz
                val dxB = (endB.ex - endB.sx).toDouble()
                val dyB = (endB.ey - endB.sy).toDouble()
                if (hypot(dxB, dyB) < 1e-4) return
                radA = Math.toRadians((arc.angleADeg - resolved.rotationDeg).toDouble())
                radB = atan2(dyB, dxB)
            }
            else -> {
                vx = resolved.x
                vy = resolved.y
                vz = resolved.z
                radA = Math.toRadians((arc.angleADeg - resolved.rotationDeg).toDouble())
                radB = Math.toRadians((arc.angleBDeg - resolved.rotationDeg).toDouble())
            }
        }

        var delta = (radB - radA) % (2.0 * PI)
        if (delta > PI) delta -= 2.0 * PI
        if (delta < -PI) delta += 2.0 * PI
        if (arc.useReflexAngle) {
            delta = when {
                abs(delta) <= 1e-4 -> 2.0 * PI
                delta >= 0.0 -> delta - 2.0 * PI
                else -> delta + 2.0 * PI
            }
        }

        val fullAbsRad = abs(delta)
        val fullAbsDeg = Math.toDegrees(fullAbsRad)
        val currentDelta = delta * drawP
        val radius = (arc.arcRadius * resolved.scale).coerceIn(0.15f, 4.5f)
        val isRightAngle = arc.showRightAngleBox && !arc.useReflexAngle && abs(fullAbsDeg - 90.0) <= 1.5

        strokePaint.color = withAlpha(clip.color, alpha)
        strokePaint.strokeWidth = mapper.pxAt1080p(arc.strokeWidthPx.coerceAtLeast(1.5f))

        if (isRightAngle) {
            val boxSide = radius * 0.72f
            val radBExact = radA + delta
            val uAx = cos(radA).toFloat()
            val uAy = sin(radA).toFloat()
            val uBx = cos(radBExact).toFloat()
            val uBy = sin(radBExact).toFloat()

            val pV = mapper.project3D(vx, vy, vz)
            val p1 = mapper.project3D(vx + uAx * boxSide, vy + uAy * boxSide, vz)
            val pC = mapper.project3D(vx + (uAx + uBx) * boxSide, vy + (uAy + uBy) * boxSide, vz)
            val p2 = mapper.project3D(vx + uBx * boxSide, vy + uBy * boxSide, vz)

            if (pV.isVisible && p1.isVisible && pC.isVisible && p2.isVisible) {
                if (arc.fillAlpha > 0.005f) {
                    workPath.reset()
                    workPath.moveTo(pV.screenX, pV.screenY)
                    workPath.lineTo(p1.screenX, p1.screenY)
                    workPath.lineTo(pC.screenX, pC.screenY)
                    workPath.lineTo(p2.screenX, p2.screenY)
                    workPath.close()
                    fillPaint.color = withAlpha(clip.color, arc.fillAlpha * alpha * drawP)
                    canvas.drawPath(workPath, fillPaint)
                }

                workPath.reset()
                workPath.moveTo(p1.screenX, p1.screenY)
                workPath.lineTo(pC.screenX, pC.screenY)
                workPath.lineTo(p2.screenX, p2.screenY)
                if (drawP < 0.999f) {
                    extractPathProgress(workPath, drawP, partialPath)
                    canvas.drawPath(partialPath, strokePaint)
                } else {
                    canvas.drawPath(workPath, strokePaint)
                }
            }
        } else {
            val pV = mapper.project3D(vx, vy, vz)
            val steps = 32
            workPath.reset()
            partialPath.reset()
            var sectorStarted = false
            var arcStarted = false

            if (pV.isVisible) {
                workPath.moveTo(pV.screenX, pV.screenY)
                sectorStarted = true
            }

            for (i in 0..steps) {
                val ang = radA + currentDelta * (i.toDouble() / steps)
                val pt = mapper.project3D(
                    vx + cos(ang).toFloat() * radius,
                    vy + sin(ang).toFloat() * radius,
                    vz
                )
                if (!pt.isVisible) continue
                if (sectorStarted) workPath.lineTo(pt.screenX, pt.screenY)
                if (!arcStarted) {
                    partialPath.moveTo(pt.screenX, pt.screenY)
                    arcStarted = true
                } else {
                    partialPath.lineTo(pt.screenX, pt.screenY)
                }
            }

            if (sectorStarted && arcStarted && arc.fillAlpha > 0.005f) {
                workPath.close()
                fillPaint.color = withAlpha(clip.color, arc.fillAlpha * alpha)
                canvas.drawPath(workPath, fillPaint)
            }
            if (arcStarted) {
                canvas.drawPath(partialPath, strokePaint)
            }
        }

        if (arc.showLabel && drawP > 0.35f) {
            val midRad = radA + delta * 0.5
            val labelRadius = if (isRightAngle) radius * 1.25f else radius + 0.42f
            val lx = vx + cos(midRad).toFloat() * labelRadius
            val ly = vy + sin(midRad).toFloat() * labelRadius
            val labelPt = mapper.project3D(lx, ly, vz)
            if (labelPt.isVisible) {
                val text = formatAngleLabel(arc.customLabel, fullAbsDeg, fullAbsRad, arc.useRadians, params)
                labelTextPaint.isFakeBoldText = true
                drawReadoutPill(
                    canvas = canvas,
                    mapper = mapper,
                    text = text,
                    cx = labelPt.screenX,
                    cy = labelPt.screenY,
                    borderColor = clip.color,
                    alpha = alpha
                )
                labelTextPaint.isFakeBoldText = false
            }
        }
    }

    private data class WorldVecEndpoints(
        val sx: Float,
        val sy: Float,
        val sz: Float,
        val ex: Float,
        val ey: Float,
        val ez: Float
    )

    private fun resolveVectorWorldEndpoints(
        vecClip: MathClip,
        clipMap: Map<String, MathClip>,
        timeSec: Float,
        params: Map<String, Double>
    ): WorldVecEndpoints? {
        val vec = vecClip.mathObject as? MathObject.MathVector ?: return null
        val tf = HierarchyResolver.resolveWorldTransform(
            clip = vecClip,
            clipMap = clipMap,
            timeSec = timeSec,
            t = timeSec.toDouble(),
            params = params,
            expressionCache = expressionCache
        )
        val lsx = resolveExpr(vec.startXExpr, vec.startX, timeSec, params)
        val lsy = resolveExpr(vec.startYExpr, vec.startY, timeSec, params)
        val lsz = resolveExpr(vec.startZExpr, vec.startZ, timeSec, params)
        val lex = resolveExpr(vec.endXExpr, vec.endX, timeSec, params)
        val ley = resolveExpr(vec.endYExpr, vec.endY, timeSec, params)
        val lez = resolveExpr(vec.endZExpr, vec.endZ, timeSec, params)

        val rad = -Math.toRadians(tf.rotationDeg.toDouble())
        val cosA = cos(rad).toFloat()
        val sinA = sin(rad).toFloat()
        val s = tf.scale

        return WorldVecEndpoints(
            sx = tf.x + s * (lsx * cosA - lsy * sinA),
            sy = tf.y + s * (lsx * sinA + lsy * cosA),
            sz = tf.z + s * lsz,
            ex = tf.x + s * (lex * cosA - ley * sinA),
            ey = tf.y + s * (lex * sinA + ley * cosA),
            ez = tf.z + s * lez
        )
    }

    private fun formatAngleLabel(
        template: String,
        deg: Double,
        rad: Double,
        useRadians: Boolean,
        params: Map<String, Double>
    ): String {
        if (template.isBlank()) {
            return if (useRadians) {
                String.format(Locale.US, "%.2f rad", rad)
            } else {
                String.format(Locale.US, "%.1f°", deg)
            }
        }
        val activeValue = if (useRadians) rad else deg
        var result = template
            .replace("{{angle:0}}", String.format(Locale.US, "%.0f", activeValue))
            .replace("{{angle:1}}", String.format(Locale.US, "%.1f", activeValue))
            .replace("{{angle:2}}", String.format(Locale.US, "%.2f", activeValue))
            .replace("{{angle}}", String.format(Locale.US, "%.1f", activeValue))
            .replace("{{deg:0}}", String.format(Locale.US, "%.0f", deg))
            .replace("{{deg:1}}", String.format(Locale.US, "%.1f", deg))
            .replace("{{deg}}", String.format(Locale.US, "%.1f", deg))
            .replace("{{rad:2}}", String.format(Locale.US, "%.2f", rad))
            .replace("{{rad}}", String.format(Locale.US, "%.2f", rad))
        for ((key, value) in params) {
            result = result
                .replace("{{$key:1}}", String.format(Locale.US, "%.1f", value))
                .replace("{{$key:2}}", String.format(Locale.US, "%.2f", value))
                .replace("{{$key}}", String.format(Locale.US, "%.2f", value))
        }
        return result
    }

    private fun drawNumberLine(
        canvas: Canvas,
        clip: MathClip,
        nl: MathObject.NumberLine,
        worldTransform: EvaluatedTransform,
        effectiveScale: Float,
        timeSec: Float,
        inP: Float,
        isDrawOn: Boolean,
        alpha: Float,
        mapper: WorldCoordinateMapper,
        params: Map<String, Double>,
        canvasBackgroundHex: Long
    ) {
        if (inP <= 0.001f || alpha <= 0.001f) return

        val minV = nl.minVal
        val maxV = if (nl.maxVal > nl.minVal + 0.01f) nl.maxVal else nl.minVal + 0.01f
        val span = maxV - minV
        val visualLen = nl.visualLength.coerceIn(2f, 18f)
        val halfLen = visualLen * 0.5f
        val step = nl.tickStep.coerceAtLeast(0.1f)
        val minorDivs = nl.minorSubdivisions.coerceIn(1, 5)
        val sizeScale = if (mapper.is3DMode) effectiveScale else 1f

        fun localToScreen(lx: Float, ly: Float): ProjectedPoint =
            projectWorldPoint(mapper, lx, ly, 0f, worldTransform, effectiveScale, clip.z)

        fun evalScalar(expr: String): Float {
            if (expr.isBlank()) return Float.NaN
            return expressionCache.evaluate(expr, x = 0.0, t = timeSec.toDouble(), params = params)
                ?.toFloat() ?: Float.NaN
        }

        val sweepP = if (isDrawOn) inP.coerceIn(0f, 1f) else 1f
        val overlayP = if (isDrawOn) ((inP - 0.6f) / 0.4f).coerceIn(0f, 1f) else 1f
        val overlayAlpha = (alpha * overlayP).coerceIn(0f, 1f)

        val axisColor = clip.color
        val baseStroke = mapper.pxAt1080p(clip.strokeWidthPx.takeIf { it > 0f } ?: 4f) * sizeScale
        strokePaint.color = withAlpha(axisColor, alpha)
        strokePaint.strokeWidth = baseStroke

        // 1. Main axis shaft (animated left-to-right for DRAW_ON)
        val drawnEndX = -halfLen + visualLen * sweepP
        val pStart = localToScreen(-halfLen, 0f)
        val pEnd = localToScreen(drawnEndX, 0f)
        if (pStart.isVisible && pEnd.isVisible) {
            canvas.drawLine(pStart.screenX, pStart.screenY, pEnd.screenX, pEnd.screenY, strokePaint)

            if (nl.showArrows) {
                fillPaint.color = withAlpha(axisColor, alpha)
                val headSize = mapper.pxAt1080p(((clip.strokeWidthPx.takeIf { it > 0f } ?: 4f) * 3.2f).coerceIn(12f, 24f)) * sizeScale
                if (sweepP > 0.05f) {
                    drawArrowHead(canvas, pEnd.screenX, pEnd.screenY, pStart.screenX, pStart.screenY, headSize)
                }
                if (sweepP >= 0.98f) {
                    drawArrowHead(canvas, pStart.screenX, pStart.screenY, pEnd.screenX, pEnd.screenY, headSize)
                }
            }
        }

        // 2. Major & Minor Ticks + Labels
        val majorTicks = NumberLineMath.generateTickValues(minV, maxV, step)
        plainTextPaint.textAlign = Paint.Align.CENTER
        plainTextPaint.isFakeBoldText = false
        plainTextPaint.textSize = (mapper.pxAt1080p(24f) * sizeScale).coerceIn(12f, 52f)

        if (minorDivs > 1 && majorTicks.size >= 2) {
            val minorStep = (majorTicks[1] - majorTicks[0]) / minorDivs
            val firstMinor = majorTicks.first() - step
            val lastMinor = majorTicks.last() + step
            var v = firstMinor
            var guard = 0
            strokePaint.strokeWidth = (baseStroke * 0.6f).coerceAtLeast(1.5f)
            while (v <= lastMinor + 1e-4f && guard < 400) {
                guard++
                if (v >= minV - 1e-4f && v <= maxV + 1e-4f) {
                    val u = (v - minV) / span
                    if (u <= sweepP) {
                        val pop = if (isDrawOn) ((sweepP - u) / 0.08f).coerceIn(0f, 1f) else 1f
                        strokePaint.color = withAlpha(axisColor, alpha * 0.45f * pop)
                        val lx = NumberLineMath.valueToLocalX(v, minV, maxV, visualLen)
                        val top = localToScreen(lx, 0.10f)
                        val bot = localToScreen(lx, -0.10f)
                        if (top.isVisible && bot.isVisible) {
                            canvas.drawLine(top.screenX, top.screenY, bot.screenX, bot.screenY, strokePaint)
                        }
                    }
                }
                v += minorStep
            }
        }

        strokePaint.strokeWidth = (baseStroke * 0.85f).coerceAtLeast(2f)
        for (tickVal in majorTicks) {
            val u = (tickVal - minV) / span
            if (u > sweepP) continue
            val pop = if (isDrawOn) ((sweepP - u) / 0.08f).coerceIn(0f, 1f) else 1f
            val tickAlpha = alpha * pop

            val lx = NumberLineMath.valueToLocalX(tickVal, minV, maxV, visualLen)
            strokePaint.color = withAlpha(axisColor, tickAlpha)
            val top = localToScreen(lx, 0.18f)
            val bot = localToScreen(lx, -0.18f)
            if (top.isVisible && bot.isVisible) {
                canvas.drawLine(top.screenX, top.screenY, bot.screenX, bot.screenY, strokePaint)
            }

            if (nl.showLabels) {
                plainTextPaint.color = withAlpha(axisColor, tickAlpha)
                val lbl = NumberLineMath.formatTickLabel(tickVal, nl.unitFormat)
                val pt = localToScreen(lx, -0.42f)
                if (pt.isVisible) {
                    val fm = plainTextPaint.fontMetrics
                    canvas.drawText(lbl, pt.screenX, pt.screenY - (fm.ascent + fm.descent) * 0.5f, plainTextPaint)
                }
            }
        }

        if (overlayAlpha <= 0.001f) return

        // 3. Highlighted Intervals
        val bgColorInt = canvasBackgroundHex.toInt()
        val dotRadius = mapper.pxAt1080p(10f) * sizeScale
        val ringStroke = mapper.pxAt1080p(3.5f) * sizeScale

        for (interval in nl.intervals) {
            val rawStart = evalScalar(interval.startExpr)
            val rawEnd = evalScalar(interval.endExpr)
            if (!rawStart.isFinite() || !rawEnd.isFinite()) continue

            val swapped = rawStart > rawEnd
            val a = if (swapped) rawEnd else rawStart
            val b = if (swapped) rawStart else rawEnd
            val incA = if (swapped) interval.includeEnd else interval.includeStart
            val incB = if (swapped) interval.includeStart else interval.includeEnd

            if (b < minV || a > maxV) continue

            val clampedA = a.coerceIn(minV, maxV)
            val clampedB = b.coerceIn(minV, maxV)
            val lxA = NumberLineMath.valueToLocalX(clampedA, minV, maxV, visualLen)
            val lxB = NumberLineMath.valueToLocalX(clampedB, minV, maxV, visualLen)
            val scA = localToScreen(lxA, 0f)
            val scB = localToScreen(lxB, 0f)
            if (!scA.isVisible || !scB.isVisible) continue

            val intervalColor = interval.colorHex.toInt()
            strokePaint.color = withAlpha(intervalColor, overlayAlpha)
            strokePaint.strokeWidth = baseStroke * 2.4f
            canvas.drawLine(scA.screenX, scA.screenY, scB.screenX, scB.screenY, strokePaint)

            fun drawEndpoint(value: Float, included: Boolean) {
                if (value < minV - 1e-4f || value > maxV + 1e-4f) return
                val pt = localToScreen(NumberLineMath.valueToLocalX(value, minV, maxV, visualLen), 0f)
                if (!pt.isVisible) return
                if (included) {
                    fillPaint.color = withAlpha(intervalColor, overlayAlpha)
                    canvas.drawCircle(pt.screenX, pt.screenY, dotRadius, fillPaint)
                } else {
                    fillPaint.color = withAlpha(bgColorInt, overlayAlpha)
                    canvas.drawCircle(pt.screenX, pt.screenY, dotRadius, fillPaint)
                    strokePaint.color = withAlpha(intervalColor, overlayAlpha)
                    strokePaint.strokeWidth = ringStroke
                    canvas.drawCircle(pt.screenX, pt.screenY, dotRadius, strokePaint)
                }
            }

            drawEndpoint(a, incA)
            drawEndpoint(b, incB)

            if (interval.label.isNotBlank()) {
                val midPt = localToScreen((lxA + lxB) * 0.5f, 0.50f)
                if (midPt.isVisible) {
                    drawReadoutPill(canvas, mapper, interval.label, midPt.screenX, midPt.screenY, intervalColor, overlayAlpha)
                }
            }
        }

        // 4. Moving Value Pointers
        for (pointer in nl.pointers) {
            val v = evalScalar(pointer.valueExpr)
            if (!v.isFinite() || v < minV - 1e-4f || v > maxV + 1e-4f) continue

            val lx = NumberLineMath.valueToLocalX(v, minV, maxV, visualLen)
            val dir = if (pointer.showAbove) 1f else -1f
            val ptrColor = pointer.colorHex.toInt()
            fillPaint.color = withAlpha(ptrColor, overlayAlpha)

            val axisDot = localToScreen(lx, 0f)
            if (axisDot.isVisible) {
                canvas.drawCircle(axisDot.screenX, axisDot.screenY, dotRadius * 0.85f, fillPaint)
            }

            val tip = localToScreen(lx, dir * 0.14f)
            val baseL = localToScreen(lx - 0.14f, dir * 0.38f)
            val baseR = localToScreen(lx + 0.14f, dir * 0.38f)
            if (tip.isVisible && baseL.isVisible && baseR.isVisible) {
                workPath.reset()
                workPath.moveTo(tip.screenX, tip.screenY)
                workPath.lineTo(baseL.screenX, baseL.screenY)
                workPath.lineTo(baseR.screenX, baseR.screenY)
                workPath.close()
                canvas.drawPath(workPath, fillPaint)
            }

            if (pointer.showValueBadge || pointer.label.isNotBlank()) {
                val formattedVal = NumberLineMath.formatTickLabel(v, nl.unitFormat)
                val badgeText = when {
                    pointer.label.isNotBlank() && pointer.showValueBadge -> "${pointer.label} = $formattedVal"
                    pointer.label.isNotBlank() -> pointer.label
                    else -> formattedVal
                }
                val badgePt = localToScreen(lx, dir * 0.72f)
                if (badgePt.isVisible) {
                    drawReadoutPill(canvas, mapper, badgeText, badgePt.screenX, badgePt.screenY, ptrColor, overlayAlpha)
                }
            }
        }
    }

    private fun drawMathMatrixTable(
        canvas: Canvas,
        clip: MathClip,
        mat: MathObject.MathMatrixTable,
        worldTransform: EvaluatedTransform,
        effectiveScale: Float,
        timeSec: Float,
        inP: Float,
        isDrawOn: Boolean,
        alpha: Float,
        mapper: WorldCoordinateMapper,
        params: Map<String, Double>
    ) {
        if (inP <= 0.001f || alpha <= 0.001f) return

        val rows = mat.rows.coerceIn(1, 6)
        val cols = mat.cols.coerceIn(1, 6)
        val cellW = mat.cellWidth.coerceIn(0.6f, 3.0f)
        val cellH = mat.cellHeight.coerceIn(0.45f, 2.0f)
        val totalW = cols * cellW
        val totalH = rows * cellH
        val halfW = totalW * 0.5f
        val halfH = totalH * 0.5f
        val sizeScale = if (mapper.is3DMode) effectiveScale else 1f

        fun localToScreen(lx: Float, ly: Float): ProjectedPoint =
            projectWorldPoint(mapper, lx, ly, 0f, worldTransform, effectiveScale, clip.z)

        fun fillQuad(x1: Float, y1: Float, x2: Float, y2: Float, drawBorder: Boolean = false) {
            val p0 = localToScreen(x1, y1)
            val p1 = localToScreen(x2, y1)
            val p2 = localToScreen(x2, y2)
            val p3 = localToScreen(x1, y2)
            if (!p0.isVisible || !p1.isVisible || !p2.isVisible || !p3.isVisible) return
            workPath.reset()
            workPath.moveTo(p0.screenX, p0.screenY)
            workPath.lineTo(p1.screenX, p1.screenY)
            workPath.lineTo(p2.screenX, p2.screenY)
            workPath.lineTo(p3.screenX, p3.screenY)
            workPath.close()
            canvas.drawPath(workPath, fillPaint)
            if (drawBorder) canvas.drawPath(workPath, strokePaint)
        }

        // 1. Staggered reveal timing
        val frameP = if (isDrawOn) (inP / 0.28f).coerceIn(0f, 1f) else 1f

        fun cellProgress(r: Int, c: Int): Float {
            if (!isDrawOn) return 1f
            if (inP <= 0.22f) return 0f
            if (mat.revealMode == MatrixRevealMode.ALL_AT_ONCE) {
                return ((inP - 0.22f) / 0.78f).coerceIn(0f, 1f)
            }
            val (order, total) = when (mat.revealMode) {
                MatrixRevealMode.ROW_BY_ROW -> r to rows
                MatrixRevealMode.COL_BY_COL -> c to cols
                MatrixRevealMode.CELL_BY_CELL -> (r * cols + c) to (rows * cols)
                MatrixRevealMode.ALL_AT_ONCE -> 0 to 1
            }
            val window = 0.78f
            val itemDur = (window / total.coerceAtLeast(1) * 1.35f).coerceIn(0.14f, window)
            val start = if (total <= 1) {
                0.22f
            } else {
                0.22f + (window - itemDur).coerceAtLeast(0f) * (order.toFloat() / (total - 1))
            }
            return ((inP - start) / itemDur).coerceIn(0f, 1f)
        }

        // 2. Highlights Layer (behind text)
        val hlColor = mat.highlightColorHex.toInt()
        fillPaint.color = withAlpha(hlColor, alpha * mat.highlightAlpha.coerceIn(0f, 0.85f) * frameP)
        strokePaint.color = withAlpha(hlColor, alpha * 0.55f * frameP)
        strokePaint.strokeWidth = mapper.pxAt1080p(2f) * sizeScale
        val pad = 0.06f

        for (r in mat.highlightedRows) {
            if (r in 0 until rows) {
                val yTop = halfH - r * cellH - pad
                val yBot = halfH - (r + 1) * cellH + pad
                fillQuad(-halfW + pad, yTop, halfW - pad, yBot, drawBorder = true)
            }
        }
        for (c in mat.highlightedCols) {
            if (c in 0 until cols) {
                val xLeft = -halfW + c * cellW + pad
                val xRight = -halfW + (c + 1) * cellW - pad
                fillQuad(xLeft, halfH - pad, xRight, -halfH + pad, drawBorder = true)
            }
        }

        if (mat.bracketStyle == MatrixBracketStyle.TABLE && mat.showHeaderRow && rows >= 1) {
            fillPaint.color = withAlpha(Color.WHITE, alpha * 0.10f * frameP)
            fillQuad(-halfW, halfH, halfW, halfH - cellH, drawBorder = false)
        }

        // 3. Brackets / Table Grid Layer
        val frameColor = clip.color
        val strokeW = mapper.pxAt1080p(clip.strokeWidthPx.takeIf { it > 0f } ?: 4f) * sizeScale
        strokePaint.color = withAlpha(frameColor, alpha * frameP)
        strokePaint.strokeWidth = strokeW

        val drawHalfH = halfH * frameP
        val bracketOffset = 0.14f

        when (mat.bracketStyle) {
            MatrixBracketStyle.SQUARE -> {
                val serif = 0.18f * frameP
                val lx = -halfW - bracketOffset
                val rx = halfW + bracketOffset

                val lp0 = localToScreen(lx + serif, drawHalfH)
                val lp1 = localToScreen(lx, drawHalfH)
                val lp2 = localToScreen(lx, -drawHalfH)
                val lp3 = localToScreen(lx + serif, -drawHalfH)
                if (lp0.isVisible && lp1.isVisible && lp2.isVisible && lp3.isVisible) {
                    workPath.reset()
                    workPath.moveTo(lp0.screenX, lp0.screenY)
                    workPath.lineTo(lp1.screenX, lp1.screenY)
                    workPath.lineTo(lp2.screenX, lp2.screenY)
                    workPath.lineTo(lp3.screenX, lp3.screenY)
                    canvas.drawPath(workPath, strokePaint)
                }

                val rp0 = localToScreen(rx - serif, drawHalfH)
                val rp1 = localToScreen(rx, drawHalfH)
                val rp2 = localToScreen(rx, -drawHalfH)
                val rp3 = localToScreen(rx - serif, -drawHalfH)
                if (rp0.isVisible && rp1.isVisible && rp2.isVisible && rp3.isVisible) {
                    workPath.reset()
                    workPath.moveTo(rp0.screenX, rp0.screenY)
                    workPath.lineTo(rp1.screenX, rp1.screenY)
                    workPath.lineTo(rp2.screenX, rp2.screenY)
                    workPath.lineTo(rp3.screenX, rp3.screenY)
                    canvas.drawPath(workPath, strokePaint)
                }
            }

            MatrixBracketStyle.ROUND -> {
                val curveBulge = 0.24f * frameP
                val lx = -halfW - bracketOffset
                val rx = halfW + bracketOffset

                val lTop = localToScreen(lx + curveBulge, drawHalfH)
                val lC1 = localToScreen(lx - curveBulge * 0.55f, drawHalfH * 0.55f)
                val lC2 = localToScreen(lx - curveBulge * 0.55f, -drawHalfH * 0.55f)
                val lBot = localToScreen(lx + curveBulge, -drawHalfH)
                if (lTop.isVisible && lC1.isVisible && lC2.isVisible && lBot.isVisible) {
                    workPath.reset()
                    workPath.moveTo(lTop.screenX, lTop.screenY)
                    workPath.cubicTo(lC1.screenX, lC1.screenY, lC2.screenX, lC2.screenY, lBot.screenX, lBot.screenY)
                    canvas.drawPath(workPath, strokePaint)
                }

                val rTop = localToScreen(rx - curveBulge, drawHalfH)
                val rC1 = localToScreen(rx + curveBulge * 0.55f, drawHalfH * 0.55f)
                val rC2 = localToScreen(rx + curveBulge * 0.55f, -drawHalfH * 0.55f)
                val rBot = localToScreen(rx - curveBulge, -drawHalfH)
                if (rTop.isVisible && rC1.isVisible && rC2.isVisible && rBot.isVisible) {
                    workPath.reset()
                    workPath.moveTo(rTop.screenX, rTop.screenY)
                    workPath.cubicTo(rC1.screenX, rC1.screenY, rC2.screenX, rC2.screenY, rBot.screenX, rBot.screenY)
                    canvas.drawPath(workPath, strokePaint)
                }
            }

            MatrixBracketStyle.DETERMINANT -> {
                val lx = -halfW - bracketOffset
                val rx = halfW + bracketOffset
                val lt = localToScreen(lx, drawHalfH)
                val lb = localToScreen(lx, -drawHalfH)
                val rt = localToScreen(rx, drawHalfH)
                val rb = localToScreen(rx, -drawHalfH)
                if (lt.isVisible && lb.isVisible) canvas.drawLine(lt.screenX, lt.screenY, lb.screenX, lb.screenY, strokePaint)
                if (rt.isVisible && rb.isVisible) canvas.drawLine(rt.screenX, rt.screenY, rb.screenX, rb.screenY, strokePaint)
            }

            MatrixBracketStyle.TABLE -> {
                val p0 = localToScreen(-halfW, drawHalfH)
                val p1 = localToScreen(halfW, drawHalfH)
                val p2 = localToScreen(halfW, -drawHalfH)
                val p3 = localToScreen(-halfW, -drawHalfH)
                if (p0.isVisible && p1.isVisible && p2.isVisible && p3.isVisible) {
                    workPath.reset()
                    workPath.moveTo(p0.screenX, p0.screenY)
                    workPath.lineTo(p1.screenX, p1.screenY)
                    workPath.lineTo(p2.screenX, p2.screenY)
                    workPath.lineTo(p3.screenX, p3.screenY)
                    workPath.close()
                    canvas.drawPath(workPath, strokePaint)
                }

                val thinStroke = (strokeW * 0.6f).coerceAtLeast(1.5f)
                for (r in 1 until rows) {
                    val y = halfH - r * cellH
                    val a = localToScreen(-halfW, y)
                    val b = localToScreen(halfW, y)
                    if (!a.isVisible || !b.isVisible) continue
                    val isHeaderSep = mat.showHeaderRow && r == 1
                    strokePaint.color = withAlpha(frameColor, if (isHeaderSep) alpha * frameP else alpha * 0.35f * frameP)
                    strokePaint.strokeWidth = if (isHeaderSep) strokeW else thinStroke
                    canvas.drawLine(a.screenX, a.screenY, b.screenX, b.screenY, strokePaint)
                }
                strokePaint.color = withAlpha(frameColor, alpha * 0.35f * frameP)
                strokePaint.strokeWidth = thinStroke
                for (c in 1 until cols) {
                    val x = -halfW + c * cellW
                    val a = localToScreen(x, drawHalfH)
                    val b = localToScreen(x, -drawHalfH)
                    if (a.isVisible && b.isVisible) {
                        canvas.drawLine(a.screenX, a.screenY, b.screenX, b.screenY, strokePaint)
                    }
                }
            }
        }

        // 4. Cell Text Layer (with auto-fit against screen cell width)
        val baseFontSize = (mapper.pxAt1080p(mat.fontSizeSp.coerceIn(18f, 80f)) * sizeScale).coerceIn(12f, 140f)
        plainTextPaint.textAlign = Paint.Align.CENTER

        val sampleLeft = localToScreen(-cellW * 0.5f, 0f)
        val sampleRight = localToScreen(cellW * 0.5f, 0f)
        val screenCellW = if (sampleLeft.isVisible && sampleRight.isVisible) {
            hypot((sampleRight.screenX - sampleLeft.screenX).toDouble(), (sampleRight.screenY - sampleLeft.screenY).toDouble()).toFloat()
                .coerceAtLeast(24f)
        } else {
            mapper.worldLengthToPx(cellW) * sizeScale
        }

        for (r in 0 until rows) {
            for (c in 0 until cols) {
                val cp = cellProgress(r, c)
                if (cp <= 0.001f) continue

                val raw = mat.cells.getOrNull(r * cols + c).orEmpty()
                val display = MatrixMath.evaluateCellDisplay(raw, timeSec.toDouble(), params, expressionCache)
                if (display.isEmpty()) continue

                val cx = -halfW + (c + 0.5f) * cellW
                val easeOffsetY = 0.12f * (1f - cp)
                val cy = halfH - (r + 0.5f) * cellH + easeOffsetY
                val pt = localToScreen(cx, cy)
                if (!pt.isVisible) continue

                val useBasisColor = mat.colorBasisColumns &&
                    mat.bracketStyle != MatrixBracketStyle.TABLE &&
                    c in BASIS_COL_COLORS.indices

                plainTextPaint.color = withAlpha(if (useBasisColor) BASIS_COL_COLORS[c] else frameColor, alpha * cp)
                plainTextPaint.isFakeBoldText = mat.bracketStyle == MatrixBracketStyle.TABLE && mat.showHeaderRow && r == 0

                plainTextPaint.textSize = baseFontSize
                val measured = plainTextPaint.measureText(display)
                val maxAllowedW = screenCellW * 0.88f
                if (measured > maxAllowedW && measured > 0f) {
                    plainTextPaint.textSize = (baseFontSize * (maxAllowedW / measured)).coerceAtLeast(11f)
                }

                val fm = plainTextPaint.fontMetrics
                canvas.drawText(display, pt.screenX, pt.screenY - (fm.ascent + fm.descent) * 0.5f, plainTextPaint)
            }
        }
        plainTextPaint.isFakeBoldText = false
    }

    // -------------------------------------------------------------------------
    // Helpers
    // -------------------------------------------------------------------------
    private fun projectWorldPoint(
        mapper: WorldCoordinateMapper,
        lx: Float,
        ly: Float,
        lz: Float,
        transform: EvaluatedTransform,
        effectiveScale: Float,
        clipZ: Float
    ): ProjectedPoint {
        if (!mapper.is3DMode) {
            return ProjectedPoint(
                screenX = mapper.worldToScreenX(lx),
                screenY = mapper.worldToScreenY(ly),
                depth = 0f,
                scaleFactor = 1f,
                isVisible = true
            )
        }
        val rad = -Math.toRadians(transform.rotationDeg.toDouble())
        val cosA = cos(rad).toFloat()
        val sinA = sin(rad).toFloat()
        val wx = transform.x + effectiveScale * (lx * cosA - ly * sinA)
        val wy = transform.y + effectiveScale * (lx * sinA + ly * cosA)
        val wz = clipZ + effectiveScale * lz
        return mapper.project3D(wx, wy, wz)
    }

    private fun projectTransformedWorldPoint(
        mapper: WorldCoordinateMapper,
        wx: Float,
        wy: Float,
        wz: Float,
        iHatX: Float,
        iHatY: Float,
        jHatX: Float,
        jHatY: Float,
        transformP: Float,
        transform: EvaluatedTransform,
        effectiveScale: Float,
        clipZ: Float,
        outScreen: FloatArray
    ) {
        if (!mapper.is3DMode) {
            mapper.worldToScreenTransformed(wx, wy, iHatX, iHatY, jHatX, jHatY, transformP, outScreen)
            return
        }
        mapper.transformWorldPoint(wx, wy, iHatX, iHatY, jHatX, jHatY, transformP, outScreen)
        val pt = projectWorldPoint(mapper, outScreen[0], outScreen[1], wz, transform, effectiveScale, clipZ)
        if (pt.isVisible) {
            outScreen[0] = pt.screenX
            outScreen[1] = pt.screenY
        } else {
            outScreen[0] = Float.NaN
            outScreen[1] = Float.NaN
        }
    }
    private fun resolveExpr(
        expr: String,
        fallback: Float,
        timeSec: Float,
        params: Map<String, Double>
    ): Float {
        if (expr.isBlank()) return fallback
        return expressionCache.evaluate(expr, x = 0.0, t = timeSec.toDouble(), params = params)
            ?.toFloat() ?: fallback
    }

    private fun drawPointDot(
        canvas: Canvas,
        cx: Float,
        cy: Float,
        radius: Float,
        fillColor: Int,
        alpha: Float
    ) {
        fillPaint.color = fillColor
        canvas.drawCircle(cx, cy, radius, fillPaint)
        strokePaint.color = withAlpha(Color.WHITE, alpha)
        strokePaint.strokeWidth = radius * 0.28f
        canvas.drawCircle(cx, cy, radius, strokePaint)
    }

    private fun drawReadoutPill(
        canvas: Canvas,
        mapper: WorldCoordinateMapper,
        text: String,
        cx: Float,
        cy: Float,
        borderColor: Int,
        alpha: Float
    ) {
        labelTextPaint.textSize = mapper.pxAt1080p(28f)
        labelTextPaint.color = withAlpha(Color.WHITE, alpha)

        val textW = labelTextPaint.measureText(text)
        val fm = labelTextPaint.fontMetrics
        val textH = fm.descent - fm.ascent
        val padX = mapper.pxAt1080p(16f)
        val padY = mapper.pxAt1080p(9f)

        dstRect.set(
            cx - textW * 0.5f - padX,
            cy - textH * 0.5f - padY,
            cx + textW * 0.5f + padX,
            cy + textH * 0.5f + padY
        )
        val corner = mapper.pxAt1080p(12f)

        fillPaint.color = withAlpha(0xDD111622.toInt(), alpha)
        canvas.drawRoundRect(dstRect, corner, corner, fillPaint)

        strokePaint.color = withAlpha(borderColor, alpha * 0.85f)
        strokePaint.strokeWidth = mapper.pxAt1080p(2f)
        canvas.drawRoundRect(dstRect, corner, corner, strokePaint)

        val baseline = cy - (fm.ascent + fm.descent) * 0.5f
        canvas.drawText(text, cx, baseline, labelTextPaint)
    }

    private fun lerpArgb(c0: Int, c1: Int, t: Float): Int {
        val p = t.coerceIn(0f, 1f)
        val r = (Color.red(c0) + (Color.red(c1) - Color.red(c0)) * p).roundToInt()
        val g = (Color.green(c0) + (Color.green(c1) - Color.green(c0)) * p).roundToInt()
        val b = (Color.blue(c0) + (Color.blue(c1) - Color.blue(c0)) * p).roundToInt()
        return Color.argb(255, r, g, b)
    }

    private fun extractPathProgress(source: Path, progress: Float, outPath: Path) {
        outPath.reset()
        val p = progress.coerceIn(0f, 1f)
        if (p <= 0f) return

        pathMeasure.setPath(source, false)
        var totalLength = 0f
        do {
            totalLength += pathMeasure.length
        } while (pathMeasure.nextContour())

        if (totalLength <= 0f) return
        var remaining = totalLength * p

        pathMeasure.setPath(source, false)
        do {
            val contourLen = pathMeasure.length
            if (remaining <= 0f) break
            val segLen = remaining.coerceAtMost(contourLen)
            pathMeasure.getSegment(0f, segLen, outPath, true)
            remaining -= contourLen
        } while (pathMeasure.nextContour())
    }

    private fun drawArrowHead(
        canvas: Canvas,
        fromX: Float,
        fromY: Float,
        tipX: Float,
        tipY: Float,
        headSize: Float
    ) {
        val angle = atan2((tipY - fromY).toDouble(), (tipX - fromX).toDouble())
        val wingAngle = Math.toRadians(24.0)

        val x1 = tipX - (headSize * cos(angle - wingAngle)).toFloat()
        val y1 = tipY - (headSize * sin(angle - wingAngle)).toFloat()
        val x2 = tipX - (headSize * cos(angle + wingAngle)).toFloat()
        val y2 = tipY - (headSize * sin(angle + wingAngle)).toFloat()

        arrowPath.reset()
        arrowPath.moveTo(tipX, tipY)
        arrowPath.lineTo(x1, y1)
        arrowPath.lineTo(x2, y2)
        arrowPath.close()
        canvas.drawPath(arrowPath, fillPaint)
    }

    // -------------------------------------------------------------------------
    // FreehandDrawing ("Sketch / Chalk") & Solid3D ("3D Shape")
    // -------------------------------------------------------------------------
    private fun drawFreehandDrawing(
        canvas: Canvas,
        clip: MathClip,
        drawing: MathObject.FreehandDrawing,
        worldTransform: EvaluatedTransform,
        worldScale: Float,
        inP: Float,
        isDrawOn: Boolean,
        clipAlpha: Int,
        mapper: WorldCoordinateMapper,
        draftStroke: InkStroke?
    ) {
        if (clipAlpha <= 0) return

        val sizeScale = if (mapper.is3DMode) worldScale.coerceIn(0.3f, 4f) else 1f
        val baseStrokeW = mapper.pxAt1080p(clip.strokeWidthPx.takeIf { it > 0f } ?: 5f) * sizeScale
        val lengths = InkStrokeMath.computeStrokeLengths(drawing.strokes)
        val totalLen = lengths.sum().coerceAtLeast(0.01f)
        var cumBefore = 0f

        for (i in drawing.strokes.indices) {
            val stroke = drawing.strokes[i]
            val lenI = lengths[i]
            val strokeP = when {
                !isDrawOn -> 1f
                drawing.sequentialReplay -> (((inP * totalLen) - cumBefore) / lenI).coerceIn(0f, 1f)
                else -> inP.coerceIn(0f, 1f)
            }
            cumBefore += lenI
            if (strokeP <= 0.001f) continue

            renderSingleInkStroke(
                canvas = canvas,
                clip = clip,
                stroke = stroke,
                strokeLen = lenI,
                strokeP = strokeP,
                baseWidth = baseStrokeW,
                clipAlpha = clipAlpha,
                mapper = mapper,
                worldTransform = worldTransform,
                worldScale = worldScale
            )
        }

        if (draftStroke != null && draftStroke.points.size >= 2) {
            val draftLen = InkStrokeMath.computeStrokeLengths(listOf(draftStroke))[0]
            renderSingleInkStroke(
                canvas = canvas,
                clip = clip,
                stroke = draftStroke,
                strokeLen = draftLen,
                strokeP = 1f,
                baseWidth = baseStrokeW,
                clipAlpha = clipAlpha,
                mapper = mapper,
                worldTransform = worldTransform,
                worldScale = worldScale
            )
        }
    }

    private fun renderSingleInkStroke(
        canvas: Canvas,
        clip: MathClip,
        stroke: InkStroke,
        strokeLen: Float,
        strokeP: Float,
        baseWidth: Float,
        clipAlpha: Int,
        mapper: WorldCoordinateMapper,
        worldTransform: EvaluatedTransform,
        worldScale: Float
    ) {
        val pts = stroke.points
        val count = pts.size / 2
        if (count == 0) return

        val widthPx = (baseWidth * stroke.widthScale.coerceIn(0.4f, 4.0f)).coerceAtLeast(1.5f)
        val colorInt = stroke.colorHex.toInt()
        val alphaFactor = clipAlpha / 255f

        if (count == 1) {
            val p0 = projectWorldPoint(mapper, pts[0], pts[1], 0f, worldTransform, worldScale, clip.z)
            if (!p0.isVisible) return
            fillPaint.color = colorInt
            fillPaint.alpha = clipAlpha
            canvas.drawCircle(p0.screenX, p0.screenY, widthPx * 0.55f, fillPaint)
            return
        }

        ensureInkCapacity(count + 1)
        val targetLen = strokeLen * strokeP.coerceIn(0f, 1f)
        var screenCount = 0

        val startPt = projectWorldPoint(mapper, pts[0], pts[1], 0f, worldTransform, worldScale, clip.z)
        if (startPt.isVisible) {
            inkScreenX[screenCount] = startPt.screenX
            inkScreenY[screenCount] = startPt.screenY
            screenCount++
        }

        var walked = 0f
        for (i in 0 until count - 1) {
            val x0 = pts[i * 2]
            val y0 = pts[i * 2 + 1]
            val x1 = pts[(i + 1) * 2]
            val y1 = pts[(i + 1) * 2 + 1]
            val segLen = hypot(x1 - x0, y1 - y0)

            if (walked + segLen <= targetLen || strokeP >= 0.999f) {
                val p = projectWorldPoint(mapper, x1, y1, 0f, worldTransform, worldScale, clip.z)
                if (p.isVisible) {
                    inkScreenX[screenCount] = p.screenX
                    inkScreenY[screenCount] = p.screenY
                    screenCount++
                }
                walked += segLen
            } else {
                val frac = if (segLen > 1e-5f) ((targetLen - walked) / segLen).coerceIn(0f, 1f) else 0f
                val px = x0 + (x1 - x0) * frac
                val py = y0 + (y1 - y0) * frac
                val p = projectWorldPoint(mapper, px, py, 0f, worldTransform, worldScale, clip.z)
                if (p.isVisible) {
                    inkScreenX[screenCount] = p.screenX
                    inkScreenY[screenCount] = p.screenY
                    screenCount++
                }
                break
            }
        }

        if (screenCount < 2) return

        workPath.reset()
        workPath.moveTo(inkScreenX[0], inkScreenY[0])
        if (screenCount == 2) {
            workPath.lineTo(inkScreenX[1], inkScreenY[1])
        } else {
            for (i in 1 until screenCount - 1) {
                val cx = inkScreenX[i]
                val cy = inkScreenY[i]
                val nx = inkScreenX[i + 1]
                val ny = inkScreenY[i + 1]
                workPath.quadTo(cx, cy, (cx + nx) * 0.5f, (cy + ny) * 0.5f)
            }
            workPath.lineTo(inkScreenX[screenCount - 1], inkScreenY[screenCount - 1])
        }

        dashedPaint.pathEffect = null
        dashedPaint.color = colorInt
        dashedPaint.strokeJoin = Paint.Join.ROUND

        when (stroke.brushStyle) {
            InkBrushStyle.SMOOTH_INK -> {
                dashedPaint.strokeCap = Paint.Cap.ROUND
                dashedPaint.strokeWidth = widthPx
                dashedPaint.alpha = clipAlpha
                canvas.drawPath(workPath, dashedPaint)
            }
            InkBrushStyle.CHALK -> {
                dashedPaint.strokeCap = Paint.Cap.ROUND
                dashedPaint.strokeWidth = widthPx * 1.55f
                dashedPaint.alpha = (255 * 0.28f * alphaFactor).roundToInt().coerceIn(0, 255)
                canvas.drawPath(workPath, dashedPaint)

                dashedPaint.strokeWidth = widthPx * 0.95f
                dashedPaint.alpha = (255 * 0.92f * alphaFactor).roundToInt().coerceIn(0, 255)
                canvas.drawPath(workPath, dashedPaint)

                dashedPaint.strokeWidth = widthPx * 0.85f
                dashedPaint.alpha = (255 * 0.45f * alphaFactor).roundToInt().coerceIn(0, 255)
                dashedPaint.pathEffect = CHALK_DASH_EFFECT
                canvas.drawPath(workPath, dashedPaint)
                dashedPaint.pathEffect = null
            }
            InkBrushStyle.HIGHLIGHTER -> {
                dashedPaint.strokeCap = Paint.Cap.SQUARE
                dashedPaint.strokeWidth = widthPx * 3.2f
                dashedPaint.alpha = (255 * 0.36f * alphaFactor).roundToInt().coerceIn(0, 255)
                canvas.drawPath(workPath, dashedPaint)
            }
        }

        if (stroke.hasArrowHead && strokeP >= 0.92f && screenCount >= 2) {
            val tipX = inkScreenX[screenCount - 1]
            val tipY = inkScreenY[screenCount - 1]
            var tailX = inkScreenX[screenCount - 2]
            var tailY = inkScreenY[screenCount - 2]
            val minTailDist = mapper.pxAt1080p(8f).coerceAtLeast(4f)
            for (k in screenCount - 2 downTo 0) {
                if (hypot(tipX - inkScreenX[k], tipY - inkScreenY[k]) >= minTailDist) {
                    tailX = inkScreenX[k]
                    tailY = inkScreenY[k]
                    break
                }
            }
            val angle = atan2((tipY - tailY).toDouble(), (tipX - tailX).toDouble()).toFloat()
            val wingLen = (widthPx * 3.6f).coerceIn(
                mapper.pxAt1080p(14f).coerceAtLeast(8f),
                mapper.pxAt1080p(34f).coerceAtLeast(18f)
            )
            val spread = 0.52f

            arrowPath.reset()
            arrowPath.moveTo(tipX - wingLen * cos(angle - spread), tipY - wingLen * sin(angle - spread))
            arrowPath.lineTo(tipX, tipY)
            arrowPath.lineTo(tipX - wingLen * cos(angle + spread), tipY - wingLen * sin(angle + spread))

            dashedPaint.pathEffect = null
            dashedPaint.strokeCap = Paint.Cap.ROUND
            dashedPaint.strokeWidth = widthPx
            dashedPaint.alpha = clipAlpha
            canvas.drawPath(arrowPath, dashedPaint)
        }
    }

    private fun drawSolid3D(
        canvas: Canvas,
        clip: MathClip,
        solid: MathObject.Solid3D,
        worldTransform: EvaluatedTransform,
        worldScale: Float,
        clipLocalTimeSec: Float,
        inP: Float,
        isDrawOn: Boolean,
        clipAlpha: Int,
        mapper: WorldCoordinateMapper
    ) {
        if (inP <= 0.001f || clipAlpha <= 0) return

        val mesh = Solid3DMeshGenerator.getMesh(
            type = solid.solidType,
            radius = solid.radius,
            height = solid.height,
            secondaryParam = solid.secondaryParam,
            segments = solid.segments
        )
        val vertCount = mesh.vertices.size
        if (vertCount == 0 || mesh.faces.isEmpty()) return
        ensureSolidCapacity(vertCount)

        val rx = Math.toRadians(solid.rotXDeg.toDouble())
        val ry = Math.toRadians(solid.rotYDeg.toDouble())
        val rzDeg = solid.rotZDeg + solid.autoSpinSpeedDeg * clipLocalTimeSec
        val rz = Math.toRadians(rzDeg.toDouble())

        val cosX = cos(rx).toFloat(); val sinX = sin(rx).toFloat()
        val cosY = cos(ry).toFloat(); val sinY = sin(ry).toFloat()
        val cosZ = cos(rz).toFloat(); val sinZ = sin(rz).toFloat()

        for (i in 0 until vertCount) {
            val v = mesh.vertices[i]
            val y1 = v.y * cosX - v.z * sinX
            val z1 = v.y * sinX + v.z * cosX
            val x2 = v.x * cosY + z1 * sinY
            val z2 = -v.x * sinY + z1 * cosY
            val x3 = x2 * cosZ - y1 * sinZ
            val y3 = x2 * sinZ + y1 * cosZ

            solidWorldX[i] = x3
            solidWorldY[i] = y3
            solidWorldZ[i] = z2

            val p = projectWorldPoint(mapper, x3, y3, z2, worldTransform, worldScale, clip.z)
            solidProjX[i] = p.screenX
            solidProjY[i] = p.screenY
            solidProjDepth[i] = if (mapper.is3DMode) p.depth else -z2
            solidProjVis[i] = p.isVisible
        }

        solidVisibleFaces.clear()
        for (face in mesh.faces) {
            if (face.size < 3) continue
            var allVis = true
            var depthSum = 0f
            for (idx in face) {
                if (!solidProjVis[idx]) {
                    allVis = false
                    break
                }
                depthSum += solidProjDepth[idx]
            }
            if (!allVis) continue

            val shade = if (solid.enableLighting) {
                val i0 = face[0]; val i1 = face[1]; val i2 = face[2]
                val ux = solidWorldX[i1] - solidWorldX[i0]
                val uy = solidWorldY[i1] - solidWorldY[i0]
                val uz = solidWorldZ[i1] - solidWorldZ[i0]
                val vx = solidWorldX[i2] - solidWorldX[i0]
                val vy = solidWorldY[i2] - solidWorldY[i0]
                val vz = solidWorldZ[i2] - solidWorldZ[i0]
                val nx = uy * vz - uz * vy
                val ny = uz * vx - ux * vz
                val nz = ux * vy - uy * vx
                val nLen = sqrt(nx * nx + ny * ny + nz * nz)
                if (nLen > 1e-5f) {
                    val dot = abs((nx * SOLID_LIGHT_X + ny * SOLID_LIGHT_Y + nz * SOLID_LIGHT_Z) / nLen)
                    0.36f + 0.64f * dot
                } else {
                    0.75f
                }
            } else {
                1.0f
            }

            solidVisibleFaces.add(RenderFace3D(face, depthSum / face.size, shade))
        }

        if (solidVisibleFaces.isEmpty()) return
        solidVisibleFaces.sortByDescending { it.avgDepth }

        val faceCountToDraw = if (isDrawOn) {
            val wireP = (inP / 0.55f).coerceIn(0f, 1f)
            (solidVisibleFaces.size * wireP).toInt().coerceIn(0, solidVisibleFaces.size)
        } else {
            solidVisibleFaces.size
        }
        val fillRevealFactor = if (isDrawOn) {
            ((inP - 0.45f) / 0.55f).coerceIn(0f, 1f)
        } else {
            1f
        }

        val baseColor = clip.color
        val baseR = Color.red(baseColor)
        val baseG = Color.green(baseColor)
        val baseB = Color.blue(baseColor)

        val alphaFrac = clipAlpha / 255f
        val effectiveFillAlpha = (solid.fillAlpha.coerceIn(0f, 1f) * fillRevealFactor * alphaFrac * 255f)
            .roundToInt().coerceIn(0, 255)
        val effectiveWireAlpha = ((if (solid.fillAlpha <= 0.05f) 1.0f else 0.55f) * alphaFrac * 255f)
            .roundToInt().coerceIn(0, 255)

        val sizeScale = if (mapper.is3DMode) worldScale.coerceIn(0.3f, 4f) else 1f
        strokePaint.color = solid.wireframeColorHex.toInt()
        strokePaint.alpha = effectiveWireAlpha
        strokePaint.strokeWidth = mapper.pxAt1080p((clip.strokeWidthPx.takeIf { it > 0f } ?: 2.4f).coerceIn(1.2f, 5f)) * sizeScale
        strokePaint.strokeJoin = Paint.Join.ROUND
        strokePaint.strokeCap = Paint.Cap.ROUND

        for (i in 0 until faceCountToDraw) {
            val rf = solidVisibleFaces[i]
            val idxs = rf.indices
            workPath.reset()
            workPath.moveTo(solidProjX[idxs[0]], solidProjY[idxs[0]])
            for (k in 1 until idxs.size) {
                workPath.lineTo(solidProjX[idxs[k]], solidProjY[idxs[k]])
            }
            workPath.close()

            if (effectiveFillAlpha > 2) {
                val r = (baseR * rf.shade).roundToInt().coerceIn(0, 255)
                val g = (baseG * rf.shade).roundToInt().coerceIn(0, 255)
                val b = (baseB * rf.shade).roundToInt().coerceIn(0, 255)
                fillPaint.color = Color.argb(effectiveFillAlpha, r, g, b)
                canvas.drawPath(workPath, fillPaint)
            }

            if (solid.showWireframe || (isDrawOn && fillRevealFactor < 0.99f)) {
                canvas.drawPath(workPath, strokePaint)
            }
        }
    }

    private fun withAlpha(color: Int, alphaFraction: Float): Int {
        val baseAlpha = Color.alpha(color)
        val outAlpha = (baseAlpha * alphaFraction.coerceIn(0f, 1f)).roundToInt().coerceIn(0, 255)
        return (color and 0x00FFFFFF) or (outAlpha shl 24)
    }

    companion object {
        private const val SUB_GRID_COLOR = 0xFF1F242B.toInt()
        private const val MAIN_GRID_COLOR = 0xFF236B8E.toInt()
        private const val AXIS_COLOR = 0xFFFFFFFF.toInt()
        private val IDENTITY_TRANSFORM = EvaluatedTransform(0f, 0f, 1f, 0f)
        private val WORD_TOKEN_REGEX = Regex("\\S+|\\s+")
        private val CHALK_DASH_EFFECT = DashPathEffect(floatArrayOf(6f, 4f, 2f, 3f), 0f)
        private val SOLID_LIGHT_X: Float
        private val SOLID_LIGHT_Y: Float
        private val SOLID_LIGHT_Z: Float
        init {
            val lx = 0.45f; val ly = -0.55f; val lz = 0.72f
            val len = sqrt(lx * lx + ly * ly + lz * lz)
            SOLID_LIGHT_X = lx / len
            SOLID_LIGHT_Y = ly / len
            SOLID_LIGHT_Z = lz / len
        }
        private val DEFAULT_SLICE_COLORS = intArrayOf(
            MathPalette.BLUE_INT,
            MathPalette.YELLOW_INT,
            MathPalette.GREEN_INT,
            MathPalette.RED_INT,
            MathPalette.PURPLE_INT,
            MathPalette.TEAL_INT
        )
        private val BASIS_COL_COLORS = intArrayOf(
            MathPalette.GREEN_INT,
            MathPalette.RED_INT,
            MathPalette.BLUE_INT
        )
    }
}
