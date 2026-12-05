package com.bkm.mathanimation.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bkm.mathanimation.ui.theme.studioSurface
import com.bkm.mathanimation.ui.theme.studioSurfaceHigh
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.pow

data class ActiveScrubParam(
    val id: String,
    val label: String,
    val value: Float,
    val range: ClosedFloatingPointRange<Float>,
    val step: Float,
    val defaultValue: Float,
    val format: (Float) -> String,
    val onValueChange: (Float) -> Unit
)

@Stable
class ScrubDockState {
    var activeParam by mutableStateOf<ActiveScrubParam?>(null)
        private set

    private val latestCallbacks = mutableMapOf<String, Pair<(Float) -> String, (Float) -> Unit>>()

    val activeId: String?
        get() = activeParam?.id

    fun select(param: ActiveScrubParam) {
        latestCallbacks[param.id] = param.format to param.onValueChange
        activeParam = param
    }

    fun syncIfActive(param: ActiveScrubParam) {
        if (activeParam?.id != param.id) return
        latestCallbacks[param.id] = param.format to param.onValueChange
        val current = activeParam
        if (current == null ||
            current.label != param.label ||
            current.value != param.value ||
            current.range != param.range ||
            current.step != param.step ||
            current.defaultValue != param.defaultValue
        ) {
            activeParam = param
        }
    }

    fun clearIfActive(id: String) {
        latestCallbacks.remove(id)
        if (activeParam?.id == id) {
            activeParam = null
        }
    }

    fun clear() {
        activeParam = null
    }

    fun emitValueChange(id: String, newValue: Float) {
        val cb = latestCallbacks[id]?.second ?: activeParam?.takeIf { it.id == id }?.onValueChange
        cb?.invoke(newValue)
    }

    fun formatValue(param: ActiveScrubParam, value: Float): String {
        val fmt = latestCallbacks[param.id]?.first ?: param.format
        return fmt(value)
    }
}

/**
 * Dedicated Pinned Precision Scrub Dock placed OUTSIDE the scrollable inspector column.
 * Supports delta-based horizontal tick-mark scrubbing, 1-tap reset, numeric keypad entry,
 * and clean Undo/Redo gesture batching.
 */
@Composable
fun PrecisionScrubDock(
    activeParam: ActiveScrubParam?,
    onBeginEdit: () -> Unit,
    onCommitEdit: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    scrubDockState: ScrubDockState? = null,
    hapticFeedbackEnabled: Boolean = true
) {
    var lastParam by remember { mutableStateOf(activeParam) }
    if (activeParam != null) {
        lastParam = activeParam
    }

    var showNumberPad by remember { mutableStateOf(false) }

    AnimatedVisibility(
        visible = activeParam != null,
        enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
        exit = slideOutVertically(targetOffsetY = { it }) + fadeOut(),
        modifier = modifier
    ) {
        val param = activeParam ?: lastParam ?: return@AnimatedVisibility
        val haptic = LocalHapticFeedback.current
        val density = LocalDensity.current

        var isDragging by remember(param.id) { mutableStateOf(false) }
        var dragValue by remember(param.id) { mutableFloatStateOf(param.value) }
        val liveValue = if (isDragging) dragValue else param.value

        val latestParam by rememberUpdatedState(param)
        val latestOnBeginEdit by rememberUpdatedState(onBeginEdit)
        val latestOnCommitEdit by rememberUpdatedState(onCommitEdit)
        val latestHapticEnabled by rememberUpdatedState(hapticFeedbackEnabled)

        val span = (param.range.endInclusive - param.range.start).coerceAtLeast(1e-4f)
        val baseStep = param.step.coerceAtLeast(1e-4f)
        val tickValueStep = remember(span, baseStep) {
            if (span / baseStep > 220f) baseStep * 2f else baseStep
        }
        val majorInterval = tickValueStep * 5f
        val tickSpacingPx = with(density) { 8.dp.toPx() }

        val formattedLive = scrubDockState?.formatValue(param, liveValue) ?: param.format(liveValue)

        fun applyValue(newVal: Float) {
            val clamped = newVal.coerceIn(latestParam.range.start, latestParam.range.endInclusive)
            if (scrubDockState != null) {
                scrubDockState.emitValueChange(latestParam.id, clamped)
            } else {
                latestParam.onValueChange(clamped)
            }
        }

        val primaryColor = MaterialTheme.colorScheme.primary
        val onPrimaryColor = MaterialTheme.colorScheme.onPrimary
        val primaryContainer = MaterialTheme.colorScheme.primaryContainer
        val onPrimaryContainer = MaterialTheme.colorScheme.onPrimaryContainer
        val textPrimary = MaterialTheme.colorScheme.onSurface
        val textSecondary = MaterialTheme.colorScheme.onSurfaceVariant
        val outlineColor = MaterialTheme.colorScheme.outlineVariant
        val surfaceBg = MaterialTheme.colorScheme.studioSurface
        val chipBg = MaterialTheme.colorScheme.studioSurfaceHigh
        val rulerBg = MaterialTheme.colorScheme.surfaceContainerLowest

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(surfaceBg)
        ) {
            StudioHairlineDivider()
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                // Header Row: Parameter Name + Live Tabular Value | [123] [Reset] [Done]
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = param.label,
                            color = textSecondary,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(primaryContainer)
                                .border(0.5.dp, primaryColor.copy(alpha = 0.5f), CircleShape)
                                .padding(horizontal = 8.dp, vertical = 2.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = formattedLive,
                                color = onPrimaryContainer,
                                style = TextStyle(
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFeatureSettings = "tnum"
                                ),
                                maxLines = 1
                            )
                        }
                    }

                    // 1. Keypad ("123") button
                    Surface(
                        onClick = { showNumberPad = true },
                        shape = CircleShape,
                        color = chipBg,
                        border = BorderStroke(0.5.dp, outlineColor),
                        modifier = Modifier
                            .height(28.dp)
                            .width(36.dp)
                            .semantics { contentDescription = "Numeric Keypad" }
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = "123",
                                color = primaryColor,
                                style = TextStyle(
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFeatureSettings = "tnum"
                                )
                            )
                        }
                    }

                    // 2. Reset button
                    StudioIconButton(
                        icon = Icons.Rounded.RestartAlt,
                        contentDescription = "Reset to Default",
                        onClick = {
                            val resetVal = latestParam.defaultValue.coerceIn(
                                latestParam.range.start,
                                latestParam.range.endInclusive
                            )
                            latestOnBeginEdit()
                            applyValue(resetVal)
                            latestOnCommitEdit()
                        },
                        tint = textPrimary,
                        size = 28.dp,
                        iconSize = 15.dp
                    )

                    // 3. Done button
                    StudioIconButton(
                        icon = Icons.Rounded.Check,
                        contentDescription = "Close Scrub Dock",
                        onClick = {
                            showNumberPad = false
                            onDismiss()
                        },
                        tint = onPrimaryColor,
                        containerColor = primaryColor,
                        size = 28.dp,
                        iconSize = 15.dp
                    )
                }

                // Tactile Horizontal Tick-Mark Scrub Ruler (delta-based dragging ONLY)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(rulerBg)
                        .border(0.5.dp, outlineColor, RoundedCornerShape(12.dp))
                        .pointerInput(param.id, param.range.start, param.range.endInclusive, tickValueStep) {
                            var lastMajorBucket = 0
                            detectHorizontalDragGestures(
                                onDragStart = {
                                    dragValue = latestParam.value.coerceIn(
                                        latestParam.range.start,
                                        latestParam.range.endInclusive
                                    )
                                    lastMajorBucket = floor(dragValue / majorInterval).toInt()
                                    isDragging = true
                                    latestOnBeginEdit()
                                },
                                onHorizontalDrag = { change, dragAmount ->
                                    change.consume()
                                    val delta = (dragAmount / tickSpacingPx) * tickValueStep
                                    val next = (dragValue + delta).coerceIn(
                                        latestParam.range.start,
                                        latestParam.range.endInclusive
                                    )
                                    dragValue = next
                                    val newBucket = floor(next / majorInterval).toInt()
                                    if (newBucket != lastMajorBucket) {
                                        lastMajorBucket = newBucket
                                        if (latestHapticEnabled) {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        }
                                    }
                                    applyValue(next)
                                },
                                onDragEnd = {
                                    isDragging = false
                                    latestOnCommitEdit()
                                },
                                onDragCancel = {
                                    isDragging = false
                                    latestOnCommitEdit()
                                }
                            )
                        }
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val centerX = size.width * 0.5f
                        val centerY = size.height * 0.5f
                        val currentTickIndex = liveValue / tickValueStep
                        val halfVisible = (centerX / tickSpacingPx).toInt() + 2
                        val centerTickInt = currentTickIndex.toInt()
                        val minRange = latestParam.range.start
                        val maxRange = latestParam.range.endInclusive

                        val minorHalfH = 5.5.dp.toPx()
                        val majorHalfH = 10.5.dp.toPx()
                        val minorStroke = 1.dp.toPx()
                        val majorStroke = 1.5.dp.toPx()

                        for (idx in (centerTickInt - halfVisible)..(centerTickInt + halfVisible)) {
                            val tickVal = idx * tickValueStep
                            if (tickVal < minRange - 1e-4f || tickVal > maxRange + 1e-4f) continue

                            val x = centerX + (currentTickIndex - idx) * tickSpacingPx
                            if (x < 0f || x > size.width) continue

                            val distNorm = (abs(x - centerX) / centerX).coerceIn(0f, 1f)
                            val edgeAlpha = (1f - distNorm.pow(1.6f)).coerceIn(0f, 1f)
                            val isMajor = (idx % 5 == 0)
                            val halfH = if (isMajor) majorHalfH else minorHalfH
                            val color = if (isMajor) {
                                textPrimary.copy(alpha = 0.80f * edgeAlpha)
                            } else {
                                textSecondary.copy(alpha = 0.42f * edgeAlpha)
                            }

                            drawLine(
                                color = color,
                                start = Offset(x, centerY - halfH),
                                end = Offset(x, centerY + halfH),
                                strokeWidth = if (isMajor) majorStroke else minorStroke,
                                cap = StrokeCap.Round
                            )
                        }

                        // Fixed Center Primary Indicator Needle
                        val needleTop = 4.dp.toPx()
                        val needleBottom = size.height - 4.dp.toPx()
                        drawLine(
                            color = primaryColor,
                            start = Offset(centerX, needleTop),
                            end = Offset(centerX, needleBottom),
                            strokeWidth = 2.dp.toPx(),
                            cap = StrokeCap.Round
                        )

                        // Small top pointer notch
                        val triHalfW = 4.dp.toPx()
                        val triH = 4.5.dp.toPx()
                        val notch = Path().apply {
                            moveTo(centerX - triHalfW, 0f)
                            lineTo(centerX + triHalfW, 0f)
                            lineTo(centerX, triH)
                            close()
                        }
                        drawPath(path = notch, color = primaryColor)
                    }
                }
            }
        }

        if (showNumberPad) {
            NumberPadDialog(
                title = param.label,
                initialValue = liveValue,
                range = param.range,
                onApply = { entered ->
                    latestOnBeginEdit()
                    applyValue(entered)
                    latestOnCommitEdit()
                },
                onDismiss = { showNumberPad = false }
            )
        }
    }
}
