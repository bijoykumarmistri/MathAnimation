package com.bkm.mathanimation.engine

import com.bkm.mathanimation.model.IntegralStyle
import kotlin.math.max
import kotlin.math.min

data class RectSpec(
    val x0: Double,
    val x1: Double,
    val height: Double
)

data class RiemannResult(
    val rects: List<RectSpec>,
    val area: Double
)

class CalculusMath(private val expressionCache: ExpressionCache) {

    fun evalY(
        expr: String,
        x: Double,
        t: Double,
        params: Map<String, Double>
    ): Double? {
        if (!x.isFinite()) return null
        val y = expressionCache.evaluate(expr, x = x, t = t, params = params) ?: return null
        return if (y.isFinite()) y else null
    }

    fun evalScalar(
        expr: String,
        t: Double,
        params: Map<String, Double>,
        fallback: Double
    ): Double {
        if (expr.isBlank()) return fallback
        val result = expressionCache.evaluate(expr, x = 0.0, t = t, params = params)
        return if (result != null && result.isFinite()) result else fallback
    }

    fun numericalDerivative(
        expr: String,
        x: Double,
        t: Double,
        params: Map<String, Double>,
        h: Double = 1e-4
    ): Double? {
        if (!x.isFinite() || h <= 0.0) return null
        val yPlus = evalY(expr, x + h, t, params) ?: return null
        val yMinus = evalY(expr, x - h, t, params) ?: return null
        val slope = (yPlus - yMinus) / (2.0 * h)
        return if (slope.isFinite()) slope else null
    }

    fun computeRiemannRectangles(
        expr: String,
        xStart: Double,
        xEnd: Double,
        n: Int,
        style: IntegralStyle,
        t: Double,
        params: Map<String, Double>
    ): RiemannResult {
        val count = n.coerceIn(1, 180)
        val lo = min(xStart, xEnd)
        val hi = max(xStart, xEnd)
        val span = hi - lo
        if (!span.isFinite() || span <= 1e-9) {
            return RiemannResult(emptyList(), 0.0)
        }

        val sign = if (xEnd >= xStart) 1.0 else -1.0
        val width = span / count
        val rects = ArrayList<RectSpec>(count)
        var signedArea = 0.0

        for (i in 0 until count) {
            val x0 = lo + i * width
            val x1 = x0 + width
            val sampleX = when (style) {
                IntegralStyle.RIEMANN_LEFT -> x0
                IntegralStyle.RIEMANN_RIGHT -> x1
                IntegralStyle.RIEMANN_MIDPOINT,
                IntegralStyle.SMOOTH_AREA -> x0 + width * 0.5
            }
            val height = evalY(expr, sampleX, t, params) ?: continue
            if (kotlin.math.abs(height) > 1e4) continue
            rects.add(RectSpec(x0 = x0, x1 = x1, height = height))
            signedArea += height * width * sign
        }

        return RiemannResult(rects = rects, area = signedArea)
    }

    fun computeSmoothArea(
        expr: String,
        xStart: Double,
        xEnd: Double,
        samples: Int = 160,
        t: Double,
        params: Map<String, Double>
    ): Pair<List<Pair<Double, Double>>, Double> {
        val count = samples.coerceIn(16, 400)
        val lo = min(xStart, xEnd)
        val hi = max(xStart, xEnd)
        val span = hi - lo
        if (!span.isFinite() || span <= 1e-9) {
            return emptyList<Pair<Double, Double>>() to 0.0
        }

        val sign = if (xEnd >= xStart) 1.0 else -1.0
        val dx = span / count
        val points = ArrayList<Pair<Double, Double>>(count + 1)
        var signedArea = 0.0
        var prevX: Double? = null
        var prevY: Double? = null

        for (i in 0..count) {
            val x = lo + i * dx
            val y = evalY(expr, x, t, params)
            if (y == null || kotlin.math.abs(y) > 1e4) {
                prevX = null
                prevY = null
                continue
            }
            points.add(x to y)
            if (prevX != null && prevY != null) {
                signedArea += 0.5 * (prevY + y) * (x - prevX) * sign
            }
            prevX = x
            prevY = y
        }

        return points to signedArea
    }
}
