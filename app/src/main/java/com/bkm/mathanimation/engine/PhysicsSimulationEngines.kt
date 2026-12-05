package com.bkm.mathanimation.engine

import android.graphics.Bitmap
import android.graphics.Color
import android.util.LruCache
import net.objecthunter.exp4j.Expression
import net.objecthunter.exp4j.ExpressionBuilder
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

// ============================================================================
// 1. UNIVERSAL RK4 ODE TRAJECTORY CACHE (Lorenz, Springs, Pendulums, Orbits)
// ============================================================================

data class OdeCacheKey(
    val dxDtExpr: String,
    val dyDtExpr: String,
    val dzDtExpr: String,
    val x0: Float,
    val y0: Float,
    val z0: Float,
    val dt: Float,
    val totalSteps: Int,
    val paramSnapshotHash: Int
)

/**
 * Result buffer holding packed [x0, y0, z0, x1, y1, z1, ...] coordinates
 * and the exact number of valid points before any divergence guard triggered.
 */
class OdeTrajectoryData(
    val points: FloatArray,
    val validPointCount: Int
)

object OdeTrajectoryCache {
    private const val MAX_DIVERGENCE_SQ = 1e8
    private val cache = LruCache<OdeCacheKey, OdeTrajectoryData>(16)

    /**
     * Returns a deterministically integrated RK4 trajectory from t = 0..totalSteps*dt.
     * Cached in LruCache(16) for instant 60 fps forward/backward scrubbing.
     */
    fun getOrCompute(
        dxDtExpr: String,
        dyDtExpr: String,
        dzDtExpr: String,
        x0: Float,
        y0: Float,
        z0: Float,
        rawDt: Float,
        totalSteps: Int,
        params: Map<String, Double>
    ): OdeTrajectoryData {
        val dt = rawDt.coerceIn(0.002f, 0.05f)
        val steps = totalSteps.coerceIn(100, 12000)
        val key = OdeCacheKey(
            dxDtExpr = dxDtExpr,
            dyDtExpr = dyDtExpr,
            dzDtExpr = dzDtExpr,
            x0 = x0,
            y0 = y0,
            z0 = z0,
            dt = dt,
            totalSteps = steps,
            paramSnapshotHash = hashParams(params)
        )
        cache.get(key)?.let { return it }

        val computed = integrateRk4(
            dxDtExpr, dyDtExpr, dzDtExpr,
            x0.toDouble(), y0.toDouble(), z0.toDouble(),
            dt.toDouble(), steps, params
        )
        cache.put(key, computed)
        return computed
    }

    fun clear() {
        cache.evictAll()
    }

    /**
     * Evaluates instantaneous velocity (dx/dt, dy/dt, dz/dt) at a single state for velocity arrows.
     */
    fun evaluateVelocity(
        dxDtExpr: String,
        dyDtExpr: String,
        dzDtExpr: String,
        x: Double,
        y: Double,
        z: Double,
        t: Double,
        params: Map<String, Double>
    ): FloatArray {
        val varNames = buildVarNames(params, "x", "y", "z", "t")
        val ex = compileSafe(dxDtExpr, varNames) ?: return floatArrayOf(0f, 0f, 0f)
        val ey = compileSafe(dyDtExpr, varNames) ?: return floatArrayOf(0f, 0f, 0f)
        val ez = compileSafe(dzDtExpr, varNames) ?: return floatArrayOf(0f, 0f, 0f)
        applyParams(ex, params)
        applyParams(ey, params)
        applyParams(ez, params)
        val vx = eval3D(ex, x, y, z, t)
        val vy = eval3D(ey, x, y, z, t)
        val vz = eval3D(ez, x, y, z, t)
        return floatArrayOf(
            if (vx.isFinite()) vx.toFloat() else 0f,
            if (vy.isFinite()) vy.toFloat() else 0f,
            if (vz.isFinite()) vz.toFloat() else 0f
        )
    }

    private fun integrateRk4(
        dxDtExpr: String,
        dyDtExpr: String,
        dzDtExpr: String,
        x0: Double,
        y0: Double,
        z0: Double,
        dt: Double,
        steps: Int,
        params: Map<String, Double>
    ): OdeTrajectoryData {
        val points = FloatArray((steps + 1) * 3)
        points[0] = x0.toFloat()
        points[1] = y0.toFloat()
        points[2] = z0.toFloat()

        val varNames = buildVarNames(params, "x", "y", "z", "t")
        val ex = compileSafe(dxDtExpr, varNames) ?: return OdeTrajectoryData(points, 1)
        val ey = compileSafe(dyDtExpr, varNames) ?: return OdeTrajectoryData(points, 1)
        val ez = compileSafe(dzDtExpr, varNames) ?: return OdeTrajectoryData(points, 1)

        applyParams(ex, params)
        applyParams(ey, params)
        applyParams(ez, params)

        var x = x0
        var y = y0
        var z = z0
        var t = 0.0
        val halfDt = dt * 0.5
        val sixthDt = dt / 6.0
        var validCount = 1

        for (i in 1..steps) {
            val k1x = eval3D(ex, x, y, z, t)
            val k1y = eval3D(ey, x, y, z, t)
            val k1z = eval3D(ez, x, y, z, t)

            val x2 = x + halfDt * k1x
            val y2 = y + halfDt * k1y
            val z2 = z + halfDt * k1z
            val tHalf = t + halfDt
            val k2x = eval3D(ex, x2, y2, z2, tHalf)
            val k2y = eval3D(ey, x2, y2, z2, tHalf)
            val k2z = eval3D(ez, x2, y2, z2, tHalf)

            val x3 = x + halfDt * k2x
            val y3 = y + halfDt * k2y
            val z3 = z + halfDt * k2z
            val k3x = eval3D(ex, x3, y3, z3, tHalf)
            val k3y = eval3D(ey, x3, y3, z3, tHalf)
            val k3z = eval3D(ez, x3, y3, z3, tHalf)

            val x4 = x + dt * k3x
            val y4 = y + dt * k3y
            val z4 = z + dt * k3z
            val tNext = t + dt
            val k4x = eval3D(ex, x4, y4, z4, tNext)
            val k4y = eval3D(ey, x4, y4, z4, tNext)
            val k4z = eval3D(ez, x4, y4, z4, tNext)

            val nx = x + sixthDt * (k1x + 2.0 * k2x + 2.0 * k3x + k4x)
            val ny = y + sixthDt * (k1y + 2.0 * k2y + 2.0 * k3y + k4y)
            val nz = z + sixthDt * (k1z + 2.0 * k2z + 2.0 * k3z + k4z)

            if (!nx.isFinite() || !ny.isFinite() || !nz.isFinite() ||
                (nx * nx + ny * ny + nz * nz) > MAX_DIVERGENCE_SQ
            ) {
                break
            }

            x = nx
            y = ny
            z = nz
            t = tNext

            val idx = i * 3
            points[idx] = x.toFloat()
            points[idx + 1] = y.toFloat()
            points[idx + 2] = z.toFloat()
            validCount = i + 1
        }

        return OdeTrajectoryData(points, validCount)
    }

    private fun eval3D(expr: Expression, x: Double, y: Double, z: Double, t: Double): Double {
        return try {
            expr.setVariable("x", x)
            expr.setVariable("y", y)
            expr.setVariable("z", z)
            expr.setVariable("t", t)
            val v = expr.evaluate()
            if (v.isFinite()) v else Double.NaN
        } catch (_: Exception) {
            Double.NaN
        }
    }

    private fun hashParams(params: Map<String, Double>): Int {
        var h = 17
        for ((k, v) in params.entries.sortedBy { it.key }) {
            h = 31 * h + k.hashCode()
            h = 31 * h + (v * 10000.0).roundToInt()
        }
        return h
    }
}

// ============================================================================
// 2. DETERMINISTIC VECTOR FIELD EVALUATOR & RK2 STREAMLINES
// ============================================================================

class CompiledVectorField(
    private val fxExpr: Expression,
    private val fyExpr: Expression
) {
    fun eval(x: Double, y: Double, t: Double, out: DoubleArray): Boolean {
        return try {
            fxExpr.setVariable("x", x)
            fxExpr.setVariable("y", y)
            fxExpr.setVariable("t", t)
            fyExpr.setVariable("x", x)
            fyExpr.setVariable("y", y)
            fyExpr.setVariable("t", t)
            val fx = fxExpr.evaluate()
            val fy = fyExpr.evaluate()
            if (!fx.isFinite() || !fy.isFinite()) return false
            out[0] = fx
            out[1] = fy
            true
        } catch (_: Exception) {
            false
        }
    }
}

object VectorFieldEngine {
    const val STREAMLINE_CYCLE_SEC = 2.5f
    const val STREAMLINE_STEPS = 10

    fun compile(
        fxStr: String,
        fyStr: String,
        params: Map<String, Double>
    ): CompiledVectorField? {
        val varNames = buildVarNames(params, "x", "y", "t")
        val ex = compileSafe(fxStr, varNames) ?: return null
        val ey = compileSafe(fyStr, varNames) ?: return null
        applyParams(ex, params)
        applyParams(ey, params)
        return CompiledVectorField(ex, ey)
    }

    /**
     * Deterministic Halton-like quasi-random seed in [0, 1] for index i.
     */
    fun seedX(index: Int): Float = halton(index + 1, 2)
    fun seedY(index: Int): Float = halton(index + 1, 3)
    fun seedPhase(index: Int): Float = halton(index + 1, 5) * STREAMLINE_CYCLE_SEC

    private fun halton(index: Int, base: Int): Float {
        var f = 1f
        var r = 0f
        var i = index
        while (i > 0) {
            f /= base.toFloat()
            r += f * (i % base)
            i /= base
        }
        return r
    }

    /**
     * Integrates a single streamline particle deterministically from its seed over [0..cycleTime]
     * using RK2 midpoint steps, writing (x, y) pairs into [outPoints] (size >= (steps+1)*2).
     * Returns number of valid points written.
     */
    fun traceStreamlineRk2(
        field: CompiledVectorField,
        startX: Double,
        startY: Double,
        simTime: Double,
        cycleTime: Double,
        steps: Int,
        outPoints: FloatArray,
        scratch: DoubleArray
    ): Int {
        if (cycleTime <= 1e-4) return 0
        val dt = cycleTime / steps
        var x = startX
        var y = startY
        outPoints[0] = x.toFloat()
        outPoints[1] = y.toFloat()
        var count = 1

        for (s in 1..steps) {
            if (!field.eval(x, y, simTime, scratch)) break
            var fx1 = scratch[0]
            var fy1 = scratch[1]
            val mag1 = hypot(fx1, fy1)
            if (mag1 > 12.0) {
                val scale = 12.0 / mag1
                fx1 *= scale
                fy1 *= scale
            }

            val midX = x + 0.5 * dt * fx1
            val midY = y + 0.5 * dt * fy1
            if (!field.eval(midX, midY, simTime, scratch)) break
            var fx2 = scratch[0]
            var fy2 = scratch[1]
            val mag2 = hypot(fx2, fy2)
            if (mag2 > 12.0) {
                val scale = 12.0 / mag2
                fx2 *= scale
                fy2 *= scale
            }

            x += dt * fx2
            y += dt * fy2
            if (!x.isFinite() || !y.isFinite() || abs(x) > 1e4 || abs(y) > 1e4) break

            outPoints[s * 2] = x.toFloat()
            outPoints[s * 2 + 1] = y.toFloat()
            count = s + 1
        }
        return count
    }

    /**
     * Maps field magnitude to Blue -> Teal -> Yellow -> Red (Manim / 3B1B style).
     */
    fun magnitudeToColor(mag: Double): Int {
        val t = (mag / (mag + 2.5)).toFloat().coerceIn(0f, 1f)
        return when {
            t < 0.333f -> lerpColor(0xFF3B82F6.toInt(), 0xFF2DD4BF.toInt(), t / 0.333f)
            t < 0.666f -> lerpColor(0xFF2DD4BF.toInt(), 0xFFFACC15.toInt(), (t - 0.333f) / 0.333f)
            else -> lerpColor(0xFFFACC15.toInt(), 0xFFEF4444.toInt(), (t - 0.666f) / 0.334f)
        }
    }
}

// ============================================================================
// 3. ZERO-GC 2D WAVE INTERFERENCE BITMAP & PHASOR DETECTOR ENGINE
// ============================================================================

class WaveInterferenceRenderer {
    private var previewBitmap: Bitmap? = null
    private var previewPixels: IntArray? = null

    private var exportBitmap: Bitmap? = null
    private var exportPixels: IntArray? = null

    private val slitYBuffer = FloatArray(5)

    fun release() {
        previewBitmap?.let { if (!it.isRecycled) it.recycle() }
        previewBitmap = null
        previewPixels = null
        exportBitmap?.let { if (!it.isRecycled) it.recycle() }
        exportBitmap = null
        exportPixels = null
    }

    companion object {
        const val PREVIEW_W = 160
        const val PREVIEW_H = 96
        const val EXPORT_W = 320
        const val EXPORT_H = 192
        const val WORLD_Y_MIN = -3.5f
        const val WORLD_Y_MAX = 3.5f
    }

    /**
     * Populates [outSlitYs] with effective point-source Y positions.
     * - For 2..4 slits: exact slit centers spaced by [slitSeparation].
     * - For 1 slit: 5 Huygens sub-sources across aperture width [slitSeparation]
     *   so Single-Slit Diffraction produces an authentic sinc^2 pattern.
     */
    fun computeSourcePositions(slitCount: Int, slitSeparation: Float, outSlitYs: FloatArray): Int {
        val clamped = slitCount.coerceIn(1, 4)
        val gap = slitSeparation.coerceIn(0.2f, 5.0f)
        if (clamped == 1) {
            val n = 5
            val step = gap / (n - 1)
            val start = -gap * 0.5f
            for (i in 0 until n) outSlitYs[i] = start + i * step
            return n
        }
        val halfSpan = (clamped - 1) * 0.5f
        for (i in 0 until clamped) {
            outSlitYs[i] = (i - halfSpan) * gap
        }
        return clamped
    }

    /**
     * Renders the 2D circular wave interference field into a reused Bitmap with zero per-frame GC.
     */
    fun renderWaveBitmap(
        slitCount: Int,
        slitSeparation: Float,
        wavelength: Float,
        waveSpeed: Float,
        barrierX: Float,
        screenX: Float,
        timeSec: Float,
        positiveColorHex: Long,
        negativeColorHex: Long,
        isExportMode: Boolean
    ): Bitmap {
        val w = if (isExportMode) EXPORT_W else PREVIEW_W
        val h = if (isExportMode) EXPORT_H else PREVIEW_H

        val bmp: Bitmap
        val pixels: IntArray
        if (isExportMode) {
            if (exportBitmap == null || exportBitmap?.width != w || exportBitmap?.height != h) {
                exportBitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
                exportPixels = IntArray(w * h)
            }
            bmp = exportBitmap!!
            pixels = exportPixels!!
        } else {
            if (previewBitmap == null || previewBitmap?.width != w || previewBitmap?.height != h) {
                previewBitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
                previewPixels = IntArray(w * h)
            }
            bmp = previewBitmap!!
            pixels = previewPixels!!
        }

        val lam = wavelength.coerceIn(0.2f, 3.0f)
        val k = (2.0 * PI / lam).toFloat()
        val omegaT = k * waveSpeed * timeSec

        val sourceCount = computeSourcePositions(slitCount, slitSeparation, slitYBuffer)
        val invNorm = 1.0f / max(1f, sourceCount * 0.62f)

        val posColor = positiveColorHex.toInt()
        val posR = Color.red(posColor)
        val posG = Color.green(posColor)
        val posB = Color.blue(posColor)

        val negColor = negativeColorHex.toInt()
        val negR = Color.red(negColor)
        val negG = Color.green(negColor)
        val negB = Color.blue(negColor)

        val xSpan = (screenX - barrierX).coerceAtLeast(0.5f)
        val ySpan = WORLD_Y_MAX - WORLD_Y_MIN
        val dxStep = xSpan / (w - 1)
        val dyStep = ySpan / (h - 1)

        var rowIdx = 0
        for (py in 0 until h) {
            val wy = WORLD_Y_MAX - py * dyStep
            for (px in 0 until w) {
                val wx = barrierX + px * dxStep
                val dx = wx - barrierX
                val dxSq = dx * dx

                var amp = 0f
                for (s in 0 until sourceCount) {
                    val dy = wy - slitYBuffer[s]
                    val r = sqrt(dxSq + dy * dy)
                    amp += (cos((k * r - omegaT).toDouble()) / sqrt(r + 0.35)).toFloat()
                }

                val norm = (amp * invNorm).coerceIn(-1f, 1f)
                pixels[rowIdx + px] = if (norm >= 0f) {
                    Color.argb(
                        235,
                        (posR * norm).toInt(),
                        (posG * norm).toInt(),
                        (posB * norm).toInt()
                    )
                } else {
                    val t = -norm
                    Color.argb(
                        235,
                        (negR * t).toInt(),
                        (negG * t).toInt(),
                        (negB * t).toInt()
                    )
                }
            }
            rowIdx += w
        }

        bmp.setPixels(pixels, 0, w, 0, 0, w, h)
        return bmp
    }

    /**
     * Exact time-averaged interference intensity I(y) in [0..1] along screenX using phasor sum:
     * I(y) = |(sum cos(k*r_s), sum sin(k*r_s))|^2 / N^2
     */
    fun computePhasorIntensity(
        wy: Float,
        barrierX: Float,
        screenX: Float,
        slitCount: Int,
        slitSeparation: Float,
        wavelength: Float
    ): Float {
        val lam = wavelength.coerceIn(0.2f, 3.0f)
        val k = 2.0 * PI / lam
        val sourceCount = computeSourcePositions(slitCount, slitSeparation, slitYBuffer)
        val dx = (screenX - barrierX).toDouble()
        val dxSq = dx * dx

        var sumCos = 0.0
        var sumSin = 0.0
        for (s in 0 until sourceCount) {
            val dy = (wy - slitYBuffer[s]).toDouble()
            val r = sqrt(dxSq + dy * dy)
            val phase = k * r
            sumCos += cos(phase)
            sumSin += sin(phase)
        }
        val magSq = sumCos * sumCos + sumSin * sumSin
        return (magSq / (sourceCount * sourceCount)).toFloat().coerceIn(0f, 1f)
    }
}

// ============================================================================
// SHARED EXPRESSION & COLOR HELPERS
// ============================================================================

fun evalScalarExpr(exprStr: String, params: Map<String, Double>, fallback: Float): Float {
    val trimmed = exprStr.trim()
    trimmed.toFloatOrNull()?.let { return it }
    return try {
        val varNames = buildVarNames(params, "t")
        val expr = compileSafe(trimmed, varNames) ?: return fallback
        applyParams(expr, params)
        expr.setVariable("t", 0.0)
        val v = expr.evaluate()
        if (v.isFinite()) v.toFloat() else fallback
    } catch (_: Exception) {
        fallback
    }
}

fun lerpColor(startColor: Int, endColor: Int, fraction: Float): Int {
    val t = fraction.coerceIn(0f, 1f)
    val a = (Color.alpha(startColor) + (Color.alpha(endColor) - Color.alpha(startColor)) * t).toInt()
    val r = (Color.red(startColor) + (Color.red(endColor) - Color.red(startColor)) * t).toInt()
    val g = (Color.green(startColor) + (Color.green(endColor) - Color.green(startColor)) * t).toInt()
    val b = (Color.blue(startColor) + (Color.blue(endColor) - Color.blue(startColor)) * t).toInt()
    return Color.argb(a, r, g, b)
}

private fun buildVarNames(params: Map<String, Double>, vararg builtins: String): Set<String> {
    val set = HashSet<String>(builtins.size + params.size)
    for (b in builtins) set.add(b)
    for (k in params.keys) set.add(k)
    return set
}

private fun compileSafe(exprStr: String, varNames: Set<String>): Expression? {
    val trimmed = exprStr.trim()
    if (trimmed.isEmpty()) return null
    val normalized = trimmed
        .replace("×", "*")
        .replace("÷", "/")
        .replace("−", "-")
        .replace("π", "pi")
        .replace("√(", "sqrt(")
        .replace("∛(", "cbrt(")
    return try {
        val builder = ExpressionBuilder(normalized)
        if (varNames.isNotEmpty()) builder.variables(varNames)
        builder.build()
    } catch (_: Exception) {
        null
    }
}

private fun applyParams(expr: Expression, params: Map<String, Double>) {
    for ((k, v) in params) {
        if (v.isFinite()) expr.setVariable(k, v)
    }
}
