package com.bkm.mathanimation.engine

import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

data class ProjectedPoint(
    val screenX: Float,
    val screenY: Float,
    val depth: Float,
    val scaleFactor: Float,
    val isVisible: Boolean
)

class Projection3D(
    val width: Int,
    val height: Int,
    val camera: CameraState,
    val is3DMode: Boolean,
    worldHeight: Float = WorldCoordinateMapper.DEFAULT_WORLD_HEIGHT
) {
    private val centerX = width * 0.5f
    private val centerY = height * 0.5f
    private val basePixelsPerUnit = height.toFloat() / worldHeight
    private val safeZoom = camera.zoom.coerceAtLeast(0.1f)
    private val perspDist = camera.perspectiveStrength.coerceAtLeast(4f)

    private val yawRad = Math.toRadians(camera.yawDeg.toDouble())
    private val pitchRad = Math.toRadians(camera.pitchDeg.toDouble())
    private val cosYaw = cos(yawRad).toFloat()
    private val sinYaw = sin(yawRad).toFloat()
    private val cosPitch = cos(pitchRad).toFloat()
    private val sinPitch = sin(pitchRad).toFloat()

    /**
     * Projects world (wx, wy, wz) to screen coordinates.
     * In 2D mode, returns the exact orthographic mapping with depth=0, scaleFactor=1.
     */
    fun project3D(wx: Float, wy: Float, wz: Float = 0f): ProjectedPoint {
        if (!is3DMode) {
            val sx = centerX + ((wx - camera.centerX) * safeZoom) * basePixelsPerUnit
            val sy = centerY - ((wy - camera.centerY) * safeZoom) * basePixelsPerUnit
            return ProjectedPoint(
                screenX = sx,
                screenY = sy,
                depth = 0f,
                scaleFactor = 1f,
                isVisible = true
            )
        }

        val dx = wx - camera.centerX
        val dy = wy - camera.centerY
        val dz = wz

        // 1. Yaw rotation around Z-axis
        val x1 = dx * cosYaw - dy * sinYaw
        val y1 = dx * sinYaw + dy * cosYaw
        val z1 = dz

        // 2. Pitch rotation around X-axis (0° = top-down XY, 60° = 3B1B angle, 90° = side)
        val camX = x1
        val camY = y1 * cosPitch + z1 * sinPitch
        val camZ = -y1 * sinPitch + z1 * cosPitch

        // 3. Perspective division (positive depth = farther from camera)
        val camDist = perspDist - camZ
        if (camDist <= 0.5f) {
            return ProjectedPoint(0f, 0f, depth = camDist, scaleFactor = 0f, isVisible = false)
        }

        val perspFactor = perspDist / camDist
        val totalScale = perspFactor * safeZoom * basePixelsPerUnit

        return ProjectedPoint(
            screenX = centerX + camX * totalScale,
            screenY = centerY - camY * totalScale,
            depth = camDist,
            scaleFactor = perspFactor,
            isVisible = true
        )
    }

    /**
     * Exact ray-plane intersection with z = 0 in 3D mode (or exact 2D inverse in 2D mode)
     * so tapping/dragging objects on the XY plane tracks the finger accurately.
     */
    fun screenToWorldOnXYPlane(px: Float, py: Float): Pair<Float, Float> {
        val u = (px - centerX) / (basePixelsPerUnit * safeZoom)
        val v = (centerY - py) / (basePixelsPerUnit * safeZoom)

        if (!is3DMode) {
            return (camera.centerX + u) to (camera.centerY + v)
        }

        // Solve v = (y1 * cosPitch * D) / (D + y1 * sinPitch) for y1 on z = 0
        val denom = perspDist * cosPitch - v * sinPitch
        if (abs(denom) < 1e-4f) {
            return camera.centerX to camera.centerY
        }
        val y1 = (v * perspDist) / denom
        val x1 = u * ((perspDist + y1 * sinPitch) / perspDist)

        // Inverse yaw rotation around Z (-yawRad)
        val dx = x1 * cosYaw + y1 * sinYaw
        val dy = -x1 * sinYaw + y1 * cosYaw

        return (camera.centerX + dx) to (camera.centerY + dy)
    }
}
