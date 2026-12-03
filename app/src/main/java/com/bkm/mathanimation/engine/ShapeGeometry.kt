package com.bkm.mathanimation.engine

import com.bkm.mathanimation.model.ShapeType
import kotlin.math.PI
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.sin

object ShapeGeometry {

    const val DEFAULT_SAMPLE_COUNT = 96

    fun sampleClosedShapePoints(
        shapeType: ShapeType,
        paramA: Float,
        paramB: Float,
        sides: Float,
        sampleCount: Int = DEFAULT_SAMPLE_COUNT
    ): List<Pair<Float, Float>> {
        val count = sampleCount.coerceAtLeast(12)
        val rA = paramA.coerceAtLeast(0.05f)
        val rB = paramB.coerceAtLeast(0.05f)

        return when (shapeType) {
            ShapeType.CIRCLE -> {
                List(count) { i ->
                    val angle = 2.0 * PI * i / count
                    (rA * cos(angle)).toFloat() to (rA * sin(angle)).toFloat()
                }
            }

            ShapeType.RECTANGLE -> {
                val loop = listOf(
                    rA to 0f,
                    rA to rB,
                    -rA to rB,
                    -rA to -rB,
                    rA to -rB,
                    rA to 0f
                )
                resampleClosedPolyline(loop, count)
            }

            ShapeType.POLYGON -> {
                val clamped = sides.coerceIn(3f, 64f)
                val s0 = floor(clamped).toInt()
                val s1 = ceil(clamped).toInt()
                val pts0 = sampleRegularPolygon(rA, s0, count)
                if (s0 == s1) {
                    pts0
                } else {
                    val pts1 = sampleRegularPolygon(rA, s1, count)
                    lerpPoints(pts0, pts1, clamped - s0)
                }
            }

            ShapeType.STAR -> {
                val clamped = sides.coerceIn(3f, 64f)
                val s0 = floor(clamped).toInt()
                val s1 = ceil(clamped).toInt()
                val pts0 = sampleStar(rA, s0, count)
                if (s0 == s1) {
                    pts0
                } else {
                    val pts1 = sampleStar(rA, s1, count)
                    lerpPoints(pts0, pts1, clamped - s0)
                }
            }

            ShapeType.LINE, ShapeType.ARROW -> {
                val loop = listOf(
                    rA to 0f,
                    -rA to 0f,
                    rA to 0f
                )
                resampleClosedPolyline(loop, count)
            }
        }
    }

    fun lerpPoints(
        from: List<Pair<Float, Float>>,
        to: List<Pair<Float, Float>>,
        progress: Float
    ): List<Pair<Float, Float>> {
        val n = min(from.size, to.size)
        if (n == 0) return emptyList()
        val p = progress.coerceIn(0f, 1f)
        return List(n) { i ->
            val (x0, y0) = from[i]
            val (x1, y1) = to[i]
            (x0 + (x1 - x0) * p) to (y0 + (y1 - y0) * p)
        }
    }

    private fun sampleRegularPolygon(radius: Float, n: Int, sampleCount: Int): List<Pair<Float, Float>> {
        val verts = List(n + 1) { k ->
            val angle = 2.0 * PI * (k % n) / n
            (radius * cos(angle)).toFloat() to (radius * sin(angle)).toFloat()
        }
        return resampleClosedPolyline(verts, sampleCount)
    }

    private fun sampleStar(outerRadius: Float, points: Int, sampleCount: Int): List<Pair<Float, Float>> {
        val innerRadius = outerRadius * 0.45f
        val totalVerts = points * 2
        val verts = List(totalVerts + 1) { k ->
            val idx = k % totalVerts
            val r = if (idx % 2 == 0) outerRadius else innerRadius
            val angle = PI * idx / points
            (r * cos(angle)).toFloat() to (r * sin(angle)).toFloat()
        }
        return resampleClosedPolyline(verts, sampleCount)
    }

    private fun resampleClosedPolyline(
        closedVertices: List<Pair<Float, Float>>,
        sampleCount: Int
    ): List<Pair<Float, Float>> {
        if (closedVertices.size < 2) return List(sampleCount) { 0f to 0f }
        val segCount = closedVertices.size - 1
        val cumLen = FloatArray(segCount + 1)
        for (i in 0 until segCount) {
            val (x0, y0) = closedVertices[i]
            val (x1, y1) = closedVertices[i + 1]
            cumLen[i + 1] = cumLen[i] + hypot(x1 - x0, y1 - y0)
        }
        val totalLen = cumLen[segCount]
        if (totalLen <= 1e-6f) return List(sampleCount) { closedVertices[0] }

        val result = ArrayList<Pair<Float, Float>>(sampleCount)
        var segIdx = 0
        for (i in 0 until sampleCount) {
            val target = (i.toFloat() / sampleCount) * totalLen
            while (segIdx < segCount - 1 && cumLen[segIdx + 1] < target) {
                segIdx++
            }
            val segStart = cumLen[segIdx]
            val segEnd = cumLen[segIdx + 1]
            val segLen = (segEnd - segStart).coerceAtLeast(1e-6f)
            val frac = ((target - segStart) / segLen).coerceIn(0f, 1f)
            val (x0, y0) = closedVertices[segIdx]
            val (x1, y1) = closedVertices[segIdx + 1]
            result.add((x0 + (x1 - x0) * frac) to (y0 + (y1 - y0) * frac))
        }
        return result
    }
}
