package com.bkm.mathanimation.engine

import com.bkm.mathanimation.model.CameraKeyframe
import com.bkm.mathanimation.model.MathClip
import com.bkm.mathanimation.model.applyEasing
import kotlin.math.pow

data class EvaluatedTransform(
    val x: Float,
    val y: Float,
    val scale: Float,
    val rotationDeg: Float
)

data class CameraState(
    val centerX: Float = 0f,
    val centerY: Float = 0f,
    val zoom: Float = 1f,
    val pitchDeg: Float = 55f,
    val yawDeg: Float = -45f,
    val perspectiveStrength: Float = 14f
)

object KeyframeEvaluator {

    fun evaluateClipTransform(clip: MathClip, clipLocalTimeSec: Float): EvaluatedTransform {
        val keyframes = clip.keyframes
        if (keyframes.isEmpty()) {
            return EvaluatedTransform(
                x = clip.x,
                y = clip.y,
                scale = clip.scale,
                rotationDeg = clip.rotationDeg
            )
        }

        val sorted = keyframes.sortedBy { it.timeOffsetSec }
        val first = sorted.first()
        if (clipLocalTimeSec <= first.timeOffsetSec) {
            return EvaluatedTransform(first.x, first.y, first.scale, first.rotationDeg)
        }

        val last = sorted.last()
        if (clipLocalTimeSec >= last.timeOffsetSec) {
            return EvaluatedTransform(last.x, last.y, last.scale, last.rotationDeg)
        }

        for (i in 0 until sorted.lastIndex) {
            val k0 = sorted[i]
            val k1 = sorted[i + 1]
            if (clipLocalTimeSec <= k1.timeOffsetSec) {
                val span = k1.timeOffsetSec - k0.timeOffsetSec
                if (span <= 1e-6f) {
                    return EvaluatedTransform(k1.x, k1.y, k1.scale, k1.rotationDeg)
                }
                val u = ((clipLocalTimeSec - k0.timeOffsetSec) / span).coerceIn(0f, 1f)
                val e = applyEasing(u, k0.easingToNext)
                return EvaluatedTransform(
                    x = lerp(k0.x, k1.x, e),
                    y = lerp(k0.y, k1.y, e),
                    scale = lerp(k0.scale, k1.scale, e),
                    rotationDeg = lerp(k0.rotationDeg, k1.rotationDeg, e)
                )
            }
        }

        return EvaluatedTransform(last.x, last.y, last.scale, last.rotationDeg)
    }

    fun evaluateCamera(
        keyframes: List<CameraKeyframe>,
        timeSec: Float,
        baseCamera: CameraState = CameraState()
    ): CameraState {
        if (keyframes.isEmpty()) {
            return CameraState(
                centerX = baseCamera.centerX,
                centerY = baseCamera.centerY,
                zoom = baseCamera.zoom.coerceAtLeast(0.1f),
                pitchDeg = baseCamera.pitchDeg,
                yawDeg = baseCamera.yawDeg,
                perspectiveStrength = baseCamera.perspectiveStrength.coerceAtLeast(4f)
            )
        }

        val sorted = keyframes.sortedBy { it.timeSec }
        val first = sorted.first()
        if (timeSec <= first.timeSec) {
            return CameraState(
                centerX = first.centerX,
                centerY = first.centerY,
                zoom = first.zoom.coerceAtLeast(0.1f),
                pitchDeg = first.pitchDeg,
                yawDeg = first.yawDeg,
                perspectiveStrength = first.perspectiveStrength.coerceAtLeast(4f)
            )
        }

        val last = sorted.last()
        if (timeSec >= last.timeSec) {
            return CameraState(
                centerX = last.centerX,
                centerY = last.centerY,
                zoom = last.zoom.coerceAtLeast(0.1f),
                pitchDeg = last.pitchDeg,
                yawDeg = last.yawDeg,
                perspectiveStrength = last.perspectiveStrength.coerceAtLeast(4f)
            )
        }

        for (i in 0 until sorted.lastIndex) {
            val k0 = sorted[i]
            val k1 = sorted[i + 1]
            if (timeSec <= k1.timeSec) {
                val span = k1.timeSec - k0.timeSec
                if (span <= 1e-6f) {
                    return CameraState(
                        centerX = k1.centerX,
                        centerY = k1.centerY,
                        zoom = k1.zoom.coerceAtLeast(0.1f),
                        pitchDeg = k1.pitchDeg,
                        yawDeg = k1.yawDeg,
                        perspectiveStrength = k1.perspectiveStrength.coerceAtLeast(4f)
                    )
                }
                val u = ((timeSec - k0.timeSec) / span).coerceIn(0f, 1f)
                val e = applyEasing(u, k0.easingToNext)

                val z0 = k0.zoom.coerceAtLeast(0.1f)
                val z1 = k1.zoom.coerceAtLeast(0.1f)
                val expZoom = (z0 * (z1 / z0).toDouble().pow(e.toDouble()).toFloat())
                    .coerceAtLeast(0.1f)

                return CameraState(
                    centerX = lerp(k0.centerX, k1.centerX, e),
                    centerY = lerp(k0.centerY, k1.centerY, e),
                    zoom = expZoom,
                    pitchDeg = lerp(k0.pitchDeg, k1.pitchDeg, e),
                    yawDeg = lerp(k0.yawDeg, k1.yawDeg, e),
                    perspectiveStrength = lerp(k0.perspectiveStrength, k1.perspectiveStrength, e)
                        .coerceAtLeast(4f)
                )
            }
        }

        return CameraState(
            centerX = last.centerX,
            centerY = last.centerY,
            zoom = last.zoom.coerceAtLeast(0.1f),
            pitchDeg = last.pitchDeg,
            yawDeg = last.yawDeg,
            perspectiveStrength = last.perspectiveStrength.coerceAtLeast(4f)
        )
    }

    private fun lerp(a: Float, b: Float, t: Float): Float = a + (b - a) * t
}
