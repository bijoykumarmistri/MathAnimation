package com.bkm.mathanimation.engine

import kotlin.math.min

/**
 * Resolution-independent mapper between mathematical world coordinates
 * (Y-up, origin at screen center) and Android Canvas pixel coordinates (Y-down).
 *
 * Guarantees identical framing across live Compose preview and 1920x1080 MediaCodec export.
 */
class WorldCoordinateMapper(
    val width: Int,
    val height: Int,
    val camera: CameraState = CameraState(),
    val is3DMode: Boolean = false,
    val worldHeight: Float = DEFAULT_WORLD_HEIGHT
) {
    val projection = Projection3D(width, height, camera, is3DMode, worldHeight)

    private val basePixelsPerUnit: Float = height.toFloat() / worldHeight
    private val safeZoom: Float = camera.zoom.coerceAtLeast(0.1f)

    val pixelsPerUnit: Float = basePixelsPerUnit * safeZoom
    val worldWidth: Float = width.toFloat() / basePixelsPerUnit

    val halfWorldWidth: Float = worldWidth * 0.5f
    val halfWorldHeight: Float = worldHeight * 0.5f

    // Exact visible world bounds under current camera pan & zoom
    val visibleMinX: Float = camera.centerX - (width * 0.5f) / pixelsPerUnit
    val visibleMaxX: Float = camera.centerX + (width * 0.5f) / pixelsPerUnit
    val visibleMinY: Float = camera.centerY - (height * 0.5f) / pixelsPerUnit
    val visibleMaxY: Float = camera.centerY + (height * 0.5f) / pixelsPerUnit

    private val centerX: Float = width * 0.5f
    private val centerY: Float = height * 0.5f

    /** Scale factor relative to 1080p so stroke widths and font sizes stay visually identical. */
    val resolutionScale: Float = height.toFloat() / 1080f

    fun project3D(wx: Float, wy: Float, wz: Float = 0f): ProjectedPoint =
        projection.project3D(wx, wy, wz)

    fun screenToWorldOnXYPlane(px: Float, py: Float): Pair<Float, Float> =
        projection.screenToWorldOnXYPlane(px, py)

    fun worldToScreenX(wx: Float): Float =
        centerX + ((wx - camera.centerX) * safeZoom) * basePixelsPerUnit

    fun worldToScreenY(wy: Float): Float =
        centerY - ((wy - camera.centerY) * safeZoom) * basePixelsPerUnit

    fun screenToWorldX(sx: Float): Float =
        camera.centerX + (sx - centerX) / (basePixelsPerUnit * safeZoom)

    fun screenToWorldY(sy: Float): Float =
        camera.centerY + (centerY - sy) / (basePixelsPerUnit * safeZoom)

    fun worldLengthToPx(units: Float): Float = units * pixelsPerUnit

    fun pxAt1080p(px: Float): Float = px * resolutionScale

    /**
     * Applies an interpolated 2x2 linear transformation matrix from Identity ((1,0), (0,1))
     * to (iHat = (a, c), jHat = (b, d)) at normalized [progress] in [0f, 1f].
     * Writes transformed world coordinates into [outWorld] (size >= 2) to avoid per-frame allocations.
     */
    fun transformWorldPoint(
        wx: Float,
        wy: Float,
        iHatX: Float,
        iHatY: Float,
        jHatX: Float,
        jHatY: Float,
        progress: Float,
        outWorld: FloatArray
    ) {
        val p = progress.coerceIn(0f, 1f)
        val m00 = 1f + (iHatX - 1f) * p
        val m10 = iHatY * p
        val m01 = jHatX * p
        val m11 = 1f + (jHatY - 1f) * p

        outWorld[0] = m00 * wx + m01 * wy
        outWorld[1] = m10 * wx + m11 * wy
    }

    /**
     * Transforms world point (wx, wy) by the interpolated 2x2 matrix and writes
     * screen pixel coordinates into [outScreen] (size >= 2).
     */
    fun worldToScreenTransformed(
        wx: Float,
        wy: Float,
        iHatX: Float,
        iHatY: Float,
        jHatX: Float,
        jHatY: Float,
        progress: Float,
        outScreen: FloatArray
    ) {
        transformWorldPoint(wx, wy, iHatX, iHatY, jHatX, jHatY, progress, outScreen)
        outScreen[0] = worldToScreenX(outScreen[0])
        outScreen[1] = worldToScreenY(outScreen[1])
    }

    fun minDimension(): Float = min(width, height).toFloat()

    companion object {
        const val DEFAULT_WORLD_HEIGHT = 8f
    }
}
