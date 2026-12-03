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
import com.bkm.mathanimation.model.DerivativeMode
import com.bkm.mathanimation.model.IntegralStyle
import com.bkm.mathanimation.model.MathClip
import com.bkm.mathanimation.model.MathObject
import com.bkm.mathanimation.model.MathProject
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
import kotlin.math.roundToInt
import kotlin.math.sin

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

    fun release() {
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
        surface3DDetailCap: Int? = null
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

        // 2. Filter active clips and render in layer/depth order
        val activeClips = project.clips
            .filter { timeSec >= it.startTimeSec && timeSec <= it.startTimeSec + it.durationSec }
            .let { list ->
                if (!project.is3DMode) list
                else list.sortedWith(
                    compareBy<MathClip> { if (it.mathObject is MathObject.CoordinateGrid) 0 else 1 }
                        .thenByDescending { clip ->
                            val localT = (timeSec - clip.startTimeSec).coerceAtLeast(0f)
                            val tr = KeyframeEvaluator.evaluateClipTransform(clip, localT)
                            mapper.project3D(tr.x, tr.y, clip.z).depth
                        }
                )
            }

        for (clip in activeClips) {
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
            val transform = KeyframeEvaluator.evaluateClipTransform(clip, clipTimeSec)
            val effectiveScale = transform.scale * popInScale * popOutScale

            val saveCount = canvas.save()
            if (!mapper.is3DMode) {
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
                when (val obj = clip.mathObject) {
                    is MathObject.CoordinateGrid -> renderCoordinateGrid(
                        canvas, mapper, obj, clip, inP, alpha, timeSec, params, worldTransform, worldScale
                    )
                    is MathObject.FunctionGraph -> renderFunctionGraph(
                        canvas, mapper, obj, clip, inP, alpha, clipTimeSec, params, worldTransform, worldScale
                    )
                    is MathObject.MathVector -> renderMathVector(
                        canvas, mapper, obj, clip, inP, alpha, timeSec, params, worldTransform, worldScale
                    )
                    is MathObject.LatexEquation -> renderLatexEquation(
                        canvas, mapper, obj, clip, clipTimeSec, inP, alpha, params, worldTransform, worldScale
                    )
                    is MathObject.PlainText -> renderPlainText(
                        canvas, mapper, obj, clip, clipTimeSec, inP, alpha, params, worldTransform, worldScale
                    )
                    is MathObject.GeometricShape -> renderGeometricShape(
                        canvas, mapper, obj, clip, clipTimeSec, inP, alpha, timeSec, params, worldTransform, worldScale
                    )
                    is MathObject.TangentSecantLine -> renderTangentSecantLine(
                        canvas, mapper, project, obj, clip, inP, alpha, timeSec, params, worldTransform, worldScale
                    )
                    is MathObject.RiemannIntegral -> renderRiemannIntegral(
                        canvas, mapper, project, obj, clip, inP, alpha, timeSec, params, worldTransform, worldScale
                    )
                    is MathObject.Surface3D -> renderSurface3D(
                        canvas, mapper, obj, clip, inP, alpha, timeSec, params, transform, effectiveScale, surface3DDetailCap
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
        private val DEFAULT_SLICE_COLORS = intArrayOf(
            MathPalette.BLUE_INT,
            MathPalette.YELLOW_INT,
            MathPalette.GREEN_INT,
            MathPalette.RED_INT,
            MathPalette.PURPLE_INT,
            MathPalette.TEAL_INT
        )
    }
}
