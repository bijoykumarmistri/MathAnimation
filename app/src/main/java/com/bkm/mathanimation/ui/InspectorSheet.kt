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
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.OpenWith
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalTextStyle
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
import androidx.compose.ui.graphics.toArgb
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
import com.bkm.mathanimation.engine.KeyframeEvaluator
import com.bkm.mathanimation.engine.LatexBitmapCache
import com.bkm.mathanimation.engine.ParameterEngine
import com.bkm.mathanimation.model.AnimationType
import com.bkm.mathanimation.model.AudioClip
import com.bkm.mathanimation.model.CameraKeyframe
import com.bkm.mathanimation.model.DerivativeMode
import com.bkm.mathanimation.model.EasingType
import com.bkm.mathanimation.model.EquationStage
import com.bkm.mathanimation.model.IntegralStyle
import com.bkm.mathanimation.model.MathClip
import com.bkm.mathanimation.model.MathObject
import com.bkm.mathanimation.model.MathParameter
import com.bkm.mathanimation.model.ShapeCutMode
import com.bkm.mathanimation.model.ShapeMorphStage
import com.bkm.mathanimation.model.ShapeType
import com.bkm.mathanimation.model.TextFontStyle
import com.bkm.mathanimation.model.TextMorphStage
import com.bkm.mathanimation.model.TextMorphStyle
import com.bkm.mathanimation.ui.components.StudioCard
import com.bkm.mathanimation.ui.components.StudioHairlineDivider
import com.bkm.mathanimation.ui.components.StudioIconButton
import com.bkm.mathanimation.ui.components.StudioSegmentedToggle
import com.bkm.mathanimation.ui.components.StudioSlider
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
    onDuplicate: () -> Unit,
    onDelete: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    var activeTab by remember { mutableStateOf(InspectorTab.CONTENT) }
    val expressionValidator = remember { ExpressionCache() }
    val latexPreviewCache = remember { LatexBitmapCache(maxSizeKb = 4 * 1024) }
    DisposableEffect(latexPreviewCache) {
        onDispose { latexPreviewCache.clear() }
    }

    val graphClips = remember(allClips) {
        allClips.filter { it.mathObject is MathObject.FunctionGraph }
    }
    var composerRequest by remember { mutableStateOf<MathComposerRequest?>(null) }
    var textEditorRequest by remember { mutableStateOf<PlainTextEditorRequest?>(null) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(PanelSurface)
    ) {
        // Sticky Header: Tinted Icon Dot + Friendly Name + Duplicate + Delete + Close
        val clipColor = Color(clip.color)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(44.dp)
                .background(StudioSurface)
                .padding(start = 10.dp, end = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(22.dp)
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
                    color = AccentPrimary,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1
                )
                Text(
                    text = clip.name,
                    color = TextPrimary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            StudioIconButton(
                icon = Icons.Rounded.ContentCopy,
                contentDescription = "Duplicate Item",
                onClick = onDuplicate,
                size = 28.dp,
                iconSize = 14.dp
            )
            StudioIconButton(
                icon = Icons.Rounded.DeleteOutline,
                contentDescription = "Delete Item",
                onClick = onDelete,
                tint = StudioTheme.AccentRed,
                size = 28.dp,
                iconSize = 15.dp
            )
            StudioIconButton(
                icon = Icons.Rounded.Close,
                contentDescription = "Done Editing",
                onClick = onClose,
                tint = TextSecondary,
                size = 28.dp,
                iconSize = 15.dp
            )
        }

        // Single-Row Animated Pill Segmented Tabs: Edit | Move | Motion | Style
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(StudioSurface)
                .padding(horizontal = 8.dp, vertical = 6.dp)
        ) {
            StudioSegmentedToggle(
                options = InspectorTab.entries.map { it to it.label },
                selected = activeTab,
                onSelect = { activeTab = it },
                icons = { it.icon },
                height = 30.dp,
                modifier = Modifier.fillMaxWidth()
            )
        }

        StudioHairlineDivider()

        // Vertical Scrollable Content Body
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 10.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            when (activeTab) {
                InspectorTab.CONTENT -> EditTab(
                    clip = clip,
                    currentTimeSec = currentTimeSec,
                    is3DMode = is3DMode,
                    graphClips = graphClips,
                    parameters = parameters,
                    expressionValidator = expressionValidator,
                    latexPreviewCache = latexPreviewCache,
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
                    onOpenComposer = { composerRequest = it },
                    onOpenTextEditor = { textEditorRequest = it },
                    onBeginSliderEdit = onBeginSliderEdit
                )
                InspectorTab.TRANSFORM -> MoveTab(
                    clip = clip,
                    currentTimeSec = currentTimeSec,
                    is3DMode = is3DMode,
                    onUpdateClip = onUpdateClip,
                    onUpdateTransform = onUpdateTransform,
                    onAddOrUpdateKeyframe = onAddOrUpdateKeyframe,
                    onRemoveKeyframe = onRemoveKeyframe,
                    onPrevKeyframe = onPrevKeyframe,
                    onNextKeyframe = onNextKeyframe,
                    onBeginSliderEdit = onBeginSliderEdit
                )
                InspectorTab.ANIMATE -> MotionTab(
                    clip = clip,
                    onUpdateClip = onUpdateClip,
                    onBeginSliderEdit = onBeginSliderEdit
                )
                InspectorTab.STYLE -> StyleTab(
                    clip = clip,
                    onUpdateClip = onUpdateClip,
                    onBeginSliderEdit = onBeginSliderEdit
                )
            }
        }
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

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = CardSurface,
        border = BorderStroke(0.5.dp, SubtleDivider),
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
                    color = TextPrimary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        color = AccentPrimary,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.padding(end = 6.dp)
                    )
                }
                Icon(
                    imageVector = Icons.Rounded.ExpandMore,
                    contentDescription = if (expanded) "Collapse" else "Expand",
                    tint = TextSecondary,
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
    graphClips: List<MathClip>,
    parameters: List<MathParameter>,
    expressionValidator: ExpressionCache,
    latexPreviewCache: LatexBitmapCache,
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
    onOpenComposer: (MathComposerRequest) -> Unit,
    onOpenTextEditor: (PlainTextEditorRequest) -> Unit,
    onBeginSliderEdit: () -> Unit
) {
    when (val obj = clip.mathObject) {
        is MathObject.LatexEquation -> EquationEditSection(
            clip = clip,
            obj = obj,
            currentTimeSec = currentTimeSec,
            is3DMode = is3DMode,
            parameters = parameters,
            latexPreviewCache = latexPreviewCache,
            onUpdateClip = onUpdateClip,
            onAddEquationStage = onAddEquationStage,
            onUpdateEquationStage = onUpdateEquationStage,
            onRemoveEquationStage = onRemoveEquationStage,
            onOpenComposer = onOpenComposer,
            onBeginSliderEdit = onBeginSliderEdit
        )
        is MathObject.PlainText -> PlainTextEditSection(
            clip = clip,
            obj = obj,
            currentTimeSec = currentTimeSec,
            is3DMode = is3DMode,
            parameters = parameters,
            onUpdateClip = onUpdateClip,
            onAddTextMorphStage = onAddTextMorphStage,
            onUpdateTextMorphStage = onUpdateTextMorphStage,
            onRemoveTextMorphStage = onRemoveTextMorphStage,
            onOpenTextEditor = onOpenTextEditor,
            onBeginSliderEdit = onBeginSliderEdit
        )
        is MathObject.FunctionGraph -> CurveEditSection(
            clip = clip,
            obj = obj,
            parameters = parameters,
            expressionValidator = expressionValidator,
            onUpdateClip = onUpdateClip,
            onOpenComposer = onOpenComposer,
            onBeginSliderEdit = onBeginSliderEdit
        )
        is MathObject.Surface3D -> Surface3DEditSection(
            clip = clip,
            obj = obj,
            parameters = parameters,
            expressionValidator = expressionValidator,
            onUpdateClip = onUpdateClip,
            onOpenComposer = onOpenComposer,
            onBeginSliderEdit = onBeginSliderEdit
        )
        is MathObject.CoordinateGrid -> GraphPaperEditSection(
            clip = clip,
            obj = obj,
            onUpdateClip = onUpdateClip,
            onBeginSliderEdit = onBeginSliderEdit
        )
        is MathObject.MathVector -> VectorEditSection(
            clip = clip,
            obj = obj,
            is3DMode = is3DMode,
            parameters = parameters,
            expressionValidator = expressionValidator,
            onUpdateClip = onUpdateClip,
            onOpenComposer = onOpenComposer,
            onBeginSliderEdit = onBeginSliderEdit
        )
        is MathObject.GeometricShape -> ShapeEditSection(
            clip = clip,
            obj = obj,
            currentTimeSec = currentTimeSec,
            parameters = parameters,
            expressionValidator = expressionValidator,
            onUpdateClip = onUpdateClip,
            onAddShapeMorphStage = onAddShapeMorphStage,
            onUpdateShapeMorphStage = onUpdateShapeMorphStage,
            onRemoveShapeMorphStage = onRemoveShapeMorphStage,
            onOpenComposer = onOpenComposer,
            onBeginSliderEdit = onBeginSliderEdit
        )
        is MathObject.TangentSecantLine -> TangentEditSection(
            clip = clip,
            obj = obj,
            graphClips = graphClips,
            parameters = parameters,
            expressionValidator = expressionValidator,
            onUpdateClip = onUpdateClip,
            onOpenComposer = onOpenComposer,
            onBeginSliderEdit = onBeginSliderEdit
        )
        is MathObject.RiemannIntegral -> AreaEditSection(
            clip = clip,
            obj = obj,
            graphClips = graphClips,
            parameters = parameters,
            expressionValidator = expressionValidator,
            onUpdateClip = onUpdateClip,
            onOpenComposer = onOpenComposer,
            onBeginSliderEdit = onBeginSliderEdit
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
    onUpdateClip: (MathClip, Boolean) -> Unit,
    onAddEquationStage: (String, Float) -> Unit,
    onUpdateEquationStage: (Int, EquationStage, Boolean) -> Unit,
    onRemoveEquationStage: (Int) -> Unit,
    onOpenComposer: (MathComposerRequest) -> Unit,
    onBeginSliderEdit: () -> Unit
) {
    val paramValues = remember(parameters, currentTimeSec) {
        ParameterEngine.evaluateParameters(parameters, currentTimeSec)
    }
    val resolvedLatex = remember(obj.latex, paramValues) {
        ParameterEngine.substituteLatexParameters(obj.latex, paramValues)
    }
    val previewBitmap = remember(resolvedLatex) {
        if (resolvedLatex.isNotBlank()) {
            latexPreviewCache.getOrRender(resolvedLatex, 48f, TextPrimary.toArgb()).asImageBitmap()
        } else null
    }

    // Primary Controls grouped in StudioCard
    StudioCard(modifier = Modifier.fillMaxWidth()) {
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
                        .heightIn(min = 52.dp, max = 76.dp),
                    contentAlignment = Alignment.Center
                ) {
                    if (previewBitmap != null) {
                        Image(
                            bitmap = previewBitmap,
                            contentDescription = "Equation preview",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.fillMaxWidth()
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

        LabeledSlider(
            label = "Text Size",
            value = obj.fontSizePx,
            range = 28f..140f,
            valueText = "${obj.fontSizePx.roundToInt()} px",
            onStart = onBeginSliderEdit,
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
    onUpdateClip: (MathClip, Boolean) -> Unit,
    onOpenComposer: (MathComposerRequest) -> Unit,
    onBeginSliderEdit: () -> Unit
) {
    val paramNames = remember(parameters) { parameters.map { it.name }.toSet() }
    val isValid = remember(obj.expression, paramNames) {
        expressionValidator.isValid(obj.expression, paramNames)
    }

    StudioCard(modifier = Modifier.fillMaxWidth()) {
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

        LabeledSlider(
            label = "Start x (Left)",
            value = obj.xMin,
            range = -12f..-0.5f,
            valueText = formatDecimal(obj.xMin),
            onStart = onBeginSliderEdit,
            onValueChange = { v ->
                val clamped = v.coerceAtMost(obj.xMax - 0.5f)
                onUpdateClip(clip.copy(mathObject = obj.copy(xMin = clamped)), false)
            }
        )
        LabeledSlider(
            label = "End x (Right)",
            value = obj.xMax,
            range = 0.5f..12f,
            valueText = formatDecimal(obj.xMax),
            onStart = onBeginSliderEdit,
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
    onUpdateClip: (MathClip, Boolean) -> Unit,
    onOpenComposer: (MathComposerRequest) -> Unit,
    onBeginSliderEdit: () -> Unit
) {
    val paramNames = remember(parameters) { parameters.map { it.name }.toSet() }
    val isValid = remember(obj.expression, paramNames) {
        expressionValidator.isValid(obj.expression, paramNames)
    }

    StudioCard(modifier = Modifier.fillMaxWidth()) {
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
        LabeledSlider("X Min", obj.xMin, -8f..-0.5f, formatDecimal(obj.xMin), onBeginSliderEdit) {
            onUpdateClip(clip.copy(mathObject = obj.copy(xMin = it.coerceAtMost(obj.xMax - 0.5f))), false)
        }
        LabeledSlider("X Max", obj.xMax, 0.5f..8f, formatDecimal(obj.xMax), onBeginSliderEdit) {
            onUpdateClip(clip.copy(mathObject = obj.copy(xMax = it.coerceAtLeast(obj.xMin + 0.5f))), false)
        }
        LabeledSlider("Y Min", obj.yMin, -8f..-0.5f, formatDecimal(obj.yMin), onBeginSliderEdit) {
            onUpdateClip(clip.copy(mathObject = obj.copy(yMin = it.coerceAtMost(obj.yMax - 0.5f))), false)
        }
        LabeledSlider("Y Max", obj.yMax, 0.5f..8f, formatDecimal(obj.yMax), onBeginSliderEdit) {
            onUpdateClip(clip.copy(mathObject = obj.copy(yMax = it.coerceAtLeast(obj.yMin + 0.5f))), false)
        }
        LabeledSlider(
            label = "Grid Detail",
            value = obj.gridResolution.toFloat(),
            range = 10f..42f,
            valueText = "${obj.gridResolution}×${obj.gridResolution}",
            onStart = onBeginSliderEdit
        ) {
            onUpdateClip(clip.copy(mathObject = obj.copy(gridResolution = it.roundToInt())), false)
        }
        LabeledSlider(
            label = "Fill Opacity",
            value = obj.fillAlpha,
            range = 0.1f..1f,
            valueText = "${(obj.fillAlpha * 100).roundToInt()}%",
            onStart = onBeginSliderEdit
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
    onUpdateClip: (MathClip, Boolean) -> Unit,
    onBeginSliderEdit: () -> Unit
) {
    StudioCard(modifier = Modifier.fillMaxWidth()) {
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

            LabeledSlider("i-hat X (a)", obj.iHatX, -3f..3f, formatDecimal(obj.iHatX), onBeginSliderEdit) {
                onUpdateClip(clip.copy(mathObject = obj.copy(iHatX = it)), false)
            }
            LabeledSlider("i-hat Y (c)", obj.iHatY, -3f..3f, formatDecimal(obj.iHatY), onBeginSliderEdit) {
                onUpdateClip(clip.copy(mathObject = obj.copy(iHatY = it)), false)
            }
            LabeledSlider("j-hat X (b)", obj.jHatX, -3f..3f, formatDecimal(obj.jHatX), onBeginSliderEdit) {
                onUpdateClip(clip.copy(mathObject = obj.copy(jHatX = it)), false)
            }
            LabeledSlider("j-hat Y (d)", obj.jHatY, -3f..3f, formatDecimal(obj.jHatY), onBeginSliderEdit) {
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
    onUpdateClip: (MathClip, Boolean) -> Unit,
    onOpenComposer: (MathComposerRequest) -> Unit,
    onBeginSliderEdit: () -> Unit
) {
    val paramNames = remember(parameters) { parameters.map { it.name }.toSet() }

    // Primary Controls: Start/End X, Y (+ Z in 3D mode)
    StudioCard(modifier = Modifier.fillMaxWidth()) {
        LabeledSlider("Start X", obj.startX, -6f..6f, formatDecimal(obj.startX), onBeginSliderEdit) {
            onUpdateClip(clip.copy(mathObject = obj.copy(startX = it)), false)
        }
        LabeledSlider("Start Y", obj.startY, -4f..4f, formatDecimal(obj.startY), onBeginSliderEdit) {
            onUpdateClip(clip.copy(mathObject = obj.copy(startY = it)), false)
        }
        if (is3DMode) {
            LabeledSlider("Start Z", obj.startZ, -4f..4f, formatDecimal(obj.startZ), onBeginSliderEdit) {
                onUpdateClip(clip.copy(mathObject = obj.copy(startZ = it)), false)
            }
        }
        LabeledSlider("Tip X", obj.endX, -6f..6f, formatDecimal(obj.endX), onBeginSliderEdit) {
            onUpdateClip(clip.copy(mathObject = obj.copy(endX = it)), false)
        }
        LabeledSlider("Tip Y", obj.endY, -4f..4f, formatDecimal(obj.endY), onBeginSliderEdit) {
            onUpdateClip(clip.copy(mathObject = obj.copy(endY = it)), false)
        }
        if (is3DMode) {
            LabeledSlider("Tip Z", obj.endZ, -4f..4f, formatDecimal(obj.endZ), onBeginSliderEdit) {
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
    onUpdateClip: (MathClip, Boolean) -> Unit,
    onAddTextMorphStage: (String, Float) -> Unit,
    onUpdateTextMorphStage: (Int, TextMorphStage, Boolean) -> Unit,
    onRemoveTextMorphStage: (Int) -> Unit,
    onOpenTextEditor: (PlainTextEditorRequest) -> Unit,
    onBeginSliderEdit: () -> Unit
) {
    val paramValues = remember(parameters, currentTimeSec) {
        ParameterEngine.evaluateParameters(parameters, currentTimeSec)
    }
    val resolvedText = remember(obj.text, paramValues) {
        ParameterEngine.substituteLatexParameters(obj.text, paramValues)
    }

    StudioCard(modifier = Modifier.fillMaxWidth()) {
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

        LabeledSlider(
            label = "Font Size",
            value = obj.fontSizeSp,
            range = 20f..120f,
            valueText = "${obj.fontSizeSp.roundToInt()} sp",
            onStart = onBeginSliderEdit,
            onValueChange = { sz ->
                onUpdateClip(clip.copy(mathObject = obj.copy(fontSizeSp = sz)), false)
            }
        )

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
        SegmentedPillRow(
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

                    LabeledSlider(
                        label = "At Time",
                        value = stage.timeOffsetSec,
                        range = 0f..clip.durationSec.coerceAtLeast(0.5f),
                        valueText = "${formatDecimal(stage.timeOffsetSec)}s",
                        onStart = onBeginSliderEdit,
                        onValueChange = { t ->
                            onUpdateTextMorphStage(idx, stage.copy(timeOffsetSec = t), false)
                        }
                    )
                    LabeledSlider(
                        label = "Morph Duration",
                        value = stage.morphDurationSec,
                        range = 0.2f..3f,
                        valueText = "${formatDecimal(stage.morphDurationSec)}s",
                        onStart = onBeginSliderEdit,
                        onValueChange = { d ->
                            onUpdateTextMorphStage(idx, stage.copy(morphDurationSec = d), false)
                        }
                    )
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
    onUpdateClip: (MathClip, Boolean) -> Unit,
    onAddShapeMorphStage: (Float) -> Unit,
    onUpdateShapeMorphStage: (Int, ShapeMorphStage, Boolean) -> Unit,
    onRemoveShapeMorphStage: (Int) -> Unit,
    onOpenComposer: (MathComposerRequest) -> Unit,
    onBeginSliderEdit: () -> Unit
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

    StudioCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            shapeOptions.forEach { (type, label) ->
                QuickChip(label, selected = obj.shapeType == type) {
                    onUpdateClip(clip.copy(mathObject = obj.copy(shapeType = type)), true)
                }
            }
        }

        if (obj.shapeType == ShapeType.RECTANGLE) {
            LabeledSlider("Width", obj.width, 0.3f..8f, formatDecimal(obj.width), onBeginSliderEdit) {
                onUpdateClip(clip.copy(mathObject = obj.copy(width = it)), false)
            }
            LabeledSlider("Height", obj.height, 0.3f..6f, formatDecimal(obj.height), onBeginSliderEdit) {
                onUpdateClip(clip.copy(mathObject = obj.copy(height = it)), false)
            }
        } else {
            LabeledSlider(
                label = if (obj.shapeType == ShapeType.LINE || obj.shapeType == ShapeType.ARROW) "Length" else "Radius",
                value = obj.radius,
                range = 0.3f..6f,
                valueText = formatDecimal(obj.radius),
                onStart = onBeginSliderEdit,
                onValueChange = { r ->
                    onUpdateClip(clip.copy(mathObject = obj.copy(radius = r)), false)
                }
            )
        }

        if (obj.shapeType == ShapeType.POLYGON || obj.shapeType == ShapeType.STAR) {
            if (obj.sidesExpr.isBlank()) {
                LabeledSlider(
                    label = "Sides",
                    value = obj.sides.toFloat(),
                    range = 3f..48f,
                    valueText = obj.sides.toString(),
                    onStart = onBeginSliderEdit,
                    onValueChange = { s ->
                        onUpdateClip(clip.copy(mathObject = obj.copy(sides = s.roundToInt().coerceIn(3, 64))), false)
                    }
                )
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
                    label = "Sides Formula",
                    expr = obj.sidesExpr,
                    range = 3f..48f,
                    integerSlider = true,
                    isValid = expressionValidator.isValid(obj.sidesExpr, paramNames),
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
                    onBeginSliderEdit = onBeginSliderEdit,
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

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        morphShapeChoices.forEach { (type, label) ->
                            QuickChip(label, selected = stage.shapeType == type) {
                                onUpdateShapeMorphStage(idx, stage.copy(shapeType = type), true)
                            }
                        }
                    }

                    LabeledSlider(
                        label = "At Time",
                        value = stage.timeOffsetSec,
                        range = 0f..clip.durationSec.coerceAtLeast(0.5f),
                        valueText = "${formatDecimal(stage.timeOffsetSec)}s",
                        onStart = onBeginSliderEdit,
                        onValueChange = { t ->
                            onUpdateShapeMorphStage(idx, stage.copy(timeOffsetSec = t), false)
                        }
                    )
                    LabeledSlider(
                        label = "Morph Duration",
                        value = stage.morphDurationSec,
                        range = 0.2f..3f,
                        valueText = "${formatDecimal(stage.morphDurationSec)}s",
                        onStart = onBeginSliderEdit,
                        onValueChange = { d ->
                            onUpdateShapeMorphStage(idx, stage.copy(morphDurationSec = d), false)
                        }
                    )

                    if (stage.shapeType == ShapeType.RECTANGLE) {
                        LabeledSlider(
                            label = "Width",
                            value = stage.paramA * 2f,
                            range = 0.3f..8f,
                            valueText = formatDecimal(stage.paramA * 2f),
                            onStart = onBeginSliderEdit,
                            onValueChange = { w ->
                                onUpdateShapeMorphStage(idx, stage.copy(paramA = w * 0.5f), false)
                            }
                        )
                        LabeledSlider(
                            label = "Height",
                            value = stage.paramB * 2f,
                            range = 0.3f..6f,
                            valueText = formatDecimal(stage.paramB * 2f),
                            onStart = onBeginSliderEdit,
                            onValueChange = { h ->
                                onUpdateShapeMorphStage(idx, stage.copy(paramB = h * 0.5f), false)
                            }
                        )
                    } else {
                        LabeledSlider(
                            label = "Radius",
                            value = stage.paramA,
                            range = 0.3f..6f,
                            valueText = formatDecimal(stage.paramA),
                            onStart = onBeginSliderEdit,
                            onValueChange = { r ->
                                onUpdateShapeMorphStage(idx, stage.copy(paramA = r, paramB = r), false)
                            }
                        )
                    }

                    if (stage.shapeType == ShapeType.POLYGON || stage.shapeType == ShapeType.STAR) {
                        LabeledSlider(
                            label = "Sides",
                            value = stage.sides.toFloat(),
                            range = 3f..48f,
                            valueText = stage.sides.toString(),
                            onStart = onBeginSliderEdit,
                            onValueChange = { s ->
                                onUpdateShapeMorphStage(idx, stage.copy(sides = s.roundToInt().coerceIn(3, 64)), false)
                            }
                        )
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
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            cutModes.forEach { (mode, label) ->
                QuickChip(label, selected = obj.cutMode == mode) {
                    val nextFill = if (mode != ShapeCutMode.NONE && obj.fillAlpha < 0.25f) 0.55f else obj.fillAlpha
                    onUpdateClip(clip.copy(mathObject = obj.copy(cutMode = mode, fillAlpha = nextFill)), true)
                }
            }
        }

        if (obj.cutMode != ShapeCutMode.NONE) {
            val pieceCount = if (obj.cutMode == ShapeCutMode.ANGLE_SPLIT) 2 else obj.cutCount.coerceIn(2, 12)
            if (obj.cutMode != ShapeCutMode.ANGLE_SPLIT) {
                LabeledSlider(
                    label = "Pieces",
                    value = pieceCount.toFloat(),
                    range = 2f..12f,
                    valueText = pieceCount.toString(),
                    onStart = onBeginSliderEdit,
                    onValueChange = { c ->
                        onUpdateClip(clip.copy(mathObject = obj.copy(cutCount = c.roundToInt().coerceIn(2, 12))), false)
                    }
                )
            }

            LabeledSlider(
                label = "Cut Angle",
                value = obj.cutAngleDeg,
                range = 0f..360f,
                valueText = "${obj.cutAngleDeg.roundToInt()}°",
                onStart = onBeginSliderEdit,
                onValueChange = { deg ->
                    onUpdateClip(clip.copy(mathObject = obj.copy(cutAngleDeg = deg)), false)
                }
            )

            LabeledSlider(
                label = "Piece Gap",
                value = obj.sliceGap,
                range = 0f..0.4f,
                valueText = formatDecimal(obj.sliceGap),
                onStart = onBeginSliderEdit,
                onValueChange = { gap ->
                    onUpdateClip(clip.copy(mathObject = obj.copy(sliceGap = gap)), false)
                }
            )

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
        LabeledSlider(
            label = "Fill Opacity",
            value = obj.fillAlpha,
            range = 0f..1f,
            valueText = "${(obj.fillAlpha * 100).roundToInt()}%",
            onStart = onBeginSliderEdit,
            onValueChange = { alpha ->
                onUpdateClip(clip.copy(mathObject = obj.copy(fillAlpha = alpha)), false)
            }
        )
    }
}

@Composable
private fun TangentEditSection(
    clip: MathClip,
    obj: MathObject.TangentSecantLine,
    graphClips: List<MathClip>,
    parameters: List<MathParameter>,
    expressionValidator: ExpressionCache,
    onUpdateClip: (MathClip, Boolean) -> Unit,
    onOpenComposer: (MathComposerRequest) -> Unit,
    onBeginSliderEdit: () -> Unit
) {
    val paramNames = remember(parameters) { parameters.map { it.name }.toSet() }

    StudioCard(modifier = Modifier.fillMaxWidth()) {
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
            label = "Point x",
            expr = obj.xExpr,
            range = -6f..6f,
            isValid = expressionValidator.isValid(obj.xExpr, paramNames),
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
            onBeginSliderEdit = onBeginSliderEdit,
            onExprChange = { newExpr, undo ->
                onUpdateClip(clip.copy(mathObject = obj.copy(xExpr = newExpr)), undo)
            }
        )

        if (obj.mode == DerivativeMode.SECANT) {
            ExpressionOrSliderField(
                label = "Step dx",
                expr = obj.dxExpr,
                range = 0.05f..3f,
                isValid = expressionValidator.isValid(obj.dxExpr, paramNames),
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
                onBeginSliderEdit = onBeginSliderEdit,
                onExprChange = { newExpr, undo ->
                    onUpdateClip(clip.copy(mathObject = obj.copy(dxExpr = newExpr)), undo)
                }
            )
        }
    }

    // Collapsed Accordion: Display Options
    CollapsibleSection(title = "Display Options", initiallyExpanded = false) {
        LabeledSlider("Line Length", obj.lineLength, 1f..10f, formatDecimal(obj.lineLength), onBeginSliderEdit) {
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
    onUpdateClip: (MathClip, Boolean) -> Unit,
    onOpenComposer: (MathComposerRequest) -> Unit,
    onBeginSliderEdit: () -> Unit
) {
    val paramNames = remember(parameters) { parameters.map { it.name }.toSet() }

    StudioCard(modifier = Modifier.fillMaxWidth()) {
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
            label = "Start (a)",
            expr = obj.xStartExpr,
            range = -8f..8f,
            isValid = expressionValidator.isValid(obj.xStartExpr, paramNames),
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
            onBeginSliderEdit = onBeginSliderEdit,
            onExprChange = { e, undo -> onUpdateClip(clip.copy(mathObject = obj.copy(xStartExpr = e)), undo) }
        )

        ExpressionOrSliderField(
            label = "End (b)",
            expr = obj.xEndExpr,
            range = -8f..8f,
            isValid = expressionValidator.isValid(obj.xEndExpr, paramNames),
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
            onBeginSliderEdit = onBeginSliderEdit,
            onExprChange = { e, undo -> onUpdateClip(clip.copy(mathObject = obj.copy(xEndExpr = e)), undo) }
        )

        if (obj.style != IntegralStyle.SMOOTH_AREA) {
            ExpressionOrSliderField(
                label = "Bars (N)",
                expr = obj.subdivisionsExpr,
                range = 1f..100f,
                integerSlider = true,
                isValid = expressionValidator.isValid(obj.subdivisionsExpr, paramNames),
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
                onBeginSliderEdit = onBeginSliderEdit,
                onExprChange = { e, undo -> onUpdateClip(clip.copy(mathObject = obj.copy(subdivisionsExpr = e)), undo) }
            )
        }
    }

    // Collapsed Accordion: Appearance Options
    CollapsibleSection(title = "Appearance Options", initiallyExpanded = false) {
        LabeledSlider("Fill Opacity", obj.fillAlpha, 0.05f..1f, "${(obj.fillAlpha * 100).roundToInt()}%", onBeginSliderEdit) {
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

// =============================================================================
// 2. MOVE TAB (Keyframe-aware + Helper Caption)
// =============================================================================
@Composable
private fun MoveTab(
    clip: MathClip,
    currentTimeSec: Float,
    is3DMode: Boolean,
    onUpdateClip: (MathClip, Boolean) -> Unit,
    onUpdateTransform: (x: Float, y: Float, scale: Float, rotationDeg: Float, recordUndo: Boolean) -> Unit,
    onAddOrUpdateKeyframe: (EasingType?) -> Unit,
    onRemoveKeyframe: () -> Unit,
    onPrevKeyframe: () -> Unit,
    onNextKeyframe: () -> Unit,
    onBeginSliderEdit: () -> Unit
) {
    val localTime = (currentTimeSec - clip.startTimeSec).coerceIn(0f, clip.durationSec)
    val evaluated = KeyframeEvaluator.evaluateClipTransform(clip, localTime)
    val activeKf = clip.keyframes.firstOrNull { abs(it.timeOffsetSec - localTime) <= 0.06f }
    val activeEasing = normalizeMotionFeel(activeKf?.easingToNext ?: EasingType.SMOOTH)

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

    StudioCard(modifier = Modifier.fillMaxWidth()) {
        LabeledSlider("Position X", evaluated.x, -7f..7f, formatDecimal(evaluated.x), onBeginSliderEdit) {
            onUpdateTransform(it, evaluated.y, evaluated.scale, evaluated.rotationDeg, false)
        }
        LabeledSlider("Position Y", evaluated.y, -4f..4f, formatDecimal(evaluated.y), onBeginSliderEdit) {
            onUpdateTransform(evaluated.x, it, evaluated.scale, evaluated.rotationDeg, false)
        }
        if (is3DMode) {
            LabeledSlider("Elevation Z", clip.z, -5f..5f, formatDecimal(clip.z), onBeginSliderEdit) {
                onUpdateClip(clip.copy(z = it), false)
            }
        }
        LabeledSlider("Size", evaluated.scale, 0.15f..6.0f, "${formatDecimal(evaluated.scale)}×", onBeginSliderEdit) {
            onUpdateTransform(evaluated.x, evaluated.y, it, evaluated.rotationDeg, false)
        }
        LabeledSlider(
            label = "Rotate",
            value = evaluated.rotationDeg,
            range = -180f..180f,
            valueText = "${evaluated.rotationDeg.roundToInt()}°",
            onStart = onBeginSliderEdit,
            onValueChange = { deg ->
                onUpdateTransform(evaluated.x, evaluated.y, evaluated.scale, deg, false)
            }
        )
    }

    CollapsibleSection(title = "Advanced Options", initiallyExpanded = false) {
        Text("Motion Feel Between Keyframes", color = TextSecondary, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            motionFeelOptions.forEach { (type, label) ->
                QuickChip(label, selected = activeEasing == type) {
                    onAddOrUpdateKeyframe(type)
                }
            }
        }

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
    onUpdateClip: (MathClip, Boolean) -> Unit,
    onBeginSliderEdit: () -> Unit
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

    StudioCard(modifier = Modifier.fillMaxWidth()) {
        Text("Appear Effect", color = TextSecondary, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
        SegmentedPillRow(
            options = entryOptions,
            selected = clip.entryAnim,
            onSelect = { onUpdateClip(clip.copy(entryAnim = it), true) }
        )

        LabeledSlider(
            label = "Appear Duration",
            value = clip.entryDurationSec,
            range = 0f..3f,
            valueText = "${formatDecimal(clip.entryDurationSec)}s",
            onStart = onBeginSliderEdit,
            onValueChange = { dur ->
                onUpdateClip(clip.copy(entryDurationSec = dur.coerceAtMost(clip.durationSec)), false)
            }
        )

        Text("Motion Feel", color = TextSecondary, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            motionFeelOptions.forEach { (easing, label) ->
                QuickChip(
                    text = label,
                    selected = currentFeel == easing,
                    onClick = { onUpdateClip(clip.copy(easing = easing), true) }
                )
            }
        }
    }

    // Collapsed Accordion: Exit Animation
    CollapsibleSection(
        title = "Exit Animation",
        subtitle = friendlyAnimLabel(clip.exitAnim),
        initiallyExpanded = false
    ) {
        SegmentedPillRow(
            options = exitOptions,
            selected = clip.exitAnim,
            onSelect = { onUpdateClip(clip.copy(exitAnim = it), true) }
        )
        LabeledSlider(
            label = "Exit Duration",
            value = clip.exitDurationSec,
            range = 0f..2f,
            valueText = "${formatDecimal(clip.exitDurationSec)}s",
            onStart = onBeginSliderEdit,
            onValueChange = { dur ->
                onUpdateClip(clip.copy(exitDurationSec = dur.coerceAtMost(clip.durationSec)), false)
            }
        )
    }
}

// =============================================================================
// 4. STYLE TAB
// =============================================================================
@Composable
private fun StyleTab(
    clip: MathClip,
    onUpdateClip: (MathClip, Boolean) -> Unit,
    onBeginSliderEdit: () -> Unit
) {
    val currentStroke = when (val obj = clip.mathObject) {
        is MathObject.FunctionGraph -> obj.strokeWidthPx
        is MathObject.MathVector -> obj.strokeWidthPx
        is MathObject.GeometricShape -> obj.strokeWidthPx
        else -> clip.strokeWidthPx
    }

    StudioCard(modifier = Modifier.fillMaxWidth()) {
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

        LabeledSlider(
            label = "Line Thickness",
            value = currentStroke,
            range = 1.5f..14f,
            valueText = "${formatDecimal(currentStroke)} px",
            onStart = onBeginSliderEdit,
            onValueChange = { width ->
                val updatedObj = when (val obj = clip.mathObject) {
                    is MathObject.FunctionGraph -> obj.copy(strokeWidthPx = width)
                    is MathObject.MathVector -> obj.copy(strokeWidthPx = width)
                    is MathObject.GeometricShape -> obj.copy(strokeWidthPx = width)
                    else -> obj
                }
                onUpdateClip(clip.copy(strokeWidthPx = width, mathObject = updatedObj), false)
            }
        )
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
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val state = KeyframeEvaluator.evaluateCamera(cameraKeyframes, currentTimeSec, baseCamera)
    val activeKf = cameraKeyframes.firstOrNull { abs(it.timeSec - currentTimeSec) <= 0.06f }
    val activeEasing = normalizeMotionFeel(activeKf?.easingToNext ?: EasingType.SMOOTH)

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(PanelSurface)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(44.dp)
                .background(StudioSurface)
                .padding(start = 10.dp, end = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(24.dp)
                    .clip(CircleShape)
                    .background(AccentPrimary.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Rounded.Videocam, null, tint = AccentPrimary, modifier = Modifier.size(14.dp))
            }
            Text(
                text = if (is3DMode) "3D Camera" else "2D Camera",
                color = TextPrimary,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1f)
            )
            StudioIconButton(
                icon = Icons.Rounded.Close,
                contentDescription = "Done",
                onClick = onClose,
                tint = TextSecondary,
                size = 28.dp,
                iconSize = 15.dp
            )
        }

        StudioHairlineDivider()

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 10.dp, vertical = 10.dp),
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

            StudioCard(modifier = Modifier.fillMaxWidth()) {
                LabeledSlider("Move Left/Right", state.centerX, -12f..12f, formatDecimal(state.centerX), onBeginSliderEdit) {
                    onUpdateCamera(it, state.centerY, state.zoom, false)
                }
                LabeledSlider("Move Up/Down", state.centerY, -12f..12f, formatDecimal(state.centerY), onBeginSliderEdit) {
                    onUpdateCamera(state.centerX, it, state.zoom, false)
                }
                LabeledSlider("Zoom", state.zoom, 0.3f..6.0f, "${formatDecimal(state.zoom)}×", onBeginSliderEdit) {
                    onUpdateCamera(state.centerX, state.centerY, it, false)
                }

                if (is3DMode) {
                    LabeledSlider("Tilt (Pitch)", state.pitchDeg, 0f..88f, "${state.pitchDeg.roundToInt()}°", onBeginSliderEdit) {
                        onSetCameraAngles(it, state.yawDeg, false)
                    }
                    LabeledSlider("Orbit (Yaw)", state.yawDeg, -180f..180f, "${state.yawDeg.roundToInt()}°", onBeginSliderEdit) {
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
                    LabeledSlider(
                        label = "Perspective Depth",
                        value = state.perspectiveStrength,
                        range = 5f..32f,
                        valueText = formatDecimal(state.perspectiveStrength),
                        onStart = onBeginSliderEdit
                    ) {
                        onSetPerspective(it, false)
                    }
                }

                Text("Camera Motion Feel", color = TextSecondary, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    motionFeelOptions.forEach { (type, label) ->
                        QuickChip(label, selected = activeEasing == type) {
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
                    }
                }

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
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val liveVal = ParameterEngine.evaluateParameter(param, currentTimeSec).toFloat()
    val activeKf = param.keyframes.firstOrNull { abs(it.timeSec - currentTimeSec) <= 0.06f }
    val activeEasing = normalizeMotionFeel(activeKf?.easingToNext ?: EasingType.SMOOTH)

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(PanelSurface)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(44.dp)
                .background(StudioSurface)
                .padding(start = 10.dp, end = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(24.dp)
                    .clip(CircleShape)
                    .background(AccentGold.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Rounded.Tune, null, tint = AccentGold, modifier = Modifier.size(14.dp))
            }
            Text(
                text = "Slider: ${param.name}",
                color = TextPrimary,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1f)
            )
            StudioIconButton(
                icon = Icons.Rounded.DeleteOutline,
                contentDescription = "Delete Slider",
                onClick = onDelete,
                tint = StudioTheme.AccentRed,
                size = 28.dp,
                iconSize = 15.dp
            )
            StudioIconButton(
                icon = Icons.Rounded.Close,
                contentDescription = "Done",
                onClick = onClose,
                tint = TextSecondary,
                size = 28.dp,
                iconSize = 15.dp
            )
        }

        StudioHairlineDivider()

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 10.dp, vertical = 10.dp),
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

            StudioCard(modifier = Modifier.fillMaxWidth()) {
                LabeledSlider(
                    label = "Value (${param.name})",
                    value = liveVal,
                    range = param.minValue..param.maxValue,
                    valueText = formatDecimal(liveVal),
                    onStart = onBeginSliderEdit,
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
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    motionFeelOptions.forEach { (type, label) ->
                        QuickChip(label, selected = activeEasing == type) {
                            onAddOrUpdateKeyframe(type)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AudioInspectorPanel(
    audioClip: AudioClip,
    onUpdateClip: (AudioClip, Boolean) -> Unit,
    onBeginSliderEdit: () -> Unit,
    onDuplicate: () -> Unit,
    onDelete: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val audioTeal = StudioTheme.AccentTeal

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(PanelSurface)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(44.dp)
                .background(StudioSurface)
                .padding(start = 10.dp, end = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(24.dp)
                    .clip(CircleShape)
                    .background(audioTeal.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Rounded.GraphicEq, null, tint = audioTeal, modifier = Modifier.size(14.dp))
            }
            Text(
                text = audioClip.name,
                color = TextPrimary,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            StudioIconButton(
                icon = Icons.Rounded.ContentCopy,
                contentDescription = "Duplicate Audio",
                onClick = onDuplicate,
                size = 28.dp,
                iconSize = 14.dp
            )
            StudioIconButton(
                icon = Icons.Rounded.DeleteOutline,
                contentDescription = "Delete Audio",
                onClick = onDelete,
                tint = StudioTheme.AccentRed,
                size = 28.dp,
                iconSize = 15.dp
            )
            StudioIconButton(
                icon = Icons.Rounded.Close,
                contentDescription = "Done",
                onClick = onClose,
                tint = TextSecondary,
                size = 28.dp,
                iconSize = 15.dp
            )
        }

        StudioHairlineDivider()

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 10.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            StudioCard(modifier = Modifier.fillMaxWidth()) {
                LabeledSlider(
                    label = "Volume",
                    value = audioClip.volume,
                    range = 0f..1.5f,
                    valueText = "${(audioClip.volume * 100f).roundToInt()}%",
                    onStart = onBeginSliderEdit,
                    onValueChange = { nextVol ->
                        onUpdateClip(audioClip.copy(volume = nextVol), false)
                    }
                )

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
    }
}

// =============================================================================
// Reusable Compact Side-Panel Controls
// =============================================================================
@Composable
fun KeyframeToolbar(
    hasKeyframeAtPlayhead: Boolean,
    hasAnyKeyframes: Boolean,
    onPrevKeyframe: () -> Unit,
    onToggleKeyframe: () -> Unit,
    onNextKeyframe: () -> Unit
) {
    val keyframeTint = if (hasKeyframeAtPlayhead) AccentGold else TextPrimary

    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            QuickChip("◀ ◆", onClick = onPrevKeyframe)

            Surface(
                onClick = onToggleKeyframe,
                shape = RoundedCornerShape(999.dp),
                color = if (hasKeyframeAtPlayhead) AccentGold.copy(alpha = 0.18f) else CardSurface,
                border = BorderStroke(0.5.dp, if (hasKeyframeAtPlayhead) AccentGold else SubtleDivider),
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
                color = TextSecondary,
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
private fun ExpressionOrSliderField(
    label: String,
    expr: String,
    range: ClosedFloatingPointRange<Float>,
    integerSlider: Boolean = false,
    isValid: Boolean = true,
    onOpenComposer: () -> Unit,
    onBeginSliderEdit: () -> Unit,
    onExprChange: (String, Boolean) -> Unit
) {
    val numericVal = expr.trim().toFloatOrNull()
    if (numericVal != null) {
        val display = if (integerSlider) "${numericVal.roundToInt()}" else formatDecimal(numericVal)
        StudioSlider(
            label = label,
            value = numericVal,
            valueRange = range,
            valueText = "✎ $display",
            onValueChange = { v ->
                val formatted = if (integerSlider) "${v.roundToInt()}" else formatDecimal(v)
                onExprChange(formatted, false)
            },
            onDragStart = onBeginSliderEdit,
            onValuePillClick = onOpenComposer
        )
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
private fun LabeledSlider(
    label: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    valueText: String,
    onStart: () -> Unit,
    onValueChange: (Float) -> Unit
) {
    StudioSlider(
        label = label,
        value = value,
        valueRange = range,
        valueText = valueText,
        onValueChange = onValueChange,
        onDragStart = onStart
    )
}

@Composable
private fun QuickChip(
    text: String,
    selected: Boolean = false,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(999.dp),
        color = if (selected) AccentPrimary.copy(alpha = 0.2f) else CardSurfaceActive,
        border = BorderStroke(0.5.dp, if (selected) AccentPrimary else SubtleDivider)
    ) {
        Text(
            text = text,
            color = if (selected) AccentPrimary else TextPrimary,
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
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
        height = 28.dp,
        modifier = Modifier.fillMaxWidth()
    )
}

@Composable
private fun TogglePill(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, color = TextPrimary, fontSize = 12.sp)
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = AccentPrimaryOnDark,
                checkedTrackColor = AccentPrimary,
                uncheckedThumbColor = TextSecondary,
                uncheckedTrackColor = CardSurfaceActive,
                uncheckedBorderColor = SubtleDivider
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
        focusRequester.requestFocus()
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            dismissOnBackPress = true,
            dismissOnClickOutside = true
        )
    ) {
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = PanelSurface,
            border = BorderStroke(0.5.dp, SubtleDivider),
            modifier = Modifier
                .fillMaxWidth(0.76f)
                .widthIn(min = 360.dp, max = 560.dp)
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
                        color = TextPrimary,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        TextButton(
                            onClick = onDismiss,
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Text("Cancel", color = TextSecondary, fontSize = 12.sp)
                        }
                        Button(
                            onClick = {
                                onConfirm(fieldValue.text)
                                onDismiss()
                            },
                            shape = RoundedCornerShape(50),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = AccentPrimary,
                                contentColor = AccentPrimaryOnDark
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
