package com.bkm.mathanimation.engine

import com.bkm.mathanimation.model.NumberLineUnitFormat
import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.round

object NumberLineMath {

    private const val MAX_MAJOR_TICKS = 80

    /**
     * Maps a numeric value in [minVal, maxVal] to local X in [-visualLength/2, +visualLength/2].
     */
    fun valueToLocalX(
        value: Float,
        minVal: Float,
        maxVal: Float,
        visualLength: Float
    ): Float {
        val span = (maxVal - minVal).coerceAtLeast(0.01f)
        val clampedLen = visualLength.coerceIn(2f, 18f)
        val u = (value - minVal) / span
        return -clampedLen * 0.5f + u * clampedLen
    }

    /**
     * Generates evenly spaced major tick values inside [minVal, maxVal] anchored to multiples
     * of [step], capped at [MAX_MAJOR_TICKS] to stay responsive at 60 fps.
     */
    fun generateTickValues(minVal: Float, maxVal: Float, step: Float): List<Float> {
        if (maxVal <= minVal) return listOf(minVal)
        var effectiveStep = step.coerceAtLeast(0.1f)

        var kStart = ceil(((minVal - 1e-4f) / effectiveStep).toDouble()).toInt()
        var kEnd = floor(((maxVal + 1e-4f) / effectiveStep).toDouble()).toInt()
        val count = kEnd - kStart + 1

        if (count > MAX_MAJOR_TICKS) {
            val multiplier = ceil(count.toDouble() / MAX_MAJOR_TICKS).toInt().coerceAtLeast(2)
            effectiveStep *= multiplier
            kStart = ceil(((minVal - 1e-4f) / effectiveStep).toDouble()).toInt()
            kEnd = floor(((maxVal + 1e-4f) / effectiveStep).toDouble()).toInt()
        }

        if (kEnd < kStart) return emptyList()

        val ticks = ArrayList<Float>(kEnd - kStart + 1)
        for (k in kStart..kEnd) {
            val raw = k * effectiveStep
            val snapped = if (abs(raw) < 1e-4f) 0f else raw
            if (snapped >= minVal - 1e-3f && snapped <= maxVal + 1e-3f) {
                ticks.add(snapped)
            }
        }
        return ticks
    }

    /**
     * Formats a tick or pointer value cleanly according to [format], never emitting "-0".
     */
    fun formatTickLabel(value: Float, format: NumberLineUnitFormat): String {
        if (!value.isFinite() || abs(value) < 1e-4f) return "0"

        return when (format) {
            NumberLineUnitFormat.INTEGER -> {
                val rounded = round(value)
                if (abs(value - rounded) < 1e-3f) {
                    rounded.toInt().toString()
                } else {
                    String.format(Locale.US, "%.1f", value)
                }
            }

            NumberLineUnitFormat.DECIMAL -> formatTrimmedDecimal(value)

            NumberLineUnitFormat.PI_MULTIPLES -> {
                val k = value / PI.toFloat()
                val nearestInt = round(k).toInt()
                if (abs(k - nearestInt) <= 0.03f) {
                    return when (nearestInt) {
                        0 -> "0"
                        1 -> "π"
                        -1 -> "-π"
                        else -> "${nearestInt}π"
                    }
                }
                val nearestHalfNum = round(k * 2f).toInt()
                if (nearestHalfNum % 2 != 0 && abs(k - nearestHalfNum * 0.5f) <= 0.03f) {
                    return when (nearestHalfNum) {
                        1 -> "π/2"
                        -1 -> "-π/2"
                        else -> "${nearestHalfNum}π/2"
                    }
                }
                formatTrimmedDecimal(value)
            }
        }
    }

    private fun formatTrimmedDecimal(value: Float): String {
        if (abs(value) < 1e-4f) return "0"
        val formatted = String.format(Locale.US, "%.2f", value)
            .trimEnd('0')
            .trimEnd('.')
        return if (formatted == "-0" || formatted.isEmpty()) "0" else formatted
    }
}
