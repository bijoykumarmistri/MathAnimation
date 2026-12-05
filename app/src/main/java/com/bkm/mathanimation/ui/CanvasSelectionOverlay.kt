package com.bkm.mathanimation.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bkm.mathanimation.engine.CameraState
import com.bkm.mathanimation.engine.CanvasHitTester
import com.bkm.mathanimation.engine.ExpressionCache
import com.bkm.mathanimation.engine.KeyframeEvaluator
import com.bkm.mathanimation.engine.LatexBitmapCache
import com.bkm.mathanimation.engine.ParameterEngine
import com.bkm.mathanimation.engine.WorldCoordinateMapper
import com.bkm.mathanimation.model.MathClip
import com.bkm.mathanimation.model.MathProject
import com.bkm.mathanimation.ui.theme.AccentGold
import com.bkm.mathanimation.ui.theme.AccentPrimary
import com.bkm.mathanimation.ui.theme.MathPalette
import com.bkm.mathanimation.ui.theme.PanelSurface

data class GestureHudState(
    val isActive: Boolean = false,
    val text: String = "",
    val snapX: Boolean = false,
    val snapY: Boolean = false
)

/**
 * Preview-only overlay layer drawn above the 16:9 math canvas (never rendered in MP4 export).
 * Reads [timeState] strictly inside [Canvas] draw scope so playback causes zero recompositions.
 */
@Composable
fun CanvasSelectionOverlay(
    project: MathProject,
    selectedClip: MathClip?,
    isCameraSelected: Boolean,
    timeState: State<Float>,
    latexCache: LatexBitmapCache,
    expressionCache: ExpressionCache,
    nearClipPadPx: Float,
    hudState: GestureHudState,
    feedbackPillText: String?,
    rotationHandleOffsetPx: Float,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current
    val snapDash = remember(density) {
        with(density) { PathEffect.dashPathEffect(floatArrayOf(6.dp.toPx(), 6.dp.toPx()), 0f) }
    }
    val dashEffect = remember(density) {
        with(density) { PathEffect.dashPathEffect(floatArrayOf(9.dp.toPx(), 6.dp.toPx()), 0f) }
    }

    Box(modifier = modifier.fillMaxSize()) {
        // Preview-only Canvas vector overlay
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width.toInt()
            val h = size.height.toInt()
            if (w <= 0 || h <= 0) return@Canvas

            val hasSnap = hudState.snapX || hudState.snapY
            val needsSelection = selectedClip != null && !isCameraSelected
            if (!hasSnap && !needsSelection) return@Canvas

            val t = timeState.value
            val cameraState = KeyframeEvaluator.evaluateCamera(
                keyframes = project.cameraKeyframes,
                timeSec = t,
                baseCamera = CameraState(
                    centerX = project.cameraCenterX,
                    centerY = project.cameraCenterY,
                    zoom = project.cameraZoom,
                    pitchDeg = project.cameraPitchDeg,
                    yawDeg = project.cameraYawDeg,
                    perspectiveStrength = project.cameraPerspectiveStrength
                )
            )
            val mapper = WorldCoordinateMapper(w, h, cameraState, is3DMode = project.is3DMode)

            // 1. Magnetic snap guidelines
            if (hasSnap) {
                if (hudState.snapX) {
                    val x0 = mapper.worldToScreenX(0f)
                    drawLine(
                        color = AccentPrimary.copy(alpha = 0.5f),
                        start = Offset(x0, 0f),
                        end = Offset(x0, size.height),
                        strokeWidth = 1.2.dp.toPx(),
                        pathEffect = snapDash
                    )
                }
                if (hudState.snapY) {
                    val y0 = mapper.worldToScreenY(0f)
                    drawLine(
                        color = AccentPrimary.copy(alpha = 0.5f),
                        start = Offset(0f, y0),
                        end = Offset(size.width, y0),
                        strokeWidth = 1.2.dp.toPx(),
                        pathEffect = snapDash
                    )
                }
            }

            // 2. Selected clip bounding box, corner handles, rotation stem & handle
            if (selectedClip != null &&
                !isCameraSelected &&
                selectedClip.isVisible &&
                t >= selectedClip.startSec &&
                t <= selectedClip.endSec
            ) {
                val params = ParameterEngine.evaluateParameters(project.parameters, t)
                val overlayGeometry = CanvasHitTester.computeClipOverlayGeometry(
                    clip = selectedClip,
                    mapper = mapper,
                    timeSec = t,
                    latexBitmapCache = latexCache,
                    project = project,
                    expressionCache = expressionCache,
                    params = params,
                    minVectorTouchPadPx = nearClipPadPx,
                    rotationHandleOffsetPx = rotationHandleOffsetPx
                )

                val rect = overlayGeometry.unrotatedRect
                val cornerRadiusPx = 6.dp.toPx()
                val cornerRadius = 5.5.dp.toPx()
                val rotRadius = 6.5.dp.toPx()
                val strokeBorder = 1.8.dp.toPx()
                val outlineColor = if (selectedClip.isLocked) Color(0xFFF59E0B) else AccentPrimary
                val isLinkedAngleArc = selectedClip.mathObject is com.bkm.mathanimation.model.MathObject.AngleArc &&
                    selectedClip.mathObject.vectorAClipId.isNotBlank() &&
                    selectedClip.mathObject.vectorBClipId.isNotBlank()
                val showHandles = !selectedClip.isLocked &&
                    selectedClip.mathObject !is com.bkm.mathanimation.model.MathObject.SmartConnector &&
                    !isLinkedAngleArc

                rotate(
                    degrees = overlayGeometry.rotationDeg,
                    pivot = Offset(overlayGeometry.pivotX, overlayGeometry.pivotY)
                ) {
                    drawRoundRect(
                        color = outlineColor,
                        topLeft = Offset(rect.left, rect.top),
                        size = Size(rect.width(), rect.height()),
                        cornerRadius = CornerRadius(cornerRadiusPx, cornerRadiusPx),
                        style = Stroke(width = 1.6.dp.toPx(), pathEffect = dashEffect)
                    )

                    if (showHandles) {
                        val topCenter = Offset(rect.centerX(), rect.top)
                        val rotCenter = Offset(rect.centerX(), rect.top - rotationHandleOffsetPx)

                        drawLine(
                            color = AccentPrimary,
                            start = topCenter,
                            end = rotCenter,
                            strokeWidth = 1.5.dp.toPx()
                        )

                        // Top rotation handle
                        drawCircle(
                            color = Color.White,
                            radius = rotRadius,
                            center = rotCenter
                        )
                        drawCircle(
                            color = AccentPrimary,
                            radius = rotRadius,
                            center = rotCenter,
                            style = Stroke(width = strokeBorder)
                        )
                        drawCircle(
                            color = AccentPrimary,
                            radius = 2.2.dp.toPx(),
                            center = rotCenter
                        )

                        // 4 Corner scale handles
                        val cornerBorder = Stroke(width = strokeBorder)
                        val tl = Offset(rect.left, rect.top)
                        val tr = Offset(rect.right, rect.top)
                        val br = Offset(rect.right, rect.bottom)
                        val bl = Offset(rect.left, rect.bottom)

                        drawCircle(color = Color.White, radius = cornerRadius, center = tl)
                        drawCircle(color = AccentPrimary, radius = cornerRadius, center = tl, style = cornerBorder)
                        drawCircle(color = Color.White, radius = cornerRadius, center = tr)
                        drawCircle(color = AccentPrimary, radius = cornerRadius, center = tr, style = cornerBorder)
                        drawCircle(color = Color.White, radius = cornerRadius, center = br)
                        drawCircle(color = AccentPrimary, radius = cornerRadius, center = br, style = cornerBorder)
                        drawCircle(color = Color.White, radius = cornerRadius, center = bl)
                        drawCircle(color = AccentPrimary, radius = cornerRadius, center = bl, style = cornerBorder)
                    }
                }

                // 3. Direct MathVector Start / Tip endpoint rings
                if (showHandles && !overlayGeometry.isFormulaLinkedVector) {
                    val endpointRadius = 7.dp.toPx()
                    val endpointBorder = Stroke(width = 2.2.dp.toPx())
                    overlayGeometry.vectorStart?.let { s ->
                        val c = Offset(s.x, s.y)
                        drawCircle(color = PanelSurface.copy(alpha = 0.85f), radius = endpointRadius, center = c)
                        drawCircle(
                            color = AccentGold,
                            radius = endpointRadius,
                            center = c,
                            style = endpointBorder
                        )
                    }
                    overlayGeometry.vectorEnd?.let { e ->
                        val c = Offset(e.x, e.y)
                        drawCircle(color = PanelSurface.copy(alpha = 0.85f), radius = endpointRadius, center = c)
                        drawCircle(
                            color = MathPalette.Yellow,
                            radius = endpointRadius,
                            center = c,
                            style = endpointBorder
                        )
                        drawCircle(
                            color = MathPalette.Yellow,
                            radius = 2.5.dp.toPx(),
                            center = c
                        )
                    }
                }
            }
        }

        // Top-Center Live Gesture HUD Pill (temporary during touch interaction)
        val cs = androidx.compose.material3.MaterialTheme.colorScheme
        AnimatedVisibility(
            visible = hudState.isActive && hudState.text.isNotBlank(),
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 8.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = cs.surfaceContainer.copy(alpha = 0.90f),
                border = BorderStroke(0.5.dp, cs.primary.copy(alpha = 0.7f))
            ) {
                Text(
                    text = hudState.text,
                    color = cs.onSurface,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
        }

        // Bottom-Center Temporary Feedback Toast Pill (~1.5s)
        AnimatedVisibility(
            visible = !feedbackPillText.isNullOrBlank(),
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 10.dp, start = 16.dp, end = 16.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = cs.surfaceContainer.copy(alpha = 0.92f),
                border = BorderStroke(0.5.dp, AccentGold.copy(alpha = 0.8f))
            ) {
                Text(
                    text = feedbackPillText.orEmpty(),
                    color = AccentGold,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                )
            }
        }
    }
}
