package com.bkm.mathanimation.engine

import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import com.bkm.mathanimation.model.DerivativeMode
import com.bkm.mathanimation.model.MathClip
import com.bkm.mathanimation.model.MathObject
import com.bkm.mathanimation.model.MathProject
import com.bkm.mathanimation.model.ShapeCutMode
import com.bkm.mathanimation.model.ShapeMorphStage
import com.bkm.mathanimation.model.ShapeType
import com.bkm.mathanimation.model.TextFontStyle
import com.bkm.mathanimation.model.applyEasing
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

data class ScreenPoint(val x: Float, val y: Float)

data class ClipOverlayGeometry(
    val clipId: String,
    val unrotatedRect: RectF,
    val pivotX: Float,
    val pivotY: Float,
    val rotationDeg: Float,
    val transform: EvaluatedTransform,
    val localCenterWorldX: Float,
    val localCenterWorldY: Float,
    val topLeft: ScreenPoint,
    val topRight: ScreenPoint,
    val bottomRight: ScreenPoint,
    val bottomLeft: ScreenPoint,
    val boxCenter: ScreenPoint,
    val topCenterEdge: ScreenPoint,
    val rotationHandle: ScreenPoint,
    val vectorStart: ScreenPoint? = null,
    val vectorEnd: ScreenPoint? = null,
    val isFormulaLinkedVector: Boolean = false
)

object CanvasHitTester {

    private val plainTextPaint: Paint by lazy { Paint(Paint.ANTI_ALIAS_FLAG) }
    private val plainTextTypefaces: Array<Typeface> by lazy {
        Array(12) { idx ->
            val base = when (idx / 4) {
                0 -> Typeface.SANS_SERIF
                1 -> Typeface.SERIF
                else -> Typeface.MONOSPACE
            }
            Typeface.create(base, idx % 4)
        }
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

    fun computeClipScreenRect(
        clip: MathClip,
        mapper: WorldCoordinateMapper,
        timeSec: Float,
        latexBitmapCache: LatexBitmapCache
    ): RectF {
        return computeClipScreenRect(
            clip = clip,
            mapper = mapper,
            timeSec = timeSec,
            latexBitmapCache = latexBitmapCache,
            project = null,
            expressionCache = null,
            params = emptyMap(),
            minTouchPadPx = 48f
        )
    }

    fun computeClipScreenRect(
        clip: MathClip,
        mapper: WorldCoordinateMapper,
        timeSec: Float,
        latexBitmapCache: LatexBitmapCache,
        project: MathProject?,
        expressionCache: ExpressionCache?,
        params: Map<String, Double>,
        minTouchPadPx: Float = 48f
    ): RectF {
        val clipLocalTime = (timeSec - clip.startTimeSec).coerceAtLeast(0f)
        val transform = KeyframeEvaluator.evaluateClipTransform(clip, clipLocalTime)

        if (mapper.is3DMode) {
            return computeClipScreenRect3D(
                clip = clip,
                mapper = mapper,
                timeSec = timeSec,
                clipLocalTime = clipLocalTime,
                transform = transform,
                latexBitmapCache = latexBitmapCache,
                project = project,
                expressionCache = expressionCache,
                params = params,
                minTouchPadPx = minTouchPadPx
            )
        }

        val raw = computeRawLocalRect(
            clip = clip,
            mapper = mapper,
            timeSec = timeSec,
            clipLocalTime = clipLocalTime,
            latexBitmapCache = latexBitmapCache,
            project = project,
            expressionCache = expressionCache,
            params = params,
            minVectorTouchPadPx = minTouchPadPx
        )

        val ox = mapper.worldToScreenX(0f)
        val oy = mapper.worldToScreenY(0f)
        val pivotX = mapper.worldToScreenX(transform.x)
        val pivotY = mapper.worldToScreenY(transform.y)
        val scale = transform.scale.coerceAtLeast(0.05f)

        val left = pivotX + (raw.left - ox) * scale
        val top = pivotY + (raw.top - oy) * scale
        val right = pivotX + (raw.right - ox) * scale
        val bottom = pivotY + (raw.bottom - oy) * scale

        return RectF(
            min(left, right),
            min(top, bottom),
            max(left, right),
            max(top, bottom)
        )
    }

    fun computeClipOverlayGeometry(
        clip: MathClip,
        mapper: WorldCoordinateMapper,
        timeSec: Float,
        latexBitmapCache: LatexBitmapCache,
        project: MathProject,
        expressionCache: ExpressionCache,
        params: Map<String, Double>,
        minVectorTouchPadPx: Float,
        rotationHandleOffsetPx: Float
    ): ClipOverlayGeometry {
        val clipLocalTime = (timeSec - clip.startTimeSec).coerceAtLeast(0f)
        val transform = KeyframeEvaluator.evaluateClipTransform(clip, clipLocalTime)
        val rect = computeClipScreenRect(
            clip = clip,
            mapper = mapper,
            timeSec = timeSec,
            latexBitmapCache = latexBitmapCache,
            project = project,
            expressionCache = expressionCache,
            params = params,
            minTouchPadPx = minVectorTouchPadPx
        )

        if (mapper.is3DMode) {
            val pivotX = rect.centerX()
            val pivotY = rect.centerY()
            val (localCx, localCy) = computeLocalCenterWorld3D(clip, timeSec, expressionCache, params)

            var vecStart: ScreenPoint? = null
            var vecEnd: ScreenPoint? = null
            var isFormulaLinked = false
            val obj = clip.mathObject
            if (obj is MathObject.MathVector) {
                isFormulaLinked = obj.startXExpr.isNotBlank() ||
                    obj.startYExpr.isNotBlank() ||
                    obj.startZExpr.isNotBlank() ||
                    obj.endXExpr.isNotBlank() ||
                    obj.endYExpr.isNotBlank() ||
                    obj.endZExpr.isNotBlank()
                val sx = resolveExpr(expressionCache, obj.startXExpr, obj.startX, timeSec, params)
                val sy = resolveExpr(expressionCache, obj.startYExpr, obj.startY, timeSec, params)
                val sz = resolveExpr(expressionCache, obj.startZExpr, obj.startZ, timeSec, params)
                val ex = resolveExpr(expressionCache, obj.endXExpr, obj.endX, timeSec, params)
                val ey = resolveExpr(expressionCache, obj.endYExpr, obj.endY, timeSec, params)
                val ez = resolveExpr(expressionCache, obj.endZExpr, obj.endZ, timeSec, params)
                val p0 = projectClipPoint3D(mapper, sx, sy, sz, transform, clip.z)
                val p1 = projectClipPoint3D(mapper, ex, ey, ez, transform, clip.z)
                if (p0.isVisible) vecStart = ScreenPoint(p0.screenX, p0.screenY)
                if (p1.isVisible) vecEnd = ScreenPoint(p1.screenX, p1.screenY)
            }

            return ClipOverlayGeometry(
                clipId = clip.id,
                unrotatedRect = rect,
                pivotX = pivotX,
                pivotY = pivotY,
                rotationDeg = 0f,
                transform = transform,
                localCenterWorldX = localCx,
                localCenterWorldY = localCy,
                topLeft = ScreenPoint(rect.left, rect.top),
                topRight = ScreenPoint(rect.right, rect.top),
                bottomRight = ScreenPoint(rect.right, rect.bottom),
                bottomLeft = ScreenPoint(rect.left, rect.bottom),
                boxCenter = ScreenPoint(pivotX, pivotY),
                topCenterEdge = ScreenPoint(rect.centerX(), rect.top),
                rotationHandle = ScreenPoint(rect.centerX(), rect.top - rotationHandleOffsetPx),
                vectorStart = vecStart,
                vectorEnd = vecEnd,
                isFormulaLinkedVector = isFormulaLinked
            )
        }

        val ox = mapper.worldToScreenX(0f)
        val oy = mapper.worldToScreenY(0f)
        val pivotX = mapper.worldToScreenX(transform.x)
        val pivotY = mapper.worldToScreenY(transform.y)
        val scale = transform.scale.coerceAtLeast(0.05f)
        val rot = transform.rotationDeg

        val rawCx = ox + (rect.centerX() - pivotX) / scale
        val rawCy = oy + (rect.centerY() - pivotY) / scale
        val localCenterWorldX = mapper.screenToWorldX(rawCx)
        val localCenterWorldY = mapper.screenToWorldY(rawCy)

        val tl = rotateScreenPoint(rect.left, rect.top, pivotX, pivotY, rot)
        val tr = rotateScreenPoint(rect.right, rect.top, pivotX, pivotY, rot)
        val br = rotateScreenPoint(rect.right, rect.bottom, pivotX, pivotY, rot)
        val bl = rotateScreenPoint(rect.left, rect.bottom, pivotX, pivotY, rot)
        val boxCenter = rotateScreenPoint(rect.centerX(), rect.centerY(), pivotX, pivotY, rot)
        val topCenter = rotateScreenPoint(rect.centerX(), rect.top, pivotX, pivotY, rot)
        val rotHandle = rotateScreenPoint(
            rect.centerX(),
            rect.top - rotationHandleOffsetPx,
            pivotX,
            pivotY,
            rot
        )

        var vecStart: ScreenPoint? = null
        var vecEnd: ScreenPoint? = null
        var isFormulaLinked = false
        val obj = clip.mathObject
        if (obj is MathObject.MathVector) {
            isFormulaLinked = obj.startXExpr.isNotBlank() ||
                obj.startYExpr.isNotBlank() ||
                obj.endXExpr.isNotBlank() ||
                obj.endYExpr.isNotBlank()
            val sx = resolveExpr(expressionCache, obj.startXExpr, obj.startX, timeSec, params)
            val sy = resolveExpr(expressionCache, obj.startYExpr, obj.startY, timeSec, params)
            val ex = resolveExpr(expressionCache, obj.endXExpr, obj.endX, timeSec, params)
            val ey = resolveExpr(expressionCache, obj.endYExpr, obj.endY, timeSec, params)

            val rawSx = mapper.worldToScreenX(sx)
            val rawSy = mapper.worldToScreenY(sy)
            val rawEx = mapper.worldToScreenX(ex)
            val rawEy = mapper.worldToScreenY(ey)

            val uSx = pivotX + (rawSx - ox) * scale
            val uSy = pivotY + (rawSy - oy) * scale
            val uEx = pivotX + (rawEx - ox) * scale
            val uEy = pivotY + (rawEy - oy) * scale

            vecStart = rotateScreenPoint(uSx, uSy, pivotX, pivotY, rot)
            vecEnd = rotateScreenPoint(uEx, uEy, pivotX, pivotY, rot)
        }

        return ClipOverlayGeometry(
            clipId = clip.id,
            unrotatedRect = rect,
            pivotX = pivotX,
            pivotY = pivotY,
            rotationDeg = rot,
            transform = transform,
            localCenterWorldX = localCenterWorldX,
            localCenterWorldY = localCenterWorldY,
            topLeft = tl,
            topRight = tr,
            bottomRight = br,
            bottomLeft = bl,
            boxCenter = boxCenter,
            topCenterEdge = topCenter,
            rotationHandle = rotHandle,
            vectorStart = vecStart,
            vectorEnd = vecEnd,
            isFormulaLinkedVector = isFormulaLinked
        )
    }

    fun hitTest(
        tapX: Float,
        tapY: Float,
        project: MathProject,
        timeSec: Float,
        mapper: WorldCoordinateMapper,
        latexBitmapCache: LatexBitmapCache,
        expressionCache: ExpressionCache = ExpressionCache(),
        touchTolerancePx: Float = 32f
    ): String? {
        val params = ParameterEngine.evaluateParameters(project.parameters, timeSec)
        val activeOrdered = project.clips
            .filter { timeSec >= it.startTimeSec && timeSec <= it.startTimeSec + it.durationSec }
            .let { list ->
                if (!mapper.is3DMode) {
                    list.asReversed()
                } else {
                    // Frontmost (smallest depth) first
                    list.sortedBy { clip ->
                        val localT = (timeSec - clip.startTimeSec).coerceAtLeast(0f)
                        val tr = KeyframeEvaluator.evaluateClipTransform(clip, localT)
                        mapper.project3D(tr.x, tr.y, clip.z).depth
                    }
                }
            }

        val ox = mapper.worldToScreenX(0f)
        val oy = mapper.worldToScreenY(0f)

        // Pass 1: Check all non-grid clips in reverse draw order (topmost/frontmost first)
        for (clip in activeOrdered) {
            if (clip.mathObject is MathObject.CoordinateGrid) continue
            if (isClipHit(
                    tapX = tapX,
                    tapY = tapY,
                    clip = clip,
                    project = project,
                    timeSec = timeSec,
                    mapper = mapper,
                    latexBitmapCache = latexBitmapCache,
                    expressionCache = expressionCache,
                    params = params,
                    ox = ox,
                    oy = oy,
                    touchTolerancePx = touchTolerancePx
                )
            ) {
                return clip.id
            }
        }

        // Pass 2: Check CoordinateGrid only near axes or grid origin handle
        for (clip in activeOrdered) {
            if (clip.mathObject !is MathObject.CoordinateGrid) continue
            if (isGridAxisOrHandleHit(
                    tapX = tapX,
                    tapY = tapY,
                    clip = clip,
                    timeSec = timeSec,
                    mapper = mapper,
                    ox = ox,
                    oy = oy,
                    axisTolerancePx = touchTolerancePx
                )
            ) {
                return clip.id
            }
        }

        return null
    }

    fun isTapNearClip(
        tapX: Float,
        tapY: Float,
        clip: MathClip,
        project: MathProject,
        timeSec: Float,
        mapper: WorldCoordinateMapper,
        latexBitmapCache: LatexBitmapCache,
        expressionCache: ExpressionCache,
        params: Map<String, Double>,
        paddingPx: Float
    ): Boolean {
        if (clip.mathObject is MathObject.CoordinateGrid) return true
        val clipLocalTime = (timeSec - clip.startTimeSec).coerceAtLeast(0f)
        val transform = KeyframeEvaluator.evaluateClipTransform(clip, clipLocalTime)
        val rect = computeClipScreenRect(
            clip = clip,
            mapper = mapper,
            timeSec = timeSec,
            latexBitmapCache = latexBitmapCache,
            project = project,
            expressionCache = expressionCache,
            params = params,
            minTouchPadPx = paddingPx
        )
        if (mapper.is3DMode) {
            return tapX >= rect.left - paddingPx &&
                tapX <= rect.right + paddingPx &&
                tapY >= rect.top - paddingPx &&
                tapY <= rect.bottom + paddingPx
        }
        val pivotX = mapper.worldToScreenX(transform.x)
        val pivotY = mapper.worldToScreenY(transform.y)
        val localTap = rotateScreenPoint(tapX, tapY, pivotX, pivotY, -transform.rotationDeg)
        return localTap.x >= rect.left - paddingPx &&
            localTap.x <= rect.right + paddingPx &&
            localTap.y >= rect.top - paddingPx &&
            localTap.y <= rect.bottom + paddingPx
    }

    fun rotateScreenPoint(
        x: Float,
        y: Float,
        pivotX: Float,
        pivotY: Float,
        rotationDeg: Float
    ): ScreenPoint {
        if (abs(rotationDeg) < 1e-4f) return ScreenPoint(x, y)
        val rad = Math.toRadians(rotationDeg.toDouble())
        val cosA = cos(rad).toFloat()
        val sinA = sin(rad).toFloat()
        val dx = x - pivotX
        val dy = y - pivotY
        return ScreenPoint(
            x = pivotX + dx * cosA - dy * sinA,
            y = pivotY + dx * sinA + dy * cosA
        )
    }

    fun worldCenterForTransform(
        tx: Float,
        ty: Float,
        scale: Float,
        rotationDeg: Float,
        localCenterX: Float,
        localCenterY: Float
    ): Pair<Float, Float> {
        if (abs(localCenterX) < 1e-5f && abs(localCenterY) < 1e-5f) return tx to ty
        val rad = Math.toRadians(-rotationDeg.toDouble())
        val cosA = cos(rad).toFloat()
        val sinA = sin(rad).toFloat()
        val wx = tx + scale * (localCenterX * cosA - localCenterY * sinA)
        val wy = ty + scale * (localCenterX * sinA + localCenterY * cosA)
        return wx to wy
    }

    fun transformPositionForWorldCenter(
        worldCenterX: Float,
        worldCenterY: Float,
        newScale: Float,
        newRotationDeg: Float,
        localCenterX: Float,
        localCenterY: Float
    ): Pair<Float, Float> {
        if (abs(localCenterX) < 1e-5f && abs(localCenterY) < 1e-5f) return worldCenterX to worldCenterY
        val rad = Math.toRadians(-newRotationDeg.toDouble())
        val cosA = cos(rad).toFloat()
        val sinA = sin(rad).toFloat()
        val tx = worldCenterX - newScale * (localCenterX * cosA - localCenterY * sinA)
        val ty = worldCenterY - newScale * (localCenterX * sinA + localCenterY * cosA)
        return tx to ty
    }

    private fun isClipHit(
        tapX: Float,
        tapY: Float,
        clip: MathClip,
        project: MathProject,
        timeSec: Float,
        mapper: WorldCoordinateMapper,
        latexBitmapCache: LatexBitmapCache,
        expressionCache: ExpressionCache,
        params: Map<String, Double>,
        ox: Float,
        oy: Float,
        touchTolerancePx: Float
    ): Boolean {
        val clipLocalTime = (timeSec - clip.startTimeSec).coerceAtLeast(0f)
        val transform = KeyframeEvaluator.evaluateClipTransform(clip, clipLocalTime)

        if (mapper.is3DMode) {
            return isClipHit3D(
                tapX = tapX,
                tapY = tapY,
                clip = clip,
                project = project,
                timeSec = timeSec,
                clipLocalTime = clipLocalTime,
                transform = transform,
                mapper = mapper,
                latexBitmapCache = latexBitmapCache,
                expressionCache = expressionCache,
                params = params,
                touchTolerancePx = touchTolerancePx
            )
        }

        val pivotX = mapper.worldToScreenX(transform.x)
        val pivotY = mapper.worldToScreenY(transform.y)
        val scale = transform.scale.coerceAtLeast(0.05f)
        val localTap = rotateScreenPoint(tapX, tapY, pivotX, pivotY, -transform.rotationDeg)

        return when (val obj = clip.mathObject) {
            is MathObject.MathVector -> {
                val sx = resolveExpr(expressionCache, obj.startXExpr, obj.startX, timeSec, params)
                val sy = resolveExpr(expressionCache, obj.startYExpr, obj.startY, timeSec, params)
                val ex = resolveExpr(expressionCache, obj.endXExpr, obj.endX, timeSec, params)
                val ey = resolveExpr(expressionCache, obj.endYExpr, obj.endY, timeSec, params)
                val x0 = pivotX + (mapper.worldToScreenX(sx) - ox) * scale
                val y0 = pivotY + (mapper.worldToScreenY(sy) - oy) * scale
                val x1 = pivotX + (mapper.worldToScreenX(ex) - ox) * scale
                val y1 = pivotY + (mapper.worldToScreenY(ey) - oy) * scale
                distanceToSegment(localTap.x, localTap.y, x0, y0, x1, y1) <= max(touchTolerancePx, 30f)
            }
            is MathObject.FunctionGraph -> {
                val xMin = max(obj.xMin, mapper.visibleMinX - 0.5f)
                val xMax = min(obj.xMax, mapper.visibleMaxX + 0.5f)
                if (xMax <= xMin) return false
                val steps = 80
                val dx = (xMax - xMin) / steps
                val discontinuityLimit = mapper.worldHeight * 2.5f
                var prevX = 0f
                var prevY = 0f
                var prevWy = 0f
                var hasPrev = false
                for (i in 0..steps) {
                    val wx = xMin + i * dx
                    val wyDouble = expressionCache.evaluate(obj.expression, wx.toDouble(), clipLocalTime.toDouble(), params)
                    if (wyDouble == null) {
                        hasPrev = false
                        continue
                    }
                    val wy = wyDouble.toFloat()
                    if (abs(wy) > mapper.worldHeight * 6f) {
                        hasPrev = false
                        continue
                    }
                    val sx = pivotX + (mapper.worldToScreenX(wx) - ox) * scale
                    val sy = pivotY + (mapper.worldToScreenY(wy) - oy) * scale
                    if (hasPrev && abs(wy - prevWy) <= discontinuityLimit) {
                        if (distanceToSegment(localTap.x, localTap.y, prevX, prevY, sx, sy) <= touchTolerancePx) {
                            return true
                        }
                    } else if (hypot(localTap.x - sx, localTap.y - sy) <= touchTolerancePx) {
                        return true
                    }
                    prevX = sx
                    prevY = sy
                    prevWy = wy
                    hasPrev = true
                }
                false
            }
            is MathObject.TangentSecantLine -> {
                val seg = computeTangentSegmentScreen(
                    obj = obj,
                    project = project,
                    expressionCache = expressionCache,
                    mapper = mapper,
                    timeSec = timeSec,
                    params = params
                )
                if (seg != null) {
                    val x0 = pivotX + (seg.first.x - ox) * scale
                    val y0 = pivotY + (seg.first.y - oy) * scale
                    val x1 = pivotX + (seg.second.x - ox) * scale
                    val y1 = pivotY + (seg.second.y - oy) * scale
                    distanceToSegment(localTap.x, localTap.y, x0, y0, x1, y1) <= touchTolerancePx
                } else {
                    false
                }
            }
            else -> {
                val rect = computeClipScreenRect(
                    clip = clip,
                    mapper = mapper,
                    timeSec = timeSec,
                    latexBitmapCache = latexBitmapCache,
                    project = project,
                    expressionCache = expressionCache,
                    params = params,
                    minTouchPadPx = touchTolerancePx
                )
                val minSide = touchTolerancePx * 1.5f
                val padX = max(8f, (minSide - rect.width()) * 0.5f)
                val padY = max(8f, (minSide - rect.height()) * 0.5f)
                localTap.x >= rect.left - padX &&
                    localTap.x <= rect.right + padX &&
                    localTap.y >= rect.top - padY &&
                    localTap.y <= rect.bottom + padY
            }
        }
    }

    private fun isClipHit3D(
        tapX: Float,
        tapY: Float,
        clip: MathClip,
        project: MathProject,
        timeSec: Float,
        clipLocalTime: Float,
        transform: EvaluatedTransform,
        mapper: WorldCoordinateMapper,
        latexBitmapCache: LatexBitmapCache,
        expressionCache: ExpressionCache,
        params: Map<String, Double>,
        touchTolerancePx: Float
    ): Boolean {
        return when (val obj = clip.mathObject) {
            is MathObject.MathVector -> {
                val sx = resolveExpr(expressionCache, obj.startXExpr, obj.startX, timeSec, params)
                val sy = resolveExpr(expressionCache, obj.startYExpr, obj.startY, timeSec, params)
                val sz = resolveExpr(expressionCache, obj.startZExpr, obj.startZ, timeSec, params)
                val ex = resolveExpr(expressionCache, obj.endXExpr, obj.endX, timeSec, params)
                val ey = resolveExpr(expressionCache, obj.endYExpr, obj.endY, timeSec, params)
                val ez = resolveExpr(expressionCache, obj.endZExpr, obj.endZ, timeSec, params)
                val p0 = projectClipPoint3D(mapper, sx, sy, sz, transform, clip.z)
                val p1 = projectClipPoint3D(mapper, ex, ey, ez, transform, clip.z)
                if (!p0.isVisible || !p1.isVisible) return false
                distanceToSegment(tapX, tapY, p0.screenX, p0.screenY, p1.screenX, p1.screenY) <= max(touchTolerancePx, 30f)
            }
            is MathObject.FunctionGraph -> {
                if (obj.xMax <= obj.xMin) return false
                val steps = 60
                val dx = (obj.xMax - obj.xMin) / steps
                val discontinuityLimit = mapper.worldHeight * 2.5f
                var prevX = 0f
                var prevY = 0f
                var prevWy = 0f
                var hasPrev = false
                for (i in 0..steps) {
                    val wx = obj.xMin + i * dx
                    val wyDouble = expressionCache.evaluate(obj.expression, wx.toDouble(), clipLocalTime.toDouble(), params)
                    if (wyDouble == null) {
                        hasPrev = false
                        continue
                    }
                    val wy = wyDouble.toFloat()
                    if (abs(wy) > mapper.worldHeight * 6f) {
                        hasPrev = false
                        continue
                    }
                    val pt = projectClipPoint3D(mapper, wx, wy, 0f, transform, clip.z)
                    if (!pt.isVisible) {
                        hasPrev = false
                        continue
                    }
                    if (hasPrev && abs(wy - prevWy) <= discontinuityLimit) {
                        if (distanceToSegment(tapX, tapY, prevX, prevY, pt.screenX, pt.screenY) <= touchTolerancePx) {
                            return true
                        }
                    } else if (hypot(tapX - pt.screenX, tapY - pt.screenY) <= touchTolerancePx) {
                        return true
                    }
                    prevX = pt.screenX
                    prevY = pt.screenY
                    prevWy = wy
                    hasPrev = true
                }
                false
            }
            else -> {
                val rect = computeClipScreenRect3D(
                    clip = clip,
                    mapper = mapper,
                    timeSec = timeSec,
                    clipLocalTime = clipLocalTime,
                    transform = transform,
                    latexBitmapCache = latexBitmapCache,
                    project = project,
                    expressionCache = expressionCache,
                    params = params,
                    minTouchPadPx = touchTolerancePx
                )
                val minSide = touchTolerancePx * 1.5f
                val padX = max(8f, (minSide - rect.width()) * 0.5f)
                val padY = max(8f, (minSide - rect.height()) * 0.5f)
                tapX >= rect.left - padX &&
                    tapX <= rect.right + padX &&
                    tapY >= rect.top - padY &&
                    tapY <= rect.bottom + padY
            }
        }
    }

    private fun isGridAxisOrHandleHit(
        tapX: Float,
        tapY: Float,
        clip: MathClip,
        timeSec: Float,
        mapper: WorldCoordinateMapper,
        ox: Float,
        oy: Float,
        axisTolerancePx: Float
    ): Boolean {
        val clipLocalTime = (timeSec - clip.startTimeSec).coerceAtLeast(0f)
        val transform = KeyframeEvaluator.evaluateClipTransform(clip, clipLocalTime)
        if (mapper.is3DMode) {
            val px0 = projectClipPoint3D(mapper, -6f, 0f, 0f, transform, clip.z)
            val px1 = projectClipPoint3D(mapper, 6f, 0f, 0f, transform, clip.z)
            val py0 = projectClipPoint3D(mapper, 0f, -6f, 0f, transform, clip.z)
            val py1 = projectClipPoint3D(mapper, 0f, 6f, 0f, transform, clip.z)
            val pz0 = projectClipPoint3D(mapper, 0f, 0f, -3.5f, transform, clip.z)
            val pz1 = projectClipPoint3D(mapper, 0f, 0f, 3.5f, transform, clip.z)
            val nearX = px0.isVisible && px1.isVisible &&
                distanceToSegment(tapX, tapY, px0.screenX, px0.screenY, px1.screenX, px1.screenY) <= axisTolerancePx
            val nearY = py0.isVisible && py1.isVisible &&
                distanceToSegment(tapX, tapY, py0.screenX, py0.screenY, py1.screenX, py1.screenY) <= axisTolerancePx
            val nearZ = pz0.isVisible && pz1.isVisible &&
                distanceToSegment(tapX, tapY, pz0.screenX, pz0.screenY, pz1.screenX, pz1.screenY) <= axisTolerancePx
            return nearX || nearY || nearZ
        }
        val pivotX = mapper.worldToScreenX(transform.x)
        val pivotY = mapper.worldToScreenY(transform.y)
        val localTap = rotateScreenPoint(tapX, tapY, pivotX, pivotY, -transform.rotationDeg)
        val nearXAxis = abs(localTap.y - pivotY) <= axisTolerancePx
        val nearYAxis = abs(localTap.x - pivotX) <= axisTolerancePx
        val nearOrigin = hypot(localTap.x - pivotX, localTap.y - pivotY) <= axisTolerancePx * 1.5f
        val nearUnshiftedOrigin = hypot(localTap.x - ox, localTap.y - oy) <= axisTolerancePx * 1.5f
        return nearXAxis || nearYAxis || nearOrigin || nearUnshiftedOrigin
    }

    private fun computeClipScreenRect3D(
        clip: MathClip,
        mapper: WorldCoordinateMapper,
        timeSec: Float,
        clipLocalTime: Float,
        transform: EvaluatedTransform,
        latexBitmapCache: LatexBitmapCache,
        project: MathProject?,
        expressionCache: ExpressionCache?,
        params: Map<String, Double>,
        minTouchPadPx: Float
    ): RectF {
        var minSx = Float.POSITIVE_INFINITY
        var maxSx = Float.NEGATIVE_INFINITY
        var minSy = Float.POSITIVE_INFINITY
        var maxSy = Float.NEGATIVE_INFINITY

        fun includePoint(lx: Float, ly: Float, lz: Float) {
            val pt = projectClipPoint3D(mapper, lx, ly, lz, transform, clip.z)
            if (pt.isVisible) {
                minSx = min(minSx, pt.screenX)
                maxSx = max(maxSx, pt.screenX)
                minSy = min(minSy, pt.screenY)
                maxSy = max(maxSy, pt.screenY)
            }
        }

        val pad = mapper.pxAt1080p(10f).coerceAtLeast(8f)
        when (val obj = clip.mathObject) {
            is MathObject.LatexEquation -> {
                val pt = projectClipPoint3D(mapper, obj.x, obj.y, 0f, transform, clip.z)
                val activeLatex = resolveLatexForTime(obj, clipLocalTime, params)
                val scale3D = (transform.scale * pt.scaleFactor).coerceIn(0.25f, 4f)
                val scaledFontPx = mapper.pxAt1080p(obj.fontSizePx) * scale3D
                val (bmp, bmpScale) = latexBitmapCache.getOrRenderScaled(activeLatex, scaledFontPx, clip.color)
                val hw = bmp.width * bmpScale * 0.5f + pad
                val hh = bmp.height * bmpScale * 0.5f + pad
                return RectF(pt.screenX - hw, pt.screenY - hh, pt.screenX + hw, pt.screenY + hh)
            }
            is MathObject.PlainText -> {
                val pt = projectClipPoint3D(mapper, obj.x, obj.y, 0f, transform, clip.z)
                val scale3D = (transform.scale * pt.scaleFactor).coerceIn(0.25f, 4f)
                val (hwText, hhText) = measurePlainTextHalfSize(obj, clipLocalTime, mapper, params, scale3D)
                val hw = hwText + pad
                val hh = hhText + pad
                return RectF(pt.screenX - hw, pt.screenY - hh, pt.screenX + hw, pt.screenY + hh)
            }
            is MathObject.MathVector -> {
                val cache = expressionCache
                val sx = if (cache != null) resolveExpr(cache, obj.startXExpr, obj.startX, timeSec, params) else obj.startX
                val sy = if (cache != null) resolveExpr(cache, obj.startYExpr, obj.startY, timeSec, params) else obj.startY
                val sz = if (cache != null) resolveExpr(cache, obj.startZExpr, obj.startZ, timeSec, params) else obj.startZ
                val ex = if (cache != null) resolveExpr(cache, obj.endXExpr, obj.endX, timeSec, params) else obj.endX
                val ey = if (cache != null) resolveExpr(cache, obj.endYExpr, obj.endY, timeSec, params) else obj.endY
                val ez = if (cache != null) resolveExpr(cache, obj.endZExpr, obj.endZ, timeSec, params) else obj.endZ
                includePoint(sx, sy, sz)
                includePoint(ex, ey, ez)
            }
            is MathObject.GeometricShape -> {
                if (obj.morphStages.isEmpty() &&
                    (obj.shapeType == ShapeType.LINE || obj.shapeType == ShapeType.ARROW)
                ) {
                    val hw = obj.radius * 0.5f
                    includePoint(obj.x - hw, obj.y, 0f)
                    includePoint(obj.x + hw, obj.y, 0f)
                } else {
                    val pts = resolveShapePointsForBounds(obj, clip, clipLocalTime, timeSec, expressionCache, params)
                    val gapPad = if (obj.cutMode != ShapeCutMode.NONE) obj.sliceGap else 0f
                    for ((lx, ly) in pts) {
                        val scalePad = if (gapPad > 0f) {
                            val d = hypot(lx, ly).coerceAtLeast(1e-3f)
                            (d + gapPad) / d
                        } else 1f
                        includePoint(obj.x + lx * scalePad, obj.y + ly * scalePad, 0f)
                    }
                }
            }
            is MathObject.FunctionGraph -> {
                val cache = expressionCache
                val steps = 32
                val dx = (obj.xMax - obj.xMin) / steps
                for (i in 0..steps) {
                    val wx = obj.xMin + i * dx
                    val wy = cache?.evaluate(obj.expression, wx.toDouble(), clipLocalTime.toDouble(), params)?.toFloat()
                    if (wy != null && abs(wy) <= mapper.worldHeight * 5f) {
                        includePoint(wx, wy, 0f)
                    }
                }
            }
            is MathObject.Surface3D -> {
                val cache = expressionCache
                val steps = 8
                val x0 = min(obj.xMin, obj.xMax)
                val x1 = max(obj.xMin, obj.xMax)
                val y0 = min(obj.yMin, obj.yMax)
                val y1 = max(obj.yMin, obj.yMax)
                val dx = (x1 - x0) / steps
                val dy = (y1 - y0) / steps
                for (iy in 0..steps) {
                    val wy = y0 + iy * dy
                    for (ix in 0..steps) {
                        val wx = x0 + ix * dx
                        val wz = cache?.evaluate(obj.expression, wx.toDouble(), wy.toDouble(), timeSec.toDouble(), params)
                            ?.takeIf { it.isFinite() && abs(it) <= 50.0 }
                            ?.toFloat() ?: 0f
                        includePoint(wx, wy, wz)
                    }
                }
            }
            is MathObject.TangentSecantLine -> {
                val calc = CalculusMath(expressionCache ?: ExpressionCache())
                val expr = resolveGraphExpression(project, obj.targetGraphClipId, obj.fallbackExpression)
                val x0 = calc.evalScalar(obj.xExpr, timeSec.toDouble(), params, 0.0).toFloat()
                val y0 = calc.evalY(expr, x0.toDouble(), timeSec.toDouble(), params)?.toFloat() ?: 0f
                includePoint(x0 - obj.lineLength * 0.4f, y0 - 0.8f, 0f)
                includePoint(x0 + obj.lineLength * 0.4f, y0 + 0.8f, 0f)
            }
            is MathObject.RiemannIntegral -> {
                val calc = CalculusMath(expressionCache ?: ExpressionCache())
                val expr = resolveGraphExpression(project, obj.targetGraphClipId, obj.fallbackExpression)
                val xStart = calc.evalScalar(obj.xStartExpr, timeSec.toDouble(), params, 0.0).toFloat()
                val xEnd = calc.evalScalar(obj.xEndExpr, timeSec.toDouble(), params, 3.14).toFloat()
                val lo = min(xStart, xEnd)
                val hi = max(xStart, xEnd)
                val span = (hi - lo).coerceAtLeast(0.2f)
                for (i in 0..10) {
                    val wx = lo + span * (i / 10f)
                    val wy = calc.evalY(expr, wx.toDouble(), timeSec.toDouble(), params)?.toFloat() ?: 0f
                    includePoint(wx, 0f, 0f)
                    if (abs(wy) <= mapper.worldHeight * 5f) includePoint(wx, wy, 0f)
                }
            }
            is MathObject.CoordinateGrid -> {
                includePoint(-4f, -4f, 0f)
                includePoint(4f, 4f, 0f)
                includePoint(0f, 0f, 3f)
                includePoint(0f, 0f, -3f)
            }
        }

        if (!minSx.isFinite() || !minSy.isFinite()) {
            val center = projectClipPoint3D(mapper, 0f, 0f, 0f, transform, clip.z)
            val cx = if (center.isVisible) center.screenX else mapper.width * 0.5f
            val cy = if (center.isVisible) center.screenY else mapper.height * 0.5f
            val r = minTouchPadPx.coerceAtLeast(36f)
            return RectF(cx - r, cy - r, cx + r, cy + r)
        }

        val finalPad = max(pad, minTouchPadPx * 0.35f)
        return RectF(minSx - finalPad, minSy - finalPad, maxSx + finalPad, maxSy + finalPad)
    }

    private fun computeLocalCenterWorld3D(
        clip: MathClip,
        timeSec: Float,
        expressionCache: ExpressionCache,
        params: Map<String, Double>
    ): Pair<Float, Float> {
        return when (val obj = clip.mathObject) {
            is MathObject.LatexEquation -> obj.x to obj.y
            is MathObject.PlainText -> obj.x to obj.y
            is MathObject.GeometricShape -> obj.x to obj.y
            is MathObject.MathVector -> {
                val sx = resolveExpr(expressionCache, obj.startXExpr, obj.startX, timeSec, params)
                val sy = resolveExpr(expressionCache, obj.startYExpr, obj.startY, timeSec, params)
                val ex = resolveExpr(expressionCache, obj.endXExpr, obj.endX, timeSec, params)
                val ey = resolveExpr(expressionCache, obj.endYExpr, obj.endY, timeSec, params)
                ((sx + ex) * 0.5f) to ((sy + ey) * 0.5f)
            }
            is MathObject.FunctionGraph -> ((obj.xMin + obj.xMax) * 0.5f) to 0f
            is MathObject.Surface3D -> ((obj.xMin + obj.xMax) * 0.5f) to ((obj.yMin + obj.yMax) * 0.5f)
            else -> 0f to 0f
        }
    }

    private fun projectClipPoint3D(
        mapper: WorldCoordinateMapper,
        lx: Float,
        ly: Float,
        lz: Float,
        transform: EvaluatedTransform,
        clipZ: Float
    ): ProjectedPoint {
        val rad = -Math.toRadians(transform.rotationDeg.toDouble())
        val cosA = cos(rad).toFloat()
        val sinA = sin(rad).toFloat()
        val s = transform.scale.coerceAtLeast(0.05f)
        val wx = transform.x + s * (lx * cosA - ly * sinA)
        val wy = transform.y + s * (lx * sinA + ly * cosA)
        val wz = clipZ + s * lz
        return mapper.project3D(wx, wy, wz)
    }

    private fun computeRawLocalRect(
        clip: MathClip,
        mapper: WorldCoordinateMapper,
        timeSec: Float,
        clipLocalTime: Float,
        latexBitmapCache: LatexBitmapCache,
        project: MathProject?,
        expressionCache: ExpressionCache?,
        params: Map<String, Double>,
        minVectorTouchPadPx: Float
    ): RectF {
        return when (val obj = clip.mathObject) {
            is MathObject.LatexEquation -> {
                val activeLatex = resolveLatexForTime(obj, clipLocalTime, params)
                val scaledFontPx = mapper.pxAt1080p(obj.fontSizePx)
                val (bmp, bmpScale) = latexBitmapCache.getOrRenderScaled(activeLatex, scaledFontPx, clip.color)
                val pad = mapper.pxAt1080p(10f).coerceAtLeast(6f)
                val cx = mapper.worldToScreenX(obj.x)
                val cy = mapper.worldToScreenY(obj.y)
                val hw = bmp.width * bmpScale * 0.5f + pad
                val hh = bmp.height * bmpScale * 0.5f + pad
                RectF(cx - hw, cy - hh, cx + hw, cy + hh)
            }
            is MathObject.PlainText -> {
                val (hwText, hhText) = measurePlainTextHalfSize(obj, clipLocalTime, mapper, params, scale3D = 1f)
                val pad = mapper.pxAt1080p(10f).coerceAtLeast(6f)
                val cx = mapper.worldToScreenX(obj.x)
                val cy = mapper.worldToScreenY(obj.y)
                val hw = hwText + pad
                val hh = hhText + pad
                RectF(cx - hw, cy - hh, cx + hw, cy + hh)
            }
            is MathObject.MathVector -> {
                val cache = expressionCache
                val sx = if (cache != null) resolveExpr(cache, obj.startXExpr, obj.startX, timeSec, params) else obj.startX
                val sy = if (cache != null) resolveExpr(cache, obj.startYExpr, obj.startY, timeSec, params) else obj.startY
                val ex = if (cache != null) resolveExpr(cache, obj.endXExpr, obj.endX, timeSec, params) else obj.endX
                val ey = if (cache != null) resolveExpr(cache, obj.endYExpr, obj.endY, timeSec, params) else obj.endY

                val sx0 = mapper.worldToScreenX(sx)
                val sy0 = mapper.worldToScreenY(sy)
                val sx1 = mapper.worldToScreenX(ex)
                val sy1 = mapper.worldToScreenY(ey)

                val pad = minVectorTouchPadPx * 0.5f
                RectF(
                    min(sx0, sx1) - pad,
                    min(sy0, sy1) - pad,
                    max(sx0, sx1) + pad,
                    max(sy0, sy1) + pad
                )
            }
            is MathObject.GeometricShape -> {
                val cx = mapper.worldToScreenX(obj.x)
                val cy = mapper.worldToScreenY(obj.y)
                val gapPad = if (obj.cutMode != ShapeCutMode.NONE) mapper.worldLengthToPx(obj.sliceGap) else 0f
                val pad = mapper.pxAt1080p(8f).coerceAtLeast(6f) + gapPad
                if (obj.morphStages.isEmpty() && (obj.shapeType == ShapeType.LINE || obj.shapeType == ShapeType.ARROW)) {
                    val hw = mapper.worldLengthToPx(obj.radius * 0.5f) + pad
                    val hh = max(mapper.pxAt1080p(obj.strokeWidthPx), minVectorTouchPadPx * 0.5f)
                    RectF(cx - hw, cy - hh, cx + hw, cy + hh)
                } else {
                    val pts = resolveShapePointsForBounds(obj, clip, clipLocalTime, timeSec, expressionCache, params)
                    var minSx = Float.POSITIVE_INFINITY
                    var maxSx = Float.NEGATIVE_INFINITY
                    var minSy = Float.POSITIVE_INFINITY
                    var maxSy = Float.NEGATIVE_INFINITY
                    for ((lx, ly) in pts) {
                        val sx = mapper.worldToScreenX(obj.x + lx)
                        val sy = mapper.worldToScreenY(obj.y + ly)
                        minSx = min(minSx, sx)
                        maxSx = max(maxSx, sx)
                        minSy = min(minSy, sy)
                        maxSy = max(maxSy, sy)
                    }
                    if (minSx.isFinite() && minSy.isFinite()) {
                        RectF(minSx - pad, minSy - pad, maxSx + pad, maxSy + pad)
                    } else {
                        val r = mapper.worldLengthToPx(obj.radius) + pad
                        RectF(cx - r, cy - r, cx + r, cy + r)
                    }
                }
            }
            is MathObject.FunctionGraph -> {
                val cache = expressionCache
                val xMin = max(obj.xMin, mapper.visibleMinX)
                val xMax = min(obj.xMax, mapper.visibleMaxX)
                val pad = mapper.pxAt1080p(14f).coerceAtLeast(10f)
                if (cache != null && xMax > xMin) {
                    val steps = 64
                    val dx = (xMax - xMin) / steps
                    var minSx = Float.POSITIVE_INFINITY
                    var maxSx = Float.NEGATIVE_INFINITY
                    var minSy = Float.POSITIVE_INFINITY
                    var maxSy = Float.NEGATIVE_INFINITY
                    var count = 0
                    for (i in 0..steps) {
                        val wx = xMin + i * dx
                        val wyDouble = cache.evaluate(obj.expression, wx.toDouble(), clipLocalTime.toDouble(), params)
                            ?: continue
                        val wy = wyDouble.toFloat()
                        if (abs(wy) > mapper.worldHeight * 5f) continue
                        val sx = mapper.worldToScreenX(wx)
                        val sy = mapper.worldToScreenY(wy)
                        minSx = min(minSx, sx)
                        maxSx = max(maxSx, sx)
                        minSy = min(minSy, sy)
                        maxSy = max(maxSy, sy)
                        count++
                    }
                    if (count >= 2) {
                        return RectF(minSx - pad, minSy - pad, maxSx + pad, maxSy + pad)
                    }
                }
                RectF(
                    mapper.worldToScreenX(obj.xMin) - pad,
                    mapper.worldToScreenY(1.5f) - pad,
                    mapper.worldToScreenX(obj.xMax) + pad,
                    mapper.worldToScreenY(-1.5f) + pad
                )
            }
            is MathObject.TangentSecantLine -> {
                val seg = computeTangentSegmentScreen(
                    obj = obj,
                    project = project,
                    expressionCache = expressionCache ?: ExpressionCache(),
                    mapper = mapper,
                    timeSec = timeSec,
                    params = params
                )
                val pad = minVectorTouchPadPx * 0.45f
                if (seg != null) {
                    RectF(
                        min(seg.first.x, seg.second.x) - pad,
                        min(seg.first.y, seg.second.y) - pad,
                        max(seg.first.x, seg.second.x) + pad,
                        max(seg.first.y, seg.second.y) + pad
                    )
                } else {
                    val cx = mapper.worldToScreenX(0f)
                    val cy = mapper.worldToScreenY(0f)
                    val r = mapper.worldLengthToPx(2f)
                    RectF(cx - r, cy - r, cx + r, cy + r)
                }
            }
            is MathObject.RiemannIntegral -> {
                val cache = expressionCache ?: ExpressionCache()
                val calc = CalculusMath(cache)
                val expr = resolveGraphExpression(project, obj.targetGraphClipId, obj.fallbackExpression)
                val xStart = calc.evalScalar(obj.xStartExpr, timeSec.toDouble(), params, 0.0).toFloat()
                val xEnd = calc.evalScalar(obj.xEndExpr, timeSec.toDouble(), params, 3.14).toFloat()
                val lo = min(xStart, xEnd)
                val hi = max(xStart, xEnd)
                val span = (hi - lo).coerceAtLeast(0.2f)
                var minY = 0f
                var maxY = 0f
                val steps = 24
                for (i in 0..steps) {
                    val wx = lo + span * (i / steps.toFloat())
                    val wy = calc.evalY(expr, wx.toDouble(), timeSec.toDouble(), params)?.toFloat() ?: continue
                    if (abs(wy) <= mapper.worldHeight * 5f) {
                        minY = min(minY, wy)
                        maxY = max(maxY, wy)
                    }
                }
                val pad = mapper.pxAt1080p(12f).coerceAtLeast(8f)
                val sx0 = mapper.worldToScreenX(lo)
                val sx1 = mapper.worldToScreenX(hi)
                val syTop = mapper.worldToScreenY(maxY)
                val syBottom = mapper.worldToScreenY(minY)
                RectF(
                    min(sx0, sx1) - pad,
                    min(syTop, syBottom) - pad,
                    max(sx0, sx1) + pad,
                    max(syTop, syBottom) + pad
                )
            }
            is MathObject.Surface3D -> {
                val pad = mapper.pxAt1080p(14f).coerceAtLeast(10f)
                val sx0 = mapper.worldToScreenX(min(obj.xMin, obj.xMax))
                val sx1 = mapper.worldToScreenX(max(obj.xMin, obj.xMax))
                val sy0 = mapper.worldToScreenY(max(obj.yMin, obj.yMax))
                val sy1 = mapper.worldToScreenY(min(obj.yMin, obj.yMax))
                RectF(
                    min(sx0, sx1) - pad,
                    min(sy0, sy1) - pad,
                    max(sx0, sx1) + pad,
                    max(sy0, sy1) + pad
                )
            }
            is MathObject.CoordinateGrid -> {
                val inset = mapper.pxAt1080p(24f).coerceAtLeast(12f)
                RectF(
                    inset,
                    inset,
                    (mapper.width - inset).coerceAtLeast(inset + 40f),
                    (mapper.height - inset).coerceAtLeast(inset + 40f)
                )
            }
        }
    }

    private fun resolveLatexForTime(
        eq: MathObject.LatexEquation,
        clipLocalTimeSec: Float,
        params: Map<String, Double>
    ): String {
        val raw = if (eq.stages.isEmpty()) {
            eq.latex
        } else {
            val sorted = eq.stages.sortedBy { it.timeOffsetSec }
            var activeIdx = 0
            for (i in sorted.indices) {
                if (clipLocalTimeSec >= sorted[i].timeOffsetSec) activeIdx = i else break
            }
            sorted[activeIdx].latex.replace("|", " ")
        }
        return ParameterEngine.substituteLatexParameters(raw, params)
    }

    private fun measurePlainTextHalfSize(
        obj: MathObject.PlainText,
        clipLocalTimeSec: Float,
        mapper: WorldCoordinateMapper,
        params: Map<String, Double>,
        scale3D: Float
    ): Pair<Float, Float> {
        val raw = if (obj.morphStages.isEmpty()) {
            obj.text
        } else {
            val sorted = obj.morphStages.sortedBy { it.timeOffsetSec }
            if (clipLocalTimeSec < sorted[0].timeOffsetSec) {
                obj.text
            } else {
                var activeIdx = 0
                for (i in sorted.indices) {
                    if (clipLocalTimeSec >= sorted[i].timeOffsetSec) activeIdx = i else break
                }
                sorted[activeIdx].text
            }
        }
        val resolved = ParameterEngine.substituteLatexParameters(raw, params).ifEmpty { " " }
        plainTextPaint.typeface = resolvePlainTextTypeface(obj.fontStyle, obj.isBold, obj.isItalic)
        plainTextPaint.textSize = mapper.pxAt1080p(obj.fontSizeSp)
        val lines = resolved.split('\n')
        val maxW = (lines.maxOfOrNull { plainTextPaint.measureText(it) } ?: 24f) * scale3D
        val fm = plainTextPaint.fontMetrics
        val lineH = (fm.descent - fm.ascent) * 1.15f * scale3D
        val totalH = lineH * lines.size
        return (maxW * 0.5f).coerceAtLeast(16f) to (totalH * 0.5f).coerceAtLeast(14f)
    }

    private fun resolveShapePointsForBounds(
        shape: MathObject.GeometricShape,
        clip: MathClip,
        clipLocalTimeSec: Float,
        timeSec: Float,
        expressionCache: ExpressionCache?,
        params: Map<String, Double>
    ): List<Pair<Float, Float>> {
        val baseParamA = if (shape.shapeType == ShapeType.RECTANGLE) shape.width * 0.5f else shape.radius
        val baseParamB = if (shape.shapeType == ShapeType.RECTANGLE) shape.height * 0.5f else shape.radius
        val effectiveSides = if (shape.sidesExpr.isNotBlank() && expressionCache != null) {
            resolveExpr(expressionCache, shape.sidesExpr, shape.sides.toFloat(), timeSec, params).coerceIn(3f, 64f)
        } else {
            shape.sides.coerceIn(3, 64).toFloat()
        }

        if (shape.morphStages.isEmpty()) {
            return ShapeGeometry.sampleClosedShapePoints(shape.shapeType, baseParamA, baseParamB, effectiveSides, 24)
        }
        val stages = shape.morphStages.sortedBy { it.timeOffsetSec }
        if (clipLocalTimeSec < stages[0].timeOffsetSec) {
            return ShapeGeometry.sampleClosedShapePoints(shape.shapeType, baseParamA, baseParamB, effectiveSides, 24)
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
            return ShapeGeometry.sampleClosedShapePoints(
                currentStage.shapeType, currentStage.paramA, currentStage.paramB, currentStage.sides.toFloat(), 24
            )
        }
        val u = ((clipLocalTimeSec - currentStage.timeOffsetSec) / currentStage.morphDurationSec).coerceIn(0f, 1f)
        val p = applyEasing(u, currentStage.easing)
        val fromPts = ShapeGeometry.sampleClosedShapePoints(
            prevStage.shapeType, prevStage.paramA, prevStage.paramB, prevStage.sides.toFloat(), 24
        )
        val toPts = ShapeGeometry.sampleClosedShapePoints(
            currentStage.shapeType, currentStage.paramA, currentStage.paramB, currentStage.sides.toFloat(), 24
        )
        return ShapeGeometry.lerpPoints(fromPts, toPts, p)
    }

    private fun computeTangentSegmentScreen(
        obj: MathObject.TangentSecantLine,
        project: MathProject?,
        expressionCache: ExpressionCache,
        mapper: WorldCoordinateMapper,
        timeSec: Float,
        params: Map<String, Double>
    ): Pair<ScreenPoint, ScreenPoint>? {
        val calc = CalculusMath(expressionCache)
        val expr = resolveGraphExpression(project, obj.targetGraphClipId, obj.fallbackExpression)
        val t = timeSec.toDouble()
        val x0 = calc.evalScalar(obj.xExpr, t, params, fallback = 0.0)
        val y0 = calc.evalY(expr, x0, t, params) ?: return null
        val dx = calc.evalScalar(obj.dxExpr, t, params, fallback = 1.5)
        val isTangent = obj.mode == DerivativeMode.TANGENT || abs(dx) < 1e-4

        val xA: Double
        val yA: Double
        val xB: Double
        val yB: Double
        if (isTangent) {
            val slope = calc.numericalDerivative(expr, x0, t, params) ?: return null
            val invNorm = 1.0 / hypot(1.0, slope)
            val halfLen = obj.lineLength * 0.5
            xA = x0 - invNorm * halfLen
            yA = y0 - slope * invNorm * halfLen
            xB = x0 + invNorm * halfLen
            yB = y0 + slope * invNorm * halfLen
        } else {
            val x1 = x0 + dx
            val y1 = calc.evalY(expr, x1, t, params) ?: return null
            val segLen = hypot(x1 - x0, y1 - y0)
            if (segLen < 1e-6) return null
            val ux = (x1 - x0) / segLen
            val uy = (y1 - y0) / segLen
            val ext = max(0.8, obj.lineLength * 0.25)
            val midX = (x0 + x1) * 0.5
            val midY = (y0 + y1) * 0.5
            val halfTotal = segLen * 0.5 + ext
            xA = midX - ux * halfTotal
            yA = midY - uy * halfTotal
            xB = midX + ux * halfTotal
            yB = midY + uy * halfTotal
        }

        return ScreenPoint(
            mapper.worldToScreenX(xA.toFloat()),
            mapper.worldToScreenY(yA.toFloat())
        ) to ScreenPoint(
            mapper.worldToScreenX(xB.toFloat()),
            mapper.worldToScreenY(yB.toFloat())
        )
    }

    private fun resolveGraphExpression(
        project: MathProject?,
        targetGraphClipId: String,
        fallbackExpression: String
    ): String {
        if (project != null && targetGraphClipId.isNotBlank()) {
            val target = project.clips.firstOrNull { it.id == targetGraphClipId }
            val graph = target?.mathObject as? MathObject.FunctionGraph
            if (graph != null && graph.expression.isNotBlank()) {
                return graph.expression
            }
        }
        return fallbackExpression
    }

    private fun resolveExpr(
        expressionCache: ExpressionCache,
        expr: String,
        fallback: Float,
        timeSec: Float,
        params: Map<String, Double>
    ): Float {
        if (expr.isBlank()) return fallback
        return expressionCache.evaluate(expr, x = 0.0, t = timeSec.toDouble(), params = params)
            ?.toFloat() ?: fallback
    }

    private fun distanceToSegment(
        px: Float,
        py: Float,
        x1: Float,
        y1: Float,
        x2: Float,
        y2: Float
    ): Float {
        val dx = x2 - x1
        val dy = y2 - y1
        val lenSq = dx * dx + dy * dy
        if (lenSq < 1e-6f) return hypot(px - x1, py - y1)
        val t = (((px - x1) * dx + (py - y1) * dy) / lenSq).coerceIn(0f, 1f)
        return hypot(px - (x1 + t * dx), py - (y1 + t * dy))
    }
}
