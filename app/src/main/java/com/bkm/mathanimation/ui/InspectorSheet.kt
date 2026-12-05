package com.bkm.mathanimation.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Brush
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ContentCut
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.FlipToBack
import androidx.compose.material.icons.rounded.FlipToFront
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.OpenWith
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.bkm.mathanimation.engine.CameraState
import com.bkm.mathanimation.engine.ExpressionCache
import com.bkm.mathanimation.engine.ExpressionToLatex
import com.bkm.mathanimation.engine.HierarchyResolver
import com.bkm.mathanimation.engine.KeyframeEvaluator
import com.bkm.mathanimation.engine.LatexBitmapCache
import com.bkm.mathanimation.engine.MathInputValidator
import com.bkm.mathanimation.engine.MatrixMath
import com.bkm.mathanimation.engine.ParameterEngine
import com.bkm.mathanimation.model.AnimationType
import com.bkm.mathanimation.model.AudioClip
import com.bkm.mathanimation.model.CameraKeyframe
import com.bkm.mathanimation.model.ConnectorStyle
import com.bkm.mathanimation.model.DerivativeMode
import com.bkm.mathanimation.model.EasingType
import com.bkm.mathanimation.model.EquationStage
import com.bkm.mathanimation.model.InkBrushStyle
import com.bkm.mathanimation.model.IntegralStyle
import com.bkm.mathanimation.model.MathClip
import com.bkm.mathanimation.model.MathObject
import com.bkm.mathanimation.model.MathParameter
import com.bkm.mathanimation.model.MatrixBracketStyle
import com.bkm.mathanimation.model.MatrixRevealMode
import com.bkm.mathanimation.model.NumberLineInterval
import com.bkm.mathanimation.model.NumberLinePointer
import com.bkm.mathanimation.model.NumberLineUnitFormat
import com.bkm.mathanimation.model.ShapeCutMode
import com.bkm.mathanimation.model.ShapeMorphStage
import com.bkm.mathanimation.model.ShapeType
import com.bkm.mathanimation.model.Solid3DType
import com.bkm.mathanimation.model.TextFontStyle
import com.bkm.mathanimation.model.TextMorphStage
import com.bkm.mathanimation.model.TextMorphStyle
import com.bkm.mathanimation.ui.components.PrecisionScrubDock
import com.bkm.mathanimation.ui.components.ScrubDockState
import com.bkm.mathanimation.ui.components.StudioCard
import com.bkm.mathanimation.ui.components.StudioChipGrid
import com.bkm.mathanimation.ui.components.StudioHairlineDivider
import com.bkm.mathanimation.ui.components.StudioIconButton
import com.bkm.mathanimation.ui.components.StudioParameterRow
import com.bkm.mathanimation.ui.components.StudioSegmentedToggle
import com.bkm.mathanimation.ui.theme.AccentGold
import com.bkm.mathanimation.ui.theme.AccentPrimary
import com.bkm.mathanimation.ui.theme.AccentPrimaryOnDark
import com.bkm.mathanimation.ui.theme.CanvasBackdrop
import com.bkm.mathanimation.ui.theme.CardSurface
import com.bkm.mathanimation.ui.theme.CardSurfaceActive
import com.bkm.mathanimation.ui.theme.MathPalette
import com.bkm.mathanimation.ui.theme.PanelSurface
import com.bkm.mathanimation.ui.theme.StudioSurface
import com.bkm.mathanimation.ui.theme.StudioTheme
import com.bkm.mathanimation.ui.theme.SubtleDivider
import com.bkm.mathanimation.ui.theme.TextPrimary
import com.bkm.mathanimation.ui.theme.TextSecondary
import com.bkm.mathanimation.ui.theme.studioSurface
import com.bkm.mathanimation.ui.theme.studioSurfaceHigh
import com.bkm.mathanimation.ui.theme.studioSurfaceLow
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

enum class InspectorTab(val label: String, val icon: ImageVector) {
    CONTENT("Edit", Icons.Rounded.Tune),
    TRANSFORM("Move", Icons.Rounded.OpenWith),
    ANIMATE("Motion", Icons.Rounded.AutoAwesome),
    STYLE("Style", Icons.Rounded.Palette)
}

private data class MathComposerRequest(
    val title: String,
    val initialValue: String,
    val mode: MathInputMode,
    val onConfirm: (String) -> Unit
)

private data class PlainTextEditorRequest(
    val title: String,
    val initialText: String,
    val onConfirm: (String) -> Unit
)

internal fun friendlyObjectTypeName(obj: MathObject): String = when (obj) {
    is MathObject.CoordinateGrid -> "Graph Paper"
    is MathObject.FunctionGraph -> "Curve f(x)"
    is MathObject.Surface3D -> "3D Surface"
    is MathObject.LatexEquation -> "Equation"
    is MathObject.PlainText -> "Text"
    is MathObject.MathVector -> "Arrow / Vector"
    is MathObject.GeometricShape -> "Shape"
    is MathObject.TangentSecantLine -> "Tangent Line"
    is MathObject.RiemannIntegral -> "Area Under Curve"
    is MathObject.DynamicalSystem -> "Chaos / ODE"
    is MathObject.VectorField -> "Vector Field"
    is MathObject.WaveInterferenceField -> "Wave Interference"
    is MathObject.SmartConnector -> "Connector"
    is MathObject.ParametricCurve -> "Parametric Curve"
    is MathObject.AngleArc -> "Angle Arc"
    is MathObject.NumberLine -> "Number Line"
    is MathObject.MathMatrixTable -> "Matrix / Table"
    is MathObject.FreehandDrawing -> "Sketch / Chalk"
    is MathObject.Solid3D -> "3D Shape"
}

internal fun friendlyAnimLabel(anim: AnimationType): String = when (anim) {
    AnimationType.DRAW_ON -> "Hand-Draw"
    AnimationType.FADE_IN -> "Fade"
    AnimationType.SCALE_POP -> "Pop"
    AnimationType.NONE -> "None"
}

private val motionFeelOptions = listOf(
    EasingType.SMOOTH to "Smooth",
    EasingType.LINEAR to "Steady",
    EasingType.EASE_OUT_BACK to "Pop",
    EasingType.SPRING_SOFT to "Soft Spring"
)

private fun normalizeMotionFeel(type: EasingType): EasingType = when (type) {
    EasingType.SMOOTH, EasingType.EASE_IN_OUT_CUBIC, EasingType.EASE_OUT_CUBIC -> EasingType.SMOOTH
    EasingType.LINEAR -> EasingType.LINEAR
    EasingType.EASE_OUT_BACK, EasingType.ELASTIC_OUT -> EasingType.EASE_OUT_BACK
    EasingType.SPRING_SOFT -> EasingType.SPRING_SOFT
}

private data class InspectorScrubContext(
    val dockState: ScrubDockState,
    val onBeginEdit: () -> Unit,
    val onCommitEdit: () -> Unit,
    val hapticFeedbackEnabled: Boolean
)

@Composable
fun InspectorPanel(
    clip: MathClip,
    currentTimeSec: Float,
    is3DMode: Boolean = false,
    allClips: List<MathClip>,
    parameters: List<MathParameter>,
    onUpdateClip: (clip: MathClip, recordUndo: Boolean) -> Unit,
    onUpdateTransform: (x: Float, y: Float, scale: Float, rotationDeg: Float, recordUndo: Boolean) -> Unit,
    onAddOrUpdateKeyframe: (EasingType?) -> Unit,
    onRemoveKeyframe: () -> Unit,
    onPrevKeyframe: () -> Unit,
    onNextKeyframe: () -> Unit,
    onAddEquationStage: (latex: String, timeOffsetSec: Float) -> Unit,
    onUpdateEquationStage: (index: Int, stage: EquationStage, recordUndo: Boolean) -> Unit,
    onRemoveEquationStage: (index: Int) -> Unit,
    onAddShapeMorphStage: (timeOffsetSec: Float) -> Unit = {},
    onUpdateShapeMorphStage: (index: Int, stage: ShapeMorphStage, recordUndo: Boolean) -> Unit = { _, _, _ -> },
    onRemoveShapeMorphStage: (index: Int) -> Unit = {},
    onAddTextMorphStage: (text: String, timeOffsetSec: Float) -> Unit = { _, _ -> },
    onUpdateTextMorphStage: (index: Int, stage: TextMorphStage, recordUndo: Boolean) -> Unit = { _, _, _ -> },
    onRemoveTextMorphStage: (index: Int) -> Unit = {},
    onBeginSliderEdit: () -> Unit,
    onCommitSliderEdit: () -> Unit = {},
    hapticFeedbackEnabled: Boolean = true,
    onEnable3DMode: () -> Unit = {},
    onToggleVisibility: () -> Unit = {},
    onToggleLock: () -> Unit = {},
    onSendBackward: () -> Unit = {},
    onBringForward: () -> Unit = {},
    onSetParent: (String) -> Unit = {},
    onSetFollowPath: (String) -> Unit = {},
    isDrawMode: Boolean = false,
    activeBrushStyle: InkBrushStyle = InkBrushStyle.SMOOTH_INK,
    activeInkColorHex: Long = MathPalette.YELLOW_HEX,
    activeInkWidthScale: Float = 1.0f,
    onEnterDrawMode: (String) -> Unit = {},
    onExitDrawMode: () -> Unit = {},
    onSetBrushStyle: (InkBrushStyle) -> Unit = {},
    onSetInkColorHex: (Long) -> Unit = {},
    onSetInkWidthScale: (Float) -> Unit = {},
    onUndoLastStroke: (String) -> Unit = {},
    onClearAllStrokes: (String) -> Unit = {},
    onDuplicate: () -> Unit,
    onDelete: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
    onSplit: (() -> Unit)? = null,
    canSplit: Boolean = false,
    externalExpressionValidator: ExpressionCache? = null,
    externalLatexCache: LatexBitmapCache? = null
) {
    var activeTab by remember { mutableStateOf(InspectorTab.CONTENT) }
    val scrubDockState = remember { ScrubDockState() }
    LaunchedEffect(clip.id, activeTab) {
        scrubDockState.clear()
    }
    val scrubCtx = InspectorScrubContext(
        dockState = scrubDockState,
        onBeginEdit = onBeginSliderEdit,
        onCommitEdit = onCommitSliderEdit,
        hapticFeedbackEnabled = hapticFeedbackEnabled
    )

    val expressionValidator = remember(externalExpressionValidator) {
        externalExpressionValidator ?: ExpressionCache()
    }
    val ownedLatexCache = remember(externalLatexCache) {
        if (externalLatexCache == null) LatexBitmapCache(maxSizeKb = 4 * 1024) else null
    }
    val latexPreviewCache = externalLatexCache ?: ownedLatexCache!!
    DisposableEffect(ownedLatexCache) {
        onDispose { ownedLatexCache?.clear() }
    }

    val graphClips = remember(allClips) {
        allClips.filter { it.mathObject is MathObject.FunctionGraph }
    }
    var composerRequest by remember { mutableStateOf<MathComposerRequest?>(null) }
    var textEditorRequest by remember { mutableStateOf<PlainTextEditorRequest?>(null) }
    val cs = MaterialTheme.colorScheme
    val sheetShape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp)

    Column(
        modifier = modifier
            .fillMaxSize()
            .clip(sheetShape)
            .background(cs.studioSurface)
    ) {
        // Sticky Header: Tinted Icon Dot + Friendly Name + Split + Duplicate + Delete + Done Pill
        val clipColor = Color(clip.color)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(46.dp)
                .background(cs.studioSurfaceLow)
                .padding(start = 12.dp, end = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(24.dp)
                    .clip(CircleShape)
                    .background(clipColor.copy(alpha = 0.18f))
                    .border(1.dp, clipColor.copy(alpha = 0.65f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(clipColor)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = friendlyObjectTypeName(clip.mathObject),
                    color = cs.primary,
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1
                )
                Text(
                    text = clip.name,
                    color = cs.onSurface,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (onSplit != null) {
                StudioIconButton(
                    icon = Icons.Rounded.ContentCut,
                    contentDescription = "Split at Playhead",
                    enabled = canSplit,
                    onClick = onSplit,
                    size = 30.dp,
                    iconSize = 15.dp
                )
            }
            StudioIconButton(
                icon = Icons.Rounded.ContentCopy,
                contentDescription = "Duplicate Item",
                onClick = onDuplicate,
                size = 30.dp,
                iconSize = 15.dp
            )
            StudioIconButton(
                icon = Icons.Rounded.DeleteOutline,
                contentDescription = "Delete Item",
                onClick = onDelete,
                tint = StudioTheme.AccentRed,
                size = 30.dp,
                iconSize = 16.dp
            )
            InspectorDonePill(onClick = onClose)
        }

        // Single-Row Animated Pill Segmented Tabs: Edit | Move | Motion | Style
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(cs.studioSurfaceLow)
                .padding(horizontal = 10.dp, vertical = 6.dp)
        ) {
            StudioSegmentedToggle(
                options = InspectorTab.entries.map { it to it.label },
                selected = activeTab,
                onSelect = { activeTab = it },
                icons = { it.icon },
                height = 32.dp,
                modifier = Modifier.fillMaxWidth()
            )
        }

        StudioHairlineDivider()

        // Vertical Scrollable Content Body (zero horizontal slider interceptors)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 8.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            when (activeTab) {
                InspectorTab.CONTENT -> EditTab(
                    clip = clip,
                    currentTimeSec = currentTimeSec,
                    is3DMode = is3DMode,
                    allClips = allClips,
                    graphClips = graphClips,
                    parameters = parameters,
                    expressionValidator = expressionValidator,
                    latexPreviewCache = latexPreviewCache,
                    scrubCtx = scrubCtx,
                    onUpdateClip = onUpdateClip,
                    onAddEquationStage = onAddEquationStage,
                    onUpdateEquationStage = onUpdateEquationStage,
                    onRemoveEquationStage = onRemoveEquationStage,
                    onAddShapeMorphStage = onAddShapeMorphStage,
                    onUpdateShapeMorphStage = onUpdateShapeMorphStage,
                    onRemoveShapeMorphStage = onRemoveShapeMorphStage,
                    onAddTextMorphStage = onAddTextMorphStage,
                    onUpdateTextMorphStage = onUpdateTextMorphStage,
                    onRemoveTextMorphStage = onRemoveTextMorphStage,
                    onEnable3DMode = onEnable3DMode,
                    isDrawMode = isDrawMode,
                    activeBrushStyle = activeBrushStyle,
                    activeInkColorHex = activeInkColorHex,
                    activeInkWidthScale = activeInkWidthScale,
                    onEnterDrawMode = onEnterDrawMode,
                    onExitDrawMode = onExitDrawMode,
                    onSetBrushStyle = onSetBrushStyle,
                    onSetInkColorHex = onSetInkColorHex,
                    onSetInkWidthScale = onSetInkWidthScale,
                    onUndoLastStroke = onUndoLastStroke,
                    onClearAllStrokes = onClearAllStrokes,
                    onOpenComposer = { composerRequest = it },
                    onOpenTextEditor = { textEditorRequest = it }
                )
                InspectorTab.TRANSFORM -> MoveTab(
                    clip = clip,
                    allClips = allClips,
                    parameters = parameters,
                    currentTimeSec = currentTimeSec,
                    is3DMode = is3DMode,
                    scrubCtx = scrubCtx,
                    onUpdateClip = onUpdateClip,
                    onUpdateTransform = onUpdateTransform,
                    onAddOrUpdateKeyframe = onAddOrUpdateKeyframe,
                    onRemoveKeyframe = onRemoveKeyframe,
                    onPrevKeyframe = onPrevKeyframe,
                    onNextKeyframe = onNextKeyframe,
                    onToggleVisibility = onToggleVisibility,
                    onToggleLock = onToggleLock,
                    onSendBackward = onSendBackward,
                    onBringForward = onBringForward,
                    onSetParent = onSetParent,
                    onSetFollowPath = onSetFollowPath,
                    onOpenComposer = { composerRequest = it }
                )
                InspectorTab.ANIMATE -> MotionTab(
                    clip = clip,
                    scrubCtx = scrubCtx,
                    onUpdateClip = onUpdateClip
                )
                InspectorTab.STYLE -> StyleTab(
                    clip = clip,
                    scrubCtx = scrubCtx,
                    onUpdateClip = onUpdateClip
                )
            }
        }

        // Bottom Pinned Precision Scrub Dock (outside verticalScroll)
        PrecisionScrubDock(
            activeParam = scrubDockState.activeParam,
            onBeginEdit = onBeginSliderEdit,
            onCommitEdit = onCommitSliderEdit,
            onDismiss = { scrubDockState.clear() },
            scrubDockState = scrubDockState,
            hapticFeedbackEnabled = hapticFeedbackEnabled
        )
    }

    composerRequest?.let { req ->
        MathKeyboardDialog(
            title = req.title,
            initialValue = req.initialValue,
            mode = req.mode,
            parameters = parameters,
            onConfirm = req.onConfirm,
            onDismiss = { composerRequest = null }
        )
    }

    textEditorRequest?.let { req ->
        PlainTextEditorDialog(
            title = req.title,
            initialText = req.initialText,
            parameters = parameters,
            onConfirm = req.onConfirm,
            onDismiss = { textEditorRequest = null }
        )
    }
}

// =============================================================================
// Reusable Progressive Disclosure Accordion
// =============================================================================
@Composable
fun CollapsibleSection(
    title: String,
    subtitle: String? = null,
    initiallyExpanded: Boolean = false,
    content: @Composable ColumnScope.() -> Unit
) {
    var expanded by remember { mutableStateOf(initiallyExpanded) }
    val chevronRotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        label = "chevronRotation"
    )

    val cs = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = cs.studioSurfaceLow,
        border = BorderStroke(0.5.dp, cs.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { expanded = !expanded }
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title,
                    color = cs.onSurface,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        color = cs.primary,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.padding(end = 6.dp)
                    )
                }
                Icon(
                    imageVector = Icons.Rounded.ExpandMore,
                    contentDescription = if (expanded) "Collapse" else "Expand",
                    tint = cs.onSurfaceVariant,
                    modifier = Modifier
                        .size(18.dp)
                        .rotate(chevronRotation)
                )
            }

            AnimatedVisibility(visible = expanded) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 12.dp, end = 12.dp, bottom = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    StudioHairlineDivider()
                    content()
                }
            }
        }
    }
}

// =============================================================================
// 1. EDIT TAB (Progressive Disclosure by Object Type)
// =============================================================================
@Composable
private fun EditTab(
    clip: MathClip,
    currentTimeSec: Float,
    is3DMode: Boolean,
    allClips: List<MathClip>,
    graphClips: List<MathClip>,
    parameters: List<MathParameter>,
    expressionValidator: ExpressionCache,
    latexPreviewCache: LatexBitmapCache,
    scrubCtx: InspectorScrubContext,
    onUpdateClip: (MathClip, Boolean) -> Unit,
    onAddEquationStage: (String, Float) -> Unit,
    onUpdateEquationStage: (Int, EquationStage, Boolean) -> Unit,
    onRemoveEquationStage: (Int) -> Unit,
    onAddShapeMorphStage: (Float) -> Unit,
    onUpdateShapeMorphStage: (Int, ShapeMorphStage, Boolean) -> Unit,
    onRemoveShapeMorphStage: (Int) -> Unit,
    onAddTextMorphStage: (String, Float) -> Unit,
    onUpdateTextMorphStage: (Int, TextMorphStage, Boolean) -> Unit,
    onRemoveTextMorphStage: (Int) -> Unit,
    onEnable3DMode: () -> Unit,
    isDrawMode: Boolean,
    activeBrushStyle: InkBrushStyle,
    activeInkColorHex: Long,
    activeInkWidthScale: Float,
    onEnterDrawMode: (String) -> Unit,
    onExitDrawMode: () -> Unit,
    onSetBrushStyle: (InkBrushStyle) -> Unit,
    onSetInkColorHex: (Long) -> Unit,
    onSetInkWidthScale: (Float) -> Unit,
    onUndoLastStroke: (String) -> Unit,
    onClearAllStrokes: (String) -> Unit,
    onOpenComposer: (MathComposerRequest) -> Unit,
    onOpenTextEditor: (PlainTextEditorRequest) -> Unit
) {
    when (val obj = clip.mathObject) {
        is MathObject.LatexEquation -> EquationEditSection(
            clip = clip,
            obj = obj,
            currentTimeSec = currentTimeSec,
            is3DMode = is3DMode,
            parameters = parameters,
            latexPreviewCache = latexPreviewCache,
            scrubCtx = scrubCtx,
            onUpdateClip = onUpdateClip,
            onAddEquationStage = onAddEquationStage,
            onUpdateEquationStage = onUpdateEquationStage,
            onRemoveEquationStage = onRemoveEquationStage,
            onOpenComposer = onOpenComposer
        )
        is MathObject.PlainText -> PlainTextEditSection(
            clip = clip,
            obj = obj,
            currentTimeSec = currentTimeSec,
            is3DMode = is3DMode,
            parameters = parameters,
            scrubCtx = scrubCtx,
            onUpdateClip = onUpdateClip,
            onAddTextMorphStage = onAddTextMorphStage,
            onUpdateTextMorphStage = onUpdateTextMorphStage,
            onRemoveTextMorphStage = onRemoveTextMorphStage,
            onOpenTextEditor = onOpenTextEditor
        )
        is MathObject.FunctionGraph -> CurveEditSection(
            clip = clip,
            obj = obj,
            parameters = parameters,
            expressionValidator = expressionValidator,
            scrubCtx = scrubCtx,
            onUpdateClip = onUpdateClip,
            onOpenComposer = onOpenComposer
        )
        is MathObject.Surface3D -> Surface3DEditSection(
            clip = clip,
            obj = obj,
            parameters = parameters,
            expressionValidator = expressionValidator,
            scrubCtx = scrubCtx,
            onUpdateClip = onUpdateClip,
            onOpenComposer = onOpenComposer
        )
        is MathObject.CoordinateGrid -> GraphPaperEditSection(
            clip = clip,
            obj = obj,
            scrubCtx = scrubCtx,
            onUpdateClip = onUpdateClip
        )
        is MathObject.MathVector -> VectorEditSection(
            clip = clip,
            obj = obj,
            is3DMode = is3DMode,
            parameters = parameters,
            expressionValidator = expressionValidator,
            scrubCtx = scrubCtx,
            onUpdateClip = onUpdateClip,
            onOpenComposer = onOpenComposer
        )
        is MathObject.GeometricShape -> ShapeEditSection(
            clip = clip,
            obj = obj,
            currentTimeSec = currentTimeSec,
            parameters = parameters,
            expressionValidator = expressionValidator,
            scrubCtx = scrubCtx,
            onUpdateClip = onUpdateClip,
            onAddShapeMorphStage = onAddShapeMorphStage,
            onUpdateShapeMorphStage = onUpdateShapeMorphStage,
            onRemoveShapeMorphStage = onRemoveShapeMorphStage,
            onOpenComposer = onOpenComposer
        )
        is MathObject.TangentSecantLine -> TangentEditSection(
            clip = clip,
            obj = obj,
            graphClips = graphClips,
            parameters = parameters,
            expressionValidator = expressionValidator,
            scrubCtx = scrubCtx,
            onUpdateClip = onUpdateClip,
            onOpenComposer = onOpenComposer
        )
        is MathObject.RiemannIntegral -> AreaEditSection(
            clip = clip,
            obj = obj,
            graphClips = graphClips,
            parameters = parameters,
            expressionValidator = expressionValidator,
            scrubCtx = scrubCtx,
            onUpdateClip = onUpdateClip,
            onOpenComposer = onOpenComposer
        )
        is MathObject.DynamicalSystem -> DynamicalSystemInspector(
            clip = clip,
            obj = obj,
            parameters = parameters,
            scrubCtx = scrubCtx,
            onUpdateClip = onUpdateClip,
            onEnable3DMode = onEnable3DMode,
            onOpenComposer = onOpenComposer
        )
        is MathObject.VectorField -> VectorFieldInspector(
            clip = clip,
            obj = obj,
            parameters = parameters,
            scrubCtx = scrubCtx,
            onUpdateClip = onUpdateClip,
            onOpenComposer = onOpenComposer
        )
        is MathObject.WaveInterferenceField -> WaveInterferenceInspector(
            clip = clip,
            obj = obj,
            parameters = parameters,
            scrubCtx = scrubCtx,
            onUpdateClip = onUpdateClip
        )
        is MathObject.SmartConnector -> SmartConnectorInspector(
            clip = clip,
            connector = obj,
            allClips = allClips,
            scrubCtx = scrubCtx,
            onUpdate = { updatedConnector, recordUndo ->
                onUpdateClip(clip.copy(mathObject = updatedConnector), recordUndo)
            }
        )
        is MathObject.ParametricCurve -> ParametricCurveInspector(
            clip = clip,
            obj = obj,
            is3DMode = is3DMode,
            parameters = parameters,
            scrubCtx = scrubCtx,
            onUpdateClip = onUpdateClip,
            onEnable3DMode = onEnable3DMode,
            onOpenComposer = onOpenComposer
        )
        is MathObject.AngleArc -> AngleArcInspector(
            clip = clip,
            obj = obj,
            allClips = allClips,
            scrubCtx = scrubCtx,
            onUpdateClip = onUpdateClip
        )
        is MathObject.NumberLine -> NumberLineInspector(
            clip = clip,
            nl = obj,
            scrubCtx = scrubCtx,
            onUpdateClip = onUpdateClip,
            onOpenComposer = onOpenComposer
        )
        is MathObject.MathMatrixTable -> MathMatrixTableInspector(
            clip = clip,
            mat = obj,
            parameters = parameters,
            scrubCtx = scrubCtx,
            onUpdateClip = onUpdateClip
        )
        is MathObject.FreehandDrawing -> FreehandDrawingInspector(
            clip = clip,
            drawing = obj,
            isDrawMode = isDrawMode,
            activeBrushStyle = activeBrushStyle,
            activeInkColorHex = activeInkColorHex,
            activeInkWidthScale = activeInkWidthScale,
            scrubCtx = scrubCtx,
            onEnterDrawMode = { onEnterDrawMode(clip.id) },
            onExitDrawMode = onExitDrawMode,
            onSetBrushStyle = onSetBrushStyle,
            onSetInkColorHex = onSetInkColorHex,
            onSetInkWidthScale = onSetInkWidthScale,
            onUndoLastStroke = { onUndoLastStroke(clip.id) },
            onClearAllStrokes = { onClearAllStrokes(clip.id) },
            onUpdate = { updatedDrawing, recordUndo ->
                onUpdateClip(clip.copy(mathObject = updatedDrawing), recordUndo)
            }
        )
        is MathObject.Solid3D -> Solid3DInspector(
            clip = clip,
            solid = obj,
            scrubCtx = scrubCtx,
            onUpdateClip = onUpdateClip
        )
    }
}

@Composable
private fun EquationEditSection(
    clip: MathClip,
    obj: MathObject.LatexEquation,
    currentTimeSec: Float,
    is3DMode: Boolean,
    parameters: List<MathParameter>,
    latexPreviewCache: LatexBitmapCache,
    scrubCtx: InspectorScrubContext,
    onUpdateClip: (MathClip, Boolean) -> Unit,
    onAddEquationStage: (String, Float) -> Unit,
    onUpdateEquationStage: (Int, EquationStage, Boolean) -> Unit,
    onRemoveEquationStage: (Int) -> Unit,
    onOpenComposer: (MathComposerRequest) -> Unit
) {
    val paramValues = remember(parameters, currentTimeSec) {
        ParameterEngine.evaluateParameters(parameters, currentTimeSec)
    }
    val resolvedLatex = remember(obj.latex, paramValues) {
        val substituted = ParameterEngine.substituteLatexParameters(obj.latex, paramValues)
        ExpressionToLatex.sanitizeLatexForLivePreview(substituted)
    }
    val previewBitmap = remember(resolvedLatex) {
        if (resolvedLatex.isNotBlank()) {
            latexPreviewCache.getOrRender(resolvedLatex, 56f, 0xFFFFFFFF.toInt()).asImageBitmap()
        } else null
    }

    // Primary Controls grouped in StudioCard
    StudioCard(
        modifier = Modifier.fillMaxWidth(),
        containerColor = StudioSurface,
        contentPadding = PaddingValues(8.dp)
    ) {
        Surface(
            onClick = {
                onOpenComposer(
                    MathComposerRequest(
                        title = "Edit Equation",
                        initialValue = obj.latex,
                        mode = MathInputMode.LATEX,
                        onConfirm = { newLatex ->
                            onUpdateClip(clip.copy(mathObject = obj.copy(latex = newLatex)), true)
                        }
                    )
                )
            },
            shape = RoundedCornerShape(10.dp),
            color = CanvasBackdrop,
            border = BorderStroke(0.5.dp, SubtleDivider),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(64.dp),
                    contentAlignment = Alignment.Center
                ) {
                    if (previewBitmap != null) {
                        Image(
                            bitmap = previewBitmap,
                            contentDescription = "Equation preview",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Text("Empty equation", color = TextSecondary, fontSize = 12.sp)
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.Edit, null, tint = AccentPrimary, modifier = Modifier.size(13.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = "Tap to edit equation",
                        color = AccentPrimary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }

        InspectorParamRow(
            id = "eq.fontSize",
            label = "Text Size",
            value = obj.fontSizePx,
            range = 28f..140f,
            step = 2f,
            defaultValue = 64f,
            format = { "${it.roundToInt()} px" },
            scrubCtx = scrubCtx,
            onValueChange = { size ->
                onUpdateClip(clip.copy(mathObject = obj.copy(fontSizePx = size)), false)
            }
        )

        if (is3DMode) {
            TogglePill("Face Camera (Billboard)", obj.billboardIn3D) {
                onUpdateClip(clip.copy(mathObject = obj.copy(billboardIn3D = it)), true)
            }
        }
    }

    // Advanced Accordion: Equation Morphing (Step-by-Step)
    CollapsibleSection(
        title = "Animate Equation Steps",
        subtitle = if (obj.stages.isNotEmpty()) "${obj.stages.size} steps" else null,
        initiallyExpanded = false
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Transform smoothly step-by-step",
                color = TextSecondary,
                fontSize = 11.sp,
                modifier = Modifier.weight(1f)
            )
            QuickChip("+ Add Step") {
                val localOffset = (currentTimeSec - clip.startTimeSec).coerceIn(0f, clip.durationSec)
                onAddEquationStage(obj.latex, localOffset)
            }
        }

        obj.stages.forEachIndexed { idx, stage ->
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = PanelSurface,
                border = BorderStroke(0.5.dp, SubtleDivider),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "Step ${idx + 1} at ${formatDecimal(stage.timeOffsetSec)}s",
                            color = AccentPrimary,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(onClick = { onRemoveEquationStage(idx) }, modifier = Modifier.size(24.dp)) {
                            Icon(Icons.Rounded.DeleteOutline, "Remove Step", tint = StudioTheme.AccentRed, modifier = Modifier.size(15.dp))
                        }
                    }
                    FormulaPreviewBox(
                        label = "Step Formula",
                        value = stage.latex,
                        hintText = "Tap to edit step",
                        onClick = {
                            onOpenComposer(
                                MathComposerRequest(
                                    title = "Edit Step ${idx + 1}",
                                    initialValue = stage.latex,
                                    mode = MathInputMode.LATEX,
                                    onConfirm = { newText ->
                                        onUpdateEquationStage(idx, stage.copy(latex = newText), true)
                                    }
                                )
                            )
                        }
                    )
                    InspectorParamRow(
                        id = "eq.stage.$idx.time",
                        label = "At Time",
                        value = stage.timeOffsetSec,
                        range = 0f..clip.durationSec.coerceAtLeast(0.5f),
                        step = 0.1f,
                        defaultValue = (clip.durationSec * 0.5f).coerceIn(0f, clip.durationSec.coerceAtLeast(0.5f)),
                        format = { "${formatDecimal(it)}s" },
                        scrubCtx = scrubCtx,
                        onValueChange = { t ->
                            onUpdateEquationStage(idx, stage.copy(timeOffsetSec = t), false)
                        }
                    )
                    InspectorParamRow(
                        id = "eq.stage.$idx.dur",
                        label = "Morph Dur.",
                        value = stage.morphDurationSec,
                        range = 0.2f..3f,
                        step = 0.1f,
                        defaultValue = 0.8f,
                        format = { "${formatDecimal(it)}s" },
                        scrubCtx = scrubCtx,
                        onValueChange = { d ->
                            onUpdateEquationStage(idx, stage.copy(morphDurationSec = d), false)
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun CurveEditSection(
    clip: MathClip,
    obj: MathObject.FunctionGraph,
    parameters: List<MathParameter>,
    expressionValidator: ExpressionCache,
    scrubCtx: InspectorScrubContext,
    onUpdateClip: (MathClip, Boolean) -> Unit,
    onOpenComposer: (MathComposerRequest) -> Unit
) {
    val paramNames = remember(parameters) { parameters.map { it.name }.toSet() }
    val isValid = remember(obj.expression, paramNames) {
        expressionValidator.isValid(obj.expression, paramNames)
    }

    StudioCard(
        modifier = Modifier.fillMaxWidth(),
        containerColor = StudioSurface,
        contentPadding = PaddingValues(8.dp)
    ) {
        FormulaPreviewBox(
            label = "Formula y = f(x, t)",
            value = obj.expression,
            hintText = "Tap to edit formula",
            isError = !isValid,
            onClick = {
                onOpenComposer(
                    MathComposerRequest(
                        title = "Edit Curve f(x)",
                        initialValue = obj.expression,
                        mode = MathInputMode.FORMULA,
                        onConfirm = { expr ->
                            onUpdateClip(
                                clip.copy(name = expr.ifBlank { clip.name }, mathObject = obj.copy(expression = expr)),
                                true
                            )
                        }
                    )
                )
            }
        )
        InspectorParamRow(
            id = "curve.xMin",
            label = "Start x",
            value = obj.xMin,
            range = -12f..-0.5f,
            step = 0.5f,
            defaultValue = -6f,
            format = ::formatDecimal,
            scrubCtx = scrubCtx,
            onValueChange = { v ->
                val clamped = v.coerceAtMost(obj.xMax - 0.5f)
                onUpdateClip(clip.copy(mathObject = obj.copy(xMin = clamped)), false)
            }
        )
        InspectorParamRow(
            id = "curve.xMax",
            label = "End x",
            value = obj.xMax,
            range = 0.5f..12f,
            step = 0.5f,
            defaultValue = 6f,
            format = ::formatDecimal,
            scrubCtx = scrubCtx,
            onValueChange = { v ->
                val clamped = v.coerceAtLeast(obj.xMin + 0.5f)
                onUpdateClip(clip.copy(mathObject = obj.copy(xMax = clamped)), false)
            }
        )
    }
}

@Composable
private fun Surface3DEditSection(
    clip: MathClip,
    obj: MathObject.Surface3D,
    parameters: List<MathParameter>,
    expressionValidator: ExpressionCache,
    scrubCtx: InspectorScrubContext,
    onUpdateClip: (MathClip, Boolean) -> Unit,
    onOpenComposer: (MathComposerRequest) -> Unit
) {
    val paramNames = remember(parameters) { parameters.map { it.name }.toSet() }
    val isValid = remember(obj.expression, paramNames) {
        expressionValidator.isValid(obj.expression, paramNames)
    }

    StudioCard(
        modifier = Modifier.fillMaxWidth(),
        containerColor = StudioSurface,
        contentPadding = PaddingValues(8.dp)
    ) {
        FormulaPreviewBox(
            label = "Surface z = f(x, y, t)",
            value = obj.expression,
            hintText = "Tap to edit 3D formula",
            isError = !isValid,
            onClick = {
                onOpenComposer(
                    MathComposerRequest(
                        title = "Edit 3D Surface z = f(x, y, t)",
                        initialValue = obj.expression,
                        mode = MathInputMode.FORMULA,
                        onConfirm = { expr ->
                            onUpdateClip(clip.copy(mathObject = obj.copy(expression = expr)), true)
                        }
                    )
                )
            }
        )

        Text("Quick Surface Presets", color = TextSecondary, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            val presets = listOf(
                "Ripple" to "sin(sqrt(x^2 + y^2) - t)",
                "Saddle" to "0.2*(x^2 - y^2)",
                "Bowl" to "0.18*(x^2 + y^2) - 1.5",
                "Wave" to "sin(x)*cos(y + t)"
            )
            presets.forEach { (label, expr) ->
                QuickChip(label, selected = obj.expression == expr) {
                    onUpdateClip(clip.copy(mathObject = obj.copy(expression = expr)), true)
                }
            }
        }

        TogglePill("Show Mesh Grid", obj.showWireframe) {
            onUpdateClip(clip.copy(mathObject = obj.copy(showWireframe = it)), true)
        }
    }

    CollapsibleSection(title = "Domain & Appearance", initiallyExpanded = false) {
        InspectorParamRow("s3d.xMin", "X Min", obj.xMin, -8f..-0.5f, 0.25f, -3.5f, ::formatDecimal, scrubCtx) {
            onUpdateClip(clip.copy(mathObject = obj.copy(xMin = it.coerceAtMost(obj.xMax - 0.5f))), false)
        }
        InspectorParamRow("s3d.xMax", "X Max", obj.xMax, 0.5f..8f, 0.25f, 3.5f, ::formatDecimal, scrubCtx) {
            onUpdateClip(clip.copy(mathObject = obj.copy(xMax = it.coerceAtLeast(obj.xMin + 0.5f))), false)
        }
        InspectorParamRow("s3d.yMin", "Y Min", obj.yMin, -8f..-0.5f, 0.25f, -3.5f, ::formatDecimal, scrubCtx) {
            onUpdateClip(clip.copy(mathObject = obj.copy(yMin = it.coerceAtMost(obj.yMax - 0.5f))), false)
        }
        InspectorParamRow("s3d.yMax", "Y Max", obj.yMax, 0.5f..8f, 0.25f, 3.5f, ::formatDecimal, scrubCtx) {
            onUpdateClip(clip.copy(mathObject = obj.copy(yMax = it.coerceAtLeast(obj.yMin + 0.5f))), false)
        }
        InspectorParamRow(
            id = "s3d.res",
            label = "Grid Detail",
            value = obj.gridResolution.toFloat(),
            range = 10f..42f,
            step = 2f,
            defaultValue = 26f,
            format = { v -> val n = v.roundToInt(); "${n}×${n}" },
            scrubCtx = scrubCtx
        ) {
            onUpdateClip(clip.copy(mathObject = obj.copy(gridResolution = it.roundToInt().coerceIn(10, 42))), false)
        }
        InspectorParamRow(
            id = "s3d.alpha",
            label = "Fill Opacity",
            value = obj.fillAlpha,
            range = 0.1f..1f,
            step = 0.05f,
            defaultValue = 0.78f,
            format = { "${(it * 100f).roundToInt()}%" },
            scrubCtx = scrubCtx
        ) {
            onUpdateClip(clip.copy(mathObject = obj.copy(fillAlpha = it)), false)
        }
        Text("Peak Color", color = TextSecondary, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            MathPalette.allSwatches.forEach { swatchInt ->
                val swatchLong = swatchInt.toLong() and 0xFFFFFFFFL
                val selected = (obj.endColorHex and 0xFFFFFFFFL) == swatchLong
                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .clip(CircleShape)
                        .background(Color(swatchInt))
                        .border(if (selected) 2.5.dp else 1.dp, if (selected) Color.White else SubtleDivider, CircleShape)
                        .clickable {
                            onUpdateClip(clip.copy(mathObject = obj.copy(endColorHex = swatchLong)), true)
                        }
                )
            }
        }
    }
}

@Composable
private fun GraphPaperEditSection(
    clip: MathClip,
    obj: MathObject.CoordinateGrid,
    scrubCtx: InspectorScrubContext,
    onUpdateClip: (MathClip, Boolean) -> Unit
) {
    StudioCard(
        modifier = Modifier.fillMaxWidth(),
        containerColor = StudioSurface,
        contentPadding = PaddingValues(8.dp)
    ) {
        TogglePill("Show Axes", obj.showAxes) {
            onUpdateClip(clip.copy(mathObject = obj.copy(showAxes = it)), true)
        }
        TogglePill("Show Sub-grid", obj.showSubGrid) {
            onUpdateClip(clip.copy(mathObject = obj.copy(showSubGrid = it)), true)
        }
    }

    // Collapsed Advanced Accordion: 2x2 Matrix Warp
    CollapsibleSection(
        title = "Warp Space (2×2 Matrix)",
        subtitle = if (obj.animateTransform) "On" else null,
        initiallyExpanded = false
    ) {
        TogglePill("Enable 2×2 Warp", obj.animateTransform) {
            onUpdateClip(clip.copy(mathObject = obj.copy(animateTransform = it)), true)
        }

        if (obj.animateTransform) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                QuickChip("Rotate 90°") {
                    onUpdateClip(clip.copy(mathObject = obj.copy(iHatX = 0f, iHatY = 1f, jHatX = -1f, jHatY = 0f)), true)
                }
                QuickChip("Shear") {
                    onUpdateClip(clip.copy(mathObject = obj.copy(iHatX = 1f, iHatY = 0f, jHatX = 1f, jHatY = 1f)), true)
                }
                QuickChip("Scale 2×") {
                    onUpdateClip(clip.copy(mathObject = obj.copy(iHatX = 2f, iHatY = 0f, jHatX = 0f, jHatY = 2f)), true)
                }
                QuickChip("Reset") {
                    onUpdateClip(clip.copy(mathObject = obj.copy(iHatX = 1f, iHatY = 0f, jHatX = 0f, jHatY = 1f)), true)
                }
            }

            InspectorParamRow("grid.ix", "i-hat X (a)", obj.iHatX, -3f..3f, 0.1f, 1f, ::formatDecimal, scrubCtx) {
                onUpdateClip(clip.copy(mathObject = obj.copy(iHatX = it)), false)
            }
            InspectorParamRow("grid.iy", "i-hat Y (c)", obj.iHatY, -3f..3f, 0.1f, 0f, ::formatDecimal, scrubCtx) {
                onUpdateClip(clip.copy(mathObject = obj.copy(iHatY = it)), false)
            }
            InspectorParamRow("grid.jx", "j-hat X (b)", obj.jHatX, -3f..3f, 0.1f, 0f, ::formatDecimal, scrubCtx) {
                onUpdateClip(clip.copy(mathObject = obj.copy(jHatX = it)), false)
            }
            InspectorParamRow("grid.jy", "j-hat Y (d)", obj.jHatY, -3f..3f, 0.1f, 1f, ::formatDecimal, scrubCtx) {
                onUpdateClip(clip.copy(mathObject = obj.copy(jHatY = it)), false)
            }
        }
    }
}

@Composable
private fun VectorEditSection(
    clip: MathClip,
    obj: MathObject.MathVector,
    is3DMode: Boolean,
    parameters: List<MathParameter>,
    expressionValidator: ExpressionCache,
    scrubCtx: InspectorScrubContext,
    onUpdateClip: (MathClip, Boolean) -> Unit,
    onOpenComposer: (MathComposerRequest) -> Unit
) {
    val paramNames = remember(parameters) { parameters.map { it.name }.toSet() }

    // Primary Controls: Start/End X, Y (+ Z in 3D mode)
    StudioCard(
        modifier = Modifier.fillMaxWidth(),
        containerColor = StudioSurface,
        contentPadding = PaddingValues(8.dp)
    ) {
        InspectorParamRow("vec.sx", "Start X", obj.startX, -6f..6f, 0.1f, 0f, ::formatDecimal, scrubCtx) {
            onUpdateClip(clip.copy(mathObject = obj.copy(startX = it)), false)
        }
        InspectorParamRow("vec.sy", "Start Y", obj.startY, -4f..4f, 0.1f, 0f, ::formatDecimal, scrubCtx) {
            onUpdateClip(clip.copy(mathObject = obj.copy(startY = it)), false)
        }
        if (is3DMode) {
            InspectorParamRow("vec.sz", "Start Z", obj.startZ, -4f..4f, 0.1f, 0f, ::formatDecimal, scrubCtx) {
                onUpdateClip(clip.copy(mathObject = obj.copy(startZ = it)), false)
            }
        }
        InspectorParamRow("vec.ex", "Tip X", obj.endX, -6f..6f, 0.1f, 2f, ::formatDecimal, scrubCtx) {
            onUpdateClip(clip.copy(mathObject = obj.copy(endX = it)), false)
        }
        InspectorParamRow("vec.ey", "Tip Y", obj.endY, -4f..4f, 0.1f, 1f, ::formatDecimal, scrubCtx) {
            onUpdateClip(clip.copy(mathObject = obj.copy(endY = it)), false)
        }
        if (is3DMode) {
            InspectorParamRow("vec.ez", "Tip Z", obj.endZ, -4f..4f, 0.1f, 0f, ::formatDecimal, scrubCtx) {
                onUpdateClip(clip.copy(mathObject = obj.copy(endZ = it)), false)
            }
        }
    }

    // Collapsed Accordion: Formula Link & Label
    CollapsibleSection(
        title = "Advanced: Formula Link",
        subtitle = if (obj.endXExpr.isNotBlank() || obj.endYExpr.isNotBlank()) "Linked" else null,
        initiallyExpanded = false
    ) {
        TogglePill("Show Name Tag", obj.showLabel) {
            onUpdateClip(clip.copy(mathObject = obj.copy(showLabel = it)), true)
        }
        FormulaPreviewBox(
            label = "Vector Name",
            value = obj.label,
            hintText = "Tap to edit name",
            onClick = {
                onOpenComposer(
                    MathComposerRequest(
                        title = "Edit Vector Name",
                        initialValue = obj.label,
                        mode = MathInputMode.LATEX,
                        onConfirm = { text ->
                            onUpdateClip(clip.copy(mathObject = obj.copy(label = text)), true)
                        }
                    )
                )
            }
        )
        FormulaPreviewBox(
            label = "Tip X Formula (optional)",
            value = obj.endXExpr,
            hintText = "Tap to link formula (e.g. cos(t))",
            isError = obj.endXExpr.isNotBlank() && !expressionValidator.isValid(obj.endXExpr, paramNames),
            onClick = {
                onOpenComposer(
                    MathComposerRequest(
                        title = "Tip X Formula",
                        initialValue = obj.endXExpr,
                        mode = MathInputMode.FORMULA,
                        onConfirm = { expr ->
                            onUpdateClip(clip.copy(mathObject = obj.copy(endXExpr = expr)), true)
                        }
                    )
                )
            }
        )
        FormulaPreviewBox(
            label = "Tip Y Formula (optional)",
            value = obj.endYExpr,
            hintText = "Tap to link formula (e.g. sin(t))",
            isError = obj.endYExpr.isNotBlank() && !expressionValidator.isValid(obj.endYExpr, paramNames),
            onClick = {
                onOpenComposer(
                    MathComposerRequest(
                        title = "Tip Y Formula",
                        initialValue = obj.endYExpr,
                        mode = MathInputMode.FORMULA,
                        onConfirm = { expr ->
                            onUpdateClip(clip.copy(mathObject = obj.copy(endYExpr = expr)), true)
                        }
                    )
                )
            }
        )
    }
}

@Composable
private fun PlainTextEditSection(
    clip: MathClip,
    obj: MathObject.PlainText,
    currentTimeSec: Float,
    is3DMode: Boolean,
    parameters: List<MathParameter>,
    scrubCtx: InspectorScrubContext,
    onUpdateClip: (MathClip, Boolean) -> Unit,
    onAddTextMorphStage: (String, Float) -> Unit,
    onUpdateTextMorphStage: (Int, TextMorphStage, Boolean) -> Unit,
    onRemoveTextMorphStage: (Int) -> Unit,
    onOpenTextEditor: (PlainTextEditorRequest) -> Unit
) {
    val paramValues = remember(parameters, currentTimeSec) {
        ParameterEngine.evaluateParameters(parameters, currentTimeSec)
    }
    val resolvedText = remember(obj.text, paramValues) {
        ParameterEngine.substituteLatexParameters(obj.text, paramValues)
    }

    StudioCard(
        modifier = Modifier.fillMaxWidth(),
        containerColor = StudioSurface,
        contentPadding = PaddingValues(8.dp)
    ) {
        Surface(
            onClick = {
                onOpenTextEditor(
                    PlainTextEditorRequest(
                        title = "Edit Text",
                        initialText = obj.text,
                        onConfirm = { newText ->
                            val shortName = newText.trim().lineSequence().firstOrNull().orEmpty().take(20)
                            onUpdateClip(
                                clip.copy(
                                    name = shortName.ifBlank { "Text" },
                                    mathObject = obj.copy(text = newText)
                                ),
                                true
                            )
                        }
                    )
                )
            },
            shape = RoundedCornerShape(10.dp),
            color = CanvasBackdrop,
            border = BorderStroke(0.5.dp, SubtleDivider),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp, max = 80.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = resolvedText.ifBlank { "Empty text" },
                        color = if (resolvedText.isBlank()) TextSecondary else TextPrimary,
                        fontFamily = when (obj.fontStyle) {
                            TextFontStyle.SANS -> FontFamily.SansSerif
                            TextFontStyle.SERIF -> FontFamily.Serif
                            TextFontStyle.MONOSPACE -> FontFamily.Monospace
                        },
                        fontWeight = if (obj.isBold) FontWeight.Bold else FontWeight.Normal,
                        fontStyle = if (obj.isItalic) FontStyle.Italic else FontStyle.Normal,
                        fontSize = 15.sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.Edit, null, tint = AccentPrimary, modifier = Modifier.size(13.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = "Tap to edit text",
                        color = AccentPrimary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }

        InspectorParamRow(
            id = "text.fontSize",
            label = "Font Size",
            value = obj.fontSizeSp,
            range = 20f..120f,
            step = 2f,
            defaultValue = 52f,
            format = { "${it.roundToInt()} sp" },
            scrubCtx = scrubCtx
        ) { sz ->
            onUpdateClip(clip.copy(mathObject = obj.copy(fontSizeSp = sz)), false)
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(modifier = Modifier.weight(1f)) {
                SegmentedPillRow(
                    options = listOf(
                        TextFontStyle.SANS to "Sans",
                        TextFontStyle.SERIF to "Serif",
                        TextFontStyle.MONOSPACE to "Mono"
                    ),
                    selected = obj.fontStyle,
                    onSelect = { style ->
                        onUpdateClip(clip.copy(mathObject = obj.copy(fontStyle = style)), true)
                    }
                )
            }
            QuickChip("B", selected = obj.isBold) {
                onUpdateClip(clip.copy(mathObject = obj.copy(isBold = !obj.isBold)), true)
            }
            QuickChip("I", selected = obj.isItalic) {
                onUpdateClip(clip.copy(mathObject = obj.copy(isItalic = !obj.isItalic)), true)
            }
        }

        if (is3DMode) {
            TogglePill("Face Camera (Billboard)", obj.billboardIn3D) {
                onUpdateClip(clip.copy(mathObject = obj.copy(billboardIn3D = it)), true)
            }
        }
    }

    // Collapsible Accordion: Animate Text Transform
    CollapsibleSection(
        title = "Animate Text Transform",
        subtitle = if (obj.morphStages.isNotEmpty()) "${obj.morphStages.size} steps" else null,
        initiallyExpanded = false
    ) {
        Text("Morph Style", color = TextSecondary, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
        StudioChipGrid(
            options = listOf(
                TextMorphStyle.WORD_GLIDE to "Word Glide",
                TextMorphStyle.CHAR_GLIDE to "Letter Glide",
                TextMorphStyle.CROSSFADE_SLIDE to "Slide Fade"
            ),
            selected = obj.morphStyle,
            onSelect = { style ->
                onUpdateClip(clip.copy(mathObject = obj.copy(morphStyle = style)), true)
            }
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Morph words or letters smoothly",
                color = TextSecondary,
                fontSize = 11.sp,
                modifier = Modifier.weight(1f)
            )
            QuickChip("+ Add Next Text") {
                val localOffset = (currentTimeSec - clip.startTimeSec).coerceIn(0f, clip.durationSec)
                onAddTextMorphStage(obj.text, localOffset)
            }
        }

        obj.morphStages.forEachIndexed { idx, stage ->
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = PanelSurface,
                border = BorderStroke(0.5.dp, SubtleDivider),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "Step ${idx + 1} at ${formatDecimal(stage.timeOffsetSec)}s",
                            color = AccentPrimary,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(onClick = { onRemoveTextMorphStage(idx) }, modifier = Modifier.size(24.dp)) {
                            Icon(Icons.Rounded.DeleteOutline, "Remove Step", tint = StudioTheme.AccentRed, modifier = Modifier.size(15.dp))
                        }
                    }

                    FormulaPreviewBox(
                        label = "Text",
                        value = stage.text,
                        hintText = "Tap to edit step text",
                        onClick = {
                            onOpenTextEditor(
                                PlainTextEditorRequest(
                                    title = "Edit Step ${idx + 1} Text",
                                    initialText = stage.text,
                                    onConfirm = { newText ->
                                        onUpdateTextMorphStage(idx, stage.copy(text = newText), true)
                                    }
                                )
                            )
                        }
                    )

                    InspectorParamRow(
                        id = "text.stage.$idx.time",
                        label = "At Time",
                        value = stage.timeOffsetSec,
                        range = 0f..clip.durationSec.coerceAtLeast(0.5f),
                        step = 0.1f,
                        defaultValue = (clip.durationSec * 0.5f).coerceIn(0f, clip.durationSec.coerceAtLeast(0.5f)),
                        format = { "${formatDecimal(it)}s" },
                        scrubCtx = scrubCtx
                    ) { t ->
                        onUpdateTextMorphStage(idx, stage.copy(timeOffsetSec = t), false)
                    }
                    InspectorParamRow(
                        id = "text.stage.$idx.dur",
                        label = "Morph Dur.",
                        value = stage.morphDurationSec,
                        range = 0.2f..3f,
                        step = 0.1f,
                        defaultValue = 0.8f,
                        format = { "${formatDecimal(it)}s" },
                        scrubCtx = scrubCtx
                    ) { d ->
                        onUpdateTextMorphStage(idx, stage.copy(morphDurationSec = d), false)
                    }
                }
            }
        }
    }
}

@Composable
private fun ShapeEditSection(
    clip: MathClip,
    obj: MathObject.GeometricShape,
    currentTimeSec: Float,
    parameters: List<MathParameter>,
    expressionValidator: ExpressionCache,
    scrubCtx: InspectorScrubContext,
    onUpdateClip: (MathClip, Boolean) -> Unit,
    onAddShapeMorphStage: (Float) -> Unit,
    onUpdateShapeMorphStage: (Int, ShapeMorphStage, Boolean) -> Unit,
    onRemoveShapeMorphStage: (Int) -> Unit,
    onOpenComposer: (MathComposerRequest) -> Unit
) {
    val paramNames = remember(parameters) { parameters.map { it.name }.toSet() }
    val shapeOptions = remember {
        listOf(
            ShapeType.CIRCLE to "Circle",
            ShapeType.RECTANGLE to "Rect",
            ShapeType.POLYGON to "Polygon",
            ShapeType.STAR to "Star",
            ShapeType.LINE to "Line",
            ShapeType.ARROW to "Arrow"
        )
    }

    StudioCard(
        modifier = Modifier.fillMaxWidth(),
        containerColor = StudioSurface,
        contentPadding = PaddingValues(8.dp)
    ) {
        Text("Shape Type", color = TextSecondary, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
        StudioChipGrid(
            options = shapeOptions,
            selected = obj.shapeType,
            onSelect = { type ->
                onUpdateClip(clip.copy(mathObject = obj.copy(shapeType = type)), true)
            }
        )

        if (obj.shapeType == ShapeType.RECTANGLE) {
            InspectorParamRow("shape.w", "Width", obj.width, 0.3f..8f, 0.1f, 2.4f, ::formatDecimal, scrubCtx) {
                onUpdateClip(clip.copy(mathObject = obj.copy(width = it)), false)
            }
            InspectorParamRow("shape.h", "Height", obj.height, 0.3f..6f, 0.1f, 1.6f, ::formatDecimal, scrubCtx) {
                onUpdateClip(clip.copy(mathObject = obj.copy(height = it)), false)
            }
        } else {
            val isLen = obj.shapeType == ShapeType.LINE || obj.shapeType == ShapeType.ARROW
            InspectorParamRow(
                id = "shape.r",
                label = if (isLen) "Length" else "Radius",
                value = obj.radius,
                range = 0.3f..6f,
                step = 0.1f,
                defaultValue = 1.5f,
                format = ::formatDecimal,
                scrubCtx = scrubCtx
            ) { r ->
                onUpdateClip(clip.copy(mathObject = obj.copy(radius = r)), false)
            }
        }

        if (obj.shapeType == ShapeType.POLYGON || obj.shapeType == ShapeType.STAR) {
            if (obj.sidesExpr.isBlank()) {
                InspectorParamRow(
                    id = "shape.sides",
                    label = "Sides",
                    value = obj.sides.toFloat(),
                    range = 3f..48f,
                    step = 1f,
                    defaultValue = 6f,
                    format = { it.roundToInt().toString() },
                    scrubCtx = scrubCtx
                ) { s ->
                    onUpdateClip(clip.copy(mathObject = obj.copy(sides = s.roundToInt().coerceIn(3, 64))), false)
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    parameters.forEach { param ->
                        QuickChip("Link: ${param.name}") {
                            onUpdateClip(clip.copy(mathObject = obj.copy(sidesExpr = param.name)), true)
                        }
                    }
                    QuickChip("Sides Formula") {
                        onOpenComposer(
                            MathComposerRequest(
                                title = "Animate Sides Formula",
                                initialValue = obj.sidesExpr.ifBlank { obj.sides.toString() },
                                mode = MathInputMode.FORMULA,
                                onConfirm = { expr ->
                                    onUpdateClip(clip.copy(mathObject = obj.copy(sidesExpr = expr)), true)
                                }
                            )
                        )
                    }
                }
                Text(
                    text = "Tip: Animate Sides from 3 to 48 to morph into a Circle",
                    color = TextSecondary,
                    fontSize = 10.sp
                )
            } else {
                ExpressionOrSliderField(
                    id = "shape.sidesExpr",
                    label = "Sides Formula",
                    expr = obj.sidesExpr,
                    range = 3f..48f,
                    step = 1f,
                    defaultValue = 6f,
                    integerSlider = true,
                    isValid = expressionValidator.isValid(obj.sidesExpr, paramNames),
                    scrubCtx = scrubCtx,
                    onOpenComposer = {
                        onOpenComposer(
                            MathComposerRequest(
                                title = "Edit Sides Formula",
                                initialValue = obj.sidesExpr,
                                mode = MathInputMode.FORMULA,
                                onConfirm = { expr ->
                                    onUpdateClip(clip.copy(mathObject = obj.copy(sidesExpr = expr)), true)
                                }
                            )
                        )
                    },
                    onExprChange = { expr, undo ->
                        onUpdateClip(clip.copy(mathObject = obj.copy(sidesExpr = expr)), undo)
                    }
                )
                QuickChip("Unlink Slider") {
                    onUpdateClip(clip.copy(mathObject = obj.copy(sidesExpr = "")), true)
                }
            }
        }
    }

    // Collapsible Accordion 1: Morph to Another Shape
    CollapsibleSection(
        title = "Morph to Another Shape",
        subtitle = if (obj.morphStages.isNotEmpty()) "${obj.morphStages.size} steps" else null,
        initiallyExpanded = false
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Morph smoothly between shapes",
                color = TextSecondary,
                fontSize = 11.sp,
                modifier = Modifier.weight(1f)
            )
            QuickChip("+ Add Morph Step") {
                val localOffset = (currentTimeSec - clip.startTimeSec).coerceIn(0f, clip.durationSec)
                onAddShapeMorphStage(localOffset)
            }
        }

        val morphShapeChoices = remember {
            listOf(
                ShapeType.CIRCLE to "Circle",
                ShapeType.RECTANGLE to "Rect",
                ShapeType.POLYGON to "Poly",
                ShapeType.STAR to "Star"
            )
        }

        obj.morphStages.forEachIndexed { idx, stage ->
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = PanelSurface,
                border = BorderStroke(0.5.dp, SubtleDivider),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "Step ${idx + 1} at ${formatDecimal(stage.timeOffsetSec)}s",
                            color = AccentPrimary,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(onClick = { onRemoveShapeMorphStage(idx) }, modifier = Modifier.size(24.dp)) {
                            Icon(Icons.Rounded.DeleteOutline, "Remove Morph Step", tint = StudioTheme.AccentRed, modifier = Modifier.size(15.dp))
                        }
                    }

                    StudioChipGrid(
                        options = morphShapeChoices,
                        selected = stage.shapeType,
                        onSelect = { type ->
                            onUpdateShapeMorphStage(idx, stage.copy(shapeType = type), true)
                        }
                    )

                    InspectorParamRow(
                        id = "shape.stage.$idx.time",
                        label = "At Time",
                        value = stage.timeOffsetSec,
                        range = 0f..clip.durationSec.coerceAtLeast(0.5f),
                        step = 0.1f,
                        defaultValue = (clip.durationSec * 0.5f).coerceIn(0f, clip.durationSec.coerceAtLeast(0.5f)),
                        format = { "${formatDecimal(it)}s" },
                        scrubCtx = scrubCtx
                    ) { t ->
                        onUpdateShapeMorphStage(idx, stage.copy(timeOffsetSec = t), false)
                    }
                    InspectorParamRow(
                        id = "shape.stage.$idx.dur",
                        label = "Morph Dur.",
                        value = stage.morphDurationSec,
                        range = 0.2f..3f,
                        step = 0.1f,
                        defaultValue = 1.0f,
                        format = { "${formatDecimal(it)}s" },
                        scrubCtx = scrubCtx
                    ) { d ->
                        onUpdateShapeMorphStage(idx, stage.copy(morphDurationSec = d), false)
                    }

                    if (stage.shapeType == ShapeType.RECTANGLE) {
                        InspectorParamRow(
                            id = "shape.stage.$idx.w",
                            label = "Width",
                            value = stage.paramA * 2f,
                            range = 0.3f..8f,
                            step = 0.1f,
                            defaultValue = 3f,
                            format = ::formatDecimal,
                            scrubCtx = scrubCtx
                        ) { w ->
                            onUpdateShapeMorphStage(idx, stage.copy(paramA = w * 0.5f), false)
                        }
                        InspectorParamRow(
                            id = "shape.stage.$idx.h",
                            label = "Height",
                            value = stage.paramB * 2f,
                            range = 0.3f..6f,
                            step = 0.1f,
                            defaultValue = 3f,
                            format = ::formatDecimal,
                            scrubCtx = scrubCtx
                        ) { h ->
                            onUpdateShapeMorphStage(idx, stage.copy(paramB = h * 0.5f), false)
                        }
                    } else {
                        InspectorParamRow(
                            id = "shape.stage.$idx.r",
                            label = "Radius",
                            value = stage.paramA,
                            range = 0.3f..6f,
                            step = 0.1f,
                            defaultValue = 1.5f,
                            format = ::formatDecimal,
                            scrubCtx = scrubCtx
                        ) { r ->
                            onUpdateShapeMorphStage(idx, stage.copy(paramA = r, paramB = r), false)
                        }
                    }

                    if (stage.shapeType == ShapeType.POLYGON || stage.shapeType == ShapeType.STAR) {
                        InspectorParamRow(
                            id = "shape.stage.$idx.sides",
                            label = "Sides",
                            value = stage.sides.toFloat(),
                            range = 3f..48f,
                            step = 1f,
                            defaultValue = 6f,
                            format = { it.roundToInt().toString() },
                            scrubCtx = scrubCtx
                        ) { s ->
                            onUpdateShapeMorphStage(idx, stage.copy(sides = s.roundToInt().coerceIn(3, 64)), false)
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(7.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        MathPalette.allSwatches.forEach { colorInt ->
                            val hex = colorInt.toLong() and 0xFFFFFFFFL
                            val selected = (stage.colorHex.toInt() == colorInt)
                            Box(
                                modifier = Modifier
                                    .size(22.dp)
                                    .clip(CircleShape)
                                    .background(Color(colorInt))
                                    .border(
                                        width = if (selected) 2.dp else 1.dp,
                                        color = if (selected) Color.White else SubtleDivider,
                                        shape = CircleShape
                                    )
                                    .clickable {
                                        onUpdateShapeMorphStage(idx, stage.copy(colorHex = hex), true)
                                    }
                            )
                        }
                    }
                }
            }
        }
    }

    // Collapsible Accordion 2: Cut & Color Pieces
    CollapsibleSection(
        title = "Cut & Color Pieces",
        subtitle = if (obj.cutMode != ShapeCutMode.NONE) {
            val count = if (obj.cutMode == ShapeCutMode.ANGLE_SPLIT) 2 else obj.cutCount.coerceIn(2, 12)
            "$count pieces"
        } else null,
        initiallyExpanded = false
    ) {
        val cutModes = remember {
            listOf(
                ShapeCutMode.NONE to "None",
                ShapeCutMode.RADIAL_SLICES to "Pie Slices",
                ShapeCutMode.VERTICAL_STRIPS to "Vertical",
                ShapeCutMode.HORIZONTAL_STRIPS to "Horizontal",
                ShapeCutMode.ANGLE_SPLIT to "2 Halves"
            )
        }
        StudioChipGrid(
            options = cutModes,
            selected = obj.cutMode,
            onSelect = { mode ->
                val nextFill = if (mode != ShapeCutMode.NONE && obj.fillAlpha < 0.25f) 0.55f else obj.fillAlpha
                onUpdateClip(clip.copy(mathObject = obj.copy(cutMode = mode, fillAlpha = nextFill)), true)
            }
        )

        if (obj.cutMode != ShapeCutMode.NONE) {
            val pieceCount = if (obj.cutMode == ShapeCutMode.ANGLE_SPLIT) 2 else obj.cutCount.coerceIn(2, 12)
            if (obj.cutMode != ShapeCutMode.ANGLE_SPLIT) {
                InspectorParamRow(
                    id = "shape.cutCount",
                    label = "Pieces",
                    value = pieceCount.toFloat(),
                    range = 2f..12f,
                    step = 1f,
                    defaultValue = 2f,
                    format = { it.roundToInt().toString() },
                    scrubCtx = scrubCtx
                ) { c ->
                    onUpdateClip(clip.copy(mathObject = obj.copy(cutCount = c.roundToInt().coerceIn(2, 12))), false)
                }
            }

            InspectorParamRow(
                id = "shape.cutAngle",
                label = "Cut Angle",
                value = obj.cutAngleDeg,
                range = 0f..360f,
                step = 5f,
                defaultValue = 0f,
                format = { "${it.roundToInt()}°" },
                scrubCtx = scrubCtx
            ) { deg ->
                onUpdateClip(clip.copy(mathObject = obj.copy(cutAngleDeg = deg)), false)
            }

            InspectorParamRow(
                id = "shape.sliceGap",
                label = "Piece Gap",
                value = obj.sliceGap,
                range = 0f..0.4f,
                step = 0.02f,
                defaultValue = 0f,
                format = ::formatDecimal,
                scrubCtx = scrubCtx
            ) { gap ->
                onUpdateClip(clip.copy(mathObject = obj.copy(sliceGap = gap)), false)
            }

            var selectedPieceIdx by remember(clip.id, pieceCount) { mutableIntStateOf(0) }
            val activePieceIdx = selectedPieceIdx.coerceIn(0, pieceCount - 1)

            Text(
                text = "Piece Colors (tap a piece number, then pick color)",
                color = TextSecondary,
                fontSize = 10.sp
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                for (i in 0 until pieceCount) {
                    val pieceColorInt = obj.sliceColors.getOrNull(i)?.toInt() ?: defaultSliceColorInt(i)
                    val isSelectedPiece = i == activePieceIdx
                    Surface(
                        onClick = { selectedPieceIdx = i },
                        shape = RoundedCornerShape(999.dp),
                        color = if (isSelectedPiece) AccentPrimary.copy(alpha = 0.22f) else PanelSurface,
                        border = BorderStroke(0.5.dp, if (isSelectedPiece) AccentPrimary else SubtleDivider)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(10.dp)
                                    .clip(CircleShape)
                                    .background(Color(pieceColorInt))
                            )
                            Text(
                                text = "${i + 1}",
                                color = if (isSelectedPiece) AccentPrimary else TextPrimary,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val selectedPieceColorInt = obj.sliceColors.getOrNull(activePieceIdx)?.toInt()
                    ?: defaultSliceColorInt(activePieceIdx)
                MathPalette.allSwatches.forEach { colorInt ->
                    val isPicked = selectedPieceColorInt == colorInt
                    Box(
                        modifier = Modifier
                            .size(24.dp)
                            .clip(CircleShape)
                            .background(Color(colorInt))
                            .border(
                                width = if (isPicked) 2.5.dp else 1.dp,
                                color = if (isPicked) Color.White else SubtleDivider,
                                shape = CircleShape
                            )
                            .clickable {
                                val updatedColors = MutableList(pieceCount) { idx ->
                                    obj.sliceColors.getOrNull(idx)
                                        ?: (defaultSliceColorInt(idx).toLong() and 0xFFFFFFFFL)
                                }
                                updatedColors[activePieceIdx] = colorInt.toLong() and 0xFFFFFFFFL
                                onUpdateClip(clip.copy(mathObject = obj.copy(sliceColors = updatedColors)), true)
                            }
                    )
                }
            }
        }
    }

    // Advanced Accordion
    CollapsibleSection(title = "Advanced Options", initiallyExpanded = false) {
        InspectorParamRow(
            id = "shape.fillAlpha",
            label = "Fill Opacity",
            value = obj.fillAlpha,
            range = 0f..1f,
            step = 0.05f,
            defaultValue = 0.25f,
            format = { "${(it * 100f).roundToInt()}%" },
            scrubCtx = scrubCtx
        ) { alpha ->
            onUpdateClip(clip.copy(mathObject = obj.copy(fillAlpha = alpha)), false)
        }
    }
}

@Composable
private fun TangentEditSection(
    clip: MathClip,
    obj: MathObject.TangentSecantLine,
    graphClips: List<MathClip>,
    parameters: List<MathParameter>,
    expressionValidator: ExpressionCache,
    scrubCtx: InspectorScrubContext,
    onUpdateClip: (MathClip, Boolean) -> Unit,
    onOpenComposer: (MathComposerRequest) -> Unit
) {
    val paramNames = remember(parameters) { parameters.map { it.name }.toSet() }

    StudioCard(
        modifier = Modifier.fillMaxWidth(),
        containerColor = StudioSurface,
        contentPadding = PaddingValues(8.dp)
    ) {
        CurveSelectorDropdown(
            graphClips = graphClips,
            selectedClipId = obj.targetGraphClipId,
            onSelect = { id ->
                onUpdateClip(clip.copy(mathObject = obj.copy(targetGraphClipId = id)), true)
            }
        )

        if (obj.targetGraphClipId.isBlank()) {
            FormulaPreviewBox(
                label = "Custom Curve f(x)",
                value = obj.fallbackExpression,
                hintText = "Tap to edit curve",
                isError = !expressionValidator.isValid(obj.fallbackExpression, paramNames),
                onClick = {
                    onOpenComposer(
                        MathComposerRequest(
                            title = "Edit Custom Curve",
                            initialValue = obj.fallbackExpression,
                            mode = MathInputMode.FORMULA,
                            onConfirm = { expr ->
                                onUpdateClip(clip.copy(mathObject = obj.copy(fallbackExpression = expr)), true)
                            }
                        )
                    )
                }
            )
        }

        SegmentedPillRow(
            options = listOf(DerivativeMode.TANGENT to "Tangent", DerivativeMode.SECANT to "Secant"),
            selected = obj.mode,
            onSelect = { onUpdateClip(clip.copy(mathObject = obj.copy(mode = it)), true) }
        )

        ExpressionOrSliderField(
            id = "tan.x",
            label = "Point x",
            expr = obj.xExpr,
            range = -6f..6f,
            step = 0.1f,
            defaultValue = 0f,
            isValid = expressionValidator.isValid(obj.xExpr, paramNames),
            scrubCtx = scrubCtx,
            onOpenComposer = {
                onOpenComposer(
                    MathComposerRequest(
                        title = "Edit Point x",
                        initialValue = obj.xExpr,
                        mode = MathInputMode.FORMULA,
                        onConfirm = { newExpr ->
                            onUpdateClip(clip.copy(mathObject = obj.copy(xExpr = newExpr)), true)
                        }
                    )
                )
            },
            onExprChange = { newExpr, undo ->
                onUpdateClip(clip.copy(mathObject = obj.copy(xExpr = newExpr)), undo)
            }
        )

        if (obj.mode == DerivativeMode.SECANT) {
            ExpressionOrSliderField(
                id = "tan.dx",
                label = "Step dx",
                expr = obj.dxExpr,
                range = 0.05f..3f,
                step = 0.05f,
                defaultValue = 1.5f,
                isValid = expressionValidator.isValid(obj.dxExpr, paramNames),
                scrubCtx = scrubCtx,
                onOpenComposer = {
                    onOpenComposer(
                        MathComposerRequest(
                            title = "Edit Step dx",
                            initialValue = obj.dxExpr,
                            mode = MathInputMode.FORMULA,
                            onConfirm = { newExpr ->
                                onUpdateClip(clip.copy(mathObject = obj.copy(dxExpr = newExpr)), true)
                            }
                        )
                    )
                },
                onExprChange = { newExpr, undo ->
                    onUpdateClip(clip.copy(mathObject = obj.copy(dxExpr = newExpr)), undo)
                }
            )
        }
    }

    // Collapsed Accordion: Display Options
    CollapsibleSection(title = "Display Options", initiallyExpanded = false) {
        InspectorParamRow("tan.len", "Line Length", obj.lineLength, 1f..10f, 0.25f, 4.5f, ::formatDecimal, scrubCtx) {
            onUpdateClip(clip.copy(mathObject = obj.copy(lineLength = it)), false)
        }
        TogglePill("Show Dots", obj.showPoints) {
            onUpdateClip(clip.copy(mathObject = obj.copy(showPoints = it)), true)
        }
        TogglePill("Slope Triangle", obj.showSlopeTriangle) {
            onUpdateClip(clip.copy(mathObject = obj.copy(showSlopeTriangle = it)), true)
        }
        TogglePill("Slope Label", obj.showSlopeLabel) {
            onUpdateClip(clip.copy(mathObject = obj.copy(showSlopeLabel = it)), true)
        }
    }
}

@Composable
private fun AreaEditSection(
    clip: MathClip,
    obj: MathObject.RiemannIntegral,
    graphClips: List<MathClip>,
    parameters: List<MathParameter>,
    expressionValidator: ExpressionCache,
    scrubCtx: InspectorScrubContext,
    onUpdateClip: (MathClip, Boolean) -> Unit,
    onOpenComposer: (MathComposerRequest) -> Unit
) {
    val paramNames = remember(parameters) { parameters.map { it.name }.toSet() }

    StudioCard(
        modifier = Modifier.fillMaxWidth(),
        containerColor = StudioSurface,
        contentPadding = PaddingValues(8.dp)
    ) {
        CurveSelectorDropdown(
            graphClips = graphClips,
            selectedClipId = obj.targetGraphClipId,
            onSelect = { id ->
                onUpdateClip(clip.copy(mathObject = obj.copy(targetGraphClipId = id)), true)
            }
        )

        if (obj.targetGraphClipId.isBlank()) {
            FormulaPreviewBox(
                label = "Custom Curve f(x)",
                value = obj.fallbackExpression,
                hintText = "Tap to edit curve",
                isError = !expressionValidator.isValid(obj.fallbackExpression, paramNames),
                onClick = {
                    onOpenComposer(
                        MathComposerRequest(
                            title = "Edit Custom Curve",
                            initialValue = obj.fallbackExpression,
                            mode = MathInputMode.FORMULA,
                            onConfirm = { expr ->
                                onUpdateClip(clip.copy(mathObject = obj.copy(fallbackExpression = expr)), true)
                            }
                        )
                    )
                }
            )
        }

        SegmentedPillRow(
            options = listOf(
                IntegralStyle.RIEMANN_LEFT to "Left",
                IntegralStyle.RIEMANN_MIDPOINT to "Mid",
                IntegralStyle.RIEMANN_RIGHT to "Right",
                IntegralStyle.SMOOTH_AREA to "Smooth"
            ),
            selected = obj.style,
            onSelect = { onUpdateClip(clip.copy(mathObject = obj.copy(style = it)), true) }
        )

        ExpressionOrSliderField(
            id = "area.a",
            label = "Start (a)",
            expr = obj.xStartExpr,
            range = -8f..8f,
            step = 0.1f,
            defaultValue = 0f,
            isValid = expressionValidator.isValid(obj.xStartExpr, paramNames),
            scrubCtx = scrubCtx,
            onOpenComposer = {
                onOpenComposer(
                    MathComposerRequest(
                        title = "Edit Start (a)",
                        initialValue = obj.xStartExpr,
                        mode = MathInputMode.FORMULA,
                        onConfirm = { e -> onUpdateClip(clip.copy(mathObject = obj.copy(xStartExpr = e)), true) }
                    )
                )
            },
            onExprChange = { e, undo -> onUpdateClip(clip.copy(mathObject = obj.copy(xStartExpr = e)), undo) }
        )

        ExpressionOrSliderField(
            id = "area.b",
            label = "End (b)",
            expr = obj.xEndExpr,
            range = -8f..8f,
            step = 0.1f,
            defaultValue = 3.14f,
            isValid = expressionValidator.isValid(obj.xEndExpr, paramNames),
            scrubCtx = scrubCtx,
            onOpenComposer = {
                onOpenComposer(
                    MathComposerRequest(
                        title = "Edit End (b)",
                        initialValue = obj.xEndExpr,
                        mode = MathInputMode.FORMULA,
                        onConfirm = { e -> onUpdateClip(clip.copy(mathObject = obj.copy(xEndExpr = e)), true) }
                    )
                )
            },
            onExprChange = { e, undo -> onUpdateClip(clip.copy(mathObject = obj.copy(xEndExpr = e)), undo) }
        )

        if (obj.style != IntegralStyle.SMOOTH_AREA) {
            ExpressionOrSliderField(
                id = "area.n",
                label = "Bars (N)",
                expr = obj.subdivisionsExpr,
                range = 1f..100f,
                step = 1f,
                defaultValue = 8f,
                integerSlider = true,
                isValid = expressionValidator.isValid(obj.subdivisionsExpr, paramNames),
                scrubCtx = scrubCtx,
                onOpenComposer = {
                    onOpenComposer(
                        MathComposerRequest(
                            title = "Edit Bars (N)",
                            initialValue = obj.subdivisionsExpr,
                            mode = MathInputMode.FORMULA,
                            onConfirm = { e -> onUpdateClip(clip.copy(mathObject = obj.copy(subdivisionsExpr = e)), true) }
                        )
                    )
                },
                onExprChange = { e, undo -> onUpdateClip(clip.copy(mathObject = obj.copy(subdivisionsExpr = e)), undo) }
            )
        }
    }

    // Collapsed Accordion: Appearance Options
    CollapsibleSection(title = "Appearance Options", initiallyExpanded = false) {
        InspectorParamRow(
            id = "area.alpha",
            label = "Fill Opacity",
            value = obj.fillAlpha,
            range = 0.05f..1f,
            step = 0.05f,
            defaultValue = 0.45f,
            format = { "${(it * 100f).roundToInt()}%" },
            scrubCtx = scrubCtx
        ) {
            onUpdateClip(clip.copy(mathObject = obj.copy(fillAlpha = it)), false)
        }

        Text("Gradient End Color", color = TextSecondary, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            MathPalette.allSwatches.forEach { swatchInt ->
                val swatchLong = swatchInt.toLong() and 0xFFFFFFFFL
                val selected = (obj.endColorHex and 0xFFFFFFFFL) == swatchLong
                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .clip(CircleShape)
                        .background(Color(swatchInt))
                        .border(if (selected) 2.5.dp else 1.dp, if (selected) Color.White else SubtleDivider, CircleShape)
                        .clickable {
                            onUpdateClip(clip.copy(mathObject = obj.copy(endColorHex = swatchLong)), true)
                        }
                )
            }
        }

        TogglePill("Show Outline", obj.showOutline) {
            onUpdateClip(clip.copy(mathObject = obj.copy(showOutline = it)), true)
        }
        TogglePill("Show Area Value", obj.showAreaLabel) {
            onUpdateClip(clip.copy(mathObject = obj.copy(showAreaLabel = it)), true)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DynamicalSystemInspector(
    clip: MathClip,
    obj: MathObject.DynamicalSystem,
    parameters: List<MathParameter>,
    scrubCtx: InspectorScrubContext,
    onUpdateClip: (MathClip, Boolean) -> Unit,
    onEnable3DMode: () -> Unit,
    onOpenComposer: (MathComposerRequest) -> Unit
) {
    val paramNames = remember(parameters) { parameters.map { it.name }.toSet() }
    val dxValid = remember(obj.dxDtExpr, paramNames) {
        MathInputValidator.validateFormula(obj.dxDtExpr, paramNames).isValid
    }
    val dyValid = remember(obj.dyDtExpr, paramNames) {
        MathInputValidator.validateFormula(obj.dyDtExpr, paramNames).isValid
    }
    val dzValid = remember(obj.dzDtExpr, paramNames) {
        MathInputValidator.validateFormula(obj.dzDtExpr, paramNames).isValid
    }

    StudioCard(
        modifier = Modifier.fillMaxWidth(),
        containerColor = StudioSurface,
        contentPadding = PaddingValues(8.dp)
    ) {
        Text("Physics Presets", color = TextSecondary, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            QuickChip(
                text = "Lorenz Chaos (3D)",
                selected = obj.dxDtExpr == "10 * (y - x)"
            ) {
                onEnable3DMode()
                onUpdateClip(
                    clip.copy(
                        mathObject = obj.copy(
                            dxDtExpr = "10 * (y - x)",
                            dyDtExpr = "x * (28 - z) - y",
                            dzDtExpr = "x * y - 2.667 * z",
                            x0 = 0.1f, y0 = 0f, z0 = 0f,
                            scaleFactor = 0.12f, timeScale = 1.5f
                        )
                    ),
                    true
                )
            }
            QuickChip(
                text = "Damped Spring",
                selected = obj.dxDtExpr == "y" && obj.dyDtExpr == "-2 * x - 0.3 * y"
            ) {
                onUpdateClip(
                    clip.copy(
                        mathObject = obj.copy(
                            dxDtExpr = "y",
                            dyDtExpr = "-2 * x - 0.3 * y",
                            dzDtExpr = "0",
                            x0 = 2.5f, y0 = 0f, z0 = 0f,
                            scaleFactor = 1.0f, timeScale = 2.0f
                        )
                    ),
                    true
                )
            }
            QuickChip(
                text = "Pendulum Phase",
                selected = obj.dxDtExpr == "y" && obj.dyDtExpr == "-3 * sin(x) - 0.15 * y"
            ) {
                onUpdateClip(
                    clip.copy(
                        mathObject = obj.copy(
                            dxDtExpr = "y",
                            dyDtExpr = "-3 * sin(x) - 0.15 * y",
                            dzDtExpr = "0",
                            x0 = 2.2f, y0 = 0f, z0 = 0f,
                            scaleFactor = 0.9f, timeScale = 2.0f
                        )
                    ),
                    true
                )
            }
            QuickChip(
                text = "Lotka-Volterra",
                selected = obj.dxDtExpr == "1.2 * x - 0.6 * x * y"
            ) {
                onUpdateClip(
                    clip.copy(
                        mathObject = obj.copy(
                            dxDtExpr = "1.2 * x - 0.6 * x * y",
                            dyDtExpr = "0.3 * x * y - 0.8 * y",
                            dzDtExpr = "0",
                            x0 = 2f, y0 = 1f, z0 = 0f,
                            scaleFactor = 0.65f, timeScale = 2.2f
                        )
                    ),
                    true
                )
            }
            QuickChip(
                text = "Air-Drag Projectile",
                selected = obj.dxDtExpr == "-0.15 * x"
            ) {
                onUpdateClip(
                    clip.copy(
                        mathObject = obj.copy(
                            dxDtExpr = "-0.15 * x",
                            dyDtExpr = "-9.8 - 0.15 * y",
                            dzDtExpr = "0",
                            x0 = 8f, y0 = 12f, z0 = 0f,
                            scaleFactor = 0.25f, timeScale = 1.2f
                        )
                    ),
                    true
                )
            }
        }

        FormulaPreviewBox(
            label = "dx/dt",
            value = obj.dxDtExpr,
            hintText = "Tap to edit dx/dt",
            isError = !dxValid,
            onClick = {
                onOpenComposer(
                    MathComposerRequest(
                        title = "Edit dx/dt",
                        initialValue = obj.dxDtExpr,
                        mode = MathInputMode.FORMULA,
                        onConfirm = { newExpr ->
                            onUpdateClip(clip.copy(mathObject = obj.copy(dxDtExpr = newExpr)), true)
                        }
                    )
                )
            }
        )
        FormulaPreviewBox(
            label = "dy/dt",
            value = obj.dyDtExpr,
            hintText = "Tap to edit dy/dt",
            isError = !dyValid,
            onClick = {
                onOpenComposer(
                    MathComposerRequest(
                        title = "Edit dy/dt",
                        initialValue = obj.dyDtExpr,
                        mode = MathInputMode.FORMULA,
                        onConfirm = { newExpr ->
                            onUpdateClip(clip.copy(mathObject = obj.copy(dyDtExpr = newExpr)), true)
                        }
                    )
                )
            }
        )
        FormulaPreviewBox(
            label = "dz/dt",
            value = obj.dzDtExpr,
            hintText = "Tap to edit dz/dt",
            isError = !dzValid,
            onClick = {
                onOpenComposer(
                    MathComposerRequest(
                        title = "Edit dz/dt",
                        initialValue = obj.dzDtExpr,
                        mode = MathInputMode.FORMULA,
                        onConfirm = { newExpr ->
                            onUpdateClip(clip.copy(mathObject = obj.copy(dzDtExpr = newExpr)), true)
                        }
                    )
                )
            }
        )

        InspectorParamRow(
            id = "ode.speed",
            label = "Speed",
            value = obj.timeScale,
            range = 0.1f..5.0f,
            step = 0.1f,
            defaultValue = 1.5f,
            format = { "${formatDecimal(it)}x" },
            scrubCtx = scrubCtx
        ) {
            onUpdateClip(clip.copy(mathObject = obj.copy(timeScale = it)), false)
        }
        InspectorParamRow(
            id = "ode.scale",
            label = "Scale",
            value = obj.scaleFactor,
            range = 0.02f..3.0f,
            step = 0.02f,
            defaultValue = 0.12f,
            format = ::formatDecimal,
            scrubCtx = scrubCtx
        ) {
            onUpdateClip(clip.copy(mathObject = obj.copy(scaleFactor = it)), false)
        }
    }

    CollapsibleSection(title = "Initial State & Trail", initiallyExpanded = false) {
        InspectorParamRow(
            id = "ode.x0",
            label = "x0",
            value = obj.x0,
            range = -20f..20f,
            step = 0.1f,
            defaultValue = 0.1f,
            format = ::formatDecimal,
            scrubCtx = scrubCtx
        ) {
            onUpdateClip(clip.copy(mathObject = obj.copy(x0 = it)), false)
        }
        InspectorParamRow(
            id = "ode.y0",
            label = "y0",
            value = obj.y0,
            range = -20f..20f,
            step = 0.1f,
            defaultValue = 0f,
            format = ::formatDecimal,
            scrubCtx = scrubCtx
        ) {
            onUpdateClip(clip.copy(mathObject = obj.copy(y0 = it)), false)
        }
        InspectorParamRow(
            id = "ode.z0",
            label = "z0",
            value = obj.z0,
            range = -20f..20f,
            step = 0.1f,
            defaultValue = 0f,
            format = ::formatDecimal,
            scrubCtx = scrubCtx
        ) {
            onUpdateClip(clip.copy(mathObject = obj.copy(z0 = it)), false)
        }
        InspectorParamRow(
            id = "ode.trail",
            label = "Trail Length",
            value = obj.maxTrailPoints.toFloat(),
            range = 100f..4000f,
            step = 100f,
            defaultValue = 1800f,
            format = { "${it.roundToInt()}" },
            scrubCtx = scrubCtx
        ) {
            onUpdateClip(clip.copy(mathObject = obj.copy(maxTrailPoints = it.roundToInt().coerceIn(100, 4000))), false)
        }
        TogglePill("Show Glowing Head", obj.showParticle) {
            onUpdateClip(clip.copy(mathObject = obj.copy(showParticle = it)), true)
        }
        TogglePill("Show Velocity Arrow", obj.showVelocityVector) {
            onUpdateClip(clip.copy(mathObject = obj.copy(showVelocityVector = it)), true)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun VectorFieldInspector(
    clip: MathClip,
    obj: MathObject.VectorField,
    parameters: List<MathParameter>,
    scrubCtx: InspectorScrubContext,
    onUpdateClip: (MathClip, Boolean) -> Unit,
    onOpenComposer: (MathComposerRequest) -> Unit
) {
    val paramNames = remember(parameters) { parameters.map { it.name }.toSet() }
    val fxValid = remember(obj.fxExpr, paramNames) {
        MathInputValidator.validateFormula(obj.fxExpr, paramNames).isValid
    }
    val fyValid = remember(obj.fyExpr, paramNames) {
        MathInputValidator.validateFormula(obj.fyExpr, paramNames).isValid
    }

    StudioCard(
        modifier = Modifier.fillMaxWidth(),
        containerColor = StudioSurface,
        contentPadding = PaddingValues(8.dp)
    ) {
        Text("Field Presets", color = TextSecondary, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            QuickChip(
                text = "Swirl Vortex",
                selected = obj.fxExpr == "-y" && obj.fyExpr == "x"
            ) {
                onUpdateClip(clip.copy(mathObject = obj.copy(fxExpr = "-y", fyExpr = "x")), true)
            }
            QuickChip(
                text = "Electric Dipole",
                selected = obj.fxExpr.contains("(x+1.5)")
            ) {
                onUpdateClip(
                    clip.copy(
                        mathObject = obj.copy(
                            fxExpr = "(x+1.5)/(((x+1.5)^2 + y^2 + 0.35)^1.5) - (x-1.5)/(((x-1.5)^2 + y^2 + 0.35)^1.5)",
                            fyExpr = "y/(((x+1.5)^2 + y^2 + 0.35)^1.5) - y/(((x-1.5)^2 + y^2 + 0.35)^1.5)"
                        )
                    ),
                    true
                )
            }
            QuickChip(
                text = "Gravity Sink",
                selected = obj.fxExpr == "-x / ((x^2 + y^2 + 0.4)^1.5)"
            ) {
                onUpdateClip(
                    clip.copy(
                        mathObject = obj.copy(
                            fxExpr = "-x / ((x^2 + y^2 + 0.4)^1.5)",
                            fyExpr = "-y / ((x^2 + y^2 + 0.4)^1.5)"
                        )
                    ),
                    true
                )
            }
            QuickChip(
                text = "Saddle Flow",
                selected = obj.fxExpr == "x" && obj.fyExpr == "-y"
            ) {
                onUpdateClip(clip.copy(mathObject = obj.copy(fxExpr = "x", fyExpr = "-y")), true)
            }
        }

        FormulaPreviewBox(
            label = "Fx(x, y)",
            value = obj.fxExpr,
            hintText = "Tap to edit Fx",
            isError = !fxValid,
            onClick = {
                onOpenComposer(
                    MathComposerRequest(
                        title = "Edit Fx(x, y)",
                        initialValue = obj.fxExpr,
                        mode = MathInputMode.FORMULA,
                        onConfirm = { newExpr ->
                            onUpdateClip(clip.copy(mathObject = obj.copy(fxExpr = newExpr)), true)
                        }
                    )
                )
            }
        )
        FormulaPreviewBox(
            label = "Fy(x, y)",
            value = obj.fyExpr,
            hintText = "Tap to edit Fy",
            isError = !fyValid,
            onClick = {
                onOpenComposer(
                    MathComposerRequest(
                        title = "Edit Fy(x, y)",
                        initialValue = obj.fyExpr,
                        mode = MathInputMode.FORMULA,
                        onConfirm = { newExpr ->
                            onUpdateClip(clip.copy(mathObject = obj.copy(fyExpr = newExpr)), true)
                        }
                    )
                )
            }
        )

        TogglePill("Show Arrows", obj.showArrows) {
            onUpdateClip(clip.copy(mathObject = obj.copy(showArrows = it)), true)
        }
        TogglePill("Animated Streamlines", obj.showStreamlines) {
            onUpdateClip(clip.copy(mathObject = obj.copy(showStreamlines = it)), true)
        }
        TogglePill("Color by Strength", obj.colorByMagnitude) {
            onUpdateClip(clip.copy(mathObject = obj.copy(colorByMagnitude = it)), true)
        }

        InspectorParamRow(
            id = "vfield.spacing",
            label = "Grid Spacing",
            value = obj.gridSpacing,
            range = 0.4f..2.0f,
            step = 0.1f,
            defaultValue = 0.9f,
            format = ::formatDecimal,
            scrubCtx = scrubCtx
        ) {
            onUpdateClip(clip.copy(mathObject = obj.copy(gridSpacing = it.coerceIn(0.4f, 2.0f))), false)
        }
        InspectorParamRow(
            id = "vfield.speed",
            label = "Flow Speed",
            value = obj.flowSpeed,
            range = 0.1f..3.0f,
            step = 0.1f,
            defaultValue = 0.8f,
            format = { "${formatDecimal(it)}x" },
            scrubCtx = scrubCtx
        ) {
            onUpdateClip(clip.copy(mathObject = obj.copy(flowSpeed = it)), false)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun WaveInterferenceInspector(
    clip: MathClip,
    obj: MathObject.WaveInterferenceField,
    parameters: List<MathParameter>,
    scrubCtx: InspectorScrubContext,
    onUpdateClip: (MathClip, Boolean) -> Unit
) {
    var trackerTarget by remember { mutableStateOf<String?>(null) }

    StudioCard(
        modifier = Modifier.fillMaxWidth(),
        containerColor = StudioSurface,
        contentPadding = PaddingValues(8.dp)
    ) {
        Text("Wave Presets", color = TextSecondary, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            QuickChip(text = "Double-Slit", selected = obj.slitCount == 2) {
                onUpdateClip(
                    clip.copy(
                        mathObject = obj.copy(
                            slitCount = 2,
                            slitSeparationExpr = "1.8",
                            wavelengthExpr = "0.75"
                        )
                    ),
                    true
                )
            }
            QuickChip(text = "Single-Slit Diffraction", selected = obj.slitCount == 1) {
                onUpdateClip(
                    clip.copy(
                        mathObject = obj.copy(
                            slitCount = 1,
                            slitSeparationExpr = "1.4",
                            wavelengthExpr = "0.65"
                        )
                    ),
                    true
                )
            }
            QuickChip(text = "Triple-Slit Grating", selected = obj.slitCount == 3) {
                onUpdateClip(
                    clip.copy(
                        mathObject = obj.copy(
                            slitCount = 3,
                            slitSeparationExpr = "1.4",
                            wavelengthExpr = "0.7"
                        )
                    ),
                    true
                )
            }
        }

        InspectorParamRow(
            id = "wave.slits",
            label = "Slits (1–4)",
            value = obj.slitCount.toFloat(),
            range = 1f..4f,
            step = 1f,
            defaultValue = 2f,
            format = { "${it.roundToInt()}" },
            scrubCtx = scrubCtx
        ) {
            onUpdateClip(clip.copy(mathObject = obj.copy(slitCount = it.roundToInt().coerceIn(1, 4))), false)
        }

        LinkedExpressionParameterRow(
            id = "wave.gap",
            label = "Slit Gap",
            expr = obj.slitSeparationExpr,
            range = 0.3f..4.0f,
            step = 0.1f,
            defaultValue = 1.8f,
            scrubCtx = scrubCtx,
            onNumericChange = {
                onUpdateClip(clip.copy(mathObject = obj.copy(slitSeparationExpr = formatDecimal(it))), false)
            },
            onLinkTrackerClick = { trackerTarget = "slitGap" }
        )

        LinkedExpressionParameterRow(
            id = "wave.lambda",
            label = "Wavelength",
            expr = obj.wavelengthExpr,
            range = 0.2f..3.0f,
            step = 0.05f,
            defaultValue = 0.75f,
            scrubCtx = scrubCtx,
            onNumericChange = {
                onUpdateClip(clip.copy(mathObject = obj.copy(wavelengthExpr = formatDecimal(it))), false)
            },
            onLinkTrackerClick = { trackerTarget = "wavelength" }
        )

        InspectorParamRow(
            id = "wave.speed",
            label = "Wave Speed",
            value = obj.waveSpeed,
            range = 0.5f..6.0f,
            step = 0.25f,
            defaultValue = 2.5f,
            format = ::formatDecimal,
            scrubCtx = scrubCtx
        ) {
            onUpdateClip(clip.copy(mathObject = obj.copy(waveSpeed = it)), false)
        }

        TogglePill("Show Barrier", obj.showBarrier) {
            onUpdateClip(clip.copy(mathObject = obj.copy(showBarrier = it)), true)
        }
        TogglePill("Detector Fringe Screen", obj.showDetectorScreen) {
            onUpdateClip(clip.copy(mathObject = obj.copy(showDetectorScreen = it)), true)
        }
    }

    trackerTarget?.let { target ->
        val currentExpr = if (target == "slitGap") obj.slitSeparationExpr else obj.wavelengthExpr
        val isLinked = currentExpr.trim().toFloatOrNull() == null
        AlertDialog(
            onDismissRequest = { trackerTarget = null },
            containerColor = PanelSurface,
            titleContentColor = TextPrimary,
            textContentColor = TextSecondary,
            title = { Text("Link Slider Variable", fontWeight = FontWeight.Bold, fontSize = 15.sp) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (parameters.isEmpty()) {
                        Text(
                            text = "No animated sliders exist yet. Add one from the Add (+) deck under Motion & Sound.",
                            fontSize = 12.sp
                        )
                    } else {
                        parameters.forEach { param ->
                            OutlinedButton(
                                onClick = {
                                    onUpdateClip(
                                        clip.copy(
                                            mathObject = if (target == "slitGap") {
                                                obj.copy(slitSeparationExpr = param.name)
                                            } else {
                                                obj.copy(wavelengthExpr = param.name)
                                            }
                                        ),
                                        true
                                    )
                                    trackerTarget = null
                                },
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(0.5.dp, AccentPrimary.copy(alpha = 0.6f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "${param.name}  (default: ${formatDecimal(param.defaultValue)})",
                                    color = AccentPrimary,
                                    fontSize = 12.sp
                                )
                            }
                        }
                    }
                    if (isLinked) {
                        TextButton(
                            onClick = {
                                onUpdateClip(
                                    clip.copy(
                                        mathObject = if (target == "slitGap") {
                                            obj.copy(slitSeparationExpr = "1.80")
                                        } else {
                                            obj.copy(wavelengthExpr = "0.75")
                                        }
                                    ),
                                    true
                                )
                                trackerTarget = null
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Unlink & Reset to Number", color = AccentGold, fontSize = 12.sp)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { trackerTarget = null }) {
                    Text("Close", color = TextSecondary)
                }
            }
        )
    }
}

@Composable
private fun LinkedExpressionParameterRow(
    id: String,
    label: String,
    expr: String,
    range: ClosedFloatingPointRange<Float>,
    step: Float,
    defaultValue: Float,
    scrubCtx: InspectorScrubContext,
    onNumericChange: (Float) -> Unit,
    onLinkTrackerClick: () -> Unit
) {
    val numeric = expr.trim().toFloatOrNull()
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Box(modifier = Modifier.weight(1f)) {
            if (numeric != null) {
                InspectorParamRow(
                    id = id,
                    label = label,
                    value = numeric,
                    range = range,
                    step = step,
                    defaultValue = defaultValue,
                    format = ::formatDecimal,
                    scrubCtx = scrubCtx,
                    onValueChange = onNumericChange
                )
            } else {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = CardSurface,
                    border = BorderStroke(0.5.dp, AccentPrimary.copy(alpha = 0.55f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(label, color = TextPrimary, fontSize = 13.sp)
                        Text(
                            text = "Linked: $expr",
                            color = AccentPrimary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
        IconButton(
            onClick = onLinkTrackerClick,
            modifier = Modifier.size(36.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Link,
                contentDescription = "Link Slider Variable",
                tint = if (numeric == null) AccentPrimary else TextSecondary,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SmartConnectorInspector(
    clip: MathClip,
    connector: MathObject.SmartConnector,
    allClips: List<MathClip>,
    scrubCtx: InspectorScrubContext,
    onUpdate: (MathObject.SmartConnector, Boolean) -> Unit
) {
    val linkableClips = remember(clip.id, allClips) {
        allClips.filter { it.id != clip.id }
    }

    StudioCard(
        modifier = Modifier.fillMaxWidth(),
        containerColor = StudioSurface,
        contentPadding = PaddingValues(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(Modifier.weight(1f)) {
                ClipPickerDropdown(
                    label = "Start Object",
                    selectedClipId = connector.fromClipId,
                    noneLabel = "Free Point",
                    clips = linkableClips,
                    onSelect = { onUpdate(connector.copy(fromClipId = it), true) }
                )
            }
            Box(Modifier.weight(1f)) {
                ClipPickerDropdown(
                    label = "End Object",
                    selectedClipId = connector.toClipId,
                    noneLabel = "Free Point",
                    clips = linkableClips,
                    onSelect = { onUpdate(connector.copy(toClipId = it), true) }
                )
            }
        }

        Text("Connector Style", color = TextSecondary, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            ConnectorStyle.entries.forEach { style ->
                QuickChip(
                    text = style.label,
                    selected = connector.style == style
                ) {
                    onUpdate(connector.copy(style = style), true)
                }
            }
        }

        TogglePill("Show Live Distance", connector.showLiveDistance) {
            onUpdate(connector.copy(showLiveDistance = it), true)
        }

        OutlinedTextField(
            value = connector.labelText,
            onValueChange = { onUpdate(connector.copy(labelText = it), false) },
            label = { Text("Label (supports {{dist:1}}, {{dist:2}})", fontSize = 11.sp) },
            singleLine = true,
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = AccentPrimary,
                unfocusedBorderColor = SubtleDivider,
                focusedTextColor = TextPrimary,
                unfocusedTextColor = TextPrimary,
                focusedLabelColor = AccentPrimary,
                unfocusedLabelColor = TextSecondary,
                cursorColor = AccentPrimary
            ),
            modifier = Modifier.fillMaxWidth()
        )
    }

    CollapsibleSection(
        title = "Connector Details",
        initiallyExpanded = false
    ) {
        InspectorParamRow(
            id = "conn.endPad",
            label = "End Gap",
            value = connector.endPadding,
            range = 0f..1.5f,
            step = 0.05f,
            defaultValue = 0.25f,
            format = ::formatDecimal,
            scrubCtx = scrubCtx
        ) {
            onUpdate(connector.copy(endPadding = it), false)
        }
        if (connector.style == ConnectorStyle.SPRING) {
            InspectorParamRow(
                id = "conn.coils",
                label = "Coils",
                value = connector.coilCount.toFloat(),
                range = 3f..20f,
                step = 1f,
                defaultValue = 8f,
                format = { "${it.roundToInt()}" },
                scrubCtx = scrubCtx
            ) {
                onUpdate(connector.copy(coilCount = it.roundToInt().coerceIn(3, 20)), false)
            }
        }
        if (connector.style == ConnectorStyle.SPRING || connector.style == ConnectorStyle.CURLY_BRACE) {
            InspectorParamRow(
                id = "conn.amp",
                label = "Width / Depth",
                value = connector.coilAmplitude,
                range = 0.08f..1.0f,
                step = 0.02f,
                defaultValue = 0.22f,
                format = ::formatDecimal,
                scrubCtx = scrubCtx
            ) {
                onUpdate(connector.copy(coilAmplitude = it), false)
            }
        }
        if (connector.fromClipId.isBlank()) {
            InspectorParamRow(
                id = "conn.sx",
                label = "Start X",
                value = connector.startX,
                range = -8f..8f,
                step = 0.25f,
                defaultValue = -2f,
                format = ::formatDecimal,
                scrubCtx = scrubCtx
            ) {
                onUpdate(connector.copy(startX = it), false)
            }
            InspectorParamRow(
                id = "conn.sy",
                label = "Start Y",
                value = connector.startY,
                range = -5f..5f,
                step = 0.25f,
                defaultValue = 0f,
                format = ::formatDecimal,
                scrubCtx = scrubCtx
            ) {
                onUpdate(connector.copy(startY = it), false)
            }
        }
        if (connector.toClipId.isBlank()) {
            InspectorParamRow(
                id = "conn.ex",
                label = "End X",
                value = connector.endX,
                range = -8f..8f,
                step = 0.25f,
                defaultValue = 2f,
                format = ::formatDecimal,
                scrubCtx = scrubCtx
            ) {
                onUpdate(connector.copy(endX = it), false)
            }
            InspectorParamRow(
                id = "conn.ey",
                label = "End Y",
                value = connector.endY,
                range = -5f..5f,
                step = 0.25f,
                defaultValue = 0f,
                format = ::formatDecimal,
                scrubCtx = scrubCtx
            ) {
                onUpdate(connector.copy(endY = it), false)
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ParametricCurveInspector(
    clip: MathClip,
    obj: MathObject.ParametricCurve,
    is3DMode: Boolean,
    parameters: List<MathParameter>,
    scrubCtx: InspectorScrubContext,
    onUpdateClip: (MathClip, Boolean) -> Unit,
    onEnable3DMode: () -> Unit,
    onOpenComposer: (MathComposerRequest) -> Unit
) {
    val paramNames = remember(parameters) { parameters.map { it.name }.toSet() }
    val xValid = remember(obj.xExpr, paramNames) {
        MathInputValidator.validateFormula(obj.xExpr, paramNames).isValid
    }
    val yValid = remember(obj.yExpr, paramNames) {
        MathInputValidator.validateFormula(obj.yExpr, paramNames).isValid
    }
    val zValid = remember(obj.zExpr, paramNames) {
        MathInputValidator.validateFormula(obj.zExpr, paramNames).isValid
    }
    val uMinValid = remember(obj.uMinExpr, paramNames) {
        MathInputValidator.validateFormula(obj.uMinExpr, paramNames).isValid
    }
    val uMaxValid = remember(obj.uMaxExpr, paramNames) {
        MathInputValidator.validateFormula(obj.uMaxExpr, paramNames).isValid
    }

    StudioCard(
        modifier = Modifier.fillMaxWidth(),
        containerColor = StudioSurface,
        contentPadding = PaddingValues(8.dp)
    ) {
        Text("Parametric Presets", color = TextSecondary, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            QuickChip(
                text = "Circle",
                selected = obj.xExpr == "2.2 * cos(u)" && obj.yExpr == "2.2 * sin(u)"
            ) {
                onUpdateClip(
                    clip.copy(
                        name = "Circle",
                        mathObject = obj.copy(
                            xExpr = "2.2 * cos(u)",
                            yExpr = "2.2 * sin(u)",
                            zExpr = "0",
                            uMinExpr = "0",
                            uMaxExpr = "6.2832"
                        )
                    ),
                    true
                )
            }
            QuickChip(
                text = "Lissajous",
                selected = obj.xExpr == "2.8 * sin(3 * u + t)"
            ) {
                onUpdateClip(
                    clip.copy(
                        name = "Lissajous",
                        mathObject = obj.copy(
                            xExpr = "2.8 * sin(3 * u + t)",
                            yExpr = "2.0 * sin(2 * u)",
                            zExpr = "0",
                            uMinExpr = "0",
                            uMaxExpr = "6.2832"
                        )
                    ),
                    true
                )
            }
            QuickChip(
                text = "3D Helix",
                selected = obj.zExpr == "0.25 * u - 1.5"
            ) {
                onEnable3DMode()
                onUpdateClip(
                    clip.copy(
                        name = "3D Helix",
                        mathObject = obj.copy(
                            xExpr = "1.8 * cos(u)",
                            yExpr = "1.8 * sin(u)",
                            zExpr = "0.25 * u - 1.5",
                            uMinExpr = "0",
                            uMaxExpr = "12.5664"
                        )
                    ),
                    true
                )
            }
            QuickChip(
                text = "Rose Curve",
                selected = obj.xExpr == "2.4 * cos(4 * u) * cos(u)"
            ) {
                onUpdateClip(
                    clip.copy(
                        name = "Rose Curve",
                        mathObject = obj.copy(
                            xExpr = "2.4 * cos(4 * u) * cos(u)",
                            yExpr = "2.4 * cos(4 * u) * sin(u)",
                            zExpr = "0",
                            uMinExpr = "0",
                            uMaxExpr = "6.2832"
                        )
                    ),
                    true
                )
            }
            QuickChip(
                text = "Cycloid",
                selected = obj.xExpr == "0.65 * (u - sin(u)) - 3.5"
            ) {
                onUpdateClip(
                    clip.copy(
                        name = "Cycloid",
                        mathObject = obj.copy(
                            xExpr = "0.65 * (u - sin(u)) - 3.5",
                            yExpr = "0.65 * (1 - cos(u)) - 1.0",
                            zExpr = "0",
                            uMinExpr = "0",
                            uMaxExpr = "12.5664"
                        )
                    ),
                    true
                )
            }
        }

        FormulaPreviewBox(
            label = "x(u, t)",
            value = obj.xExpr,
            hintText = "Tap to edit x(u, t)",
            isError = !xValid,
            onClick = {
                onOpenComposer(
                    MathComposerRequest(
                        title = "Edit Parametric x(u, t)",
                        initialValue = obj.xExpr,
                        mode = MathInputMode.FORMULA,
                        onConfirm = { expr ->
                            onUpdateClip(clip.copy(mathObject = obj.copy(xExpr = expr)), true)
                        }
                    )
                )
            }
        )

        FormulaPreviewBox(
            label = "y(u, t)",
            value = obj.yExpr,
            hintText = "Tap to edit y(u, t)",
            isError = !yValid,
            onClick = {
                onOpenComposer(
                    MathComposerRequest(
                        title = "Edit Parametric y(u, t)",
                        initialValue = obj.yExpr,
                        mode = MathInputMode.FORMULA,
                        onConfirm = { expr ->
                            onUpdateClip(clip.copy(mathObject = obj.copy(yExpr = expr)), true)
                        }
                    )
                )
            }
        )

        ExpressionOrSliderField(
            id = "paramCurve.uMin",
            label = "u Min",
            expr = obj.uMinExpr,
            range = -20f..20f,
            step = 0.25f,
            defaultValue = 0f,
            isValid = uMinValid,
            scrubCtx = scrubCtx,
            onOpenComposer = {
                onOpenComposer(
                    MathComposerRequest(
                        title = "Edit Parameter u Min",
                        initialValue = obj.uMinExpr,
                        mode = MathInputMode.FORMULA,
                        onConfirm = { expr ->
                            onUpdateClip(clip.copy(mathObject = obj.copy(uMinExpr = expr)), true)
                        }
                    )
                )
            },
            onExprChange = { expr, undo ->
                onUpdateClip(clip.copy(mathObject = obj.copy(uMinExpr = expr)), undo)
            }
        )

        ExpressionOrSliderField(
            id = "paramCurve.uMax",
            label = "u Max",
            expr = obj.uMaxExpr,
            range = -20f..25f,
            step = 0.25f,
            defaultValue = 6.2832f,
            isValid = uMaxValid,
            scrubCtx = scrubCtx,
            onOpenComposer = {
                onOpenComposer(
                    MathComposerRequest(
                        title = "Edit Parameter u Max",
                        initialValue = obj.uMaxExpr,
                        mode = MathInputMode.FORMULA,
                        onConfirm = { expr ->
                            onUpdateClip(clip.copy(mathObject = obj.copy(uMaxExpr = expr)), true)
                        }
                    )
                )
            },
            onExprChange = { expr, undo ->
                onUpdateClip(clip.copy(mathObject = obj.copy(uMaxExpr = expr)), undo)
            }
        )

        TogglePill("Show Tracing Dot", obj.showTracingDot) {
            onUpdateClip(clip.copy(mathObject = obj.copy(showTracingDot = it)), true)
        }

        Text("End Gradient Color", color = TextSecondary, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            MathPalette.allSwatches.forEach { swatchInt ->
                val swatchLong = swatchInt.toLong() and 0xFFFFFFFFL
                val selected = (obj.endColorHex and 0xFFFFFFFFL) == swatchLong
                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .clip(CircleShape)
                        .background(Color(swatchInt))
                        .border(if (selected) 2.5.dp else 1.dp, if (selected) Color.White else SubtleDivider, CircleShape)
                        .clickable {
                            onUpdateClip(clip.copy(mathObject = obj.copy(endColorHex = swatchLong)), true)
                        }
                )
            }
        }
    }

    CollapsibleSection(
        title = "3D Height z(u) & Detail",
        initiallyExpanded = is3DMode
    ) {
        FormulaPreviewBox(
            label = "z(u, t)",
            value = obj.zExpr,
            hintText = "Tap to edit z(u, t)",
            isError = !zValid,
            onClick = {
                onOpenComposer(
                    MathComposerRequest(
                        title = "Edit Parametric z(u, t)",
                        initialValue = obj.zExpr,
                        mode = MathInputMode.FORMULA,
                        onConfirm = { expr ->
                            onUpdateClip(clip.copy(mathObject = obj.copy(zExpr = expr)), true)
                        }
                    )
                )
            }
        )

        InspectorParamRow(
            id = "paramCurve.samples",
            label = "Samples",
            value = obj.samples.toFloat(),
            range = 32f..480f,
            step = 16f,
            defaultValue = 200f,
            format = { "${it.roundToInt()}" },
            scrubCtx = scrubCtx
        ) {
            onUpdateClip(clip.copy(mathObject = obj.copy(samples = it.roundToInt().coerceIn(32, 480))), false)
        }
    }
}

@Composable
private fun AngleArcInspector(
    clip: MathClip,
    obj: MathObject.AngleArc,
    allClips: List<MathClip>,
    scrubCtx: InspectorScrubContext,
    onUpdateClip: (MathClip, Boolean) -> Unit
) {
    val vectorClips = remember(allClips) {
        allClips.filter { it.mathObject is MathObject.MathVector }
    }

    StudioCard(
        modifier = Modifier.fillMaxWidth(),
        containerColor = StudioSurface,
        contentPadding = PaddingValues(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(Modifier.weight(1f)) {
                ClipPickerDropdown(
                    label = "Vector A",
                    selectedClipId = obj.vectorAClipId,
                    noneLabel = "Custom Angle",
                    clips = vectorClips,
                    onSelect = { onUpdateClip(clip.copy(mathObject = obj.copy(vectorAClipId = it)), true) }
                )
            }
            Box(Modifier.weight(1f)) {
                ClipPickerDropdown(
                    label = "Vector B",
                    selectedClipId = obj.vectorBClipId,
                    noneLabel = "Custom Angle",
                    clips = vectorClips,
                    onSelect = { onUpdateClip(clip.copy(mathObject = obj.copy(vectorBClipId = it)), true) }
                )
            }
        }

        Text("Angle Unit", color = TextSecondary, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
        StudioSegmentedToggle(
            options = listOf(false to "Degrees", true to "Radians"),
            selected = obj.useRadians,
            onSelect = { onUpdateClip(clip.copy(mathObject = obj.copy(useRadians = it)), true) },
            height = 28.dp,
            modifier = Modifier.fillMaxWidth()
        )

        TogglePill("Right-Angle Box (90°)", obj.showRightAngleBox) {
            onUpdateClip(clip.copy(mathObject = obj.copy(showRightAngleBox = it)), true)
        }
        TogglePill("Outer Reflex Angle", obj.useReflexAngle) {
            onUpdateClip(clip.copy(mathObject = obj.copy(useReflexAngle = it)), true)
        }
        TogglePill("Show Angle Label", obj.showLabel) {
            onUpdateClip(clip.copy(mathObject = obj.copy(showLabel = it)), true)
        }

        OutlinedTextField(
            value = obj.customLabel,
            onValueChange = { onUpdateClip(clip.copy(mathObject = obj.copy(customLabel = it)), false) },
            label = { Text("Custom Label (e.g. θ = {{angle:1}})", fontSize = 11.sp) },
            singleLine = true,
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = AccentPrimary,
                unfocusedBorderColor = SubtleDivider,
                focusedTextColor = TextPrimary,
                unfocusedTextColor = TextPrimary,
                focusedLabelColor = AccentPrimary,
                unfocusedLabelColor = TextSecondary,
                cursorColor = AccentPrimary
            ),
            modifier = Modifier.fillMaxWidth()
        )

        InspectorParamRow(
            id = "arc.radius",
            label = "Arc Radius",
            value = obj.arcRadius,
            range = 0.2f..3.0f,
            step = 0.05f,
            defaultValue = 0.75f,
            format = ::formatDecimal,
            scrubCtx = scrubCtx
        ) {
            onUpdateClip(clip.copy(mathObject = obj.copy(arcRadius = it)), false)
        }

        InspectorParamRow(
            id = "arc.alpha",
            label = "Fill Opacity",
            value = obj.fillAlpha,
            range = 0f..0.8f,
            step = 0.05f,
            defaultValue = 0.22f,
            format = { "${(it * 100f).roundToInt()}%" },
            scrubCtx = scrubCtx
        ) {
            onUpdateClip(clip.copy(mathObject = obj.copy(fillAlpha = it)), false)
        }

        if (obj.vectorAClipId.isBlank()) {
            InspectorParamRow(
                id = "arc.angleA",
                label = "Angle A",
                value = obj.angleADeg,
                range = -360f..360f,
                step = 1f,
                defaultValue = 0f,
                format = { "${it.roundToInt()}°" },
                scrubCtx = scrubCtx
            ) {
                onUpdateClip(clip.copy(mathObject = obj.copy(angleADeg = it)), false)
            }
        }
        if (obj.vectorBClipId.isBlank()) {
            InspectorParamRow(
                id = "arc.angleB",
                label = "Angle B",
                value = obj.angleBDeg,
                range = -360f..360f,
                step = 1f,
                defaultValue = 45f,
                format = { "${it.roundToInt()}°" },
                scrubCtx = scrubCtx
            ) {
                onUpdateClip(clip.copy(mathObject = obj.copy(angleBDeg = it)), false)
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun NumberLineInspector(
    clip: MathClip,
    nl: MathObject.NumberLine,
    scrubCtx: InspectorScrubContext,
    onUpdateClip: (MathClip, Boolean) -> Unit,
    onOpenComposer: (MathComposerRequest) -> Unit
) {
    fun updateNL(next: MathObject.NumberLine, recordUndo: Boolean) {
        onUpdateClip(clip.copy(mathObject = next), recordUndo)
    }

    StudioCard(
        modifier = Modifier.fillMaxWidth(),
        containerColor = StudioSurface,
        contentPadding = PaddingValues(8.dp)
    ) {
        Text("Number Line Presets", color = TextSecondary, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            QuickChip(
                text = "Standard (-5..5)",
                selected = abs(nl.minVal + 5f) < 0.05f && abs(nl.maxVal - 5f) < 0.05f && nl.unitFormat == NumberLineUnitFormat.INTEGER
            ) {
                updateNL(
                    nl.copy(
                        minVal = -5f,
                        maxVal = 5f,
                        tickStep = 1f,
                        unitFormat = NumberLineUnitFormat.INTEGER
                    ),
                    true
                )
            }
            QuickChip(
                text = "Trig (-2π..2π)",
                selected = nl.unitFormat == NumberLineUnitFormat.PI_MULTIPLES
            ) {
                updateNL(
                    nl.copy(
                        minVal = -6.2832f,
                        maxVal = 6.2832f,
                        tickStep = 1.5708f,
                        minorSubdivisions = 2,
                        unitFormat = NumberLineUnitFormat.PI_MULTIPLES
                    ),
                    true
                )
            }
            QuickChip(
                text = "Unit (0..1)",
                selected = abs(nl.minVal) < 0.01f && abs(nl.maxVal - 1f) < 0.01f
            ) {
                updateNL(
                    nl.copy(
                        minVal = 0f,
                        maxVal = 1f,
                        tickStep = 0.2f,
                        minorSubdivisions = 2,
                        unitFormat = NumberLineUnitFormat.DECIMAL
                    ),
                    true
                )
            }
            QuickChip(text = "Inequality") {
                updateNL(
                    nl.copy(
                        minVal = -5f,
                        maxVal = 5f,
                        tickStep = 1f,
                        unitFormat = NumberLineUnitFormat.INTEGER,
                        intervals = nl.intervals + NumberLineInterval(
                            startExpr = "-2",
                            endExpr = "3",
                            includeStart = true,
                            includeEnd = false,
                            colorHex = MathPalette.GREEN_HEX,
                            label = "[-2, 3)"
                        ),
                        pointers = nl.pointers.ifEmpty {
                            listOf(
                                NumberLinePointer(
                                    valueExpr = "0",
                                    colorHex = MathPalette.YELLOW_HEX
                                )
                            )
                        }
                    ),
                    true
                )
            }
        }

        InspectorParamRow(
            id = "nl.min",
            label = "Min",
            value = nl.minVal,
            range = -50f..50f,
            step = 1f,
            defaultValue = -5f,
            format = ::formatDecimal,
            scrubCtx = scrubCtx
        ) { v ->
            updateNL(nl.copy(minVal = v.coerceAtMost(nl.maxVal - 0.1f)), false)
        }
        InspectorParamRow(
            id = "nl.max",
            label = "Max",
            value = nl.maxVal,
            range = -50f..50f,
            step = 1f,
            defaultValue = 5f,
            format = ::formatDecimal,
            scrubCtx = scrubCtx
        ) { v ->
            updateNL(nl.copy(maxVal = v.coerceAtLeast(nl.minVal + 0.1f)), false)
        }
        InspectorParamRow(
            id = "nl.step",
            label = "Tick Step",
            value = nl.tickStep,
            range = 0.1f..10f,
            step = 0.1f,
            defaultValue = 1f,
            format = ::formatDecimal,
            scrubCtx = scrubCtx
        ) { v ->
            updateNL(nl.copy(tickStep = v.coerceAtLeast(0.1f)), false)
        }

        Text("Label Format", color = TextSecondary, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
        StudioSegmentedToggle(
            options = listOf(
                NumberLineUnitFormat.INTEGER to "123",
                NumberLineUnitFormat.DECIMAL to "0.5",
                NumberLineUnitFormat.PI_MULTIPLES to "π"
            ),
            selected = nl.unitFormat,
            onSelect = { fmt -> updateNL(nl.copy(unitFormat = fmt), true) },
            height = 28.dp,
            modifier = Modifier.fillMaxWidth()
        )
    }

    CollapsibleSection(
        title = "Moving Pointers (${nl.pointers.size})",
        initiallyExpanded = true
    ) {
        nl.pointers.forEach { ptr ->
            StudioCard(
                modifier = Modifier.fillMaxWidth(),
                containerColor = StudioSurface,
                contentPadding = PaddingValues(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    OutlinedButton(
                        onClick = {
                            onOpenComposer(
                                MathComposerRequest(
                                    title = "Edit Pointer Value",
                                    initialValue = ptr.valueExpr,
                                    mode = MathInputMode.FORMULA,
                                    onConfirm = { newExpr ->
                                        updateNL(
                                            nl.copy(
                                                pointers = nl.pointers.map {
                                                    if (it.id == ptr.id) it.copy(valueExpr = newExpr) else it
                                                }
                                            ),
                                            true
                                        )
                                    }
                                )
                            )
                        },
                        border = BorderStroke(0.5.dp, SubtleDivider),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = "Value: ${ptr.valueExpr.ifBlank { "0" }}",
                            color = TextPrimary,
                            fontSize = 12.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    IconButton(
                        onClick = {
                            updateNL(nl.copy(pointers = nl.pointers.filterNot { it.id == ptr.id }), true)
                        }
                    ) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete Pointer", tint = StudioTheme.AccentRed)
                    }
                }

                OutlinedTextField(
                    value = ptr.label,
                    onValueChange = { txt ->
                        updateNL(
                            nl.copy(
                                pointers = nl.pointers.map {
                                    if (it.id == ptr.id) it.copy(label = txt) else it
                                }
                            ),
                            false
                        )
                    },
                    label = { Text("Label (e.g. x, a)", fontSize = 11.sp) },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = AccentPrimary,
                        unfocusedBorderColor = SubtleDivider,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary,
                        focusedLabelColor = AccentPrimary,
                        unfocusedLabelColor = TextSecondary,
                        cursorColor = AccentPrimary
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                StudioSegmentedToggle(
                    options = listOf(true to "Above", false to "Below"),
                    selected = ptr.showAbove,
                    onSelect = { above ->
                        updateNL(
                            nl.copy(
                                pointers = nl.pointers.map {
                                    if (it.id == ptr.id) it.copy(showAbove = above) else it
                                }
                            ),
                            true
                        )
                    },
                    height = 28.dp,
                    modifier = Modifier.fillMaxWidth()
                )

                TogglePill("Show Value Badge", ptr.showValueBadge) { checked ->
                    updateNL(
                        nl.copy(
                            pointers = nl.pointers.map {
                                if (it.id == ptr.id) it.copy(showValueBadge = checked) else it
                            }
                        ),
                        true
                    )
                }

                MathPaletteColorRow(
                    selectedColor = ptr.colorHex,
                    onSelectColor = { hex ->
                        updateNL(
                            nl.copy(
                                pointers = nl.pointers.map {
                                    if (it.id == ptr.id) it.copy(colorHex = hex) else it
                                }
                            ),
                            true
                        )
                    }
                )
            }
        }

        OutlinedButton(
            onClick = {
                updateNL(nl.copy(pointers = nl.pointers + NumberLinePointer()), true)
            },
            border = BorderStroke(0.5.dp, SubtleDivider),
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("+ Add Pointer", color = AccentPrimary, fontSize = 12.sp)
        }
    }

    CollapsibleSection(
        title = "Highlighted Intervals (${nl.intervals.size})",
        initiallyExpanded = false
    ) {
        nl.intervals.forEach { iv ->
            StudioCard(
                modifier = Modifier.fillMaxWidth(),
                containerColor = StudioSurface,
                contentPadding = PaddingValues(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    OutlinedButton(
                        modifier = Modifier.weight(1f),
                        border = BorderStroke(0.5.dp, SubtleDivider),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                        onClick = {
                            onOpenComposer(
                                MathComposerRequest(
                                    title = "Edit Interval Start",
                                    initialValue = iv.startExpr,
                                    mode = MathInputMode.FORMULA,
                                    onConfirm = { newExpr ->
                                        updateNL(
                                            nl.copy(
                                                intervals = nl.intervals.map {
                                                    if (it.id == iv.id) it.copy(startExpr = newExpr) else it
                                                }
                                            ),
                                            true
                                        )
                                    }
                                )
                            )
                        }
                    ) {
                        Text("Start: ${iv.startExpr}", color = TextPrimary, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    OutlinedButton(
                        modifier = Modifier.weight(1f),
                        border = BorderStroke(0.5.dp, SubtleDivider),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                        onClick = {
                            onOpenComposer(
                                MathComposerRequest(
                                    title = "Edit Interval End",
                                    initialValue = iv.endExpr,
                                    mode = MathInputMode.FORMULA,
                                    onConfirm = { newExpr ->
                                        updateNL(
                                            nl.copy(
                                                intervals = nl.intervals.map {
                                                    if (it.id == iv.id) it.copy(endExpr = newExpr) else it
                                                }
                                            ),
                                            true
                                        )
                                    }
                                )
                            )
                        }
                    ) {
                        Text("End: ${iv.endExpr}", color = TextPrimary, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    IconButton(
                        onClick = {
                            updateNL(nl.copy(intervals = nl.intervals.filterNot { it.id == iv.id }), true)
                        }
                    ) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete Interval", tint = StudioTheme.AccentRed)
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text("Start", color = TextSecondary, fontSize = 10.sp)
                        StudioSegmentedToggle(
                            options = listOf(true to "● Closed", false to "○ Open"),
                            selected = iv.includeStart,
                            onSelect = { inc ->
                                updateNL(
                                    nl.copy(
                                        intervals = nl.intervals.map {
                                            if (it.id == iv.id) it.copy(includeStart = inc) else it
                                        }
                                    ),
                                    true
                                )
                            },
                            height = 26.dp,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text("End", color = TextSecondary, fontSize = 10.sp)
                        StudioSegmentedToggle(
                            options = listOf(true to "● Closed", false to "○ Open"),
                            selected = iv.includeEnd,
                            onSelect = { inc ->
                                updateNL(
                                    nl.copy(
                                        intervals = nl.intervals.map {
                                            if (it.id == iv.id) it.copy(includeEnd = inc) else it
                                        }
                                    ),
                                    true
                                )
                            },
                            height = 26.dp,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                OutlinedTextField(
                    value = iv.label,
                    onValueChange = { txt ->
                        updateNL(
                            nl.copy(
                                intervals = nl.intervals.map {
                                    if (it.id == iv.id) it.copy(label = txt) else it
                                }
                            ),
                            false
                        )
                    },
                    label = { Text("Interval Label (e.g. [-2, 2))", fontSize = 11.sp) },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = AccentPrimary,
                        unfocusedBorderColor = SubtleDivider,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary,
                        focusedLabelColor = AccentPrimary,
                        unfocusedLabelColor = TextSecondary,
                        cursorColor = AccentPrimary
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                MathPaletteColorRow(
                    selectedColor = iv.colorHex,
                    onSelectColor = { hex ->
                        updateNL(
                            nl.copy(
                                intervals = nl.intervals.map {
                                    if (it.id == iv.id) it.copy(colorHex = hex) else it
                                }
                            ),
                            true
                        )
                    }
                )
            }
        }

        OutlinedButton(
            onClick = {
                updateNL(nl.copy(intervals = nl.intervals + NumberLineInterval()), true)
            },
            border = BorderStroke(0.5.dp, SubtleDivider),
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("+ Add Interval", color = AccentPrimary, fontSize = 12.sp)
        }
    }

    CollapsibleSection(
        title = "Line Appearance",
        initiallyExpanded = false
    ) {
        InspectorParamRow(
            id = "nl.len",
            label = "Visual Length",
            value = nl.visualLength,
            range = 2f..18f,
            step = 0.5f,
            defaultValue = 9f,
            format = ::formatDecimal,
            scrubCtx = scrubCtx
        ) { v ->
            updateNL(nl.copy(visualLength = v.coerceIn(2f, 18f)), false)
        }
        InspectorParamRow(
            id = "nl.minor",
            label = "Minor Ticks",
            value = nl.minorSubdivisions.toFloat(),
            range = 1f..5f,
            step = 1f,
            defaultValue = 2f,
            format = { "${it.roundToInt()}" },
            scrubCtx = scrubCtx
        ) { v ->
            updateNL(nl.copy(minorSubdivisions = v.roundToInt().coerceIn(1, 5)), false)
        }
        TogglePill("End Arrows", nl.showArrows) {
            updateNL(nl.copy(showArrows = it), true)
        }
        TogglePill("Show Numbers", nl.showLabels) {
            updateNL(nl.copy(showLabels = it), true)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MathMatrixTableInspector(
    clip: MathClip,
    mat: MathObject.MathMatrixTable,
    parameters: List<MathParameter>,
    scrubCtx: InspectorScrubContext,
    onUpdateClip: (MathClip, Boolean) -> Unit
) {
    var showCellEditor by remember { mutableStateOf(false) }

    fun updateMat(next: MathObject.MathMatrixTable, recordUndo: Boolean) {
        onUpdateClip(clip.copy(mathObject = next), recordUndo)
    }

    StudioCard(
        modifier = Modifier.fillMaxWidth(),
        containerColor = StudioSurface,
        contentPadding = PaddingValues(8.dp)
    ) {
        Text("Matrix / Table Presets", color = TextSecondary, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            QuickChip(
                text = "2×2 Identity",
                selected = mat.rows == 2 && mat.cols == 2 && mat.cells == listOf("1", "0", "0", "1")
            ) {
                updateMat(
                    mat.copy(
                        rows = 2,
                        cols = 2,
                        cells = listOf("1", "0", "0", "1"),
                        bracketStyle = MatrixBracketStyle.SQUARE,
                        highlightedRows = emptyList(),
                        highlightedCols = emptyList(),
                        showHeaderRow = false,
                        colorBasisColumns = false
                    ),
                    true
                )
            }
            QuickChip(
                text = "2×2 Rotation",
                selected = mat.rows == 2 && mat.cols == 2 && mat.cells.firstOrNull() == "=cos(t)"
            ) {
                updateMat(
                    mat.copy(
                        rows = 2,
                        cols = 2,
                        cells = listOf("=cos(t)", "=-sin(t)", "=sin(t)", "=cos(t)"),
                        bracketStyle = MatrixBracketStyle.SQUARE,
                        highlightedRows = emptyList(),
                        highlightedCols = emptyList(),
                        showHeaderRow = false,
                        colorBasisColumns = true
                    ),
                    true
                )
            }
            QuickChip(
                text = "3×3 Matrix",
                selected = mat.rows == 3 && mat.cols == 3
            ) {
                updateMat(
                    mat.copy(
                        rows = 3,
                        cols = 3,
                        cells = listOf("1", "0", "0", "0", "1", "0", "0", "0", "1"),
                        bracketStyle = MatrixBracketStyle.SQUARE,
                        highlightedRows = emptyList(),
                        highlightedCols = emptyList(),
                        showHeaderRow = false
                    ),
                    true
                )
            }
            QuickChip(
                text = "Data Table",
                selected = mat.bracketStyle == MatrixBracketStyle.TABLE && mat.showHeaderRow
            ) {
                updateMat(
                    mat.copy(
                        rows = 4,
                        cols = 2,
                        cells = listOf("x", "x²", "1", "1", "2", "4", "3", "9"),
                        bracketStyle = MatrixBracketStyle.TABLE,
                        highlightedRows = emptyList(),
                        highlightedCols = emptyList(),
                        showHeaderRow = true,
                        colorBasisColumns = false
                    ),
                    true
                )
            }
        }

        val hlSummary = buildList {
            if (mat.highlightedRows.isNotEmpty()) {
                add("${mat.highlightedRows.size} row${if (mat.highlightedRows.size > 1) "s" else ""}")
            }
            if (mat.highlightedCols.isNotEmpty()) {
                add("${mat.highlightedCols.size} col${if (mat.highlightedCols.size > 1) "s" else ""}")
            }
        }.joinToString(", ")

        val summaryText = if (hlSummary.isNotEmpty()) {
            "${mat.rows}×${mat.cols} • $hlSummary highlighted"
        } else {
            "${mat.rows}×${mat.cols} • Tap to edit cells"
        }

        StudioCard(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { showCellEditor = true },
            containerColor = CardSurface,
            contentPadding = PaddingValues(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(Modifier.weight(1f)) {
                    Text("Edit Cells & Highlights", color = TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    Text(summaryText, color = TextSecondary, fontSize = 11.sp)
                }
                Icon(Icons.Rounded.Edit, contentDescription = "Open Matrix Editor", tint = AccentPrimary, modifier = Modifier.size(16.dp))
            }
        }

        Text("Bracket / Table Style", color = TextSecondary, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
        StudioSegmentedToggle(
            options = listOf(
                MatrixBracketStyle.SQUARE to "[ ]",
                MatrixBracketStyle.ROUND to "( )",
                MatrixBracketStyle.DETERMINANT to "| |",
                MatrixBracketStyle.TABLE to "Table"
            ),
            selected = mat.bracketStyle,
            onSelect = { style -> updateMat(mat.copy(bracketStyle = style), true) },
            height = 28.dp,
            modifier = Modifier.fillMaxWidth()
        )

        InspectorParamRow(
            id = "mat.rows",
            label = "Rows",
            value = mat.rows.toFloat(),
            range = 1f..6f,
            step = 1f,
            defaultValue = 2f,
            format = { "${it.roundToInt()}" },
            scrubCtx = scrubCtx
        ) { newR ->
            val r = newR.roundToInt().coerceIn(1, 6)
            updateMat(
                mat.copy(
                    rows = r,
                    cells = MatrixMath.resizeCells(mat.cells, mat.rows, mat.cols, r, mat.cols),
                    highlightedRows = mat.highlightedRows.filter { it < r }
                ),
                false
            )
        }

        InspectorParamRow(
            id = "mat.cols",
            label = "Columns",
            value = mat.cols.toFloat(),
            range = 1f..6f,
            step = 1f,
            defaultValue = 2f,
            format = { "${it.roundToInt()}" },
            scrubCtx = scrubCtx
        ) { newC ->
            val c = newC.roundToInt().coerceIn(1, 6)
            updateMat(
                mat.copy(
                    cols = c,
                    cells = MatrixMath.resizeCells(mat.cells, mat.rows, mat.cols, mat.rows, c),
                    highlightedCols = mat.highlightedCols.filter { it < c }
                ),
                false
            )
        }

        Text("Reveal Order", color = TextSecondary, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            MatrixRevealMode.entries.forEach { mode ->
                QuickChip(
                    text = mode.label,
                    selected = mat.revealMode == mode
                ) {
                    updateMat(mat.copy(revealMode = mode), true)
                }
            }
        }
    }

    CollapsibleSection(
        title = "Appearance & Colors",
        initiallyExpanded = false
    ) {
        InspectorParamRow(
            id = "mat.font",
            label = "Font Size",
            value = mat.fontSizeSp,
            range = 18f..80f,
            step = 2f,
            defaultValue = 40f,
            format = { "${it.roundToInt()} sp" },
            scrubCtx = scrubCtx
        ) { v ->
            updateMat(mat.copy(fontSizeSp = v.coerceIn(18f, 80f)), false)
        }
        InspectorParamRow(
            id = "mat.cellW",
            label = "Cell Width",
            value = mat.cellWidth,
            range = 0.6f..3.0f,
            step = 0.05f,
            defaultValue = 1.25f,
            format = ::formatDecimal,
            scrubCtx = scrubCtx
        ) { v ->
            updateMat(mat.copy(cellWidth = v.coerceIn(0.6f, 3.0f)), false)
        }
        InspectorParamRow(
            id = "mat.cellH",
            label = "Cell Height",
            value = mat.cellHeight,
            range = 0.45f..2.0f,
            step = 0.05f,
            defaultValue = 0.85f,
            format = ::formatDecimal,
            scrubCtx = scrubCtx
        ) { v ->
            updateMat(mat.copy(cellHeight = v.coerceIn(0.45f, 2.0f)), false)
        }
        InspectorParamRow(
            id = "mat.hlAlpha",
            label = "Highlight Opacity",
            value = mat.highlightAlpha,
            range = 0.05f..0.80f,
            step = 0.05f,
            defaultValue = 0.28f,
            format = { "${(it * 100f).roundToInt()}%" },
            scrubCtx = scrubCtx
        ) { v ->
            updateMat(mat.copy(highlightAlpha = v.coerceIn(0.05f, 0.80f)), false)
        }

        Text("Highlight Color", color = TextSecondary, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
        MathPaletteColorRow(
            selectedColor = mat.highlightColorHex,
            onSelectColor = { hex -> updateMat(mat.copy(highlightColorHex = hex), true) }
        )

        if (mat.bracketStyle == MatrixBracketStyle.TABLE) {
            TogglePill("Header Row", mat.showHeaderRow) {
                updateMat(mat.copy(showHeaderRow = it), true)
            }
        } else {
            TogglePill("Color Basis Columns", mat.colorBasisColumns) {
                updateMat(mat.copy(colorBasisColumns = it), true)
            }
        }
    }

    if (showCellEditor) {
        MatrixEditorDialog(
            matrix = mat,
            parameters = parameters,
            onDismiss = { showCellEditor = false },
            onApply = { updated ->
                updateMat(updated, true)
                showCellEditor = false
            }
        )
    }
}

@Composable
private fun FreehandDrawingInspector(
    clip: MathClip,
    drawing: MathObject.FreehandDrawing,
    isDrawMode: Boolean,
    activeBrushStyle: InkBrushStyle,
    activeInkColorHex: Long,
    activeInkWidthScale: Float,
    scrubCtx: InspectorScrubContext,
    onEnterDrawMode: () -> Unit,
    onExitDrawMode: () -> Unit,
    onSetBrushStyle: (InkBrushStyle) -> Unit,
    onSetInkColorHex: (Long) -> Unit,
    onSetInkWidthScale: (Float) -> Unit,
    onUndoLastStroke: () -> Unit,
    onClearAllStrokes: () -> Unit,
    onUpdate: (MathObject.FreehandDrawing, Boolean) -> Unit
) {
    Button(
        onClick = { if (isDrawMode) onExitDrawMode() else onEnterDrawMode() },
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = if (isDrawMode) MathPalette.Green else AccentPrimary,
            contentColor = AccentPrimaryOnDark
        )
    ) {
        Icon(
            imageVector = if (isDrawMode) Icons.Rounded.Check else Icons.Rounded.Brush,
            contentDescription = null,
            modifier = Modifier.size(16.dp)
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text = if (isDrawMode) "✓ Finish Sketching" else "Sketch on Canvas",
            fontWeight = FontWeight.SemiBold,
            fontSize = 12.sp
        )
    }

    StudioCard(
        modifier = Modifier.fillMaxWidth(),
        containerColor = StudioSurface,
        contentPadding = PaddingValues(8.dp)
    ) {
        Text("Brush Style", color = TextSecondary, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
        StudioSegmentedToggle(
            options = listOf(
                InkBrushStyle.SMOOTH_INK to "Ink",
                InkBrushStyle.CHALK to "Chalk",
                InkBrushStyle.HIGHLIGHTER to "Marker"
            ),
            selected = activeBrushStyle,
            onSelect = onSetBrushStyle,
            height = 28.dp,
            modifier = Modifier.fillMaxWidth()
        )

        Text("Next Stroke Color", color = TextSecondary, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
        MathPaletteColorRow(
            selectedColor = activeInkColorHex,
            onSelectColor = onSetInkColorHex
        )

        InspectorParamRow(
            id = "freehand.brushSize",
            label = "Brush Size",
            value = activeInkWidthScale,
            range = 0.4f..4.0f,
            step = 0.1f,
            defaultValue = 1.0f,
            format = { "${formatDecimal(it)}x" },
            scrubCtx = scrubCtx
        ) { next ->
            onSetInkWidthScale(next.coerceIn(0.4f, 4.0f))
        }
    }

    StudioCard(
        modifier = Modifier.fillMaxWidth(),
        containerColor = StudioSurface,
        contentPadding = PaddingValues(8.dp)
    ) {
        TogglePill(
            label = "Replay Stroke-by-Stroke",
            checked = drawing.sequentialReplay,
            onCheckedChange = { onUpdate(drawing.copy(sequentialReplay = it), true) }
        )
        Text(
            text = "Set Entry Animation to Hand-Draw to watch your sketch draw itself.",
            color = TextSecondary,
            fontSize = 11.sp
        )
    }

    CollapsibleSection(
        title = "Manage Strokes",
        subtitle = "${drawing.strokes.size}",
        initiallyExpanded = false
    ) {
        Text(
            text = "${drawing.strokes.size} stroke${if (drawing.strokes.size == 1) "" else "s"}",
            color = TextSecondary,
            fontSize = 11.sp
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedButton(
                onClick = onUndoLastStroke,
                enabled = drawing.strokes.isNotEmpty(),
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(0.5.dp, SubtleDivider),
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp)
            ) {
                Text("Undo Last", fontSize = 11.sp, color = TextPrimary, maxLines = 1)
            }
            OutlinedButton(
                onClick = onClearAllStrokes,
                enabled = drawing.strokes.isNotEmpty(),
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(0.5.dp, SubtleDivider),
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp)
            ) {
                Text("Clear All", fontSize = 11.sp, color = StudioTheme.AccentRed, maxLines = 1)
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Solid3DInspector(
    clip: MathClip,
    solid: MathObject.Solid3D,
    scrubCtx: InspectorScrubContext,
    onUpdateClip: (MathClip, Boolean) -> Unit
) {
    fun updateSolid(next: MathObject.Solid3D, recordUndo: Boolean) {
        onUpdateClip(clip.copy(mathObject = next), recordUndo)
    }

    StudioCard(
        modifier = Modifier.fillMaxWidth(),
        containerColor = StudioSurface,
        contentPadding = PaddingValues(8.dp)
    ) {
        Text("3D Shape", color = TextSecondary, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Solid3DType.entries.forEach { type ->
                QuickChip(
                    text = type.label,
                    selected = solid.solidType == type,
                    onClick = {
                        when (type) {
                            Solid3DType.DIAMOND -> onUpdateClip(
                                clip.copy(
                                    name = "3D Diamond",
                                    color = MathPalette.BLUE_INT,
                                    mathObject = solid.copy(
                                        solidType = type,
                                        segments = 8,
                                        fillAlpha = 0.65f,
                                        secondaryParam = 0.45f
                                    )
                                ),
                                true
                            )
                            Solid3DType.PYRAMID -> onUpdateClip(
                                clip.copy(name = "3D Pyramid", mathObject = solid.copy(solidType = type, segments = 4)),
                                true
                            )
                            Solid3DType.PRISM -> onUpdateClip(
                                clip.copy(name = "3D Prism", mathObject = solid.copy(solidType = type, segments = 6)),
                                true
                            )
                            Solid3DType.SPHERE -> onUpdateClip(
                                clip.copy(name = "3D Sphere", mathObject = solid.copy(solidType = type, segments = 18)),
                                true
                            )
                            Solid3DType.TORUS -> onUpdateClip(
                                clip.copy(
                                    name = "3D Torus",
                                    mathObject = solid.copy(solidType = type, segments = 18, secondaryParam = 0.38f)
                                ),
                                true
                            )
                            Solid3DType.CUBE -> onUpdateClip(
                                clip.copy(
                                    name = "3D Cube",
                                    mathObject = solid.copy(
                                        solidType = type,
                                        secondaryParam = 0.5f,
                                        height = solid.radius * 2f
                                    )
                                ),
                                true
                            )
                            Solid3DType.CONE -> onUpdateClip(
                                clip.copy(name = "3D Cone", mathObject = solid.copy(solidType = type, segments = 20)),
                                true
                            )
                            Solid3DType.CYLINDER -> onUpdateClip(
                                clip.copy(name = "3D Cylinder", mathObject = solid.copy(solidType = type, segments = 20)),
                                true
                            )
                        }
                    }
                )
            }
        }
    }

    StudioCard(
        modifier = Modifier.fillMaxWidth(),
        containerColor = StudioSurface,
        contentPadding = PaddingValues(8.dp)
    ) {
        InspectorParamRow(
            id = "solid3d.radius",
            label = "Size / Radius",
            value = solid.radius,
            range = 0.2f..6.0f,
            step = 0.05f,
            defaultValue = 1.35f,
            format = ::formatDecimal,
            scrubCtx = scrubCtx
        ) { v ->
            updateSolid(solid.copy(radius = v.coerceIn(0.2f, 6.0f)), false)
        }

        if (solid.solidType != Solid3DType.SPHERE && solid.solidType != Solid3DType.TORUS) {
            InspectorParamRow(
                id = "solid3d.height",
                label = "Height",
                value = solid.height,
                range = 0.2f..8.0f,
                step = 0.1f,
                defaultValue = 2.0f,
                format = ::formatDecimal,
                scrubCtx = scrubCtx
            ) { v ->
                updateSolid(solid.copy(height = v.coerceIn(0.2f, 8.0f)), false)
            }
        }

        if (solid.solidType == Solid3DType.TORUS || solid.solidType == Solid3DType.DIAMOND) {
            val secLabel = if (solid.solidType == Solid3DType.TORUS) "Tube Ratio" else "Crown Ratio"
            val secRange = if (solid.solidType == Solid3DType.TORUS) 0.12f..0.80f else 0.20f..0.50f
            InspectorParamRow(
                id = "solid3d.secondary",
                label = secLabel,
                value = solid.secondaryParam.coerceIn(secRange.start, secRange.endInclusive),
                range = secRange,
                step = 0.02f,
                defaultValue = 0.45f,
                format = ::formatDecimal,
                scrubCtx = scrubCtx
            ) { v ->
                updateSolid(solid.copy(secondaryParam = v.coerceIn(secRange.start, secRange.endInclusive)), false)
            }
        }

        if (solid.solidType != Solid3DType.CUBE) {
            InspectorParamRow(
                id = "solid3d.segments",
                label = "Sides / Detail",
                value = solid.segments.toFloat(),
                range = 3f..32f,
                step = 1f,
                defaultValue = 16f,
                format = { "${it.roundToInt()}" },
                scrubCtx = scrubCtx
            ) { v ->
                updateSolid(solid.copy(segments = v.roundToInt().coerceIn(3, 32)), false)
            }
        }

        InspectorParamRow(
            id = "solid3d.autoSpin",
            label = "Auto-Spin",
            value = solid.autoSpinSpeedDeg,
            range = -180f..180f,
            step = 5f,
            defaultValue = 25f,
            format = { "${it.roundToInt()}°/s" },
            scrubCtx = scrubCtx
        ) { v ->
            updateSolid(solid.copy(autoSpinSpeedDeg = v.coerceIn(-180f, 180f)), false)
        }
    }

    CollapsibleSection(
        title = "3D Tilt & Rotation",
        initiallyExpanded = false
    ) {
        InspectorParamRow(
            id = "solid3d.rotX",
            label = "Tilt X",
            value = solid.rotXDeg,
            range = -180f..180f,
            step = 5f,
            defaultValue = 0f,
            format = { "${it.roundToInt()}°" },
            scrubCtx = scrubCtx
        ) { v ->
            updateSolid(solid.copy(rotXDeg = v), false)
        }
        InspectorParamRow(
            id = "solid3d.rotY",
            label = "Tilt Y",
            value = solid.rotYDeg,
            range = -180f..180f,
            step = 5f,
            defaultValue = 0f,
            format = { "${it.roundToInt()}°" },
            scrubCtx = scrubCtx
        ) { v ->
            updateSolid(solid.copy(rotYDeg = v), false)
        }
        InspectorParamRow(
            id = "solid3d.rotZ",
            label = "Spin Z",
            value = solid.rotZDeg,
            range = -180f..180f,
            step = 5f,
            defaultValue = 0f,
            format = { "${it.roundToInt()}°" },
            scrubCtx = scrubCtx
        ) { v ->
            updateSolid(solid.copy(rotZDeg = v), false)
        }
        OutlinedButton(
            onClick = { updateSolid(solid.copy(rotXDeg = 0f, rotYDeg = 0f, rotZDeg = 0f), true) },
            shape = RoundedCornerShape(10.dp),
            border = BorderStroke(0.5.dp, SubtleDivider),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Reset Angles", fontSize = 11.sp, color = TextPrimary)
        }
    }

    CollapsibleSection(
        title = "Material & Wireframe",
        initiallyExpanded = false
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            QuickChip(
                text = "Solid",
                selected = solid.fillAlpha >= 0.85f,
                onClick = { updateSolid(solid.copy(fillAlpha = 0.92f, showWireframe = true), true) }
            )
            QuickChip(
                text = "Crystal",
                selected = solid.fillAlpha in 0.15f..0.75f,
                onClick = { updateSolid(solid.copy(fillAlpha = 0.45f, showWireframe = true), true) }
            )
            QuickChip(
                text = "Wireframe",
                selected = solid.fillAlpha <= 0.05f,
                onClick = { updateSolid(solid.copy(fillAlpha = 0f, showWireframe = true), true) }
            )
        }

        InspectorParamRow(
            id = "solid3d.fillAlpha",
            label = "Fill Opacity",
            value = solid.fillAlpha,
            range = 0f..1f,
            step = 0.05f,
            defaultValue = 0.85f,
            format = { "${(it * 100f).roundToInt()}%" },
            scrubCtx = scrubCtx
        ) { v ->
            updateSolid(solid.copy(fillAlpha = v.coerceIn(0f, 1f)), false)
        }

        TogglePill(
            label = "3D Shading",
            checked = solid.enableLighting,
            onCheckedChange = { updateSolid(solid.copy(enableLighting = it), true) }
        )

        TogglePill(
            label = "Show Edges",
            checked = solid.showWireframe,
            onCheckedChange = { updateSolid(solid.copy(showWireframe = it), true) }
        )

        Text("Edge Color", color = TextSecondary, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
        MathPaletteColorRow(
            selectedColor = solid.wireframeColorHex,
            onSelectColor = { hex -> updateSolid(solid.copy(wireframeColorHex = hex), true) }
        )
    }
}

@Composable
private fun MathPaletteColorRow(
    selectedColor: Long,
    onSelectColor: (Long) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        MathPalette.allSwatches.forEach { swatchInt ->
            val swatchLong = swatchInt.toLong() and 0xFFFFFFFFL
            val selected = (selectedColor and 0xFFFFFFFFL) == swatchLong
            Box(
                modifier = Modifier
                    .size(26.dp)
                    .clip(CircleShape)
                    .background(Color(swatchInt))
                    .border(
                        width = if (selected) 2.5.dp else 1.dp,
                        color = if (selected) Color.White else SubtleDivider,
                        shape = CircleShape
                    )
                    .clickable { onSelectColor(swatchLong) }
            )
        }
    }
}

@Composable
private fun ClipPickerDropdown(
    label: String,
    selectedClipId: String,
    noneLabel: String,
    clips: List<MathClip>,
    onSelect: (String) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    val selectedName = clips.find { it.id == selectedClipId }?.name ?: noneLabel

    Box {
        OutlinedButton(
            onClick = { expanded = true },
            shape = RoundedCornerShape(10.dp),
            border = BorderStroke(0.5.dp, if (selectedClipId.isNotBlank()) AccentPrimary.copy(alpha = 0.6f) else SubtleDivider),
            colors = ButtonDefaults.outlinedButtonColors(
                containerColor = CardSurface,
                contentColor = TextPrimary
            ),
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
        ) {
            Column(Modifier.weight(1f)) {
                Text(label, fontSize = 10.sp, color = TextSecondary, maxLines = 1)
                Text(
                    text = selectedName,
                    fontSize = 12.sp,
                    color = if (selectedClipId.isNotBlank()) AccentPrimary else TextPrimary,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Icon(Icons.Rounded.ArrowDropDown, contentDescription = null, tint = TextSecondary)
        }
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            containerColor = PanelSurface
        ) {
            DropdownMenuItem(
                text = { Text(noneLabel, color = TextSecondary, fontSize = 12.sp) },
                onClick = {
                    expanded = false
                    onSelect("")
                }
            )
            clips.forEach { candidate ->
                DropdownMenuItem(
                    text = {
                        Text(
                            text = candidate.name,
                            color = if (candidate.id == selectedClipId) AccentPrimary else TextPrimary,
                            fontSize = 12.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    onClick = {
                        expanded = false
                        onSelect(candidate.id)
                    }
                )
            }
        }
    }
}

// =============================================================================
// 2. MOVE TAB (Keyframe-aware + Helper Caption)
// =============================================================================
@Composable
private fun MoveTab(
    clip: MathClip,
    allClips: List<MathClip>,
    parameters: List<MathParameter>,
    currentTimeSec: Float,
    is3DMode: Boolean,
    scrubCtx: InspectorScrubContext,
    onUpdateClip: (MathClip, Boolean) -> Unit,
    onUpdateTransform: (x: Float, y: Float, scale: Float, rotationDeg: Float, recordUndo: Boolean) -> Unit,
    onAddOrUpdateKeyframe: (EasingType?) -> Unit,
    onRemoveKeyframe: () -> Unit,
    onPrevKeyframe: () -> Unit,
    onNextKeyframe: () -> Unit,
    onToggleVisibility: () -> Unit,
    onToggleLock: () -> Unit,
    onSendBackward: () -> Unit,
    onBringForward: () -> Unit,
    onSetParent: (String) -> Unit,
    onSetFollowPath: (String) -> Unit,
    onOpenComposer: (MathComposerRequest) -> Unit
) {
    val localTime = (currentTimeSec - clip.startTimeSec).coerceIn(0f, clip.durationSec)
    val evaluated = KeyframeEvaluator.evaluateClipTransform(clip, localTime)
    val activeKf = clip.keyframes.firstOrNull { abs(it.timeOffsetSec - localTime) <= 0.06f }
    val activeEasing = normalizeMotionFeel(activeKf?.easingToNext ?: EasingType.SMOOTH)

    StudioCard(
        modifier = Modifier.fillMaxWidth(),
        containerColor = StudioSurface,
        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 4.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onToggleVisibility) {
                Icon(
                    imageVector = if (clip.isVisible) Icons.Rounded.Visibility else Icons.Rounded.VisibilityOff,
                    contentDescription = if (clip.isVisible) "Hide clip" else "Show clip",
                    tint = if (clip.isVisible) TextPrimary else Color(0xFF94A3B8)
                )
            }
            IconButton(onClick = onToggleLock) {
                Icon(
                    imageVector = if (clip.isLocked) Icons.Rounded.Lock else Icons.Rounded.LockOpen,
                    contentDescription = if (clip.isLocked) "Unlock clip" else "Lock clip",
                    tint = if (clip.isLocked) Color(0xFFF59E0B) else TextPrimary
                )
            }
            IconButton(onClick = onSendBackward) {
                Icon(
                    imageVector = Icons.Rounded.FlipToBack,
                    contentDescription = "Send Backward",
                    tint = TextPrimary
                )
            }
            IconButton(onClick = onBringForward) {
                Icon(
                    imageVector = Icons.Rounded.FlipToFront,
                    contentDescription = "Bring Forward",
                    tint = TextPrimary
                )
            }
        }
    }

    KeyframeToolbar(
        hasKeyframeAtPlayhead = activeKf != null,
        hasAnyKeyframes = clip.keyframes.isNotEmpty(),
        onPrevKeyframe = onPrevKeyframe,
        onToggleKeyframe = {
            if (activeKf != null) onRemoveKeyframe()
            else onAddOrUpdateKeyframe(activeEasing)
        },
        onNextKeyframe = onNextKeyframe
    )

    StudioCard(
        modifier = Modifier.fillMaxWidth(),
        containerColor = StudioSurface,
        contentPadding = PaddingValues(8.dp)
    ) {
        InspectorParamRow("move.x", "Position X", evaluated.x, -7f..7f, 0.1f, 0f, ::formatDecimal, scrubCtx) {
            onUpdateTransform(it, evaluated.y, evaluated.scale, evaluated.rotationDeg, false)
        }
        InspectorParamRow("move.y", "Position Y", evaluated.y, -4f..4f, 0.1f, 0f, ::formatDecimal, scrubCtx) {
            onUpdateTransform(evaluated.x, it, evaluated.scale, evaluated.rotationDeg, false)
        }
        if (is3DMode) {
            InspectorParamRow("move.z", "Position Z", clip.z, -5f..5f, 0.1f, 0f, ::formatDecimal, scrubCtx) {
                onUpdateClip(clip.copy(z = it), false)
            }
        }
        InspectorParamRow(
            id = "move.scale",
            label = "Scale",
            value = evaluated.scale,
            range = 0.15f..6.0f,
            step = 0.05f,
            defaultValue = 1f,
            format = { "${formatDecimal(it)}×" },
            scrubCtx = scrubCtx
        ) {
            onUpdateTransform(evaluated.x, evaluated.y, it, evaluated.rotationDeg, false)
        }
        InspectorParamRow(
            id = "move.rot",
            label = "Rotation",
            value = evaluated.rotationDeg,
            range = -180f..180f,
            step = 1f,
            defaultValue = 0f,
            format = { "${it.roundToInt()}°" },
            scrubCtx = scrubCtx
        ) { deg ->
            onUpdateTransform(evaluated.x, evaluated.y, evaluated.scale, deg, false)
        }

        // Compact 1-row quick-reset chip bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            QuickChip("Center (0,0)", selected = abs(evaluated.x) < 0.01f && abs(evaluated.y) < 0.01f) {
                onUpdateTransform(0f, 0f, evaluated.scale, evaluated.rotationDeg, true)
            }
            QuickChip("Scale 1x", selected = abs(evaluated.scale - 1f) < 0.01f) {
                onUpdateTransform(evaluated.x, evaluated.y, 1f, evaluated.rotationDeg, true)
            }
            QuickChip("Angle 0°", selected = abs(evaluated.rotationDeg) < 0.5f) {
                onUpdateTransform(evaluated.x, evaluated.y, evaluated.scale, 0f, true)
            }
            QuickChip("90°", selected = abs(evaluated.rotationDeg - 90f) < 0.5f) {
                onUpdateTransform(evaluated.x, evaluated.y, evaluated.scale, 90f, true)
            }
        }
    }

    val validParents = remember(clip.id, allClips) {
        allClips.filter { candidate ->
            !HierarchyResolver.wouldCreateCycle(clip.id, candidate.id, allClips)
        }
    }
    CollapsibleSection(
        title = "Attach to Another Object",
        subtitle = allClips.firstOrNull { it.id == clip.parentClipId }?.name,
        initiallyExpanded = false
    ) {
        Text(
            text = "Attached objects move and rotate automatically with their parent.",
            fontSize = 11.sp,
            color = TextSecondary
        )
        ClipPickerDropdown(
            label = "Parent Object",
            selectedClipId = clip.parentClipId,
            noneLabel = "None (Free)",
            clips = validParents,
            onSelect = onSetParent
        )
    }

    val validPathClips = remember(clip.id, allClips) {
        allClips.filter { candidate ->
            (candidate.mathObject is MathObject.ParametricCurve ||
                candidate.mathObject is MathObject.FunctionGraph) &&
                !HierarchyResolver.wouldCreateCycle(clip.id, candidate.id, allClips)
        }
    }
    val paramNames = remember(parameters) { parameters.map { it.name }.toSet() }
    val isProgressValid = remember(clip.pathProgressExpr, paramNames) {
        clip.pathProgressExpr.isBlank() ||
            MathInputValidator.validateFormula(clip.pathProgressExpr, paramNames).isValid
    }
    CollapsibleSection(
        title = "Follow a Path / Curve",
        subtitle = allClips.firstOrNull { it.id == clip.followPathClipId }?.name,
        initiallyExpanded = false
    ) {
        Text(
            text = "Objects glide automatically along the selected curve or parametric path.",
            fontSize = 11.sp,
            color = TextSecondary
        )
        ClipPickerDropdown(
            label = "Path / Curve",
            selectedClipId = clip.followPathClipId,
            noneLabel = "None",
            clips = validPathClips,
            onSelect = onSetFollowPath
        )
        if (clip.followPathClipId.isNotBlank()) {
            TogglePill("Align Rotation to Path", clip.alignToPathTangent) {
                onUpdateClip(clip.copy(alignToPathTangent = it), true)
            }
            Text("Path Easing", color = TextSecondary, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
            StudioChipGrid(
                options = motionFeelOptions,
                selected = normalizeMotionFeel(clip.pathEasing),
                onSelect = { easing -> onUpdateClip(clip.copy(pathEasing = easing), true) }
            )
            FormulaPreviewBox(
                label = "Progress Formula (0..1, optional)",
                value = clip.pathProgressExpr,
                hintText = "Auto (0 → 1 across clip)",
                isError = !isProgressValid,
                onClick = {
                    onOpenComposer(
                        MathComposerRequest(
                            title = "Edit Path Progress (0..1)",
                            initialValue = clip.pathProgressExpr,
                            mode = MathInputMode.FORMULA,
                            onConfirm = { expr ->
                                onUpdateClip(clip.copy(pathProgressExpr = expr), true)
                            }
                        )
                    )
                }
            )
            if (clip.pathProgressExpr.isNotBlank()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    QuickChip("Use Auto Progress") {
                        onUpdateClip(clip.copy(pathProgressExpr = ""), true)
                    }
                }
            }
        }
    }

    CollapsibleSection(title = "Advanced Options", initiallyExpanded = false) {
        Text("Motion Feel Between Keyframes", color = TextSecondary, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
        StudioChipGrid(
            options = motionFeelOptions,
            selected = activeEasing,
            onSelect = { type -> onAddOrUpdateKeyframe(type) }
        )

        OutlinedButton(
            onClick = { onUpdateTransform(0f, 0f, 1f, 0f, true) },
            border = BorderStroke(0.5.dp, SubtleDivider),
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(Icons.Rounded.RestartAlt, contentDescription = null, tint = AccentPrimary, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text("Reset Position & Size", color = TextPrimary, fontSize = 12.sp)
        }
    }
}

// =============================================================================
// 3. MOTION TAB (Rule of 3 + Exit Accordion)
// =============================================================================
@Composable
private fun MotionTab(
    clip: MathClip,
    scrubCtx: InspectorScrubContext,
    onUpdateClip: (MathClip, Boolean) -> Unit
) {
    val entryOptions = remember {
        listOf(
            AnimationType.DRAW_ON to "Hand-Draw",
            AnimationType.FADE_IN to "Fade",
            AnimationType.SCALE_POP to "Pop",
            AnimationType.NONE to "None"
        )
    }
    val exitOptions = remember {
        listOf(
            AnimationType.FADE_IN to "Fade",
            AnimationType.SCALE_POP to "Pop",
            AnimationType.NONE to "None"
        )
    }
    val currentFeel = normalizeMotionFeel(clip.easing)

    StudioCard(
        modifier = Modifier.fillMaxWidth(),
        containerColor = StudioSurface,
        contentPadding = PaddingValues(8.dp)
    ) {
        Text("Appear Effect", color = TextSecondary, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
        StudioChipGrid(
            options = entryOptions,
            selected = clip.entryAnim,
            onSelect = { onUpdateClip(clip.copy(entryAnim = it), true) }
        )

        InspectorParamRow(
            id = "motion.entryDur",
            label = "Appear Dur.",
            value = clip.entryDurationSec,
            range = 0f..3f,
            step = 0.1f,
            defaultValue = 0.8f,
            format = { "${formatDecimal(it)}s" },
            scrubCtx = scrubCtx
        ) { dur ->
            onUpdateClip(clip.copy(entryDurationSec = dur.coerceAtMost(clip.durationSec)), false)
        }

        Text("Motion Feel", color = TextSecondary, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
        StudioChipGrid(
            options = motionFeelOptions,
            selected = currentFeel,
            onSelect = { easing -> onUpdateClip(clip.copy(easing = easing), true) }
        )
    }

    // Collapsed Accordion: Exit Animation
    CollapsibleSection(
        title = "Exit Animation",
        subtitle = friendlyAnimLabel(clip.exitAnim),
        initiallyExpanded = false
    ) {
        StudioChipGrid(
            options = exitOptions,
            selected = clip.exitAnim,
            onSelect = { onUpdateClip(clip.copy(exitAnim = it), true) }
        )
        InspectorParamRow(
            id = "motion.exitDur",
            label = "Exit Dur.",
            value = clip.exitDurationSec,
            range = 0f..2f,
            step = 0.1f,
            defaultValue = 0.5f,
            format = { "${formatDecimal(it)}s" },
            scrubCtx = scrubCtx
        ) { dur ->
            onUpdateClip(clip.copy(exitDurationSec = dur.coerceAtMost(clip.durationSec)), false)
        }
    }
}

// =============================================================================
// 4. STYLE TAB
// =============================================================================
@Composable
private fun StyleTab(
    clip: MathClip,
    scrubCtx: InspectorScrubContext,
    onUpdateClip: (MathClip, Boolean) -> Unit
) {
    val currentStroke = when (val obj = clip.mathObject) {
        is MathObject.FunctionGraph -> obj.strokeWidthPx
        is MathObject.MathVector -> obj.strokeWidthPx
        is MathObject.GeometricShape -> obj.strokeWidthPx
        is MathObject.SmartConnector -> obj.strokeWidthPx
        is MathObject.ParametricCurve -> obj.strokeWidthPx
        is MathObject.AngleArc -> obj.strokeWidthPx
        else -> clip.strokeWidthPx
    }

    StudioCard(
        modifier = Modifier.fillMaxWidth(),
        containerColor = StudioSurface,
        contentPadding = PaddingValues(8.dp)
    ) {
        Text("Color", color = TextSecondary, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            MathPalette.allSwatches.forEach { colorInt ->
                val selected = clip.color == colorInt
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(Color(colorInt))
                        .border(
                            width = if (selected) 2.5.dp else 1.dp,
                            color = if (selected) Color.White else SubtleDivider,
                            shape = CircleShape
                        )
                        .clickable {
                            onUpdateClip(clip.copy(color = colorInt), true)
                        }
                )
            }
        }

        InspectorParamRow(
            id = "style.stroke",
            label = "Thickness",
            value = currentStroke,
            range = 1.5f..14f,
            step = 0.5f,
            defaultValue = 4f,
            format = { "${formatDecimal(it)} px" },
            scrubCtx = scrubCtx
        ) { width ->
            val updatedObj = when (val obj = clip.mathObject) {
                is MathObject.FunctionGraph -> obj.copy(strokeWidthPx = width)
                is MathObject.MathVector -> obj.copy(strokeWidthPx = width)
                is MathObject.GeometricShape -> obj.copy(strokeWidthPx = width)
                is MathObject.SmartConnector -> obj.copy(strokeWidthPx = width)
                is MathObject.ParametricCurve -> obj.copy(strokeWidthPx = width)
                is MathObject.AngleArc -> obj.copy(strokeWidthPx = width)
                else -> obj
            }
            onUpdateClip(clip.copy(strokeWidthPx = width, mathObject = updatedObj), false)
        }
    }
}

// =============================================================================
// Camera & Slider Side Panels
// =============================================================================
@Composable
fun CameraInspectorPanel(
    currentTimeSec: Float,
    cameraKeyframes: List<CameraKeyframe>,
    is3DMode: Boolean = false,
    baseCamera: CameraState = CameraState(),
    onUpdateCamera: (centerX: Float, centerY: Float, zoom: Float, pushUndo: Boolean) -> Unit,
    onSetCameraAngles: (pitchDeg: Float, yawDeg: Float, recordUndo: Boolean) -> Unit = { _, _, _ -> },
    onSetPerspective: (perspectiveStrength: Float, recordUndo: Boolean) -> Unit = { _, _ -> },
    onAddOrUpdateKeyframe: (Float, Float, Float, Float, Float, Float, Float, EasingType, Boolean) -> Unit,
    onRemoveKeyframe: (Float) -> Unit,
    onResetView: () -> Unit,
    onPrevKeyframe: () -> Unit,
    onNextKeyframe: () -> Unit,
    onBeginSliderEdit: () -> Unit,
    onCommitSliderEdit: () -> Unit = {},
    hapticFeedbackEnabled: Boolean = true,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val state = KeyframeEvaluator.evaluateCamera(cameraKeyframes, currentTimeSec, baseCamera)
    val activeKf = cameraKeyframes.firstOrNull { abs(it.timeSec - currentTimeSec) <= 0.06f }
    val activeEasing = normalizeMotionFeel(activeKf?.easingToNext ?: EasingType.SMOOTH)

    val scrubDockState = remember { ScrubDockState() }
    LaunchedEffect(is3DMode) { scrubDockState.clear() }
    val scrubCtx = InspectorScrubContext(
        dockState = scrubDockState,
        onBeginEdit = onBeginSliderEdit,
        onCommitEdit = onCommitSliderEdit,
        hapticFeedbackEnabled = hapticFeedbackEnabled
    )

    val cs = MaterialTheme.colorScheme
    Column(
        modifier = modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp))
            .background(cs.studioSurface)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(46.dp)
                .background(cs.studioSurfaceLow)
                .padding(start = 12.dp, end = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(26.dp)
                    .clip(CircleShape)
                    .background(cs.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Rounded.Videocam, null, tint = cs.onPrimaryContainer, modifier = Modifier.size(15.dp))
            }
            Text(
                text = if (is3DMode) "3D Camera" else "2D Camera",
                color = cs.onSurface,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1f)
            )
            InspectorDonePill(onClick = onClose)
        }

        StudioHairlineDivider()

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 8.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            KeyframeToolbar(
                hasKeyframeAtPlayhead = activeKf != null,
                hasAnyKeyframes = cameraKeyframes.isNotEmpty(),
                onPrevKeyframe = onPrevKeyframe,
                onToggleKeyframe = {
                    if (activeKf != null) onRemoveKeyframe(currentTimeSec)
                    else onAddOrUpdateKeyframe(
                        currentTimeSec,
                        state.centerX,
                        state.centerY,
                        state.zoom,
                        state.pitchDeg,
                        state.yawDeg,
                        state.perspectiveStrength,
                        activeEasing,
                        true
                    )
                },
                onNextKeyframe = onNextKeyframe
            )

            StudioCard(
                modifier = Modifier.fillMaxWidth(),
                containerColor = StudioSurface,
                contentPadding = PaddingValues(8.dp)
            ) {
                InspectorParamRow("cam.x", "Move X", state.centerX, -12f..12f, 0.25f, 0f, ::formatDecimal, scrubCtx) {
                    onUpdateCamera(it, state.centerY, state.zoom, false)
                }
                InspectorParamRow("cam.y", "Move Y", state.centerY, -12f..12f, 0.25f, 0f, ::formatDecimal, scrubCtx) {
                    onUpdateCamera(state.centerX, it, state.zoom, false)
                }
                InspectorParamRow("cam.zoom", "Zoom", state.zoom, 0.3f..6.0f, 0.1f, 1f, { "${formatDecimal(it)}×" }, scrubCtx) {
                    onUpdateCamera(state.centerX, state.centerY, it, false)
                }

                if (is3DMode) {
                    InspectorParamRow("cam.pitch", "Tilt (Pitch)", state.pitchDeg, 0f..88f, 2f, 55f, { "${it.roundToInt()}°" }, scrubCtx) {
                        onSetCameraAngles(it, state.yawDeg, false)
                    }
                    InspectorParamRow("cam.yaw", "Orbit (Yaw)", state.yawDeg, -180f..180f, 5f, -45f, { "${it.roundToInt()}°" }, scrubCtx) {
                        onSetCameraAngles(state.pitchDeg, it, false)
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        QuickChip("3D Classic") { onSetCameraAngles(55f, -45f, true) }
                        QuickChip("Top-Down") { onSetCameraAngles(0f, 0f, true) }
                        QuickChip("Low Angle") { onSetCameraAngles(74f, -30f, true) }
                    }
                }
            }

            CollapsibleSection(title = "Advanced Options", initiallyExpanded = false) {
                if (is3DMode) {
                    InspectorParamRow(
                        id = "cam.persp",
                        label = "Depth",
                        value = state.perspectiveStrength,
                        range = 5f..32f,
                        step = 0.5f,
                        defaultValue = 14f,
                        format = ::formatDecimal,
                        scrubCtx = scrubCtx
                    ) {
                        onSetPerspective(it, false)
                    }
                }

                Text("Camera Motion Feel", color = TextSecondary, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                StudioChipGrid(
                    options = motionFeelOptions,
                    selected = activeEasing,
                    onSelect = { type ->
                        onAddOrUpdateKeyframe(
                            currentTimeSec,
                            state.centerX,
                            state.centerY,
                            state.zoom,
                            state.pitchDeg,
                            state.yawDeg,
                            state.perspectiveStrength,
                            type,
                            true
                        )
                    }
                )

                OutlinedButton(
                    onClick = onResetView,
                    border = BorderStroke(0.5.dp, SubtleDivider),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = if (is3DMode) "Reset 3D View" else "Reset View (0, 0, 1×)",
                        color = TextPrimary,
                        fontSize = 11.sp
                    )
                }
            }
        }

        PrecisionScrubDock(
            activeParam = scrubDockState.activeParam,
            onBeginEdit = onBeginSliderEdit,
            onCommitEdit = onCommitSliderEdit,
            onDismiss = { scrubDockState.clear() },
            scrubDockState = scrubDockState,
            hapticFeedbackEnabled = hapticFeedbackEnabled
        )
    }
}

@Composable
fun ParameterInspectorPanel(
    param: MathParameter,
    currentTimeSec: Float,
    onUpdateValue: (Float) -> Unit,
    onUpdateBounds: (Float, Float) -> Unit,
    onAddOrUpdateKeyframe: (EasingType?) -> Unit,
    onRemoveKeyframe: () -> Unit,
    onPrevKeyframe: () -> Unit,
    onNextKeyframe: () -> Unit,
    onDelete: () -> Unit,
    onBeginSliderEdit: () -> Unit,
    onCommitSliderEdit: () -> Unit = {},
    hapticFeedbackEnabled: Boolean = true,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val liveVal = ParameterEngine.evaluateParameter(param, currentTimeSec).toFloat()
    val activeKf = param.keyframes.firstOrNull { abs(it.timeSec - currentTimeSec) <= 0.06f }
    val activeEasing = normalizeMotionFeel(activeKf?.easingToNext ?: EasingType.SMOOTH)

    val scrubDockState = remember { ScrubDockState() }
    LaunchedEffect(param.id) { scrubDockState.clear() }
    val scrubCtx = InspectorScrubContext(
        dockState = scrubDockState,
        onBeginEdit = onBeginSliderEdit,
        onCommitEdit = onCommitSliderEdit,
        hapticFeedbackEnabled = hapticFeedbackEnabled
    )

    val paramSpan = (param.maxValue - param.minValue).coerceAtLeast(0.1f)
    val paramStep = when {
        paramSpan <= 2f -> 0.02f
        paramSpan <= 10f -> 0.1f
        paramSpan <= 50f -> 0.5f
        else -> 1f
    }

    val cs = MaterialTheme.colorScheme
    Column(
        modifier = modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp))
            .background(cs.studioSurface)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(46.dp)
                .background(cs.studioSurfaceLow)
                .padding(start = 12.dp, end = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(26.dp)
                    .clip(CircleShape)
                    .background(AccentGold.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Rounded.Tune, null, tint = AccentGold, modifier = Modifier.size(15.dp))
            }
            Text(
                text = "Slider: ${param.name}",
                color = cs.onSurface,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1f)
            )
            StudioIconButton(
                icon = Icons.Rounded.DeleteOutline,
                contentDescription = "Delete Slider",
                onClick = onDelete,
                tint = StudioTheme.AccentRed,
                size = 30.dp,
                iconSize = 16.dp
            )
            InspectorDonePill(onClick = onClose)
        }

        StudioHairlineDivider()

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 8.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            KeyframeToolbar(
                hasKeyframeAtPlayhead = activeKf != null,
                hasAnyKeyframes = param.keyframes.isNotEmpty(),
                onPrevKeyframe = onPrevKeyframe,
                onToggleKeyframe = {
                    if (activeKf != null) onRemoveKeyframe()
                    else onAddOrUpdateKeyframe(activeEasing)
                },
                onNextKeyframe = onNextKeyframe
            )

            StudioCard(
                modifier = Modifier.fillMaxWidth(),
                containerColor = StudioSurface,
                contentPadding = PaddingValues(8.dp)
            ) {
                InspectorParamRow(
                    id = "param.${param.id}",
                    label = "Value (${param.name})",
                    value = liveVal,
                    range = param.minValue..param.maxValue,
                    step = paramStep,
                    defaultValue = param.defaultValue,
                    format = ::formatDecimal,
                    scrubCtx = scrubCtx,
                    onValueChange = onUpdateValue
                )
            }

            CollapsibleSection(title = "Range & Motion Feel", initiallyExpanded = false) {
                Text("Range Presets", color = TextSecondary, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    QuickChip("-5..5") { onUpdateBounds(-5f, 5f) }
                    QuickChip("0..2π") { onUpdateBounds(0f, 6.283f) }
                    QuickChip("0..10") { onUpdateBounds(0f, 10f) }
                }

                Text("Motion Feel", color = TextSecondary, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                StudioChipGrid(
                    options = motionFeelOptions,
                    selected = activeEasing,
                    onSelect = { type -> onAddOrUpdateKeyframe(type) }
                )
            }
        }

        PrecisionScrubDock(
            activeParam = scrubDockState.activeParam,
            onBeginEdit = onBeginSliderEdit,
            onCommitEdit = onCommitSliderEdit,
            onDismiss = { scrubDockState.clear() },
            scrubDockState = scrubDockState,
            hapticFeedbackEnabled = hapticFeedbackEnabled
        )
    }
}

@Composable
fun AudioInspectorPanel(
    audioClip: AudioClip,
    onUpdateClip: (AudioClip, Boolean) -> Unit,
    onBeginSliderEdit: () -> Unit,
    onCommitSliderEdit: () -> Unit = {},
    hapticFeedbackEnabled: Boolean = true,
    onDuplicate: () -> Unit,
    onDelete: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
    onSplit: (() -> Unit)? = null,
    canSplit: Boolean = false
) {
    val audioTeal = StudioTheme.AccentTeal
    val scrubDockState = remember { ScrubDockState() }
    LaunchedEffect(audioClip.id) { scrubDockState.clear() }
    val scrubCtx = InspectorScrubContext(
        dockState = scrubDockState,
        onBeginEdit = onBeginSliderEdit,
        onCommitEdit = onCommitSliderEdit,
        hapticFeedbackEnabled = hapticFeedbackEnabled
    )
    val cs = MaterialTheme.colorScheme

    Column(
        modifier = modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp))
            .background(cs.studioSurface)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(46.dp)
                .background(cs.studioSurfaceLow)
                .padding(start = 12.dp, end = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(26.dp)
                    .clip(CircleShape)
                    .background(audioTeal.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Rounded.GraphicEq, null, tint = audioTeal, modifier = Modifier.size(15.dp))
            }
            Text(
                text = audioClip.name,
                color = cs.onSurface,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            if (onSplit != null) {
                StudioIconButton(
                    icon = Icons.Rounded.ContentCut,
                    contentDescription = "Split Audio",
                    enabled = canSplit,
                    onClick = onSplit,
                    size = 30.dp,
                    iconSize = 15.dp
                )
            }
            StudioIconButton(
                icon = Icons.Rounded.ContentCopy,
                contentDescription = "Duplicate Audio",
                onClick = onDuplicate,
                size = 30.dp,
                iconSize = 15.dp
            )
            StudioIconButton(
                icon = Icons.Rounded.DeleteOutline,
                contentDescription = "Delete Audio",
                onClick = onDelete,
                tint = StudioTheme.AccentRed,
                size = 30.dp,
                iconSize = 16.dp
            )
            InspectorDonePill(onClick = onClose)
        }

        StudioHairlineDivider()

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 8.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            StudioCard(
                modifier = Modifier.fillMaxWidth(),
                containerColor = StudioSurface,
                contentPadding = PaddingValues(8.dp)
            ) {
                InspectorParamRow(
                    id = "audio.vol",
                    label = "Volume",
                    value = audioClip.volume,
                    range = 0f..1.5f,
                    step = 0.05f,
                    defaultValue = 1f,
                    format = { "${(it * 100f).roundToInt()}%" },
                    scrubCtx = scrubCtx
                ) { nextVol ->
                    onUpdateClip(audioClip.copy(volume = nextVol), false)
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(0.5f to "50%", 1.0f to "100%", 1.25f to "125%", 1.5f to "150%").forEach { (vol, label) ->
                        QuickChip(
                            text = label,
                            selected = abs(audioClip.volume - vol) < 0.03f
                        ) {
                            onUpdateClip(audioClip.copy(volume = vol), true)
                        }
                    }
                }

                TogglePill(
                    label = "Mute Audio",
                    checked = audioClip.isMuted,
                    onCheckedChange = { muted ->
                        onUpdateClip(audioClip.copy(isMuted = muted), true)
                    }
                )
            }

            StudioCard(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "Timing & Trim",
                    color = TextSecondary,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Start Time", color = TextSecondary, fontSize = 11.sp)
                    Text("${formatDecimal(audioClip.startTimeSec)}s", color = TextPrimary, fontFamily = FontFamily.Monospace, fontSize = 11.sp)
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Trim Start", color = TextSecondary, fontSize = 11.sp)
                    Text("${formatDecimal(audioClip.trimStartSec)}s", color = TextPrimary, fontFamily = FontFamily.Monospace, fontSize = 11.sp)
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Active Length", color = TextSecondary, fontSize = 11.sp)
                    Text(
                        text = "${formatDecimal(audioClip.durationSec)}s / ${formatDecimal(audioClip.sourceDurationSec)}s",
                        color = TextPrimary,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 11.sp
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onDuplicate,
                    border = BorderStroke(0.5.dp, SubtleDivider),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Rounded.ContentCopy, null, tint = TextPrimary, modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Duplicate", color = TextPrimary, fontSize = 11.sp)
                }

                OutlinedButton(
                    onClick = onDelete,
                    border = BorderStroke(0.5.dp, StudioTheme.AccentRed.copy(alpha = 0.7f)),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Rounded.DeleteOutline, null, tint = StudioTheme.AccentRed, modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Delete", color = StudioTheme.AccentRed, fontSize = 11.sp)
                }
            }
        }

        PrecisionScrubDock(
            activeParam = scrubDockState.activeParam,
            onBeginEdit = onBeginSliderEdit,
            onCommitEdit = onCommitSliderEdit,
            onDismiss = { scrubDockState.clear() },
            scrubDockState = scrubDockState,
            hapticFeedbackEnabled = hapticFeedbackEnabled
        )
    }
}

// =============================================================================
// Reusable Compact Side-Panel Controls
// =============================================================================
@Composable
private fun InspectorDonePill(onClick: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = cs.primaryContainer,
        border = BorderStroke(0.5.dp, cs.primary.copy(alpha = 0.45f)),
        modifier = Modifier.height(30.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Check,
                contentDescription = "Done",
                tint = cs.onPrimaryContainer,
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = "Done",
                color = cs.onPrimaryContainer,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1
            )
        }
    }
}

@Composable
fun KeyframeToolbar(
    hasKeyframeAtPlayhead: Boolean,
    hasAnyKeyframes: Boolean,
    onPrevKeyframe: () -> Unit,
    onToggleKeyframe: () -> Unit,
    onNextKeyframe: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val keyframeTint = if (hasKeyframeAtPlayhead) AccentGold else cs.onSurface

    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            QuickChip("◀ ◆", onClick = onPrevKeyframe)

            Surface(
                onClick = onToggleKeyframe,
                shape = CircleShape,
                color = if (hasKeyframeAtPlayhead) AccentGold.copy(alpha = 0.18f) else cs.studioSurfaceLow,
                border = BorderStroke(0.5.dp, if (hasKeyframeAtPlayhead) AccentGold else cs.outlineVariant),
                modifier = Modifier.weight(1f)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = if (hasKeyframeAtPlayhead) "◆ Remove Keyframe" else "◆ Add Keyframe",
                        color = keyframeTint,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 6.dp)
                    )
                }
            }

            QuickChip("◆ ▶", onClick = onNextKeyframe)
        }

        if (!hasAnyKeyframes) {
            Text(
                text = "Tip: Tap ◆ at two different times to animate movement.",
                color = cs.onSurfaceVariant,
                fontSize = 10.sp
            )
        }
    }
}

@Composable
private fun CurveSelectorDropdown(
    graphClips: List<MathClip>,
    selectedClipId: String,
    onSelect: (String) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    val selectedName = graphClips.firstOrNull { it.id == selectedClipId }?.name ?: "Custom Curve"

    Box(modifier = Modifier.fillMaxWidth()) {
        OutlinedButton(
            onClick = { expanded = true },
            border = BorderStroke(0.5.dp, SubtleDivider),
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = "Curve: $selectedName",
                color = TextPrimary,
                fontSize = 11.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Icon(Icons.Rounded.ArrowDropDown, null, tint = TextSecondary)
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            graphClips.forEach { graphClip ->
                DropdownMenuItem(
                    text = { Text(graphClip.name) },
                    onClick = {
                        expanded = false
                        onSelect(graphClip.id)
                    }
                )
            }
            DropdownMenuItem(
                text = { Text("Custom Formula") },
                onClick = {
                    expanded = false
                    onSelect("")
                }
            )
        }
    }
}

@Composable
private fun FormulaPreviewBox(
    label: String,
    value: String,
    hintText: String = "Tap to edit...",
    isError: Boolean = false,
    onClick: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(label, color = TextSecondary, fontSize = 11.sp, fontWeight = FontWeight.Medium)
        Surface(
            onClick = onClick,
            shape = RoundedCornerShape(10.dp),
            color = CanvasBackdrop,
            border = BorderStroke(0.5.dp, if (isError) StudioTheme.AccentRed else SubtleDivider),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = value.ifBlank { hintText },
                    color = if (value.isBlank()) TextSecondary else TextPrimary,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 12.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(Modifier.width(6.dp))
                Icon(
                    imageVector = Icons.Rounded.Edit,
                    contentDescription = "Edit $label",
                    tint = AccentPrimary,
                    modifier = Modifier.size(14.dp)
                )
            }
        }
    }
}

@Composable
private fun InspectorParamRow(
    id: String,
    label: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    step: Float,
    defaultValue: Float,
    format: (Float) -> String,
    scrubCtx: InspectorScrubContext,
    onValueChange: (Float) -> Unit
) {
    StudioParameterRow(
        id = id,
        label = label,
        value = value,
        valueRange = range,
        step = step,
        defaultValue = defaultValue,
        format = format,
        onValueChange = onValueChange,
        scrubDockState = scrubCtx.dockState,
        onBeginEdit = scrubCtx.onBeginEdit,
        onCommitEdit = scrubCtx.onCommitEdit,
        hapticFeedbackEnabled = scrubCtx.hapticFeedbackEnabled
    )
}

@Composable
private fun ExpressionOrSliderField(
    id: String,
    label: String,
    expr: String,
    range: ClosedFloatingPointRange<Float>,
    step: Float,
    defaultValue: Float,
    integerSlider: Boolean = false,
    isValid: Boolean = true,
    scrubCtx: InspectorScrubContext,
    onOpenComposer: () -> Unit,
    onExprChange: (String, Boolean) -> Unit
) {
    val numericVal = expr.trim().toFloatOrNull()
    if (numericVal != null) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            StudioParameterRow(
                id = id,
                label = label,
                value = numericVal,
                valueRange = range,
                step = step,
                defaultValue = defaultValue,
                format = { v -> if (integerSlider) "${v.roundToInt()}" else formatDecimal(v) },
                onValueChange = { v ->
                    val formatted = if (integerSlider) "${v.roundToInt()}" else formatDecimal(v)
                    onExprChange(formatted, false)
                },
                scrubDockState = scrubCtx.dockState,
                onBeginEdit = scrubCtx.onBeginEdit,
                onCommitEdit = scrubCtx.onCommitEdit,
                hapticFeedbackEnabled = scrubCtx.hapticFeedbackEnabled
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                QuickChip("Edit Formula f(x)") { onOpenComposer() }
            }
        }
    } else {
        FormulaPreviewBox(
            label = label,
            value = expr,
            hintText = "Tap to edit formula",
            isError = !isValid,
            onClick = onOpenComposer
        )
    }
}

@Composable
private fun QuickChip(
    text: String,
    selected: Boolean = false,
    onClick: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = if (selected) cs.primaryContainer else cs.studioSurfaceHigh,
        border = BorderStroke(0.5.dp, if (selected) cs.primary else cs.outlineVariant)
    ) {
        Text(
            text = text,
            color = if (selected) cs.onPrimaryContainer else cs.onSurface,
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
        )
    }
}

@Composable
private fun <T> SegmentedPillRow(
    options: List<Pair<T, String>>,
    selected: T,
    onSelect: (T) -> Unit
) {
    StudioSegmentedToggle(
        options = options,
        selected = selected,
        onSelect = onSelect,
        height = 30.dp,
        modifier = Modifier.fillMaxWidth()
    )
}

@Composable
private fun TogglePill(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val cs = MaterialTheme.colorScheme
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, color = cs.onSurface, fontSize = 12.sp)
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = cs.onPrimary,
                checkedTrackColor = cs.primary,
                uncheckedThumbColor = cs.onSurfaceVariant,
                uncheckedTrackColor = cs.studioSurfaceHigh,
                uncheckedBorderColor = cs.outlineVariant
            )
        )
    }
}

@Composable
private fun PlainTextEditorDialog(
    title: String,
    initialText: String,
    parameters: List<MathParameter>,
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var fieldValue by remember(initialText) {
        mutableStateOf(
            TextFieldValue(
                text = initialText,
                selection = TextRange(initialText.length)
            )
        )
    }
    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(Unit) {
        kotlinx.coroutines.delay(60L)
        runCatching { focusRequester.requestFocus() }
    }
    val cs = MaterialTheme.colorScheme

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            dismissOnBackPress = true,
            dismissOnClickOutside = true
        )
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = cs.studioSurface,
            border = BorderStroke(0.5.dp, cs.outlineVariant),
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .widthIn(max = 440.dp)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = title,
                        color = cs.onSurface,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f)
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        TextButton(
                            onClick = onDismiss,
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Text("Cancel", color = cs.onSurfaceVariant, fontSize = 12.sp)
                        }
                        Button(
                            onClick = {
                                onConfirm(fieldValue.text)
                                onDismiss()
                            },
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = cs.primary,
                                contentColor = cs.onPrimary
                            ),
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp)
                        ) {
                            Text("Done", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        }
                    }
                }

                OutlinedTextField(
                    value = fieldValue,
                    onValueChange = { fieldValue = it },
                    placeholder = {
                        Text(
                            text = "Type title, label, or explanation...",
                            color = TextSecondary,
                            fontSize = 13.sp
                        )
                    },
                    textStyle = LocalTextStyle.current.copy(
                        fontSize = 14.sp,
                        color = TextPrimary
                    ),
                    maxLines = 4,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = AccentPrimary,
                        unfocusedBorderColor = SubtleDivider,
                        focusedContainerColor = CanvasBackdrop,
                        unfocusedContainerColor = CanvasBackdrop,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary,
                        cursorColor = AccentPrimary
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 84.dp)
                        .focusRequester(focusRequester)
                )

                if (parameters.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        Text(
                            text = "Insert Live Slider Value",
                            color = TextSecondary,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            parameters.forEach { param ->
                                val snippet = "{{${param.name}:1}}"
                                Surface(
                                    onClick = {
                                        val t = fieldValue.text
                                        val s = fieldValue.selection.min.coerceIn(0, t.length)
                                        val e = fieldValue.selection.max.coerceIn(s, t.length)
                                        val updated = t.replaceRange(s, e, snippet)
                                        fieldValue = TextFieldValue(
                                            text = updated,
                                            selection = TextRange(s + snippet.length)
                                        )
                                    },
                                    shape = RoundedCornerShape(999.dp),
                                    color = AccentGold.copy(alpha = 0.14f),
                                    border = BorderStroke(0.5.dp, AccentGold.copy(alpha = 0.7f))
                                ) {
                                    Text(
                                        text = "${param.name} (live)",
                                        color = AccentGold,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun defaultSliceColorInt(index: Int): Int =
    MathPalette.allSwatches[index % MathPalette.allSwatches.size]

private fun formatDecimal(value: Float): String =
    String.format(Locale.US, "%.2f", value)
