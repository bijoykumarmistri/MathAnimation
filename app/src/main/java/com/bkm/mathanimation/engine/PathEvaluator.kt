package com.bkm.mathanimation.engine

import com.bkm.mathanimation.model.MathClip
import com.bkm.mathanimation.model.MathObject
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

data class PathSample(
    val x: Float,
    val y: Float,
    val z: Float,
    val tangentAngleDeg: Float
)

object PathEvaluator {

    private val sharedCache = ExpressionCache()

    fun samplePathClip(
        pathClip: MathClip,
        progress: Float,
        t: Double,
        params: Map<String, Double>,
        clipMap: Map<String, MathClip>,
        timeSec: Float,
        expressionCache: ExpressionCache = sharedCache,
        visitedIds: Set<String>? = null
    ): PathSample? {
        if (visitedIds != null && pathClip.id in visitedIds) return null
        val p = progress.coerceIn(0f, 1f).toDouble()

        val lx: Double
        val ly: Double
        val lz: Double
        val lDx: Double
        val lDy: Double

        when (val obj = pathClip.mathObject) {
            is MathObject.ParametricCurve -> {
                val uMin = expressionCache.evaluateParametric(obj.uMinExpr, u = 0.0, t = t, params = params)
                    ?.takeIf { it.isFinite() } ?: 0.0
                val uMax = expressionCache.evaluateParametric(obj.uMaxExpr, u = 0.0, t = t, params = params)
                    ?.takeIf { it.isFinite() } ?: (2.0 * PI)
                val u = uMin + (uMax - uMin) * p

                val px = expressionCache.evaluateParametric(obj.xExpr, u = u, t = t, params = params) ?: return null
                val py = expressionCache.evaluateParametric(obj.yExpr, u = u, t = t, params = params) ?: return null
                val pz = if (obj.zExpr.isBlank()) {
                    0.0
                } else {
                    expressionCache.evaluateParametric(obj.zExpr, u = u, t = t, params = params) ?: 0.0
                }
                if (!px.isFinite() || !py.isFinite() || !pz.isFinite()) return null

                lx = px
                ly = py
                lz = pz

                val span = abs(uMax - uMin)
                if (span > 1e-6) {
                    val h = min(1e-3, span * 0.01).coerceAtLeast(1e-6)
                    val uLo = min(uMin, uMax)
                    val uHi = max(uMin, uMax)
                    val forwardSign = if (uMax >= uMin) 1.0 else -1.0
                    val uA = (u - h * forwardSign).coerceIn(uLo, uHi)
                    val uB = (u + h * forwardSign).coerceIn(uLo, uHi)

                    val ax = expressionCache.evaluateParametric(obj.xExpr, u = uA, t = t, params = params)
                        ?.takeIf { it.isFinite() } ?: lx
                    val ay = expressionCache.evaluateParametric(obj.yExpr, u = uA, t = t, params = params)
                        ?.takeIf { it.isFinite() } ?: ly
                    val bx = expressionCache.evaluateParametric(obj.xExpr, u = uB, t = t, params = params)
                        ?.takeIf { it.isFinite() } ?: lx
                    val by = expressionCache.evaluateParametric(obj.yExpr, u = uB, t = t, params = params)
                        ?.takeIf { it.isFinite() } ?: ly

                    lDx = bx - ax
                    lDy = by - ay
                } else {
                    lDx = 1.0
                    lDy = 0.0
                }
            }

            is MathObject.FunctionGraph -> {
                val xMin = obj.xMin.toDouble()
                val xMax = obj.xMax.toDouble()
                val wx = xMin + (xMax - xMin) * p
                val wy = expressionCache.evaluate(obj.expression, x = wx, t = t, params = params)
                    ?: return null
                if (!wx.isFinite() || !wy.isFinite()) return null

                lx = wx
                ly = wy
                lz = 0.0

                val span = abs(xMax - xMin)
                if (span > 1e-6) {
                    val h = min(1e-3, span * 0.01).coerceAtLeast(1e-6)
                    val xLo = min(xMin, xMax)
                    val xHi = max(xMin, xMax)
                    val forwardSign = if (xMax >= xMin) 1.0 else -1.0
                    val xA = (wx - h * forwardSign).coerceIn(xLo, xHi)
                    val xB = (wx + h * forwardSign).coerceIn(xLo, xHi)

                    val yA = expressionCache.evaluate(obj.expression, x = xA, t = t, params = params)
                        ?.takeIf { it.isFinite() } ?: ly
                    val yB = expressionCache.evaluate(obj.expression, x = xB, t = t, params = params)
                        ?.takeIf { it.isFinite() } ?: ly

                    lDx = xB - xA
                    lDy = yB - yA
                } else {
                    lDx = 1.0
                    lDy = 0.0
                }
            }

            else -> return null
        }

        val nextVisited = (visitedIds ?: emptySet()) + pathClip.id
        val pathTf = HierarchyResolver.resolveWorldTransformInternal(
            clip = pathClip,
            clipMap = clipMap,
            timeSec = timeSec,
            t = t,
            params = params,
            expressionCache = expressionCache,
            visited = nextVisited
        )

        // Canvas 2D and Projection3D treat +rotationDeg as clockwise on screen,
        // which equals -rotationDeg radians in Y-up world coordinates.
        val rad = -Math.toRadians(pathTf.rotationDeg.toDouble())
        val cosA = cos(rad)
        val sinA = sin(rad)
        val s = pathTf.scale.toDouble()

        val worldX = (pathTf.x + s * (lx * cosA - ly * sinA)).toFloat()
        val worldY = (pathTf.y + s * (lx * sinA + ly * cosA)).toFloat()
        val worldZ = (pathTf.z + s * lz).toFloat()

        val wDx = lDx * cosA - lDy * sinA
        val wDy = lDx * sinA + lDy * cosA
        val tangentAngleDeg = if (hypot(wDx, wDy) > 1e-9) {
            (-Math.toDegrees(atan2(wDy, wDx))).toFloat()
        } else {
            pathTf.rotationDeg
        }

        if (!worldX.isFinite() || !worldY.isFinite() || !worldZ.isFinite() || !tangentAngleDeg.isFinite()) {
            return null
        }

        return PathSample(
            x = worldX,
            y = worldY,
            z = worldZ,
            tangentAngleDeg = tangentAngleDeg
        )
    }
}
