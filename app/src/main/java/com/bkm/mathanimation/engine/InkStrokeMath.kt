package com.bkm.mathanimation.engine

import com.bkm.mathanimation.model.InkStroke
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

object InkStrokeMath {

    private const val MAX_POINTS_PER_STROKE = 240

    /**
     * Appends (wx, wy) only if empty or at least [minSpacingWorld] away from the last point.
     */
    fun appendFilteredPoint(
        points: MutableList<Float>,
        wx: Float,
        wy: Float,
        minSpacingWorld: Float = 0.04f
    ) {
        val n = points.size
        if (n < 2) {
            points.add(wx)
            points.add(wy)
            return
        }
        val dx = wx - points[n - 2]
        val dy = wy - points[n - 1]
        if (dx * dx + dy * dy >= minSpacingWorld * minSpacingWorld) {
            points.add(wx)
            points.add(wy)
        }
    }

    /**
     * Applies lightweight Chaikin corner-cutting (preserving exact first & last endpoints)
     * and caps output at [MAX_POINTS_PER_STROKE] points for 60 fps rendering.
     */
    fun smoothStrokePoints(
        rawPoints: List<Float>,
        iterations: Int = 2,
        strength: Float = 0.6f
    ): List<Float> {
        val ptCount = rawPoints.size / 2
        if (ptCount <= 2 || iterations <= 0 || strength <= 0.01f) {
            return downsampleIfNeeded(rawPoints)
        }

        val cut = 0.25f * strength.coerceIn(0f, 1f)
        val keep = 1f - cut
        var current = rawPoints

        repeat(iterations.coerceIn(1, 3)) {
            val count = current.size / 2
            if (count <= 2) return@repeat
            val next = ArrayList<Float>((count * 2) * 2)

            // Preserve exact start endpoint
            next.add(current[0])
            next.add(current[1])

            for (i in 0 until count - 1) {
                val x0 = current[i * 2]
                val y0 = current[i * 2 + 1]
                val x1 = current[(i + 1) * 2]
                val y1 = current[(i + 1) * 2 + 1]

                if (i > 0) {
                    next.add(keep * x0 + cut * x1)
                    next.add(keep * y0 + cut * y1)
                }
                if (i < count - 2) {
                    next.add(cut * x0 + keep * x1)
                    next.add(cut * y0 + keep * y1)
                }
            }

            // Preserve exact end endpoint
            next.add(current[(count - 1) * 2])
            next.add(current[(count - 1) * 2 + 1])

            current = downsampleIfNeeded(next)
        }
        return current
    }

    private fun downsampleIfNeeded(pts: List<Float>): List<Float> {
        val count = pts.size / 2
        if (count <= MAX_POINTS_PER_STROKE) return pts

        val out = ArrayList<Float>(MAX_POINTS_PER_STROKE * 2)
        val lastIdx = count - 1
        for (i in 0 until MAX_POINTS_PER_STROKE) {
            val srcIdx = ((i.toFloat() / (MAX_POINTS_PER_STROKE - 1)) * lastIdx).toInt().coerceIn(0, lastIdx)
            out.add(pts[srcIdx * 2])
            out.add(pts[srcIdx * 2 + 1])
        }
        return out
    }

    /**
     * Computes world-space polyline length for each stroke (minimum 0.01f for single-tap dots).
     */
    fun computeStrokeLengths(strokes: List<InkStroke>): FloatArray {
        return FloatArray(strokes.size) { idx ->
            val pts = strokes[idx].points
            val count = pts.size / 2
            if (count < 2) {
                0.01f
            } else {
                var sum = 0f
                for (i in 0 until count - 1) {
                    val dx = pts[(i + 1) * 2] - pts[i * 2]
                    val dy = pts[(i + 1) * 2 + 1] - pts[i * 2 + 1]
                    sum += hypot(dx, dy)
                }
                sum.coerceAtLeast(0.01f)
            }
        }
    }

    /**
     * Returns the ID of the topmost stroke within [thresholdWorld] of (wx, wy), or null.
     */
    fun hitTestStroke(
        wx: Float,
        wy: Float,
        strokes: List<InkStroke>,
        thresholdWorld: Float = 0.28f
    ): String? {
        val threshSq = thresholdWorld * thresholdWorld
        for (i in strokes.lastIndex downTo 0) {
            val stroke = strokes[i]
            val pts = stroke.points
            val count = pts.size / 2
            if (count == 0) continue

            if (count == 1) {
                val dx = wx - pts[0]
                val dy = wy - pts[1]
                if (dx * dx + dy * dy <= threshSq) return stroke.id
                continue
            }

            for (seg in 0 until count - 1) {
                val distSq = pointToSegmentDistSq(
                    wx, wy,
                    pts[seg * 2], pts[seg * 2 + 1],
                    pts[(seg + 1) * 2], pts[(seg + 1) * 2 + 1]
                )
                if (distSq <= threshSq) return stroke.id
            }
        }
        return null
    }

    /**
     * Inverts a clip's resolved world transform to map a world XY point into clip-local coordinates.
     * Note: [EvaluatedTransform.rotationDeg] rotates clockwise on screen (i.e. -rotationDeg in world XY),
     * so inverting that rotation uses +rotationDeg radians.
     */
    fun worldToClipLocal(wx: Float, wy: Float, world: EvaluatedTransform): Pair<Float, Float> {
        val dx = wx - world.x
        val dy = wy - world.y
        val rad = Math.toRadians(world.rotationDeg.toDouble())
        val cosA = cos(rad).toFloat()
        val sinA = sin(rad).toFloat()
        val invScale = 1f / world.scale.coerceAtLeast(0.05f)
        val lx = (dx * cosA - dy * sinA) * invScale
        val ly = (dx * sinA + dy * cosA) * invScale
        return lx to ly
    }

    private fun pointToSegmentDistSq(
        px: Float, py: Float,
        ax: Float, ay: Float,
        bx: Float, by: Float
    ): Float {
        val abx = bx - ax
        val aby = by - ay
        val lenSq = abx * abx + aby * aby
        if (lenSq < 1e-8f) {
            val dx = px - ax
            val dy = py - ay
            return dx * dx + dy * dy
        }
        val t = (((px - ax) * abx + (py - ay) * aby) / lenSq).coerceIn(0f, 1f)
        val cx = ax + t * abx
        val cy = ay + t * aby
        val dx = px - cx
        val dy = py - cy
        return dx * dx + dy * dy
    }
}
