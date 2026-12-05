package com.bkm.mathanimation.ui.components

import android.annotation.SuppressLint
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bkm.mathanimation.ui.theme.studioSurfaceHigh
import com.bkm.mathanimation.ui.theme.studioSurfaceLow
import kotlin.math.abs

/**
 * Sleek horizontal slider (`height = 28.dp`) with a 3dp rounded track, AccentPrimary progress bar,
 * 14dp circular thumb, and single-row header with tabular monospace value pill.
 */
@Composable
fun StudioSlider(
    label: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    valueText: String,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    onDragStart: (() -> Unit)? = null,
    onDragEnd: (() -> Unit)? = null,
    onValuePillClick: (() -> Unit)? = null,
    accentColor: Color = MaterialTheme.colorScheme.primary
) {
    val span = (valueRange.endInclusive - valueRange.start).coerceAtLeast(1e-6f)
    val clamped = value.coerceIn(valueRange.start, valueRange.endInclusive)
    val fraction = ((clamped - valueRange.start) / span).coerceIn(0f, 1f)
    val trackInactiveColor = MaterialTheme.colorScheme.surfaceContainerHighest
    val textPrimary = MaterialTheme.colorScheme.onSurface
    val textSecondary = MaterialTheme.colorScheme.onSurfaceVariant
    val pillBg = MaterialTheme.colorScheme.surfaceContainerHigh
    val outlineColor = MaterialTheme.colorScheme.outlineVariant

    val latestRange by rememberUpdatedState(valueRange)
    val latestOnValueChange by rememberUpdatedState(onValueChange)
    val latestOnDragStart by rememberUpdatedState(onDragStart)
    val latestOnDragEnd by rememberUpdatedState(onDragEnd)

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                color = textSecondary,
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Spacer(Modifier.width(8.dp))
            val pillShape = CircleShape
            Box(
                modifier = Modifier
                    .clip(pillShape)
                    .background(pillBg)
                    .border(0.5.dp, outlineColor, pillShape)
                    .then(
                        if (onValuePillClick != null) Modifier.clickable(onClick = onValuePillClick)
                        else Modifier
                    )
                    .padding(horizontal = 8.dp, vertical = 2.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = valueText,
                    color = textPrimary,
                    style = TextStyle(
                        fontFamily = FontFamily.Monospace,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        fontFeatureSettings = "tnum"
                    ),
                    maxLines = 1
                )
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(28.dp)
                .pointerInput(valueRange.start, valueRange.endInclusive) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        val w = size.width.toFloat().coerceAtLeast(1f)
                        val pad = 7.dp.toPx()
                        val usable = (w - pad * 2f).coerceAtLeast(1f)

                        fun emitAtX(xPx: Float) {
                            val f = ((xPx - pad) / usable).coerceIn(0f, 1f)
                            val next = latestRange.start + f * (latestRange.endInclusive - latestRange.start)
                            latestOnValueChange(next)
                        }

                        latestOnDragStart?.invoke()
                        down.consume()
                        emitAtX(down.position.x)

                        try {
                            while (true) {
                                val event = awaitPointerEvent()
                                val active = event.changes.filter { it.pressed }
                                if (active.isEmpty()) break
                                val change = active.first()
                                change.consume()
                                emitAtX(change.position.x)
                            }
                        } finally {
                            latestOnDragEnd?.invoke()
                        }
                    }
                },
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val trackHeightPx = 3.dp.toPx()
                val thumbRadiusPx = 7.dp.toPx() // 14.dp diameter
                val pad = thumbRadiusPx
                val usable = (size.width - pad * 2f).coerceAtLeast(1f)
                val cy = size.height * 0.5f
                val corner = CornerRadius(trackHeightPx * 0.5f, trackHeightPx * 0.5f)

                // Inactive track
                drawRoundRect(
                    color = trackInactiveColor,
                    topLeft = Offset(pad, cy - trackHeightPx * 0.5f),
                    size = Size(usable, trackHeightPx),
                    cornerRadius = corner
                )

                // Active filled track
                val fillW = (usable * fraction).coerceAtLeast(0f)
                if (fillW > 0f) {
                    drawRoundRect(
                        color = accentColor,
                        topLeft = Offset(pad, cy - trackHeightPx * 0.5f),
                        size = Size(fillW, trackHeightPx),
                        cornerRadius = corner
                    )
                }

                // Crisp 14.dp circular thumb
                val cx = pad + fillW
                drawCircle(
                    color = Color.Black.copy(alpha = 0.35f),
                    radius = thumbRadiusPx + 1.dp.toPx(),
                    center = Offset(cx, cy + 0.5.dp.toPx())
                )
                drawCircle(
                    color = Color.White,
                    radius = thumbRadiusPx,
                    center = Offset(cx, cy)
                )
                drawCircle(
                    color = accentColor,
                    radius = 2.5.dp.toPx(),
                    center = Offset(cx, cy)
                )
            }
        }
    }
}

/**
 * Pill-shaped segmented control with a spring-animated sliding active indicator.
 */
@SuppressLint("UnusedBoxWithConstraintsScope")
@Composable
fun <T> StudioSegmentedToggle(
    options: List<Pair<T, String>>,
    selected: T,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    height: Dp = 32.dp,
    icons: ((T) -> ImageVector?)? = null,
    containerColor: Color = MaterialTheme.colorScheme.studioSurfaceHigh,
    activeColor: Color = MaterialTheme.colorScheme.primaryContainer,
    activeContentColor: Color = MaterialTheme.colorScheme.onPrimaryContainer,
    inactiveContentColor: Color = MaterialTheme.colorScheme.onSurfaceVariant
) {
    if (options.isEmpty()) return
    val selectedIndex = options.indexOfFirst { it.first == selected }.coerceAtLeast(0)
    val pillShape = CircleShape

    BoxWithConstraints(
        modifier = modifier
            .height(height)
            .clip(pillShape)
            .background(containerColor)
            .border(0.5.dp, MaterialTheme.colorScheme.outlineVariant, pillShape)
            .padding(2.dp)
    ) {
        val segmentWidth = maxWidth / options.size
        val indicatorOffset by animateDpAsState(
            targetValue = segmentWidth * selectedIndex,
            animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
            label = "segmentedIndicatorOffset"
        )

        Box(
            modifier = Modifier
                .offset(x = indicatorOffset)
                .width(segmentWidth)
                .fillMaxHeight()
                .clip(pillShape)
                .background(activeColor)
        )

        Row(modifier = Modifier.fillMaxSize()) {
            options.forEach { (value, label) ->
                val isSelected = value == selected
                val contentColor = if (isSelected) activeContentColor else inactiveContentColor
                val icon = icons?.invoke(value)
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(pillShape)
                        .clickable { onSelect(value) }
                        .padding(horizontal = 4.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (icon != null) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = contentColor,
                            modifier = Modifier.size(12.dp)
                        )
                        Spacer(Modifier.width(3.dp))
                    }
                    Text(
                        text = label,
                        color = contentColor,
                        fontSize = 11.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

/**
 * Clean tonal container card (`RoundedCornerShape(16.dp)` in M3 `surfaceContainerLow`, `0.5.dp` border).
 */
@Composable
fun StudioCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    containerColor: Color = MaterialTheme.colorScheme.studioSurfaceLow,
    borderColor: Color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f),
    contentPadding: PaddingValues = PaddingValues(12.dp),
    content: @Composable ColumnScope.() -> Unit
) {
    val shape = RoundedCornerShape(16.dp)
    val border = BorderStroke(0.5.dp, borderColor)
    if (onClick != null) {
        Surface(
            onClick = onClick,
            shape = shape,
            color = containerColor,
            border = border,
            modifier = modifier
        ) {
            Column(
                modifier = Modifier.padding(contentPadding),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                content = content
            )
        }
    } else {
        Surface(
            shape = shape,
            color = containerColor,
            border = border,
            modifier = modifier
        ) {
            Column(
                modifier = Modifier.padding(contentPadding),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                content = content
            )
        }
    }
}

/**
 * Consistent M3 pill-square studio icon button.
 */
@Composable
fun StudioIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    active: Boolean = false,
    tint: Color = MaterialTheme.colorScheme.onSurface,
    activeTint: Color = MaterialTheme.colorScheme.onPrimaryContainer,
    containerColor: Color = MaterialTheme.colorScheme.studioSurfaceHigh,
    activeContainerColor: Color = MaterialTheme.colorScheme.primaryContainer,
    size: Dp = 34.dp,
    iconSize: Dp = 17.dp
) {
    val resolvedTint = if (active) activeTint else tint
    val resolvedBg = if (active) activeContainerColor else containerColor
    val resolvedBorder = if (active) {
        MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)
    } else {
        MaterialTheme.colorScheme.outlineVariant
    }

    Surface(
        onClick = { if (enabled) onClick() },
        enabled = enabled,
        shape = CircleShape,
        color = resolvedBg,
        border = BorderStroke(0.5.dp, resolvedBorder),
        modifier = modifier
            .size(size)
            .alpha(if (enabled) 1f else 0.35f)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = resolvedTint,
                modifier = Modifier.size(iconSize)
            )
        }
    }
}

@Composable
fun StudioHairlineDivider(
    modifier: Modifier = Modifier
) {
    HorizontalDivider(
        thickness = 0.5.dp,
        color = MaterialTheme.colorScheme.outlineVariant,
        modifier = modifier
    )
}

/**
 * Touch-safe parameter row designed for scrollable inspector columns.
 * Vertical swipes anywhere on the row pass straight through to the parent scroll container.
 */
@Composable
fun StudioParameterRow(
    id: String,
    label: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    step: Float,
    defaultValue: Float,
    format: (Float) -> String,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    scrubDockState: ScrubDockState? = null,
    isSelected: Boolean = scrubDockState?.activeId == id,
    onSelect: (() -> Unit)? = null,
    onBeginEdit: () -> Unit = {},
    onCommitEdit: () -> Unit = {},
    hapticFeedbackEnabled: Boolean = true
) {
    val activeParam = ActiveScrubParam(
        id = id,
        label = label,
        value = value,
        range = valueRange,
        step = step,
        defaultValue = defaultValue,
        format = format,
        onValueChange = onValueChange
    )

    if (scrubDockState != null) {
        SideEffect {
            scrubDockState.syncIfActive(activeParam)
        }
        DisposableEffect(id) {
            onDispose {
                scrubDockState.clearIfActive(id)
            }
        }
    }

    fun selectThisParam() {
        scrubDockState?.select(activeParam)
        onSelect?.invoke()
    }

    val shape = RoundedCornerShape(16.dp)
    val borderColor = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
    val borderWidth = if (isSelected) 1.dp else 0.5.dp

    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(46.dp)
            .clip(shape)
            .background(MaterialTheme.colorScheme.studioSurfaceLow)
            .border(borderWidth, borderColor, shape)
            .clickable(onClick = ::selectThisParam)
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            color = MaterialTheme.colorScheme.onSurface,
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )

        Spacer(Modifier.width(6.dp))

        Row(
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            StepperRepeatButton(
                icon = Icons.Rounded.Remove,
                contentDescription = "Decrease $label",
                direction = -1f,
                value = value,
                valueRange = valueRange,
                step = step,
                onValueChange = onValueChange,
                onBeginEdit = onBeginEdit,
                onCommitEdit = onCommitEdit,
                hapticFeedbackEnabled = hapticFeedbackEnabled
            )

            Box(
                modifier = Modifier
                    .widthIn(min = 58.dp)
                    .height(30.dp)
                    .clip(CircleShape)
                    .background(
                        if (isSelected) MaterialTheme.colorScheme.primaryContainer
                        else MaterialTheme.colorScheme.studioSurfaceHigh
                    )
                    .border(
                        width = 0.5.dp,
                        color = if (isSelected) {
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.65f)
                        } else {
                            MaterialTheme.colorScheme.outlineVariant
                        },
                        shape = CircleShape
                    )
                    .clickable(onClick = ::selectThisParam)
                    .padding(horizontal = 9.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = format(value),
                    color = if (isSelected) {
                        MaterialTheme.colorScheme.onPrimaryContainer
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    },
                    style = TextStyle(
                        fontFamily = FontFamily.Monospace,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        fontFeatureSettings = "tnum"
                    ),
                    maxLines = 1
                )
            }

            StepperRepeatButton(
                icon = Icons.Rounded.Add,
                contentDescription = "Increase $label",
                direction = 1f,
                value = value,
                valueRange = valueRange,
                step = step,
                onValueChange = onValueChange,
                onBeginEdit = onBeginEdit,
                onCommitEdit = onCommitEdit,
                hapticFeedbackEnabled = hapticFeedbackEnabled
            )
        }
    }
}

@Composable
private fun StepperRepeatButton(
    icon: ImageVector,
    contentDescription: String,
    direction: Float,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    step: Float,
    onValueChange: (Float) -> Unit,
    onBeginEdit: () -> Unit,
    onCommitEdit: () -> Unit,
    hapticFeedbackEnabled: Boolean
) {
    val haptic = LocalHapticFeedback.current
    val latestValue by rememberUpdatedState(value)
    val latestRange by rememberUpdatedState(valueRange)
    val latestStep by rememberUpdatedState(step)
    val latestOnValueChange by rememberUpdatedState(onValueChange)
    val latestOnBeginEdit by rememberUpdatedState(onBeginEdit)
    val latestOnCommitEdit by rememberUpdatedState(onCommitEdit)
    val latestHapticEnabled by rememberUpdatedState(hapticFeedbackEnabled)

    fun cleanStepValue(raw: Float, range: ClosedFloatingPointRange<Float>): Float {
        val clamped = raw.coerceIn(range.start, range.endInclusive)
        return if (abs(clamped) < 1e-4f && range.start <= 0f && range.endInclusive >= 0f) 0f else clamped
    }

    Box(
        modifier = Modifier
            .size(32.dp)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.studioSurfaceHigh)
            .border(0.5.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape)
            .semantics { this.contentDescription = contentDescription }
            .pointerInput(direction) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val touchSlop = viewConfiguration.touchSlop
                    var abortedByScrollOrDrag = false
                    var releasedEarly = false

                    val waitResult = withTimeoutOrNull(350L) {
                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == down.id }
                                ?: event.changes.firstOrNull()
                            if (change == null || !change.pressed) {
                                if (change != null && change.isConsumed) {
                                    abortedByScrollOrDrag = true
                                } else {
                                    releasedEarly = true
                                }
                                break
                            }
                            if (change.isConsumed || (change.position - down.position).getDistance() > touchSlop) {
                                abortedByScrollOrDrag = true
                                break
                            }
                        }
                    }

                    if (abortedByScrollOrDrag) return@awaitEachGesture

                    if (releasedEarly && waitResult != null) {
                        val next = cleanStepValue(
                            latestValue + direction * latestStep,
                            latestRange
                        )
                        if (next != latestValue) {
                            latestOnBeginEdit()
                            latestOnValueChange(next)
                            latestOnCommitEdit()
                            if (latestHapticEnabled) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            }
                        }
                        return@awaitEachGesture
                    }

                    // Hold activated after 350ms
                    var editStarted = false
                    var runningValue = latestValue
                    try {
                        latestOnBeginEdit()
                        editStarted = true

                        fun stepHoldOnce() {
                            val next = cleanStepValue(
                                runningValue + direction * latestStep,
                                latestRange
                            )
                            if (next != runningValue) {
                                runningValue = next
                                latestOnValueChange(next)
                                if (latestHapticEnabled) {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                }
                            }
                        }

                        stepHoldOnce()

                        while (true) {
                            val releasedDuringTick = withTimeoutOrNull(70L) {
                                while (true) {
                                    val event = awaitPointerEvent()
                                    val change = event.changes.firstOrNull { it.id == down.id }
                                        ?: event.changes.firstOrNull()
                                    if (change == null || !change.pressed) {
                                        return@withTimeoutOrNull true
                                    }
                                    if ((change.position - down.position).getDistance() > touchSlop * 2f) {
                                        return@withTimeoutOrNull true
                                    }
                                    change.consume()
                                }
                                @Suppress("UNREACHABLE_CODE")
                                false
                            }
                            if (releasedDuringTick == true) break
                            stepHoldOnce()
                        }
                    } finally {
                        if (editStarted) {
                            latestOnCommitEdit()
                        }
                    }
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.size(16.dp)
        )
    }
}

/**
 * Spacious wrapped chip grid (`minHeight = 36.dp`, `6.dp` spacing, `CircleShape` M3 pills).
 */
@Composable
fun <T> StudioChipGrid(
    options: List<Pair<T, String>>,
    selected: T,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier
) {
    FlowRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        options.forEach { (value, label) ->
            StudioOptionChip(
                text = label,
                selected = value == selected,
                onClick = { onSelect(value) }
            )
        }
    }
}

@Composable
fun StudioOptionChip(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = CircleShape
    Surface(
        onClick = onClick,
        shape = shape,
        color = if (selected) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            MaterialTheme.colorScheme.studioSurfaceHigh
        },
        border = BorderStroke(
            width = if (selected) 1.dp else 0.5.dp,
            color = if (selected) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.outlineVariant
            }
        ),
        modifier = modifier.heightIn(min = 36.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(horizontal = 13.dp, vertical = 7.dp)
        ) {
            Text(
                text = text,
                color = if (selected) {
                    MaterialTheme.colorScheme.onPrimaryContainer
                } else {
                    MaterialTheme.colorScheme.onSurface
                },
                fontSize = 11.sp,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
