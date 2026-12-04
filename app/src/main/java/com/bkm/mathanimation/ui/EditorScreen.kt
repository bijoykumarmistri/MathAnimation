package com.bkm.mathanimation.ui

import android.Manifest
import android.annotation.SuppressLint
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateRotation
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Redo
import androidx.compose.material.icons.automirrored.rounded.ShowChart
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Air
import androidx.compose.material.icons.rounded.AlignHorizontalCenter
import androidx.compose.material.icons.rounded.AllInclusive
import androidx.compose.material.icons.rounded.Architecture
import androidx.compose.material.icons.rounded.AutoFixOff
import androidx.compose.material.icons.rounded.Brush
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.CenterFocusStrong
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ContentCut
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.FullscreenExit
import androidx.compose.material.icons.rounded.Functions
import androidx.compose.material.icons.rounded.Gesture
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.GridOn
import androidx.compose.material.icons.rounded.HorizontalRule
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.NorthEast
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Straighten
import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.material.icons.rounded.Timeline
import androidx.compose.material.icons.rounded.Title
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.UnfoldLess
import androidx.compose.material.icons.rounded.UnfoldMore
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material.icons.rounded.ViewInAr
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.Waves
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerInputChange
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.bkm.mathanimation.data.UpdateCheckState
import com.bkm.mathanimation.engine.CameraState
import com.bkm.mathanimation.engine.CanvasHitTester
import com.bkm.mathanimation.engine.ExpressionCache
import com.bkm.mathanimation.engine.HierarchyResolver
import com.bkm.mathanimation.engine.InkStrokeMath
import com.bkm.mathanimation.engine.KeyframeEvaluator
import com.bkm.mathanimation.engine.LatexBitmapCache
import com.bkm.mathanimation.engine.MathSceneRenderer
import com.bkm.mathanimation.engine.ParameterEngine
import com.bkm.mathanimation.engine.WorldCoordinateMapper
import com.bkm.mathanimation.export.ExportFps
import com.bkm.mathanimation.export.ExportResolution
import com.bkm.mathanimation.model.AudioClip
import com.bkm.mathanimation.model.CameraKeyframe
import com.bkm.mathanimation.model.DrawToolMode
import com.bkm.mathanimation.model.InkBrushStyle
import com.bkm.mathanimation.model.InkStroke
import com.bkm.mathanimation.model.MathClip
import com.bkm.mathanimation.model.MathObject
import com.bkm.mathanimation.model.MathParameter
import com.bkm.mathanimation.model.MathProject
import com.bkm.mathanimation.ui.components.AppLogo
import com.bkm.mathanimation.ui.components.StudioCard
import com.bkm.mathanimation.ui.components.StudioHairlineDivider
import com.bkm.mathanimation.ui.components.StudioIconButton
import com.bkm.mathanimation.ui.components.StudioSegmentedToggle
import com.bkm.mathanimation.ui.theme.AccentGold
import com.bkm.mathanimation.ui.theme.AccentPrimary
import com.bkm.mathanimation.ui.theme.AccentPrimaryOnDark
import com.bkm.mathanimation.ui.theme.CanvasBackdrop
import com.bkm.mathanimation.ui.theme.CanvasBezel
import com.bkm.mathanimation.ui.theme.CardSurface
import com.bkm.mathanimation.ui.theme.CardSurfaceActive
import com.bkm.mathanimation.ui.theme.MathPalette
import com.bkm.mathanimation.ui.theme.PanelSurface
import com.bkm.mathanimation.ui.theme.StudioBlack
import com.bkm.mathanimation.ui.theme.StudioSurface
import com.bkm.mathanimation.ui.theme.SubtleDivider
import com.bkm.mathanimation.ui.theme.TextMuted
import com.bkm.mathanimation.ui.theme.TextPrimary
import com.bkm.mathanimation.ui.theme.TextSecondary
import com.bkm.mathanimation.ui.theme.TimelineAltRow
import com.bkm.mathanimation.viewmodel.ClipAddType
import com.bkm.mathanimation.viewmodel.EditorViewModel
import kotlinx.coroutines.delay
import java.util.Locale
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.ceil
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.round
import kotlin.math.roundToInt

private val TimelineBlockBase = Color(0xFF20202A)
private val AudioTeal = Color(0xFF14B8A6)
private val TRACK_HEIGHT = 44.dp
private val CAMERA_ROW_HEIGHT = 28.dp
private val PARAM_ROW_HEIGHT = 26.dp
private val AUDIO_ROW_HEIGHT = 40.dp
private val RULER_HEIGHT = 22.dp
private val ACTION_STRIP_HEIGHT = 34.dp
private val TRIM_HANDLE_WIDTH = 18.dp
private val TRACK_LABEL_WIDTH = 56.dp
private const val DEFAULT_DP_PER_SEC = 88f
private const val MIN_DP_PER_SEC = 35f
private const val MAX_DP_PER_SEC = 240f

private sealed interface ContextPanelKey {
    data object ToolDeck : ContextPanelKey
    data class ClipInspector(val clipId: String) : ContextPanelKey
    data object CameraInspector : ContextPanelKey
    data class ParamInspector(val paramId: String) : ContextPanelKey
    data class AudioInspector(val audioId: String) : ContextPanelKey
}

@Composable
fun EditorScreen(viewModel: EditorViewModel) {
    val context = LocalContext.current
    val project by viewModel.project.collectAsState()
    val timeState = viewModel.currentTimeSec.collectAsState()
    val isPlaying by viewModel.isPlaying.collectAsState()
    val selectedClipId by viewModel.selectedClipId.collectAsState()
    val selectedAudioClipId by viewModel.selectedAudioClipId.collectAsState()
    val isCameraTrackSelected by viewModel.isCameraTrackSelected.collectAsState()
    val selectedParameterId by viewModel.selectedParameterId.collectAsState()
    val isRecordingVoiceover by viewModel.isRecordingVoiceover.collectAsState()
    val recordingElapsedSec by viewModel.recordingElapsedSec.collectAsState()
    val recordingAmplitude by viewModel.recordingAmplitude.collectAsState()
    val canUndo by viewModel.canUndo.collectAsState()
    val canRedo by viewModel.canRedo.collectAsState()
    val exportState by viewModel.exportState.collectAsState()
    val savedProjects by viewModel.savedProjects.collectAsState()
    val appSettings by viewModel.appSettings.collectAsState()
    val updateCheckState by viewModel.updateCheckState.collectAsState()
    val isDrawMode by viewModel.isDrawMode.collectAsState()
    val activeDrawTool by viewModel.activeDrawTool.collectAsState()
    val activeBrushStyle by viewModel.activeBrushStyle.collectAsState()
    val activeInkColorHex by viewModel.activeInkColorHex.collectAsState()
    val activeInkWidthScale by viewModel.activeInkWidthScale.collectAsState()

    val latexCache = viewModel.latexCache
    val expressionCache = remember { ExpressionCache() }
    val renderer = remember(latexCache, expressionCache) {
        MathSceneRenderer(latexCache, expressionCache)
    }
    var showExportDialog by remember { mutableStateOf(false) }
    var showProjectsDialog by remember { mutableStateOf(false) }
    var showSettingsDialog by remember { mutableStateOf(false) }
    var showAddParamDialog by remember { mutableStateOf(false) }
    var isTimelineExpanded by remember { mutableStateOf(false) }
    var isRightPanelCollapsed by remember { mutableStateOf(false) }
    var isFullscreenPreview by remember { mutableStateOf(false) }
    var snapEnabled by remember { mutableStateOf(appSettings.defaultSnapEnabled) }
    var dpPerSecond by remember { mutableFloatStateOf(DEFAULT_DP_PER_SEC) }

    var feedbackPillText by remember { mutableStateOf<String?>(null) }
    var feedbackDurationMs by remember { mutableLongStateOf(1500L) }
    var feedbackToken by remember { mutableIntStateOf(0) }

    LaunchedEffect(appSettings.defaultSnapEnabled) {
        snapEnabled = appSettings.defaultSnapEnabled
    }

    LaunchedEffect(feedbackToken) {
        if (feedbackToken > 0 && feedbackPillText != null) {
            delay(feedbackDurationMs)
            feedbackPillText = null
        }
    }

    val showFeedback: (String, Long) -> Unit = { msg, duration ->
        feedbackPillText = msg
        feedbackDurationMs = duration
        feedbackToken++
    }

    LaunchedEffect(viewModel) {
        viewModel.uiFeedbackMessage.collect { msg ->
            showFeedback(msg, 1500L)
        }
    }

    DisposableEffect(expressionCache) {
        onDispose { expressionCache.clear() }
    }

    val selectedClip = remember(project.clips, selectedClipId) {
        project.clips.firstOrNull { it.id == selectedClipId }
    }
    val selectedAudioClip = remember(project.audioClips, selectedAudioClipId) {
        project.audioClips.firstOrNull { it.id == selectedAudioClipId }
    }

    val audioPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            viewModel.pause()
            viewModel.importAudioFromUri(uri)
        }
    }

    var pendingExportProjectId by remember { mutableStateOf<String?>(null) }

    val jsonImportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            viewModel.importProjectFromUri(uri) { result ->
                result.onSuccess { imported ->
                    showProjectsDialog = false
                    showFeedback("Imported: ${imported.title}", 2200L)
                }.onFailure { err ->
                    showFeedback(
                        err.message ?: "This file is not a valid MathMotion project",
                        2600L
                    )
                }
            }
        }
    }

    val jsonExportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        val exportId = pendingExportProjectId
        pendingExportProjectId = null
        if (uri != null && exportId != null) {
            viewModel.exportProjectToUri(exportId, uri) { result ->
                result.onSuccess {
                    showFeedback("Exported JSON backup", 2000L)
                }.onFailure { err ->
                    showFeedback(err.message ?: "JSON export failed", 2400L)
                }
            }
        }
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            viewModel.startVoiceoverRecording()
        } else {
            showFeedback("Microphone permission needed to record voiceover", 2200L)
        }
    }

    val onVoiceoverClick: () -> Unit = {
        if (isRecordingVoiceover) {
            viewModel.stopVoiceoverRecording()
        } else {
            val hasMic = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.RECORD_AUDIO
            ) == PackageManager.PERMISSION_GRANTED
            if (hasMic) {
                viewModel.startVoiceoverRecording()
            } else {
                micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
            }
        }
    }

    val topBandWeight by animateFloatAsState(
        targetValue = if (isTimelineExpanded) 0.24f else 0.58f,
        label = "topBandWeight"
    )
    val bottomBandWeight = (1f - topBandWeight).coerceIn(0.2f, 0.85f)

    val screenWidthDp = LocalConfiguration.current.screenWidthDp
    val openRightPanelWidth = if (screenWidthDp >= 900) 300.dp else 256.dp
    val rightPanelWidth by animateDpAsState(
        targetValue = if (isRightPanelCollapsed) 0.dp else openRightPanelWidth,
        label = "rightPanelWidth"
    )

    val panelKey = remember(selectedClipId, isCameraTrackSelected, selectedParameterId, selectedAudioClipId) {
        when {
            selectedClipId != null -> ContextPanelKey.ClipInspector(selectedClipId!!)
            isCameraTrackSelected -> ContextPanelKey.CameraInspector
            selectedParameterId != null -> ContextPanelKey.ParamInspector(selectedParameterId!!)
            selectedAudioClipId != null -> ContextPanelKey.AudioInspector(selectedAudioClipId!!)
            else -> ContextPanelKey.ToolDeck
        }
    }

    if (isFullscreenPreview) {
        FullscreenPreviewStage(
            renderer = renderer,
            project = project,
            timeState = timeState,
            isPlaying = isPlaying,
            canvasBackgroundHex = appSettings.canvasBackgroundHex,
            preview3DDetailCap = appSettings.preview3DDetailCap,
            onTogglePlay = viewModel::togglePlay,
            onSeek = {
                viewModel.pause()
                viewModel.seekTo(it)
            },
            onExitFullscreen = { isFullscreenPreview = false }
        )
    } else {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(CanvasBackdrop)
                .displayCutoutPadding()
        ) {
            // =====================================================================
            // BAND 1 — Slim Top Studio Bar (40.dp)
            // =====================================================================
            TopStudioBar(
                projectTitle = project.title,
                is3DMode = project.is3DMode,
                canUndo = canUndo,
                canRedo = canRedo,
                hasUpdateAvailable = updateCheckState is UpdateCheckState.UpdateAvailable,
                isRightPanelCollapsed = isRightPanelCollapsed,
                onProjectsClick = {
                    viewModel.pause()
                    viewModel.refreshSavedProjects()
                    showProjectsDialog = true
                },
                onSet3DMode = viewModel::set3DMode,
                onUndo = viewModel::undo,
                onRedo = viewModel::redo,
                onSettingsClick = {
                    viewModel.pause()
                    showSettingsDialog = true
                },
                onToggleRightPanel = { isRightPanelCollapsed = !isRightPanelCollapsed },
                onExportClick = {
                    viewModel.pause()
                    viewModel.resetExportState()
                    showExportDialog = true
                }
            )

            StudioHairlineDivider()

            // =====================================================================
            // BAND 2 — Main Stage & Sleek Context Panel
            // =====================================================================
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(topBandWeight)
            ) {
                // Left/Center — Framed 16:9 Viewfinder Column
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .background(CanvasBackdrop)
                        .padding(bottom = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    val isSketchingNow = isDrawMode && selectedClip?.mathObject is MathObject.FreehandDrawing

                    // Canvas Container (10.dp padding, pure framed 16:9 canvas with ZERO overlapping buttons)
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .padding(10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        PreviewStage(
                            renderer = renderer,
                            latexCache = latexCache,
                            expressionCache = expressionCache,
                            project = project,
                            timeState = timeState,
                            selectedClip = selectedClip,
                            isCameraSelected = isCameraTrackSelected,
                            isSketchingNow = isSketchingNow,
                            activeDrawTool = activeDrawTool,
                            activeBrushStyle = activeBrushStyle,
                            activeInkColorHex = activeInkColorHex,
                            activeInkWidthScale = activeInkWidthScale,
                            feedbackPillText = feedbackPillText,
                            canvasBackgroundHex = appSettings.canvasBackgroundHex,
                            preview3DDetailCap = appSettings.preview3DDetailCap,
                            onSelectClip = viewModel::selectClip,
                            onDeselectAll = viewModel::deselectAll,
                            onBeginGestureEdit = viewModel::beginGestureEdit,
                            onCommitGestureEdit = viewModel::commitGestureEdit,
                            onUpdateSelectedTransform = { x, y, scale, rot ->
                                viewModel.updateSelectedClipTransform(x, y, scale, rot, recordUndo = false)
                            },
                            onUpdateVectorEndpoint = { clipId, isStart, lx, ly ->
                                viewModel.updateVectorEndpoint(clipId, isStart, lx, ly, pushUndo = false)
                            },
                            onUpdateCamera = { cx, cy, zoom ->
                                viewModel.updateCameraAtCurrentTime(cx, cy, zoom, pushUndo = false)
                            },
                            onOrbitCamera = viewModel::orbitCameraBy,
                            onZoomCamera = viewModel::zoomCameraBy,
                            onPanCamera = viewModel::panCameraBy,
                            onAddStroke = viewModel::addStrokeToDrawing,
                            onEraseStroke = viewModel::eraseStrokeFromDrawing,
                            onAutoKeyframeFeedback = { tSec ->
                                showFeedback(
                                    "◆ Keyframe set at ${String.format(Locale.US, "%.1f", tSec)}s",
                                    1500L
                                )
                            }
                        )
                    }

                    // Dedicated Stage Transport Strip OR Draw Mode Toolbar
                    if (isSketchingNow && selectedClip != null) {
                        DrawModeToolbar(
                            activeDrawTool = activeDrawTool,
                            canUndoStroke = (selectedClip.mathObject as? MathObject.FreehandDrawing)
                                ?.strokes?.isNotEmpty() == true,
                            onSelectTool = viewModel::setDrawTool,
                            onUndoStroke = { viewModel.undoLastStroke(selectedClip.id) },
                            onDoneDrawing = viewModel::exitDrawMode
                        )
                    } else {
                        StageTransportStrip(
                            project = project,
                            timeState = timeState,
                            isPlaying = isPlaying,
                            selectedClip = selectedClip,
                            isCameraSelected = isCameraTrackSelected,
                            isRecordingVoiceover = isRecordingVoiceover,
                            recordingElapsedSec = recordingElapsedSec,
                            recordingAmplitude = recordingAmplitude,
                            onResetToStart = viewModel::resetToStart,
                            onTogglePlay = viewModel::togglePlay,
                            onToggleQuickKeyframe = {
                                val t = timeState.value
                                if (selectedClip != null) {
                                    val localTime = (t - selectedClip.startTimeSec)
                                        .coerceIn(0f, selectedClip.durationSec)
                                    val hasKf = selectedClip.keyframes.any {
                                        abs(it.timeOffsetSec - localTime) <= EditorViewModel.KEYFRAME_TOLERANCE_SEC
                                    }
                                    if (hasKf) {
                                        viewModel.removeClipKeyframeAt(selectedClip.id, t)
                                    } else {
                                        val wasEmpty = selectedClip.keyframes.isEmpty()
                                        viewModel.addOrUpdateClipKeyframe(selectedClip.id, t, null)
                                        if (wasEmpty) {
                                            showFeedback(
                                                "Now scrub timeline & drag object on screen to animate!",
                                                2500L
                                            )
                                        }
                                    }
                                } else if (isCameraTrackSelected) {
                                    val hasKf = project.cameraKeyframes.any {
                                        abs(it.timeSec - t) <= EditorViewModel.KEYFRAME_TOLERANCE_SEC
                                    }
                                    if (hasKf) {
                                        viewModel.removeCameraKeyframeAt(t)
                                    } else {
                                        val cam = viewModel.getEffectiveCamera(t)
                                        viewModel.addOrUpdateCameraKeyframe(
                                            timeSec = t,
                                            centerX = cam.centerX,
                                            centerY = cam.centerY,
                                            zoom = cam.zoom,
                                            pitchDeg = cam.pitchDeg,
                                            yawDeg = cam.yawDeg,
                                            perspectiveStrength = cam.perspectiveStrength
                                        )
                                    }
                                }
                            },
                            onPrevKeyframe = viewModel::jumpToPreviousKeyframe,
                            onNextKeyframe = viewModel::jumpToNextKeyframe,
                            onResetCameraView = viewModel::resetCameraView,
                            onEnterFullscreen = { isFullscreenPreview = true },
                            onStopVoiceover = onVoiceoverClick
                        )
                    }
                }

                // Right — Collapsible Context Panel (Tool Deck OR Inspector)
                if (rightPanelWidth > 1.dp) {
                    VerticalDivider(thickness = 0.5.dp, color = SubtleDivider)
                    Box(
                        modifier = Modifier
                            .width(rightPanelWidth)
                            .fillMaxHeight()
                            .background(PanelSurface)
                    ) {
                        AnimatedContent(
                            targetState = panelKey,
                            transitionSpec = {
                                (fadeIn(tween(180)) + slideInHorizontally(tween(180)) { it / 8 }) togetherWith
                                    (fadeOut(tween(140)) + slideOutHorizontally(tween(140)) { -it / 8 })
                            },
                            label = "contextPanelTransition"
                        ) { key ->
                            when (key) {
                                is ContextPanelKey.ClipInspector -> {
                                    val clip = project.clips.firstOrNull { it.id == key.clipId }
                                    if (clip != null) {
                                        val inspectorTime = timeState.value
                                        InspectorPanel(
                                            clip = clip,
                                            currentTimeSec = inspectorTime,
                                            is3DMode = project.is3DMode,
                                            allClips = project.clips,
                                            parameters = project.parameters,
                                            onUpdateClip = { updated, recordUndo ->
                                                viewModel.updateClip(updated, recordUndo)
                                            },
                                            onUpdateTransform = { x, y, scale, rot, recordUndo ->
                                                viewModel.updateSelectedClipTransform(x, y, scale, rot, recordUndo)
                                            },
                                            onAddOrUpdateKeyframe = { easing ->
                                                viewModel.addOrUpdateClipKeyframe(clip.id, timeState.value, easing)
                                            },
                                            onRemoveKeyframe = {
                                                viewModel.removeClipKeyframeAt(clip.id, timeState.value)
                                            },
                                            onPrevKeyframe = viewModel::jumpToPreviousKeyframe,
                                            onNextKeyframe = viewModel::jumpToNextKeyframe,
                                            onAddEquationStage = { latex, offset ->
                                                viewModel.addEquationStage(clip.id, latex, offset)
                                            },
                                            onUpdateEquationStage = { idx, stage, undo ->
                                                viewModel.updateEquationStage(clip.id, idx, stage, undo)
                                            },
                                            onRemoveEquationStage = { idx ->
                                                viewModel.removeEquationStage(clip.id, idx)
                                            },
                                            onAddShapeMorphStage = { offset ->
                                                viewModel.addShapeMorphStage(clip.id, offset)
                                            },
                                            onUpdateShapeMorphStage = { idx, stage, undo ->
                                                viewModel.updateShapeMorphStage(clip.id, idx, stage, undo)
                                            },
                                            onRemoveShapeMorphStage = { idx ->
                                                viewModel.removeShapeMorphStage(clip.id, idx)
                                            },
                                            onAddTextMorphStage = { text, offset ->
                                                viewModel.addTextMorphStage(clip.id, text, offset)
                                            },
                                            onUpdateTextMorphStage = { idx, stage, undo ->
                                                viewModel.updateTextMorphStage(clip.id, idx, stage, undo)
                                            },
                                            onRemoveTextMorphStage = { idx ->
                                                viewModel.removeTextMorphStage(clip.id, idx)
                                            },
                                            onBeginSliderEdit = viewModel::beginGestureEdit,
                                            onCommitSliderEdit = viewModel::commitGestureEdit,
                                            hapticFeedbackEnabled = appSettings.hapticFeedbackEnabled,
                                            onEnable3DMode = { viewModel.set3DMode(true) },
                                            onToggleVisibility = { viewModel.toggleClipVisibility(clip.id) },
                                            onToggleLock = { viewModel.toggleClipLock(clip.id) },
                                            onSendBackward = { viewModel.sendClipBackward(clip.id) },
                                            onBringForward = { viewModel.bringClipForward(clip.id) },
                                            onSetParent = { parentId -> viewModel.setClipParent(clip.id, parentId) },
                                            onSetFollowPath = { pathId -> viewModel.setClipFollowPath(clip.id, pathId) },
                                            isDrawMode = isDrawMode,
                                            activeBrushStyle = activeBrushStyle,
                                            activeInkColorHex = activeInkColorHex,
                                            activeInkWidthScale = activeInkWidthScale,
                                            onEnterDrawMode = viewModel::enterDrawMode,
                                            onExitDrawMode = viewModel::exitDrawMode,
                                            onSetBrushStyle = viewModel::setBrushStyle,
                                            onSetInkColorHex = viewModel::setInkColorHex,
                                            onSetInkWidthScale = viewModel::setInkWidthScale,
                                            onUndoLastStroke = viewModel::undoLastStroke,
                                            onClearAllStrokes = viewModel::clearAllStrokes,
                                            onDuplicate = viewModel::duplicateSelectedClip,
                                            onDelete = viewModel::deleteSelectedClip,
                                            onClose = { viewModel.selectClip(null) }
                                        )
                                    }
                                }
                                ContextPanelKey.CameraInspector -> {
                                    CameraInspectorPanel(
                                        currentTimeSec = timeState.value,
                                        cameraKeyframes = project.cameraKeyframes,
                                        is3DMode = project.is3DMode,
                                        baseCamera = CameraState(
                                            centerX = project.cameraCenterX,
                                            centerY = project.cameraCenterY,
                                            zoom = project.cameraZoom,
                                            pitchDeg = project.cameraPitchDeg,
                                            yawDeg = project.cameraYawDeg,
                                            perspectiveStrength = project.cameraPerspectiveStrength
                                        ),
                                        onUpdateCamera = { cx, cy, zoom, undo ->
                                            viewModel.updateCameraAtCurrentTime(cx, cy, zoom, pushUndo = undo)
                                        },
                                        onSetCameraAngles = viewModel::setCameraAngles,
                                        onSetPerspective = viewModel::setCameraPerspective,
                                        onAddOrUpdateKeyframe = viewModel::addOrUpdateCameraKeyframe,
                                        onRemoveKeyframe = viewModel::removeCameraKeyframeAt,
                                        onResetView = viewModel::resetCameraView,
                                        onPrevKeyframe = viewModel::jumpToPreviousKeyframe,
                                        onNextKeyframe = viewModel::jumpToNextKeyframe,
                                        onBeginSliderEdit = viewModel::beginGestureEdit,
                                        onCommitSliderEdit = viewModel::commitGestureEdit,
                                        hapticFeedbackEnabled = appSettings.hapticFeedbackEnabled,
                                        onClose = viewModel::deselectAll
                                    )
                                }
                                is ContextPanelKey.ParamInspector -> {
                                    val param = project.parameters.firstOrNull { it.id == key.paramId }
                                    if (param != null) {
                                        ParameterInspectorPanel(
                                            param = param,
                                            currentTimeSec = timeState.value,
                                            onUpdateValue = { value ->
                                                viewModel.updateParameterValue(param.id, value, recordUndo = false)
                                            },
                                            onUpdateBounds = { min, max ->
                                                viewModel.updateParameterBounds(param.id, min, max)
                                            },
                                            onAddOrUpdateKeyframe = { easing ->
                                                viewModel.addOrUpdateParameterKeyframe(param.id, timeState.value, easing)
                                            },
                                            onRemoveKeyframe = {
                                                viewModel.removeParameterKeyframeAt(param.id, timeState.value)
                                            },
                                            onPrevKeyframe = viewModel::jumpToPreviousKeyframe,
                                            onNextKeyframe = viewModel::jumpToNextKeyframe,
                                            onDelete = { viewModel.deleteParameter(param.id) },
                                            onBeginSliderEdit = viewModel::beginGestureEdit,
                                            onCommitSliderEdit = viewModel::commitGestureEdit,
                                            hapticFeedbackEnabled = appSettings.hapticFeedbackEnabled,
                                            onClose = viewModel::deselectAll
                                        )
                                    }
                                }
                                is ContextPanelKey.AudioInspector -> {
                                    val audio = project.audioClips.firstOrNull { it.id == key.audioId }
                                    if (audio != null) {
                                        AudioInspectorPanel(
                                            audioClip = audio,
                                            onUpdateClip = viewModel::updateAudioClip,
                                            onBeginSliderEdit = viewModel::beginGestureEdit,
                                            onCommitSliderEdit = viewModel::commitGestureEdit,
                                            hapticFeedbackEnabled = appSettings.hapticFeedbackEnabled,
                                            onDuplicate = viewModel::duplicateSelectedAudioClip,
                                            onDelete = viewModel::deleteSelectedAudioClip,
                                            onClose = { viewModel.selectAudioClip(null) }
                                        )
                                    }
                                }
                                ContextPanelKey.ToolDeck -> {
                                    ToolDeckPanel(
                                        is3DMode = project.is3DMode,
                                        onAddClip = { type ->
                                            viewModel.pause()
                                            viewModel.addClip(type)
                                        },
                                        onAddParameter = {
                                            viewModel.pause()
                                            showAddParamDialog = true
                                        },
                                        onSelectCamera = {
                                            viewModel.pause()
                                            viewModel.selectCameraTrack()
                                        },
                                        onImportAudio = {
                                            viewModel.pause()
                                            audioPickerLauncher.launch(arrayOf("audio/*"))
                                        },
                                        onToggleVoiceover = onVoiceoverClick
                                    )
                                }
                            }
                        }
                    }
                }
            }

            StudioHairlineDivider()

            // =====================================================================
            // BAND 3 — Polished Pro Timeline
            // =====================================================================
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(bottomBandWeight)
                    .background(StudioSurface)
            ) {
                TimelineActionStrip(
                    dpPerSecond = dpPerSecond,
                    snapEnabled = snapEnabled,
                    isTimelineExpanded = isTimelineExpanded,
                    selectedClip = selectedClip,
                    selectedAudioClip = selectedAudioClip,
                    timeState = timeState,
                    onZoomChange = { nextDpPerSec ->
                        dpPerSecond = nextDpPerSec.coerceIn(MIN_DP_PER_SEC, MAX_DP_PER_SEC)
                    },
                    onToggleSnap = { snapEnabled = !snapEnabled },
                    onToggleExpandTimeline = { isTimelineExpanded = !isTimelineExpanded },
                    onImportAudio = {
                        viewModel.pause()
                        audioPickerLauncher.launch(arrayOf("audio/*"))
                    },
                    onToggleVoiceover = onVoiceoverClick,
                    onSplit = {
                        viewModel.pause()
                        viewModel.splitSelectedAtPlayhead()
                    },
                    onTrimLeft = {
                        viewModel.pause()
                        viewModel.trimSelectedLeftToPlayhead()
                    },
                    onTrimRight = {
                        viewModel.pause()
                        viewModel.trimSelectedRightToPlayhead()
                    },
                    onDuplicate = {
                        if (selectedAudioClip != null) viewModel.duplicateSelectedAudioClip()
                        else viewModel.duplicateSelectedClip()
                    },
                    onDelete = {
                        if (selectedAudioClip != null) viewModel.deleteSelectedAudioClip()
                        else viewModel.deleteSelectedClip()
                    }
                )

                StudioHairlineDivider()

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                ) {
                    MultiTrackTimeline(
                        project = project,
                        timeState = timeState,
                        selectedClipId = selectedClipId,
                        selectedAudioClipId = selectedAudioClipId,
                        isCameraTrackSelected = isCameraTrackSelected,
                        selectedParameterId = selectedParameterId,
                        dpPerSecond = dpPerSecond,
                        snapEnabled = snapEnabled,
                        hapticFeedbackEnabled = appSettings.hapticFeedbackEnabled,
                        onZoomChange = { nextDpPerSec ->
                            dpPerSecond = nextDpPerSec.coerceIn(MIN_DP_PER_SEC, MAX_DP_PER_SEC)
                        },
                        onSeek = {
                            viewModel.pause()
                            viewModel.seekTo(it)
                        },
                        onSelectClip = viewModel::selectClip,
                        onSelectAudioClip = viewModel::selectAudioClip,
                        onSelectCameraTrack = viewModel::selectCameraTrack,
                        onSelectParameter = viewModel::selectParameter,
                        onDeselectAll = viewModel::deselectAll,
                        onBeginGestureEdit = viewModel::beginGestureEdit,
                        onCommitGestureEdit = viewModel::commitGestureEdit,
                        onMoveClip = viewModel::moveClip,
                        onTrimClip = viewModel::trimClip,
                        onMoveAudioClip = viewModel::moveAudioClip,
                        onTrimAudioClip = viewModel::trimAudioClip
                    )
                }
            }
        }
    }

    if (showExportDialog) {
        val defaultRes = if (appSettings.defaultExportResolution == "720p") {
            ExportResolution.HD_720P
        } else {
            ExportResolution.FHD_1080P
        }
        val defaultFps = if (appSettings.defaultExportFps == 60) {
            ExportFps.FPS_60
        } else {
            ExportFps.FPS_30
        }
        ExportMp4Dialog(
            project = project,
            exportState = exportState,
            defaultResolution = defaultRes,
            defaultFps = defaultFps,
            onStartExport = viewModel::startExport,
            onCancelExport = viewModel::cancelExport,
            onDismiss = {
                viewModel.resetExportState()
                showExportDialog = false
            }
        )
    }

    if (showSettingsDialog) {
        SettingsDialog(
            settings = appSettings,
            updateCheckState = updateCheckState,
            onSetDefaultSnapEnabled = viewModel::setDefaultSnapEnabled,
            onSetHapticFeedbackEnabled = viewModel::setHapticFeedbackEnabled,
            onSetAutoSaveOnExit = viewModel::setAutoSaveOnExit,
            onSetCanvasBackgroundHex = viewModel::setCanvasBackgroundHex,
            onSetDefaultExportResolution = viewModel::setDefaultExportResolution,
            onSetDefaultExportFps = viewModel::setDefaultExportFps,
            onSetPreview3DDetailCap = viewModel::setPreview3DDetailCap,
            onClearLatexCache = viewModel::clearLatexCache,
            onResetToDefaults = viewModel::resetAppSettingsToDefaults,
            onCheckForUpdates = { viewModel.checkForUpdates(silent = false) },
            onDismiss = { showSettingsDialog = false }
        )
    }

    if (showProjectsDialog) {
        ProjectsAndTemplatesDialog(
            currentTitle = project.title,
            currentHasAudio = project.audioClips.isNotEmpty(),
            savedProjects = savedProjects,
            onLoadTemplate = { template ->
                viewModel.loadTemplate(template)
                showProjectsDialog = false
                showFeedback("Loaded: ${template.title} — tap Play!", 2200L)
            },
            onCreateBlankProject = {
                viewModel.createBlankProject()
                showProjectsDialog = false
                showFeedback("Created blank scene", 1600L)
            },
            onSaveCurrentProject = {
                viewModel.saveCurrentProject()
                showFeedback("Saved \"${project.title}\"", 1600L)
            },
            onOpenProject = { id ->
                viewModel.openSavedProject(id)
                showProjectsDialog = false
            },
            onExportProjectJson = { projectId, suggestedTitle ->
                pendingExportProjectId = projectId
                val safeName = suggestedTitle
                    .trim()
                    .replace(Regex("[^a-zA-Z0-9._-]+"), "_")
                    .trim('_')
                    .ifBlank { "math_scene" }
                jsonExportLauncher.launch("$safeName.json")
            },
            onImportJsonClick = {
                jsonImportLauncher.launch(arrayOf("application/json", "text/plain"))
            },
            onDeleteProject = viewModel::deleteSavedProject,
            onDismiss = { showProjectsDialog = false }
        )
    }

    if (showAddParamDialog) {
        AddParameterDialog(
            existingNames = project.parameters.map { it.name }.toSet(),
            onCreate = { name, def, min, max ->
                viewModel.addParameter(name, def, min, max)
            },
            onDismiss = { showAddParamDialog = false }
        )
    }
}

// =============================================================================
// BAND 1: Slim Top Studio Bar (40.dp)
// =============================================================================
@Composable
private fun TopStudioBar(
    projectTitle: String,
    is3DMode: Boolean,
    canUndo: Boolean,
    canRedo: Boolean,
    hasUpdateAvailable: Boolean,
    isRightPanelCollapsed: Boolean,
    onProjectsClick: () -> Unit,
    onSet3DMode: (Boolean) -> Unit,
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    onSettingsClick: () -> Unit,
    onToggleRightPanel: () -> Unit,
    onExportClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(40.dp)
            .background(StudioSurface)
            .padding(horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Left: App Logo + Projects & Templates pill button
        Row(
            modifier = Modifier.weight(1f),
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.Start),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AppLogo(size = 26.dp)

            Surface(
                onClick = onProjectsClick,
                shape = RoundedCornerShape(50),
                color = CardSurface,
                border = BorderStroke(0.5.dp, SubtleDivider),
                modifier = Modifier
                    .height(30.dp)
                    .widthIn(max = 200.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.FolderOpen,
                        contentDescription = "Projects & Templates",
                        tint = AccentPrimary,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = projectTitle,
                        color = TextPrimary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        // Center: Prominent 2D | 3D StudioSegmentedToggle
        StudioSegmentedToggle(
            options = remember { listOf(false to "2D", true to "3D") },
            selected = is3DMode,
            onSelect = onSet3DMode,
            height = 28.dp,
            modifier = Modifier.width(108.dp)
        )

        // Right: Undo, Redo, Settings, Right-Panel Collapse/Expand, Export pill
        Row(
            modifier = Modifier.weight(1f),
            horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.End),
            verticalAlignment = Alignment.CenterVertically
        ) {
            StudioIconButton(
                icon = Icons.AutoMirrored.Rounded.Undo,
                contentDescription = "Undo",
                enabled = canUndo,
                onClick = onUndo,
                size = 30.dp,
                iconSize = 16.dp
            )
            StudioIconButton(
                icon = Icons.AutoMirrored.Rounded.Redo,
                contentDescription = "Redo",
                enabled = canRedo,
                onClick = onRedo,
                size = 30.dp,
                iconSize = 16.dp
            )
            Box {
                StudioIconButton(
                    icon = Icons.Rounded.Settings,
                    contentDescription = "Settings",
                    onClick = onSettingsClick,
                    size = 30.dp,
                    iconSize = 16.dp
                )
                if (hasUpdateAvailable) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(3.dp)
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(AccentGold)
                    )
                }
            }
            StudioIconButton(
                icon = if (isRightPanelCollapsed) Icons.Rounded.ChevronLeft else Icons.Rounded.ChevronRight,
                contentDescription = if (isRightPanelCollapsed) "Expand Panel" else "Collapse Panel",
                active = !isRightPanelCollapsed,
                onClick = onToggleRightPanel,
                size = 30.dp,
                iconSize = 17.dp
            )
            Surface(
                onClick = onExportClick,
                shape = RoundedCornerShape(50),
                color = AccentPrimary,
                modifier = Modifier.height(30.dp)
            ) {
                Box(
                    modifier = Modifier.padding(horizontal = 14.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Export",
                        color = AccentPrimaryOnDark,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

// =============================================================================
// BAND 2: Framed 16:9 Live Preview Stage (Zero overlapping control buttons)
// =============================================================================
private enum class CanvasGestureMode {
    UNDECIDED,
    VECTOR_START,
    VECTOR_END,
    ROTATE_HANDLE,
    SCALE_CORNER,
    DRAG_CLIP,
    MULTI_CLIP_TRANSFORM,
    CAMERA_ORBIT_3D,
    CAMERA_PAN_ZOOM
}

@SuppressLint("UnusedBoxWithConstraintsScope")
@Composable
private fun PreviewStage(
    renderer: MathSceneRenderer,
    latexCache: LatexBitmapCache,
    expressionCache: ExpressionCache,
    project: MathProject,
    timeState: State<Float>,
    selectedClip: MathClip?,
    isCameraSelected: Boolean,
    isSketchingNow: Boolean,
    activeDrawTool: DrawToolMode,
    activeBrushStyle: InkBrushStyle,
    activeInkColorHex: Long,
    activeInkWidthScale: Float,
    feedbackPillText: String?,
    canvasBackgroundHex: Long,
    preview3DDetailCap: Int,
    onSelectClip: (String?) -> Unit,
    onDeselectAll: () -> Unit,
    onBeginGestureEdit: () -> Unit,
    onCommitGestureEdit: () -> Unit,
    onUpdateSelectedTransform: (x: Float, y: Float, scale: Float, rotationDeg: Float) -> Unit,
    onUpdateVectorEndpoint: (clipId: String, isStart: Boolean, localX: Float, localY: Float) -> Unit,
    onUpdateCamera: (centerX: Float, centerY: Float, zoom: Float) -> Unit,
    onOrbitCamera: (deltaYawDeg: Float, deltaPitchDeg: Float) -> Unit,
    onZoomCamera: (scaleFactor: Float) -> Unit,
    onPanCamera: (dxWorld: Float, dyWorld: Float) -> Unit,
    onAddStroke: (String, InkStroke) -> Unit,
    onEraseStroke: (String, String) -> Unit,
    onAutoKeyframeFeedback: (Float) -> Unit
) {
    val density = LocalDensity.current
    val handleHitRadiusPx = with(density) { 24.dp.toPx() }
    val nearClipPadPx = with(density) { 48.dp.toPx() }
    val tapTolerancePx = with(density) { 28.dp.toPx() }
    val rotHandleOffsetPx = with(density) { 28.dp.toPx() }

    var hudState by remember { mutableStateOf(GestureHudState()) }
    var activeDraftStroke by remember { mutableStateOf<InkStroke?>(null) }
    val draftPoints = remember { mutableListOf<Float>() }
    var dragStartLocal by remember { mutableStateOf<Pair<Float, Float>?>(null) }

    LaunchedEffect(isSketchingNow, selectedClip?.id) {
        if (!isSketchingNow) {
            activeDraftStroke = null
            dragStartLocal = null
            draftPoints.clear()
        }
    }

    val latestProject by rememberUpdatedState(project)
    val latestSelectedClip by rememberUpdatedState(selectedClip)
    val latestCameraSelected by rememberUpdatedState(isCameraSelected)
    val latestDrawTool by rememberUpdatedState(activeDrawTool)
    val latestBrushStyle by rememberUpdatedState(activeBrushStyle)
    val latestInkColorHex by rememberUpdatedState(activeInkColorHex)
    val latestInkWidthScale by rememberUpdatedState(activeInkWidthScale)
    val latestOnSelectClip by rememberUpdatedState(onSelectClip)
    val latestOnDeselectAll by rememberUpdatedState(onDeselectAll)
    val latestOnBeginGestureEdit by rememberUpdatedState(onBeginGestureEdit)
    val latestOnCommitGestureEdit by rememberUpdatedState(onCommitGestureEdit)
    val latestOnUpdateTransform by rememberUpdatedState(onUpdateSelectedTransform)
    val latestOnUpdateVectorEndpoint by rememberUpdatedState(onUpdateVectorEndpoint)
    val latestOnUpdateCamera by rememberUpdatedState(onUpdateCamera)
    val latestOnOrbitCamera by rememberUpdatedState(onOrbitCamera)
    val latestOnZoomCamera by rememberUpdatedState(onZoomCamera)
    val latestOnPanCamera by rememberUpdatedState(onPanCamera)
    val latestOnAddStroke by rememberUpdatedState(onAddStroke)
    val latestOnEraseStroke by rememberUpdatedState(onEraseStroke)
    val latestOnAutoKeyframeFeedback by rememberUpdatedState(onAutoKeyframeFeedback)

    BoxWithConstraints(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        val aspect = 16f / 9f
        val availableAspect = if (maxHeight > 0.dp) maxWidth / maxHeight else aspect
        val fitModifier = if (availableAspect >= aspect) {
            Modifier.fillMaxHeight().aspectRatio(aspect, matchHeightConstraintsFirst = true)
        } else {
            Modifier.fillMaxWidth().aspectRatio(aspect, matchHeightConstraintsFirst = false)
        }

        val canvasBorder = if (isSketchingNow) {
            BorderStroke(2.dp, MathPalette.Blue)
        } else {
            BorderStroke(1.dp, CanvasBezel)
        }

        val canvasGestureModifier = if (isSketchingNow && selectedClip != null) {
            Modifier.pointerInput(selectedClip.id, isSketchingNow, activeDrawTool) {
                detectDragGestures(
                    onDragStart = { offset ->
                        val w = size.width
                        val h = size.height
                        if (w <= 0 || h <= 0) return@detectDragGestures
                        val t = timeState.value
                        val proj = latestProject
                        val sel = latestSelectedClip ?: return@detectDragGestures
                        val params = ParameterEngine.evaluateParameters(proj.parameters, t)
                        val clipMap = proj.clips.associateBy { it.id }
                        val worldTransform = HierarchyResolver.resolveWorldTransform(
                            clip = sel,
                            clipMap = clipMap,
                            timeSec = t,
                            t = t.toDouble(),
                            params = params,
                            expressionCache = expressionCache
                        ).toEvaluatedTransform()
                        val cam = KeyframeEvaluator.evaluateCamera(
                            proj.cameraKeyframes,
                            t,
                            CameraState(
                                centerX = proj.cameraCenterX,
                                centerY = proj.cameraCenterY,
                                zoom = proj.cameraZoom,
                                pitchDeg = proj.cameraPitchDeg,
                                yawDeg = proj.cameraYawDeg,
                                perspectiveStrength = proj.cameraPerspectiveStrength
                            )
                        )
                        val mapper = WorldCoordinateMapper(w, h, cam, is3DMode = proj.is3DMode)
                        val (wx, wy) = mapper.screenToWorldOnXYPlane(offset.x, offset.y)
                        val (lx, ly) = InkStrokeMath.worldToClipLocal(wx, wy, worldTransform)

                        when (latestDrawTool) {
                            DrawToolMode.ERASER -> {
                                val drawing = sel.mathObject as? MathObject.FreehandDrawing ?: return@detectDragGestures
                                InkStrokeMath.hitTestStroke(lx, ly, drawing.strokes)?.let { hitId ->
                                    latestOnEraseStroke(sel.id, hitId)
                                }
                            }
                            DrawToolMode.FREEHAND -> {
                                draftPoints.clear()
                                InkStrokeMath.appendFilteredPoint(draftPoints, lx, ly)
                                activeDraftStroke = InkStroke(
                                    points = draftPoints.toList(),
                                    colorHex = latestInkColorHex,
                                    widthScale = latestInkWidthScale,
                                    brushStyle = latestBrushStyle
                                )
                            }
                            DrawToolMode.STRAIGHT_LINE, DrawToolMode.ARROW -> {
                                dragStartLocal = lx to ly
                                activeDraftStroke = InkStroke(
                                    points = listOf(lx, ly, lx, ly),
                                    colorHex = latestInkColorHex,
                                    widthScale = latestInkWidthScale,
                                    brushStyle = latestBrushStyle,
                                    hasArrowHead = latestDrawTool == DrawToolMode.ARROW
                                )
                            }
                        }
                    },
                    onDrag = { change, _ ->
                        change.consume()
                        val w = size.width
                        val h = size.height
                        if (w <= 0 || h <= 0) return@detectDragGestures
                        val t = timeState.value
                        val proj = latestProject
                        val sel = latestSelectedClip ?: return@detectDragGestures
                        val params = ParameterEngine.evaluateParameters(proj.parameters, t)
                        val clipMap = proj.clips.associateBy { it.id }
                        val worldTransform = HierarchyResolver.resolveWorldTransform(
                            clip = sel,
                            clipMap = clipMap,
                            timeSec = t,
                            t = t.toDouble(),
                            params = params,
                            expressionCache = expressionCache
                        ).toEvaluatedTransform()
                        val cam = KeyframeEvaluator.evaluateCamera(
                            proj.cameraKeyframes,
                            t,
                            CameraState(
                                centerX = proj.cameraCenterX,
                                centerY = proj.cameraCenterY,
                                zoom = proj.cameraZoom,
                                pitchDeg = proj.cameraPitchDeg,
                                yawDeg = proj.cameraYawDeg,
                                perspectiveStrength = proj.cameraPerspectiveStrength
                            )
                        )
                        val mapper = WorldCoordinateMapper(w, h, cam, is3DMode = proj.is3DMode)
                        val (wx, wy) = mapper.screenToWorldOnXYPlane(change.position.x, change.position.y)
                        val (lx, ly) = InkStrokeMath.worldToClipLocal(wx, wy, worldTransform)

                        when (latestDrawTool) {
                            DrawToolMode.ERASER -> {
                                val drawing = sel.mathObject as? MathObject.FreehandDrawing ?: return@detectDragGestures
                                InkStrokeMath.hitTestStroke(lx, ly, drawing.strokes)?.let { hitId ->
                                    latestOnEraseStroke(sel.id, hitId)
                                }
                            }
                            DrawToolMode.FREEHAND -> {
                                InkStrokeMath.appendFilteredPoint(draftPoints, lx, ly)
                                activeDraftStroke = activeDraftStroke?.copy(points = draftPoints.toList())
                            }
                            DrawToolMode.STRAIGHT_LINE, DrawToolMode.ARROW -> {
                                val (sx, sy) = dragStartLocal ?: return@detectDragGestures
                                activeDraftStroke = activeDraftStroke?.copy(points = listOf(sx, sy, lx, ly))
                            }
                        }
                    },
                    onDragEnd = {
                        val sel = latestSelectedClip
                        val finished = activeDraftStroke
                        activeDraftStroke = null
                        dragStartLocal = null
                        if (sel != null && finished != null && finished.points.size >= 2) {
                            val drawing = sel.mathObject as? MathObject.FreehandDrawing
                            val finalPts = if (latestDrawTool == DrawToolMode.FREEHAND) {
                                InkStrokeMath.smoothStrokePoints(
                                    rawPoints = finished.points,
                                    iterations = 2,
                                    strength = drawing?.smoothingStrength ?: 0.6f
                                )
                            } else {
                                finished.points
                            }
                            latestOnAddStroke(sel.id, finished.copy(points = finalPts))
                        }
                        draftPoints.clear()
                    },
                    onDragCancel = {
                        activeDraftStroke = null
                        dragStartLocal = null
                        draftPoints.clear()
                    }
                )
            }
        } else {
            Modifier.pointerInput(isSketchingNow) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val w = size.width
                    val h = size.height
                    if (w <= 0 || h <= 0) return@awaitEachGesture

                    val proj = latestProject
                    val t = timeState.value
                    val selClip = latestSelectedClip?.takeIf {
                        t >= it.startSec && t <= it.endSec && it.isVisible && !it.isLocked
                    }
                            val params = ParameterEngine.evaluateParameters(proj.parameters, t)
                            val usesHierarchyOrPath = selClip != null &&
                                (selClip.parentClipId.isNotBlank() || selClip.followPathClipId.isNotBlank())
                            val gestureClipMap = if (usesHierarchyOrPath) {
                                proj.clips.associateBy { it.id }
                            } else {
                                emptyMap()
                            }
                            fun dispatchWorldTransform(wx: Float, wy: Float, wScale: Float, wRot: Float) {
                                if (usesHierarchyOrPath && selClip != null) {
                                    val local = HierarchyResolver.worldToLocalTransform(
                                        worldX = wx,
                                        worldY = wy,
                                        worldScale = wScale,
                                        worldRotationDeg = wRot,
                                        clip = selClip,
                                        clipMap = gestureClipMap,
                                        timeSec = t,
                                        t = t.toDouble(),
                                        params = params,
                                        expressionCache = expressionCache
                                    )
                                    latestOnUpdateTransform(local.x, local.y, local.scale, local.rotationDeg)
                                } else {
                                    latestOnUpdateTransform(wx, wy, wScale, wRot)
                                }
                            }
                            val camSel = latestCameraSelected
                            val startCam = KeyframeEvaluator.evaluateCamera(
                                proj.cameraKeyframes,
                                t,
                                CameraState(
                                    centerX = proj.cameraCenterX,
                                    centerY = proj.cameraCenterY,
                                    zoom = proj.cameraZoom,
                                    pitchDeg = proj.cameraPitchDeg,
                                    yawDeg = proj.cameraYawDeg,
                                    perspectiveStrength = proj.cameraPerspectiveStrength
                                )
                            )
                            val startMapper = WorldCoordinateMapper(w, h, startCam, is3DMode = proj.is3DMode)
                            val ox = startMapper.worldToScreenX(0f)
                            val oy = startMapper.worldToScreenY(0f)
                            val downWorldXY = startMapper.screenToWorldOnXYPlane(down.position.x, down.position.y)

                            val startGeom = if (selClip != null && !camSel) {
                                CanvasHitTester.computeClipOverlayGeometry(
                                    clip = selClip,
                                    mapper = startMapper,
                                    timeSec = t,
                                    latexBitmapCache = latexCache,
                                    project = proj,
                                    expressionCache = expressionCache,
                                    params = params,
                                    minVectorTouchPadPx = nearClipPadPx,
                                    rotationHandleOffsetPx = rotHandleOffsetPx
                                )
                            } else null

                            val isLockedAngleArc = (selClip?.mathObject as? MathObject.AngleArc)?.let { arc ->
                                arc.vectorAClipId.isNotBlank() && arc.vectorBClipId.isNotBlank()
                            } ?: false

                            var initialCandidate = CanvasGestureMode.UNDECIDED
                            var isNearClip = false
                            if (startGeom != null) {
                                val dxStart = down.position.x
                                val dyStart = down.position.y
                                val corners = listOf(
                                    startGeom.topLeft,
                                    startGeom.topRight,
                                    startGeom.bottomRight,
                                    startGeom.bottomLeft
                                )
                                initialCandidate = when {
                                    startGeom.vectorStart != null &&
                                        !startGeom.isFormulaLinkedVector &&
                                        hypot(dxStart - startGeom.vectorStart.x, dyStart - startGeom.vectorStart.y) <= handleHitRadiusPx ->
                                        CanvasGestureMode.VECTOR_START
                                    startGeom.vectorEnd != null &&
                                        !startGeom.isFormulaLinkedVector &&
                                        hypot(dxStart - startGeom.vectorEnd.x, dyStart - startGeom.vectorEnd.y) <= handleHitRadiusPx ->
                                        CanvasGestureMode.VECTOR_END
                                    !isLockedAngleArc &&
                                        hypot(dxStart - startGeom.rotationHandle.x, dyStart - startGeom.rotationHandle.y) <= handleHitRadiusPx ->
                                        CanvasGestureMode.ROTATE_HANDLE
                                    !isLockedAngleArc &&
                                        corners.any { c -> hypot(dxStart - c.x, dyStart - c.y) <= handleHitRadiusPx } ->
                                        CanvasGestureMode.SCALE_CORNER
                                    else -> {
                                        isNearClip = CanvasHitTester.isTapNearClip(
                                            tapX = dxStart,
                                            tapY = dyStart,
                                            clip = selClip!!,
                                            project = proj,
                                            timeSec = t,
                                            mapper = startMapper,
                                            latexBitmapCache = latexCache,
                                            expressionCache = expressionCache,
                                            params = params,
                                            paddingPx = nearClipPadPx
                                        )
                                        CanvasGestureMode.UNDECIDED
                                    }
                                }
                            }

                            var mode = if (
                                initialCandidate == CanvasGestureMode.VECTOR_START ||
                                initialCandidate == CanvasGestureMode.VECTOR_END ||
                                initialCandidate == CanvasGestureMode.ROTATE_HANDLE ||
                                initialCandidate == CanvasGestureMode.SCALE_CORNER
                            ) {
                                initialCandidate
                            } else {
                                CanvasGestureMode.UNDECIDED
                            }

                            val startTf = startGeom?.transform
                            val startWorldCenter = if (startTf != null) {
                                CanvasHitTester.worldCenterForTransform(
                                    startTf.x,
                                    startTf.y,
                                    startTf.scale,
                                    startTf.rotationDeg,
                                    startGeom.localCenterWorldX,
                                    startGeom.localCenterWorldY
                                )
                            } else {
                                0f to 0f
                            }
                            val startCenterScreen = Offset(
                                startMapper.worldToScreenX(startWorldCenter.first),
                                startMapper.worldToScreenY(startWorldCenter.second)
                            )
                            val startPointerAngleDeg = Math.toDegrees(
                                atan2(
                                    (down.position.y - startCenterScreen.y).toDouble(),
                                    (down.position.x - startCenterScreen.x).toDouble()
                                )
                            ).toFloat()
                            val startCornerDistPx = hypot(
                                down.position.x - startCenterScreen.x,
                                down.position.y - startCenterScreen.y
                            ).coerceAtLeast(16f)

                            var curScale = startTf?.scale ?: 1f
                            var curRotDeg = startTf?.rotationDeg ?: 0f
                            var curWorldCx = startWorldCenter.first
                            var curWorldCy = startWorldCenter.second
                            var curCamX = startCam.centerX
                            var curCamY = startCam.centerY
                            var curCamZoom = startCam.zoom
                            var curCamPitch = startCam.pitchDeg
                            var curCamYaw = startCam.yawDeg
                            var prevCentroid3D = Offset.Zero
                            var prevSpread3D = 0f

                            val touchSlop = viewConfiguration.touchSlop
                            var movedPastSlop = false
                            var sawMultiTouch = false
                            var gestureBegun = false
                            var didMutate = false

                            fun ensureGestureStarted() {
                                if (!gestureBegun) {
                                    gestureBegun = true
                                    latestOnBeginGestureEdit()
                                }
                            }

                            try {
                                while (true) {
                                    val event = awaitPointerEvent()
                                    val pressed = event.changes.filter { it.pressed }
                                    if (pressed.isEmpty()) break

                                    val totalMoveFromDown = hypot(
                                        pressed.first().position.x - down.position.x,
                                        pressed.first().position.y - down.position.y
                                    )
                                    if (!movedPastSlop && totalMoveFromDown > touchSlop) {
                                        movedPastSlop = true
                                    }

                                    if (pressed.size >= 2) {
                                        sawMultiTouch = true
                                        if (selClip != null && !camSel) {
                                            if (mode != CanvasGestureMode.MULTI_CLIP_TRANSFORM) {
                                                mode = CanvasGestureMode.MULTI_CLIP_TRANSFORM
                                                ensureGestureStarted()
                                            }
                                        } else {
                                            if (mode != CanvasGestureMode.CAMERA_PAN_ZOOM) {
                                                mode = CanvasGestureMode.CAMERA_PAN_ZOOM
                                                val p0 = pressed[0].position
                                                val p1 = pressed[1].position
                                                prevCentroid3D = (p0 + p1) * 0.5f
                                                prevSpread3D = hypot(p1.x - p0.x, p1.y - p0.y)
                                                ensureGestureStarted()
                                            }
                                        }
                                    } else if (mode == CanvasGestureMode.UNDECIDED && movedPastSlop) {
                                        mode = when {
                                            (selClip == null || camSel) && proj.is3DMode -> {
                                                ensureGestureStarted()
                                                CanvasGestureMode.CAMERA_ORBIT_3D
                                            }
                                            selClip == null || camSel -> {
                                                ensureGestureStarted()
                                                CanvasGestureMode.CAMERA_PAN_ZOOM
                                            }
                                            isNearClip -> {
                                                ensureGestureStarted()
                                                CanvasGestureMode.DRAG_CLIP
                                            }
                                            else -> CanvasGestureMode.UNDECIDED
                                        }
                                    } else if (
                                        (mode == CanvasGestureMode.VECTOR_START ||
                                            mode == CanvasGestureMode.VECTOR_END ||
                                            mode == CanvasGestureMode.ROTATE_HANDLE ||
                                            mode == CanvasGestureMode.SCALE_CORNER) &&
                                        movedPastSlop
                                    ) {
                                        ensureGestureStarted()
                                    }

                                    when (mode) {
                                        CanvasGestureMode.VECTOR_START,
                                        CanvasGestureMode.VECTOR_END -> {
                                            if (selClip != null && startGeom != null && movedPastSlop) {
                                                val pt = pressed.first().position
                                                val scale = startGeom.transform.scale.coerceAtLeast(0.05f)
                                                val (localX, localY) = if (proj.is3DMode) {
                                                    val (wx, wy) = startMapper.screenToWorldOnXYPlane(pt.x, pt.y)
                                                    val rad = Math.toRadians(startGeom.transform.rotationDeg.toDouble())
                                                    val cosA = kotlin.math.cos(rad).toFloat()
                                                    val sinA = kotlin.math.sin(rad).toFloat()
                                                    val dxW = (wx - startGeom.transform.x) / scale
                                                    val dyW = (wy - startGeom.transform.y) / scale
                                                    (dxW * cosA - dyW * sinA) to (dxW * sinA + dyW * cosA)
                                                } else {
                                                    val unrot = CanvasHitTester.rotateScreenPoint(
                                                        pt.x,
                                                        pt.y,
                                                        startGeom.pivotX,
                                                        startGeom.pivotY,
                                                        -startGeom.rotationDeg
                                                    )
                                                    val rawSx = ox + (unrot.x - startGeom.pivotX) / scale
                                                    val rawSy = oy + (unrot.y - startGeom.pivotY) / scale
                                                    startMapper.screenToWorldX(rawSx) to startMapper.screenToWorldY(rawSy)
                                                }
                                                val isStart = mode == CanvasGestureMode.VECTOR_START
                                                latestOnUpdateVectorEndpoint(selClip.id, isStart, localX, localY)
                                                didMutate = true
                                                hudState = GestureHudState(
                                                    isActive = true,
                                                    text = if (isStart) {
                                                        "Start: (${formatHud1(localX)}, ${formatHud1(localY)})"
                                                    } else {
                                                        "Tip: (${formatHud1(localX)}, ${formatHud1(localY)})"
                                                    }
                                                )
                                                event.changes.forEach { it.consume() }
                                            }
                                        }

                                        CanvasGestureMode.ROTATE_HANDLE -> {
                                            if (startTf != null && startGeom != null && movedPastSlop) {
                                                val pt = pressed.first().position
                                                val curAngleDeg = Math.toDegrees(
                                                    atan2(
                                                        (pt.y - startCenterScreen.y).toDouble(),
                                                        (pt.x - startCenterScreen.x).toDouble()
                                                    )
                                                ).toFloat()
                                                val deltaDeg = normalizeAngleDeg(curAngleDeg - startPointerAngleDeg)
                                                val rawRot = normalizeAngleDeg(startTf.rotationDeg + deltaDeg)
                                                val snappedRot = snapAngleIfClose(rawRot)
                                                val (newTx, newTy) = CanvasHitTester.transformPositionForWorldCenter(
                                                    startWorldCenter.first,
                                                    startWorldCenter.second,
                                                    startTf.scale,
                                                    snappedRot,
                                                    startGeom.localCenterWorldX,
                                                    startGeom.localCenterWorldY
                                                )
                                                dispatchWorldTransform(newTx, newTy, startTf.scale, snappedRot)
                                                didMutate = true
                                                hudState = GestureHudState(
                                                    isActive = true,
                                                    text = "Angle: ${snappedRot.roundToInt()}°"
                                                )
                                                event.changes.forEach { it.consume() }
                                            }
                                        }

                                        CanvasGestureMode.SCALE_CORNER -> {
                                            if (startTf != null && startGeom != null && movedPastSlop) {
                                                val pt = pressed.first().position
                                                val curDist = hypot(
                                                    pt.x - startCenterScreen.x,
                                                    pt.y - startCenterScreen.y
                                                )
                                                val newScale = (startTf.scale * (curDist / startCornerDistPx))
                                                    .coerceIn(0.15f, 6.0f)
                                                val (newTx, newTy) = CanvasHitTester.transformPositionForWorldCenter(
                                                    startWorldCenter.first,
                                                    startWorldCenter.second,
                                                    newScale,
                                                    startTf.rotationDeg,
                                                    startGeom.localCenterWorldX,
                                                    startGeom.localCenterWorldY
                                                )
                                                dispatchWorldTransform(newTx, newTy, newScale, startTf.rotationDeg)
                                                didMutate = true
                                                hudState = GestureHudState(
                                                    isActive = true,
                                                    text = "Scale: ${formatHud2(newScale)}x"
                                                )
                                                event.changes.forEach { it.consume() }
                                            }
                                        }

                                        CanvasGestureMode.DRAG_CLIP -> {
                                            if (startTf != null && startGeom != null) {
                                                val pt = pressed.first().position
                                                val (rawCx, rawCy) = if (proj.is3DMode) {
                                                    val ptWorld = startMapper.screenToWorldOnXYPlane(pt.x, pt.y)
                                                    val dxW = ptWorld.first - downWorldXY.first
                                                    val dyW = ptWorld.second - downWorldXY.second
                                                    (startWorldCenter.first + dxW) to (startWorldCenter.second + dyW)
                                                } else {
                                                    val dxPx = pt.x - down.position.x
                                                    val dyPx = pt.y - down.position.y
                                                    (startWorldCenter.first + dxPx / startMapper.pixelsPerUnit) to
                                                        (startWorldCenter.second - dyPx / startMapper.pixelsPerUnit)
                                                }
                                                val snapX = abs(rawCx) <= 0.12f
                                                val snapY = abs(rawCy) <= 0.12f
                                                val snappedCx = if (snapX) 0f else rawCx
                                                val snappedCy = if (snapY) 0f else rawCy
                                                val (newTx, newTy) = CanvasHitTester.transformPositionForWorldCenter(
                                                    snappedCx,
                                                    snappedCy,
                                                    startTf.scale,
                                                    startTf.rotationDeg,
                                                    startGeom.localCenterWorldX,
                                                    startGeom.localCenterWorldY
                                                )
                                                dispatchWorldTransform(newTx, newTy, startTf.scale, startTf.rotationDeg)
                                                didMutate = true
                                                hudState = GestureHudState(
                                                    isActive = true,
                                                    text = "X: ${formatHud1(snappedCx)}  Y: ${formatHud1(snappedCy)}",
                                                    snapX = snapX,
                                                    snapY = snapY
                                                )
                                                event.changes.forEach { it.consume() }
                                            }
                                        }

                                        CanvasGestureMode.MULTI_CLIP_TRANSFORM -> {
                                            if (startGeom != null) {
                                                val zoomFactor = event.calculateZoom()
                                                val rotDelta = event.calculateRotation()
                                                val panDelta = event.calculatePan()
                                                curScale = (curScale * zoomFactor).coerceIn(0.15f, 6.0f)
                                                curRotDeg = normalizeAngleDeg(curRotDeg + rotDelta)
                                                curWorldCx += panDelta.x / startMapper.pixelsPerUnit
                                                curWorldCy -= panDelta.y / startMapper.pixelsPerUnit
                                                val (newTx, newTy) = CanvasHitTester.transformPositionForWorldCenter(
                                                    curWorldCx,
                                                    curWorldCy,
                                                    curScale,
                                                    curRotDeg,
                                                    startGeom.localCenterWorldX,
                                                    startGeom.localCenterWorldY
                                                )
                                                dispatchWorldTransform(newTx, newTy, curScale, curRotDeg)
                                                didMutate = true
                                                hudState = GestureHudState(
                                                    isActive = true,
                                                    text = "Scale: ${formatHud2(curScale)}x  Angle: ${curRotDeg.roundToInt()}°"
                                                )
                                                event.changes.forEach { it.consume() }
                                            }
                                        }

                                        CanvasGestureMode.CAMERA_ORBIT_3D -> {
                                            if (pressed.size == 1) {
                                                val change = pressed.first()
                                                val delta = change.position - change.previousPosition
                                                if (delta != Offset.Zero) {
                                                    change.consume()
                                                    val dYaw = delta.x * 0.35f
                                                    val dPitch = delta.y * 0.35f
                                                    curCamYaw = normalizeAngleDeg(curCamYaw + dYaw)
                                                    curCamPitch = (curCamPitch + dPitch).coerceIn(0f, 88f)
                                                    latestOnOrbitCamera(dYaw, dPitch)
                                                    didMutate = true
                                                    hudState = GestureHudState(
                                                        isActive = true,
                                                        text = "Orbit: Yaw ${curCamYaw.roundToInt()}°  Pitch ${curCamPitch.roundToInt()}°"
                                                    )
                                                }
                                            }
                                        }

                                        CanvasGestureMode.CAMERA_PAN_ZOOM -> {
                                            if (proj.is3DMode && pressed.size >= 2) {
                                                val p0 = pressed[0].position
                                                val p1 = pressed[1].position
                                                val centroid = (p0 + p1) * 0.5f
                                                val spread = hypot(p1.x - p0.x, p1.y - p0.y)
                                                if (prevSpread3D > 1f) {
                                                    pressed.forEach { it.consume() }
                                                    val zoomFactor = (spread / prevSpread3D).coerceIn(0.85f, 1.15f)
                                                    curCamZoom = (curCamZoom * zoomFactor).coerceIn(0.3f, 6.0f)
                                                    latestOnZoomCamera(zoomFactor)

                                                    val panDelta = centroid - prevCentroid3D
                                                    val curPpu = (h.toFloat() / WorldCoordinateMapper.DEFAULT_WORLD_HEIGHT) * curCamZoom
                                                    val dxW = panDelta.x / curPpu
                                                    val dyW = -panDelta.y / curPpu
                                                    curCamX = (curCamX - dxW).coerceIn(-12f, 12f)
                                                    curCamY = (curCamY - dyW).coerceIn(-12f, 12f)
                                                    latestOnPanCamera(dxW, dyW)
                                                    didMutate = true
                                                    hudState = GestureHudState(
                                                        isActive = true,
                                                        text = "Camera: ${formatHud2(curCamZoom)}x  (${formatHud1(curCamX)}, ${formatHud1(curCamY)})"
                                                    )
                                                }
                                                prevCentroid3D = centroid
                                                prevSpread3D = spread
                                            } else {
                                                val zoomFactor = event.calculateZoom()
                                                val panDelta = event.calculatePan()
                                                if (abs(zoomFactor - 1f) > 1e-4f || panDelta != Offset.Zero) {
                                                    curCamZoom = (curCamZoom * zoomFactor).coerceIn(0.3f, 6.0f)
                                                    val curPpu = (h.toFloat() / WorldCoordinateMapper.DEFAULT_WORLD_HEIGHT) * curCamZoom
                                                    curCamX = (curCamX - panDelta.x / curPpu).coerceIn(-12f, 12f)
                                                    curCamY = (curCamY + panDelta.y / curPpu).coerceIn(-12f, 12f)
                                                    latestOnUpdateCamera(curCamX, curCamY, curCamZoom)
                                                    didMutate = true
                                                    hudState = GestureHudState(
                                                        isActive = true,
                                                        text = "Camera: ${formatHud2(curCamZoom)}x  (${formatHud1(curCamX)}, ${formatHud1(curCamY)})"
                                                    )
                                                    event.changes.forEach { it.consume() }
                                                }
                                            }
                                        }

                                        CanvasGestureMode.UNDECIDED -> Unit
                                    }
                                }

                                // Single tap selection / deselection
                                if (!movedPastSlop && !sawMultiTouch) {
                                    val hitId = CanvasHitTester.hitTest(
                                        tapX = down.position.x,
                                        tapY = down.position.y,
                                        project = proj,
                                        timeSec = t,
                                        mapper = startMapper,
                                        latexBitmapCache = latexCache,
                                        expressionCache = expressionCache,
                                        touchTolerancePx = tapTolerancePx
                                    )
                                    if (hitId != null) {
                                        latestOnSelectClip(hitId)
                                    } else {
                                        latestOnDeselectAll()
                                    }
                                } else if (didMutate) {
                                    val shouldShowAutoKf = when (mode) {
                                        CanvasGestureMode.CAMERA_PAN_ZOOM,
                                        CanvasGestureMode.CAMERA_ORBIT_3D -> proj.cameraKeyframes.isNotEmpty()
                                        CanvasGestureMode.DRAG_CLIP,
                                        CanvasGestureMode.SCALE_CORNER,
                                        CanvasGestureMode.ROTATE_HANDLE,
                                        CanvasGestureMode.MULTI_CLIP_TRANSFORM -> selClip?.keyframes?.isNotEmpty() == true
                                        else -> false
                                    }
                                    if (shouldShowAutoKf) {
                                        latestOnAutoKeyframeFeedback(t)
                                    }
                                }
                            } finally {
                                if (gestureBegun) {
                                    latestOnCommitGestureEdit()
                                }
                                hudState = GestureHudState()
                            }
                        }
                    }
        }

        Box(
            modifier = fitModifier
                .clip(RoundedCornerShape(10.dp))
                .border(canvasBorder, RoundedCornerShape(10.dp))
                .background(Color(canvasBackgroundHex))
        ) {
            // Exact 16:9 Canvas with Draw Mode or Multi-Touch Pointer Input
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .then(canvasGestureModifier)
            ) {
                drawIntoCanvas { canvas ->
                    renderer.renderFrame(
                        canvas = canvas.nativeCanvas,
                        width = size.width.toInt(),
                        height = size.height.toInt(),
                        project = project,
                        timeSec = timeState.value,
                        backgroundColorHex = canvasBackgroundHex,
                        surface3DDetailCap = preview3DDetailCap,
                        draftClipId = if (isSketchingNow) selectedClip?.id else null,
                        draftStroke = if (isSketchingNow) activeDraftStroke else null
                    )
                }
            }

            // Preview-only Selection Overlay, Snap Guidelines, Live HUD & Feedback Toast
            CanvasSelectionOverlay(
                project = project,
                selectedClip = if (isSketchingNow) null else selectedClip,
                isCameraSelected = isCameraSelected,
                timeState = timeState,
                latexCache = latexCache,
                expressionCache = expressionCache,
                nearClipPadPx = nearClipPadPx,
                hudState = hudState,
                feedbackPillText = feedbackPillText,
                rotationHandleOffsetPx = rotHandleOffsetPx
            )

            // Empty-state beginner guidance
            if (project.clips.isEmpty()) {
                Text(
                    text = "Your canvas is ready — tap any tile on the right to add a Graph, Equation, or Grid.",
                    color = TextSecondary,
                    fontSize = 12.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(horizontal = 24.dp)
                )
            }
        }
    }
}

@Composable
private fun DrawModeToolbar(
    activeDrawTool: DrawToolMode,
    canUndoStroke: Boolean,
    onSelectTool: (DrawToolMode) -> Unit,
    onUndoStroke: () -> Unit,
    onDoneDrawing: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(50),
        color = CardSurface,
        border = BorderStroke(0.5.dp, MathPalette.Blue.copy(alpha = 0.6f)),
        modifier = Modifier.height(36.dp)
    ) {
        Row(
            modifier = Modifier
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            val tools = listOf(
                Triple(DrawToolMode.FREEHAND, Icons.Rounded.Gesture, "Freehand"),
                Triple(DrawToolMode.STRAIGHT_LINE, Icons.Rounded.HorizontalRule, "Line"),
                Triple(DrawToolMode.ARROW, Icons.Rounded.NorthEast, "Arrow"),
                Triple(DrawToolMode.ERASER, Icons.Rounded.AutoFixOff, "Eraser")
            )
            tools.forEach { (mode, icon, label) ->
                val selected = activeDrawTool == mode
                IconButton(
                    onClick = { onSelectTool(mode) },
                    modifier = Modifier.size(30.dp)
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = label,
                        tint = if (selected) MathPalette.Blue else TextSecondary,
                        modifier = Modifier.size(17.dp)
                    )
                }
            }
            IconButton(
                onClick = onUndoStroke,
                enabled = canUndoStroke,
                modifier = Modifier.size(30.dp)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.Undo,
                    contentDescription = "Undo Stroke",
                    tint = if (canUndoStroke) TextPrimary else TextMuted,
                    modifier = Modifier.size(17.dp)
                )
            }
            Spacer(Modifier.width(4.dp))
            Button(
                onClick = onDoneDrawing,
                shape = RoundedCornerShape(50),
                colors = ButtonDefaults.buttonColors(
                    containerColor = AccentPrimary,
                    contentColor = AccentPrimaryOnDark
                ),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 2.dp),
                modifier = Modifier.height(26.dp)
            ) {
                Text(
                    text = "✓ Done Drawing",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1
                )
            }
        }
    }
}

// =============================================================================
// Dedicated Stage Transport Strip (36.dp Floating Pill Dock below 16:9 Canvas)
// =============================================================================
@Composable
private fun StageTransportStrip(
    project: MathProject,
    timeState: State<Float>,
    isPlaying: Boolean,
    selectedClip: MathClip?,
    isCameraSelected: Boolean,
    isRecordingVoiceover: Boolean,
    recordingElapsedSec: Float,
    recordingAmplitude: Float,
    onResetToStart: () -> Unit,
    onTogglePlay: () -> Unit,
    onToggleQuickKeyframe: () -> Unit,
    onPrevKeyframe: () -> Unit,
    onNextKeyframe: () -> Unit,
    onResetCameraView: () -> Unit,
    onEnterFullscreen: () -> Unit,
    onStopVoiceover: () -> Unit
) {
    AnimatedContent(
        targetState = isRecordingVoiceover,
        transitionSpec = { fadeIn(tween(150)) togetherWith fadeOut(tween(150)) },
        label = "transportStripMode"
    ) { recording ->
        if (recording) {
            val pulseTransition = rememberInfiniteTransition(label = "recPulse")
            val dotAlpha by pulseTransition.animateFloat(
                initialValue = 1f,
                targetValue = 0.25f,
                animationSpec = infiniteRepeatable(
                    animation = tween(550),
                    repeatMode = RepeatMode.Reverse
                ),
                label = "dotAlpha"
            )
            Surface(
                shape = RoundedCornerShape(50),
                color = Color(0xFF281216),
                border = BorderStroke(0.5.dp, MathPalette.Red.copy(alpha = 0.65f)),
                modifier = Modifier
                    .height(36.dp)
                    .widthIn(min = 260.dp, max = 420.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(9.dp)
                            .alpha(dotAlpha)
                            .clip(CircleShape)
                            .background(MathPalette.Red)
                    )
                    Text(
                        text = "REC ${formatTimecode(recordingElapsedSec)}",
                        color = TextPrimary,
                        style = TextStyle(
                            fontFamily = FontFamily.Monospace,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            fontFeatureSettings = "tnum"
                        )
                    )

                    // Live amplitude visualizer bars
                    Canvas(
                        modifier = Modifier
                            .weight(1f)
                            .height(16.dp)
                    ) {
                        val barCount = 16
                        val gap = 2.dp.toPx()
                        val barW = ((size.width - gap * (barCount - 1)) / barCount).coerceAtLeast(2f)
                        val cy = size.height * 0.5f
                        val level = recordingAmplitude.coerceIn(0.05f, 1f)
                        for (i in 0 until barCount) {
                            val wave = 0.45f + 0.55f * abs(kotlin.math.sin((i + recordingElapsedSec * 8f) * 0.7f))
                            val h = (size.height * level * wave).coerceIn(3.dp.toPx(), size.height)
                            val x = i * (barW + gap)
                            drawRoundRect(
                                color = AudioTeal,
                                topLeft = Offset(x, cy - h * 0.5f),
                                size = androidx.compose.ui.geometry.Size(barW, h),
                                cornerRadius = CornerRadius(barW * 0.5f, barW * 0.5f)
                            )
                        }
                    }

                    Surface(
                        onClick = onStopVoiceover,
                        shape = RoundedCornerShape(50),
                        color = MathPalette.Red,
                        modifier = Modifier.height(26.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Stop,
                                contentDescription = "Stop Recording",
                                tint = Color.White,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = "Stop",
                                color = Color.White,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        } else {
            val showKeyframeControls = selectedClip != null || isCameraSelected

            Surface(
                shape = RoundedCornerShape(50),
                color = CardSurface,
                border = BorderStroke(0.5.dp, SubtleDivider),
                modifier = Modifier.height(36.dp)
            ) {
                Row(
                    modifier = Modifier
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    // Reset to 0s
                    Box(
                        modifier = Modifier
                            .size(26.dp)
                            .clip(CircleShape)
                            .clickable(onClick = onResetToStart),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SkipPrevious,
                            contentDescription = "Reset to 0s",
                            tint = TextSecondary,
                            modifier = Modifier.size(17.dp)
                        )
                    }

                    // Highlighted Circular Play / Pause
                    Surface(
                        onClick = onTogglePlay,
                        shape = CircleShape,
                        color = AccentPrimary,
                        modifier = Modifier.size(28.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = if (isPlaying) "Pause" else "Play",
                                tint = AccentPrimaryOnDark,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    // Tabular Monospace Timecode (isolated so only this Text recomposes during playback)
                    TimecodeText(timeState = timeState, durationSec = project.durationSec)

                    // One-Tap Keyframe Controls (when clip or camera selected)
                    if (showKeyframeControls) {
                        KeyframePillGroup(
                            timeState = timeState,
                            selectedClip = selectedClip,
                            isCameraSelected = isCameraSelected,
                            cameraKeyframes = project.cameraKeyframes,
                            onToggleQuickKeyframe = onToggleQuickKeyframe,
                            onPrevKeyframe = onPrevKeyframe,
                            onNextKeyframe = onNextKeyframe
                        )
                    }

                    // Reset View (only visible when camera is panned/zoomed/orbited away from default)
                    CameraResetBadge(
                        project = project,
                        timeState = timeState,
                        onResetCameraView = onResetCameraView
                    )

                    VerticalDivider(
                        thickness = 0.5.dp,
                        color = SubtleDivider,
                        modifier = Modifier.height(18.dp)
                    )

                    // Fullscreen Preview icon
                    Box(
                        modifier = Modifier
                            .size(26.dp)
                            .clip(CircleShape)
                            .clickable(onClick = onEnterFullscreen),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Fullscreen,
                            contentDescription = "Fullscreen Preview",
                            tint = TextPrimary,
                            modifier = Modifier.size(17.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TimecodeText(
    timeState: State<Float>,
    durationSec: Float
) {
    Text(
        text = "${formatTimecode(timeState.value)} / ${formatTimecode(durationSec)}",
        color = TextPrimary,
        style = TextStyle(
            fontFamily = FontFamily.Monospace,
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium,
            fontFeatureSettings = "tnum"
        ),
        maxLines = 1,
        modifier = Modifier.padding(horizontal = 4.dp)
    )
}

@Composable
private fun KeyframePillGroup(
    timeState: State<Float>,
    selectedClip: MathClip?,
    isCameraSelected: Boolean,
    cameraKeyframes: List<CameraKeyframe>,
    onToggleQuickKeyframe: () -> Unit,
    onPrevKeyframe: () -> Unit,
    onNextKeyframe: () -> Unit
) {
    val hasKeyframeAtPlayhead by remember(selectedClip, isCameraSelected, cameraKeyframes) {
        derivedStateOf {
            val t = timeState.value
            when {
                selectedClip != null -> {
                    val localTime = (t - selectedClip.startTimeSec)
                        .coerceIn(0f, selectedClip.durationSec)
                    selectedClip.keyframes.any {
                        abs(it.timeOffsetSec - localTime) <= EditorViewModel.KEYFRAME_TOLERANCE_SEC
                    }
                }
                isCameraSelected -> {
                    cameraKeyframes.any {
                        abs(it.timeSec - t) <= EditorViewModel.KEYFRAME_TOLERANCE_SEC
                    }
                }
                else -> false
            }
        }
    }
    val hasAnyKeyframes = selectedClip?.keyframes?.isNotEmpty() == true ||
        (isCameraSelected && cameraKeyframes.isNotEmpty())

    VerticalDivider(
        thickness = 0.5.dp,
        color = SubtleDivider,
        modifier = Modifier.height(18.dp)
    )

    if (hasAnyKeyframes) {
        Box(
            modifier = Modifier
                .size(24.dp)
                .clip(CircleShape)
                .clickable(onClick = onPrevKeyframe),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.ChevronLeft,
                contentDescription = "Previous Keyframe",
                tint = TextPrimary,
                modifier = Modifier.size(16.dp)
            )
        }
    }

    Surface(
        onClick = onToggleQuickKeyframe,
        shape = RoundedCornerShape(50),
        color = if (hasKeyframeAtPlayhead) AccentGold else CardSurfaceActive,
        border = BorderStroke(
            0.5.dp,
            if (hasKeyframeAtPlayhead) AccentGold else SubtleDivider
        ),
        modifier = Modifier.height(24.dp)
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 9.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "◆ Key",
                color = if (hasKeyframeAtPlayhead) Color(0xFF1A1400) else TextPrimary,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1
            )
        }
    }

    if (hasAnyKeyframes) {
        Box(
            modifier = Modifier
                .size(24.dp)
                .clip(CircleShape)
                .clickable(onClick = onNextKeyframe),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.ChevronRight,
                contentDescription = "Next Keyframe",
                tint = TextPrimary,
                modifier = Modifier.size(16.dp)
            )
        }
    }
}

@Composable
private fun CameraResetBadge(
    project: MathProject,
    timeState: State<Float>,
    onResetCameraView: () -> Unit
) {
    val isCameraModified by remember(project) {
        derivedStateOf {
            val evaluatedCamera = KeyframeEvaluator.evaluateCamera(
                keyframes = project.cameraKeyframes,
                timeSec = timeState.value,
                baseCamera = CameraState(
                    centerX = project.cameraCenterX,
                    centerY = project.cameraCenterY,
                    zoom = project.cameraZoom,
                    pitchDeg = project.cameraPitchDeg,
                    yawDeg = project.cameraYawDeg,
                    perspectiveStrength = project.cameraPerspectiveStrength
                )
            )
            abs(evaluatedCamera.centerX) > 0.02f ||
                abs(evaluatedCamera.centerY) > 0.02f ||
                abs(evaluatedCamera.zoom - 1f) > 0.02f ||
                (project.is3DMode && (
                    abs(evaluatedCamera.pitchDeg - 55f) > 0.5f ||
                        abs(evaluatedCamera.yawDeg - (-45f)) > 0.5f ||
                        abs(evaluatedCamera.perspectiveStrength - 14f) > 0.25f
                    ))
        }
    }

    if (isCameraModified) {
        VerticalDivider(
            thickness = 0.5.dp,
            color = SubtleDivider,
            modifier = Modifier.height(18.dp)
        )

        Box(
            modifier = Modifier
                .size(26.dp)
                .clip(CircleShape)
                .background(AccentPrimary.copy(alpha = 0.14f))
                .clickable(onClick = onResetCameraView),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.CenterFocusStrong,
                contentDescription = "Reset Camera View",
                tint = AccentPrimary,
                modifier = Modifier.size(15.dp)
            )
        }
    }
}

@SuppressLint("UnusedBoxWithConstraintsScope")
@Composable
private fun FullscreenPreviewStage(
    renderer: MathSceneRenderer,
    project: MathProject,
    timeState: State<Float>,
    isPlaying: Boolean,
    canvasBackgroundHex: Long,
    preview3DDetailCap: Int,
    onTogglePlay: () -> Unit,
    onSeek: (Float) -> Unit,
    onExitFullscreen: () -> Unit
) {
    var showOverlay by remember { mutableStateOf(true) }
    var interactionToken by remember { mutableIntStateOf(0) }

    LaunchedEffect(showOverlay, isPlaying, interactionToken) {
        if (showOverlay && isPlaying) {
            delay(2800L)
            showOverlay = false
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(StudioBlack)
            .displayCutoutPadding()
            .pointerInput(Unit) {
                detectTapGestures {
                    showOverlay = !showOverlay
                    interactionToken++
                }
            },
        contentAlignment = Alignment.Center
    ) {
        BoxWithConstraints(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            val aspect = 16f / 9f
            val availableAspect = if (maxHeight > 0.dp) maxWidth / maxHeight else aspect
            val fitModifier = if (availableAspect >= aspect) {
                Modifier.fillMaxHeight().aspectRatio(aspect, matchHeightConstraintsFirst = true)
            } else {
                Modifier.fillMaxWidth().aspectRatio(aspect, matchHeightConstraintsFirst = false)
            }

            Canvas(modifier = fitModifier.background(Color(canvasBackgroundHex))) {
                drawIntoCanvas { canvas ->
                    renderer.renderFrame(
                        canvas = canvas.nativeCanvas,
                        width = size.width.toInt(),
                        height = size.height.toInt(),
                        project = project,
                        timeSec = timeState.value,
                        backgroundColorHex = canvasBackgroundHex,
                        surface3DDetailCap = preview3DDetailCap
                    )
                }
            }
        }

        AnimatedVisibility(
            visible = showOverlay,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 14.dp)
        ) {
            val maxDur = project.durationSec.coerceAtLeast(0.1f)
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = PanelSurface.copy(alpha = 0.85f),
                border = BorderStroke(0.5.dp, SubtleDivider)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        onClick = {
                            interactionToken++
                            onTogglePlay()
                        },
                        shape = CircleShape,
                        color = AccentPrimary,
                        modifier = Modifier.size(34.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = if (isPlaying) "Pause" else "Play",
                                tint = AccentPrimaryOnDark,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }

                    FullscreenTimeBar(
                        timeState = timeState,
                        durationSec = project.durationSec,
                        maxDur = maxDur,
                        onSeek = { next ->
                            interactionToken++
                            onSeek(next)
                        },
                        modifier = Modifier.weight(1f)
                    )

                    StudioIconButton(
                        icon = Icons.Rounded.FullscreenExit,
                        contentDescription = "Exit Fullscreen",
                        onClick = onExitFullscreen,
                        size = 32.dp,
                        iconSize = 18.dp
                    )
                }
            }
        }
    }
}

@Composable
private fun FullscreenTimeBar(
    timeState: State<Float>,
    durationSec: Float,
    maxDur: Float,
    onSeek: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val t = timeState.value
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Slider(
            value = t.coerceIn(0f, maxDur),
            onValueChange = onSeek,
            valueRange = 0f..maxDur,
            colors = SliderDefaults.colors(
                thumbColor = AccentPrimary,
                activeTrackColor = AccentPrimary,
                inactiveTrackColor = CardSurfaceActive
            ),
            modifier = Modifier
                .weight(1f)
                .height(28.dp)
        )

        Text(
            text = "${formatTimecode(t)} / ${formatTimecode(durationSec)}",
            color = TextPrimary,
            style = TextStyle(
                fontFamily = FontFamily.Monospace,
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
                fontFeatureSettings = "tnum"
            )
        )
    }
}

private fun normalizeAngleDeg(deg: Float): Float {
    var d = deg % 360f
    if (d > 180f) d -= 360f
    if (d < -180f) d += 360f
    return d
}

private fun snapAngleIfClose(deg: Float): Float {
    val targets = floatArrayOf(0f, 45f, -45f, 90f, -90f, 180f, -180f)
    for (target in targets) {
        if (abs(deg - target) <= 4f) {
            return if (target == -180f) 180f else target
        }
    }
    return deg
}

private fun formatHud1(value: Float): String =
    String.format(Locale.US, "%.1f", if (abs(value) < 0.05f) 0f else value)

private fun formatHud2(value: Float): String =
    String.format(Locale.US, "%.2f", value)

private fun formatTimecode(sec: Float): String {
    val clamped = sec.coerceAtLeast(0f)
    val mins = (clamped / 60f).toInt()
    val remSec = clamped - mins * 60f
    return String.format(Locale.US, "%02d:%05.2f", mins, remSec)
}

// =============================================================================
// Right Context Panel (Idle): Categorized Tool Deck ("Add to Scene")
// =============================================================================
private sealed interface DeckItem {
    val label: String
    val icon: ImageVector
    val accent: Color

    data class ClipItem(
        val type: ClipAddType,
        override val label: String,
        override val icon: ImageVector,
        override val accent: Color
    ) : DeckItem

    data class ParamItem(
        override val label: String = "Slider (a, k, θ)",
        override val icon: ImageVector = Icons.Rounded.Tune,
        override val accent: Color = AccentGold
    ) : DeckItem

    data class CameraItem(
        override val label: String = "2D Camera",
        override val icon: ImageVector = Icons.Rounded.Videocam,
        override val accent: Color = AccentPrimary
    ) : DeckItem

    data class ImportAudioItem(
        override val label: String = "Import Audio",
        override val icon: ImageVector = Icons.Rounded.MusicNote,
        override val accent: Color = AudioTeal
    ) : DeckItem

    data class VoiceoverItem(
        override val label: String = "Voiceover",
        override val icon: ImageVector = Icons.Rounded.Mic,
        override val accent: Color = MathPalette.Red
    ) : DeckItem
}

@Composable
private fun ToolDeckPanel(
    is3DMode: Boolean,
    onAddClip: (ClipAddType) -> Unit,
    onAddParameter: () -> Unit,
    onSelectCamera: () -> Unit,
    onImportAudio: () -> Unit,
    onToggleVoiceover: () -> Unit
) {
    val visualItems = remember {
        listOf(
            DeckItem.ClipItem(ClipAddType.GRID, "Graph Paper", Icons.Rounded.GridOn, MathPalette.Blue),
            DeckItem.ClipItem(ClipAddType.GRAPH, "Curve f(x)", Icons.AutoMirrored.Rounded.ShowChart, MathPalette.Green),
            DeckItem.ClipItem(ClipAddType.SURFACE_3D, "3D Surface", Icons.Rounded.ViewInAr, MathPalette.Blue),
            DeckItem.ClipItem(ClipAddType.LATEX, "Equation", Icons.Rounded.Functions, MathPalette.Yellow),
            DeckItem.ClipItem(ClipAddType.TEXT, "Text", Icons.Rounded.Title, MathPalette.White),
            DeckItem.ClipItem(ClipAddType.VECTOR, "Vector", Icons.Rounded.NorthEast, MathPalette.Red),
            DeckItem.ClipItem(ClipAddType.SHAPE, "Shape", Icons.Rounded.Category, MathPalette.Purple),
            DeckItem.ClipItem(ClipAddType.TANGENT, "Tangent", Icons.Rounded.Timeline, MathPalette.Yellow),
            DeckItem.ClipItem(ClipAddType.INTEGRAL, "Integral Area", Icons.Rounded.Layers, MathPalette.Teal),
            DeckItem.ClipItem(ClipAddType.SMART_CONNECTOR, "Connector", Icons.Rounded.Link, MathPalette.Blue),
            DeckItem.ClipItem(ClipAddType.PARAMETRIC, "Parametric", Icons.Rounded.Gesture, MathPalette.Teal),
            DeckItem.ClipItem(ClipAddType.ANGLE_ARC, "Angle Arc", Icons.Rounded.Architecture, MathPalette.Yellow),
            DeckItem.ClipItem(ClipAddType.NUMBER_LINE, "Number Line", Icons.Rounded.Straighten, MathPalette.Blue),
            DeckItem.ClipItem(ClipAddType.MATRIX_TABLE, "Matrix / Table", Icons.Rounded.TableChart, MathPalette.Teal),
            DeckItem.ClipItem(ClipAddType.FREEHAND_DRAWING, "Sketch / Chalk", Icons.Rounded.Brush, MathPalette.Yellow),
            DeckItem.ClipItem(ClipAddType.SOLID_3D, "3D Shape", Icons.Rounded.ViewInAr, MathPalette.Blue)
        )
    }

    val physicsSimItems = remember {
        listOf(
            DeckItem.ClipItem(ClipAddType.DYNAMICAL_SYSTEM, "Chaos / ODE", Icons.Rounded.AllInclusive, MathPalette.Red),
            DeckItem.ClipItem(ClipAddType.VECTOR_FIELD, "Vector Field", Icons.Rounded.Air, MathPalette.Teal),
            DeckItem.ClipItem(ClipAddType.WAVE_INTERFERENCE, "Double-Slit", Icons.Rounded.Waves, MathPalette.Blue)
        )
    }

    val motionAndSoundItems = remember(is3DMode) {
        listOf(
            DeckItem.ParamItem(),
            DeckItem.CameraItem(label = if (is3DMode) "3D Camera" else "2D Camera"),
            DeckItem.ImportAudioItem(),
            DeckItem.VoiceoverItem()
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(PanelSurface)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(38.dp)
                .background(StudioSurface)
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "Add to Scene",
                color = TextPrimary,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "Tap a tile",
                color = TextMuted,
                fontSize = 10.sp
            )
        }

        StudioHairlineDivider()

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "Math Visuals",
                color = TextSecondary,
                fontSize = 10.sp,
                fontWeight = FontWeight.SemiBold
            )

            DeckGridSection(
                items = visualItems,
                onItemClick = { item ->
                    if (item is DeckItem.ClipItem) onAddClip(item.type)
                }
            )

            Text(
                text = "Physics & Simulations",
                color = TextSecondary,
                fontSize = 10.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(top = 2.dp)
            )

            DeckGridSection(
                items = physicsSimItems,
                onItemClick = { item ->
                    if (item is DeckItem.ClipItem) onAddClip(item.type)
                }
            )

            Text(
                text = "Motion & Sound",
                color = TextSecondary,
                fontSize = 10.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(top = 2.dp)
            )

            DeckGridSection(
                items = motionAndSoundItems,
                onItemClick = { item ->
                    when (item) {
                        is DeckItem.ParamItem -> onAddParameter()
                        is DeckItem.CameraItem -> onSelectCamera()
                        is DeckItem.ImportAudioItem -> onImportAudio()
                        is DeckItem.VoiceoverItem -> onToggleVoiceover()
                        else -> Unit
                    }
                }
            )
        }
    }
}

@Composable
private fun DeckGridSection(
    items: List<DeckItem>,
    onItemClick: (DeckItem) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        items.chunked(2).forEach { rowItems ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                rowItems.forEach { item ->
                    ToolDeckTile(
                        item = item,
                        onClick = { onItemClick(item) },
                        modifier = Modifier.weight(1f)
                    )
                }
                if (rowItems.size == 1) {
                    Spacer(Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun ToolDeckTile(
    item: DeckItem,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    StudioCard(
        onClick = onClick,
        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(CircleShape)
                    .background(item.accent.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = item.icon,
                    contentDescription = item.label,
                    tint = item.accent,
                    modifier = Modifier.size(16.dp)
                )
            }
            Text(
                text = item.label,
                color = TextPrimary,
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
        }
    }
}

// =============================================================================
// BAND 3 Toolbar: Timeline Toolbar (34.dp, PanelSurface)
// =============================================================================
@Composable
private fun TimelineActionStrip(
    dpPerSecond: Float,
    snapEnabled: Boolean,
    isTimelineExpanded: Boolean,
    selectedClip: MathClip?,
    selectedAudioClip: AudioClip?,
    timeState: State<Float>,
    onZoomChange: (Float) -> Unit,
    onToggleSnap: () -> Unit,
    onToggleExpandTimeline: () -> Unit,
    onImportAudio: () -> Unit,
    onToggleVoiceover: () -> Unit,
    onSplit: () -> Unit,
    onTrimLeft: () -> Unit,
    onTrimRight: () -> Unit,
    onDuplicate: () -> Unit,
    onDelete: () -> Unit
) {
    val zoomPct = (dpPerSecond / DEFAULT_DP_PER_SEC * 100f).roundToInt()
    val hasAnySelection = selectedClip != null || selectedAudioClip != null

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(ACTION_STRIP_HEIGHT)
            .background(PanelSurface)
            .padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        // Left: Timeline Zoom (-, +), Snap pill, Expand/Collapse Timeline, quick Audio/Mic
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Surface(
                onClick = { onZoomChange(dpPerSecond * 0.82f) },
                shape = RoundedCornerShape(8.dp),
                color = CardSurface,
                border = BorderStroke(0.5.dp, SubtleDivider),
                modifier = Modifier.size(24.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.Remove,
                        contentDescription = "Zoom Out Timeline",
                        tint = TextPrimary,
                        modifier = Modifier.size(14.dp)
                    )
                }
            }

            Text(
                text = "$zoomPct%",
                color = TextSecondary,
                style = TextStyle(
                    fontFamily = FontFamily.Monospace,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold,
                    fontFeatureSettings = "tnum"
                ),
                modifier = Modifier.width(34.dp),
                textAlign = TextAlign.Center
            )

            Surface(
                onClick = { onZoomChange(dpPerSecond * 1.22f) },
                shape = RoundedCornerShape(8.dp),
                color = CardSurface,
                border = BorderStroke(0.5.dp, SubtleDivider),
                modifier = Modifier.size(24.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = "Zoom In Timeline",
                        tint = TextPrimary,
                        modifier = Modifier.size(14.dp)
                    )
                }
            }

            Surface(
                onClick = onToggleSnap,
                shape = RoundedCornerShape(50),
                color = if (snapEnabled) AccentPrimary.copy(alpha = 0.18f) else CardSurface,
                border = BorderStroke(
                    width = 0.5.dp,
                    color = if (snapEnabled) AccentPrimary else SubtleDivider
                ),
                modifier = Modifier.height(24.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AlignHorizontalCenter,
                        contentDescription = "Toggle Magnetic Snap",
                        tint = if (snapEnabled) AccentPrimary else TextSecondary,
                        modifier = Modifier.size(13.dp)
                    )
                    Text(
                        text = "Snap",
                        color = if (snapEnabled) AccentPrimary else TextSecondary,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            Surface(
                onClick = onToggleExpandTimeline,
                shape = RoundedCornerShape(8.dp),
                color = if (isTimelineExpanded) AccentPrimary.copy(alpha = 0.18f) else CardSurface,
                border = BorderStroke(
                    0.5.dp,
                    if (isTimelineExpanded) AccentPrimary else SubtleDivider
                ),
                modifier = Modifier.size(24.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = if (isTimelineExpanded) Icons.Rounded.UnfoldLess else Icons.Rounded.UnfoldMore,
                        contentDescription = if (isTimelineExpanded) "Collapse Timeline" else "Expand Timeline",
                        tint = if (isTimelineExpanded) AccentPrimary else TextPrimary,
                        modifier = Modifier.size(15.dp)
                    )
                }
            }

            VerticalDivider(
                thickness = 0.5.dp,
                color = SubtleDivider,
                modifier = Modifier
                    .height(18.dp)
                    .padding(horizontal = 2.dp)
            )

            Surface(
                onClick = onImportAudio,
                shape = RoundedCornerShape(50),
                color = CardSurface,
                border = BorderStroke(0.5.dp, AudioTeal.copy(alpha = 0.5f)),
                modifier = Modifier.height(24.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.MusicNote,
                        contentDescription = "Import Audio",
                        tint = AudioTeal,
                        modifier = Modifier.size(12.dp)
                    )
                    Text(
                        text = "Audio",
                        color = TextPrimary,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1
                    )
                }
            }

            Surface(
                onClick = onToggleVoiceover,
                shape = RoundedCornerShape(50),
                color = CardSurface,
                border = BorderStroke(0.5.dp, MathPalette.Red.copy(alpha = 0.55f)),
                modifier = Modifier.height(24.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Mic,
                        contentDescription = "Record Voiceover",
                        tint = MathPalette.Red,
                        modifier = Modifier.size(12.dp)
                    )
                    Text(
                        text = "Mic",
                        color = TextPrimary,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1
                    )
                }
            }
        }

        Spacer(Modifier.weight(1f))

        // Right: Animated Split / Cut chips when clip/audio selected, else subtle muted hint
        AnimatedContent(
            targetState = hasAnySelection,
            transitionSpec = { fadeIn(tween(150)) togetherWith fadeOut(tween(150)) },
            label = "timelineActionsVisibility"
        ) { selected ->
            if (selected) {
                SelectionActionsRow(
                    selectedClip = selectedClip,
                    selectedAudioClip = selectedAudioClip,
                    timeState = timeState,
                    onSplit = onSplit,
                    onTrimLeft = onTrimLeft,
                    onTrimRight = onTrimRight,
                    onDuplicate = onDuplicate,
                    onDelete = onDelete
                )
            } else {
                Text(
                    text = "Tap a clip to edit • Pinch to zoom",
                    color = TextMuted,
                    fontSize = 10.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun SelectionActionsRow(
    selectedClip: MathClip?,
    selectedAudioClip: AudioClip?,
    timeState: State<Float>,
    onSplit: () -> Unit,
    onTrimLeft: () -> Unit,
    onTrimRight: () -> Unit,
    onDuplicate: () -> Unit,
    onDelete: () -> Unit
) {
    val actionStates by remember(selectedClip, selectedAudioClip) {
        derivedStateOf {
            val t = timeState.value
            val split = when {
                selectedClip != null -> EditorViewModel.canSplitClipAt(selectedClip, t)
                selectedAudioClip != null -> EditorViewModel.canSplitAudioClipAt(selectedAudioClip, t)
                else -> false
            }
            val trimL = when {
                selectedClip != null -> EditorViewModel.canTrimLeftAt(selectedClip, t)
                selectedAudioClip != null -> EditorViewModel.canTrimAudioLeftAt(selectedAudioClip, t)
                else -> false
            }
            val trimR = when {
                selectedClip != null -> EditorViewModel.canTrimRightAt(selectedClip, t)
                selectedAudioClip != null -> EditorViewModel.canTrimAudioRightAt(selectedAudioClip, t)
                else -> false
            }
            Triple(split, trimL, trimR)
        }
    }
    val (canSplit, canTrimLeft, canTrimRight) = actionStates

    Row(
        modifier = Modifier.horizontalScroll(rememberScrollState()),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        StripActionChip(
            label = "Split",
            icon = Icons.Rounded.ContentCut,
            enabled = canSplit,
            highlighted = canSplit,
            onClick = onSplit
        )

        StripActionChip(
            label = "⇤ Cut Left",
            icon = null,
            enabled = canTrimLeft,
            highlighted = false,
            onClick = onTrimLeft
        )

        StripActionChip(
            label = "⇥ Cut Right",
            icon = null,
            enabled = canTrimRight,
            highlighted = false,
            onClick = onTrimRight
        )

        Surface(
            onClick = onDuplicate,
            shape = RoundedCornerShape(8.dp),
            color = CardSurface,
            border = BorderStroke(0.5.dp, SubtleDivider),
            modifier = Modifier.size(24.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Rounded.ContentCopy,
                    contentDescription = "Duplicate Clip",
                    tint = TextPrimary,
                    modifier = Modifier.size(13.dp)
                )
            }
        }

        Surface(
            onClick = onDelete,
            shape = RoundedCornerShape(8.dp),
            color = CardSurface,
            border = BorderStroke(0.5.dp, MathPalette.Red.copy(alpha = 0.5f)),
            modifier = Modifier.size(24.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = "Delete Clip",
                    tint = MathPalette.Red,
                    modifier = Modifier.size(14.dp)
                )
            }
        }
    }
}

@Composable
private fun StripActionChip(
    label: String,
    icon: ImageVector?,
    enabled: Boolean,
    highlighted: Boolean,
    onClick: () -> Unit
) {
    val bgColor = when {
        highlighted && enabled -> AccentPrimary
        enabled -> CardSurface
        else -> CardSurface.copy(alpha = 0.45f)
    }
    val borderColor = when {
        highlighted && enabled -> AccentPrimary
        enabled -> SubtleDivider
        else -> SubtleDivider.copy(alpha = 0.45f)
    }
    val contentColor = when {
        highlighted && enabled -> AccentPrimaryOnDark
        enabled -> TextPrimary
        else -> TextMuted
    }

    Surface(
        onClick = { if (enabled) onClick() },
        enabled = enabled,
        shape = RoundedCornerShape(50),
        color = bgColor,
        border = BorderStroke(0.5.dp, borderColor),
        modifier = Modifier
            .height(24.dp)
            .alpha(if (enabled) 1f else 0.45f)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = contentColor,
                    modifier = Modifier.size(12.dp)
                )
            }
            Text(
                text = label,
                color = contentColor,
                fontSize = 10.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1
            )
        }
    }
}

// =============================================================================
// Bottom Full-Width Multi-Track Timeline (Fixed Left Labels + Zoomable Canvas)
// =============================================================================
@Composable
private fun MultiTrackTimeline(
    project: MathProject,
    timeState: State<Float>,
    selectedClipId: String?,
    selectedAudioClipId: String?,
    isCameraTrackSelected: Boolean,
    selectedParameterId: String?,
    dpPerSecond: Float,
    snapEnabled: Boolean,
    hapticFeedbackEnabled: Boolean,
    onZoomChange: (Float) -> Unit,
    onSeek: (Float) -> Unit,
    onSelectClip: (String?) -> Unit,
    onSelectAudioClip: (String?) -> Unit,
    onSelectCameraTrack: () -> Unit,
    onSelectParameter: (String) -> Unit,
    onDeselectAll: () -> Unit,
    onBeginGestureEdit: () -> Unit,
    onCommitGestureEdit: () -> Unit,
    onMoveClip: (String, Float, Int) -> Unit,
    onTrimClip: (String, Float, Float) -> Unit,
    onMoveAudioClip: (String, Float) -> Unit,
    onTrimAudioClip: (String, Float, Float, Float) -> Unit
) {
    val density = LocalDensity.current
    val haptic = LocalHapticFeedback.current
    val dpPerSecDp: Dp = dpPerSecond.dp
    val pxPerSec = with(density) { dpPerSecDp.toPx() }
    val trackHeightPx = with(density) { TRACK_HEIGHT.toPx() }
    val snapThresholdSec = with(density) { 12.dp.toPx() } / pxPerSec.coerceAtLeast(1f)
    val hScrollState = rememberScrollState()
    val vScrollState = rememberScrollState()
    val latestDpPerSec by rememberUpdatedState(dpPerSecond)
    val latestOnZoomChange by rememberUpdatedState(onZoomChange)

    var snapGuideSec by remember { mutableStateOf<Float?>(null) }

    val timelineSeconds = max(ceil(project.durationSec + 4f).toInt(), 12)
    val timelineWidthDp = dpPerSecDp * timelineSeconds
    val totalTracksHeight = TRACK_HEIGHT * EditorViewModel.MAX_TRACKS

    Row(modifier = Modifier.fillMaxSize()) {
        // Fixed Left Track-Label Column (56.dp, PanelSurface)
        Column(
            modifier = Modifier
                .width(TRACK_LABEL_WIDTH)
                .fillMaxHeight()
                .background(PanelSurface)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(RULER_HEIGHT)
                    .background(StudioSurface)
                    .border(0.5.dp, SubtleDivider),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Tracks",
                    color = TextMuted,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Medium
                )
            }

            // Vertically synced track labels with pill badges & subtle track icons
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .verticalScroll(vScrollState)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(CAMERA_ROW_HEIGHT)
                        .background(if (isCameraTrackSelected) CardSurfaceActive else StudioSurface)
                        .clickable(onClick = onSelectCameraTrack),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(AccentPrimary.copy(alpha = if (isCameraTrackSelected) 0.25f else 0.12f))
                            .padding(horizontal = 6.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Videocam,
                            contentDescription = "Camera Track",
                            tint = AccentPrimary,
                            modifier = Modifier.size(10.dp)
                        )
                        Text(
                            text = "Cam",
                            color = AccentPrimary,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                project.parameters.forEach { param ->
                    val isSelected = param.id == selectedParameterId
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(PARAM_ROW_HEIGHT)
                            .background(if (isSelected) CardSurfaceActive else TimelineAltRow)
                            .clickable { onSelectParameter(param.id) },
                        contentAlignment = Alignment.Center
                    ) {
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(AccentGold.copy(alpha = if (isSelected) 0.25f else 0.12f))
                                .padding(horizontal = 6.dp, vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Tune,
                                contentDescription = null,
                                tint = AccentGold,
                                modifier = Modifier.size(9.dp)
                            )
                            Text(
                                text = param.name,
                                color = AccentGold,
                                fontSize = 9.sp,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                for (track in 0 until EditorViewModel.MAX_TRACKS) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(TRACK_HEIGHT)
                            .background(if (track % 2 == 0) StudioSurface else TimelineAltRow),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(CardSurface)
                                .padding(horizontal = 7.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Layers,
                                contentDescription = null,
                                tint = TextMuted,
                                modifier = Modifier.size(9.dp)
                            )
                            Text(
                                text = "V${track + 1}",
                                color = TextSecondary,
                                fontSize = 9.sp,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(AUDIO_ROW_HEIGHT)
                        .background(if (selectedAudioClipId != null) CardSurfaceActive else StudioSurface),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(AudioTeal.copy(alpha = if (selectedAudioClipId != null) 0.25f else 0.14f))
                            .padding(horizontal = 6.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.GraphicEq,
                            contentDescription = "Audio Track",
                            tint = AudioTeal,
                            modifier = Modifier.size(10.dp)
                        )
                        Text(
                            text = "Aud",
                            color = AudioTeal,
                            fontSize = 9.sp,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }

        VerticalDivider(thickness = 0.5.dp, color = SubtleDivider)

        // Horizontally Scrollable + Pinch-Zoomable Ruler & Multi-Track Canvas
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .pointerInput(Unit) {
                    awaitPointerEventScope {
                        while (true) {
                            val event = awaitPointerEvent()
                            val pressedCount = event.changes.count { it.pressed }
                            if (pressedCount >= 2) {
                                val zoom = event.calculateZoom()
                                if (abs(zoom - 1f) > 0.004f) {
                                    latestOnZoomChange(latestDpPerSec * zoom)
                                    event.changes.forEach { it.consume() }
                                }
                            }
                        }
                    }
                }
                .horizontalScroll(hScrollState)
        ) {
            Box(
                modifier = Modifier
                    .width(timelineWidthDp)
                    .fillMaxHeight()
            ) {
                Column(modifier = Modifier.fillMaxSize()) {
                    TimelineRuler(
                        totalSeconds = timelineSeconds,
                        pxPerSec = pxPerSec,
                        dpPerSecDp = dpPerSecDp,
                        onSeek = onSeek,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(RULER_HEIGHT)
                    )

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .verticalScroll(vScrollState)
                    ) {
                        CameraTimelineRow(
                            durationSec = timelineSeconds.toFloat(),
                            keyframes = project.cameraKeyframes,
                            isSelected = isCameraTrackSelected,
                            dpPerSecDp = dpPerSecDp,
                            pxPerSec = pxPerSec,
                            onSelect = onSelectCameraTrack
                        )

                        project.parameters.forEach { param ->
                            key(param.id) {
                                ParameterTimelineRow(
                                    param = param,
                                    durationSec = timelineSeconds.toFloat(),
                                    timeState = timeState,
                                    isSelected = param.id == selectedParameterId,
                                    dpPerSecDp = dpPerSecDp,
                                    pxPerSec = pxPerSec,
                                    onSelect = { onSelectParameter(param.id) }
                                )
                            }
                        }

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(totalTracksHeight)
                                .pointerInput(Unit) {
                                    detectTapGestures { onDeselectAll() }
                                }
                        ) {
                            Column(modifier = Modifier.fillMaxSize()) {
                                for (track in 0 until EditorViewModel.MAX_TRACKS) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(TRACK_HEIGHT)
                                            .background(
                                                if (track % 2 == 0) StudioSurface else TimelineAltRow
                                            )
                                            .border(0.5.dp, SubtleDivider.copy(alpha = 0.4f))
                                    )
                                }
                            }

                            for (clip in project.clips) {
                                val otherEdgesSec = remember(project.clips, clip.id) {
                                    project.clips
                                        .filter { it.id != clip.id }
                                        .flatMap { listOf(it.startTimeSec, it.startTimeSec + it.durationSec) }
                                }
                                key(clip.id) {
                                    TimelineClipBlock(
                                        clip = clip,
                                        isSelected = clip.id == selectedClipId,
                                        dpPerSecDp = dpPerSecDp,
                                        pxPerSec = pxPerSec,
                                        trackHeightPx = trackHeightPx,
                                        snapEnabled = snapEnabled,
                                        snapThresholdSec = snapThresholdSec,
                                        playheadSecProvider = { timeState.value },
                                        otherEdgesSec = otherEdgesSec,
                                        onSelect = { onSelectClip(clip.id) },
                                        onBeginGestureEdit = onBeginGestureEdit,
                                        onCommitGestureEdit = onCommitGestureEdit,
                                        onSnapGuideChange = { nextSnap ->
                                            if (hapticFeedbackEnabled &&
                                                nextSnap != null &&
                                                (snapGuideSec == null || abs(nextSnap - snapGuideSec!!) > 1e-4f)
                                            ) {
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            }
                                            snapGuideSec = nextSnap
                                        },
                                        onMove = { newStart, newTrack -> onMoveClip(clip.id, newStart, newTrack) },
                                        onTrim = { newStart, newDur -> onTrimClip(clip.id, newStart, newDur) }
                                    )
                                }
                            }
                        }

                        AudioTimelineRow(
                            durationSec = timelineSeconds.toFloat(),
                            audioClips = project.audioClips,
                            allVideoClips = project.clips,
                            selectedAudioClipId = selectedAudioClipId,
                            dpPerSecDp = dpPerSecDp,
                            pxPerSec = pxPerSec,
                            snapEnabled = snapEnabled,
                            snapThresholdSec = snapThresholdSec,
                            playheadSecProvider = { timeState.value },
                            onSelectAudioClip = onSelectAudioClip,
                            onDeselectAll = onDeselectAll,
                            onBeginGestureEdit = onBeginGestureEdit,
                            onCommitGestureEdit = onCommitGestureEdit,
                            onSnapGuideChange = { nextSnap ->
                                if (hapticFeedbackEnabled &&
                                    nextSnap != null &&
                                    (snapGuideSec == null || abs(nextSnap - snapGuideSec!!) > 1e-4f)
                                ) {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                }
                                snapGuideSec = nextSnap
                            },
                            onMoveAudioClip = onMoveAudioClip,
                            onTrimAudioClip = onTrimAudioClip
                        )
                    }
                }

                // Vertical Cyan Snap Guide + Crisp White Playhead Needle with AccentPrimary Cap
                val headPath = remember { Path() }
                Canvas(modifier = Modifier.fillMaxSize()) {
                    snapGuideSec?.let { guideSec ->
                        val gx = (guideSec * pxPerSec).coerceIn(0f, size.width)
                        drawLine(
                            color = AccentPrimary,
                            start = Offset(gx, 0f),
                            end = Offset(gx, size.height),
                            strokeWidth = 1.5.dp.toPx()
                        )
                    }

                    val x = (timeState.value * pxPerSec).coerceIn(0f, size.width)
                    val halfCap = 6.dp.toPx()
                    val shoulderY = 7.dp.toPx()
                    val tipY = 14.dp.toPx()
                    headPath.reset()
                    headPath.moveTo(x - halfCap, 0f)
                    headPath.lineTo(x + halfCap, 0f)
                    headPath.lineTo(x + halfCap, shoulderY)
                    headPath.lineTo(x, tipY)
                    headPath.lineTo(x - halfCap, shoulderY)
                    headPath.close()
                    drawPath(headPath, color = AccentPrimary)
                    drawLine(
                        color = Color.White,
                        start = Offset(x, 13.dp.toPx()),
                        end = Offset(x, size.height),
                        strokeWidth = 2.dp.toPx()
                    )
                }
            }
        }
    }
}

@Composable
private fun AudioTimelineRow(
    durationSec: Float,
    audioClips: List<AudioClip>,
    allVideoClips: List<MathClip>,
    selectedAudioClipId: String?,
    dpPerSecDp: Dp,
    pxPerSec: Float,
    snapEnabled: Boolean,
    snapThresholdSec: Float,
    playheadSecProvider: () -> Float,
    onSelectAudioClip: (String?) -> Unit,
    onDeselectAll: () -> Unit,
    onBeginGestureEdit: () -> Unit,
    onCommitGestureEdit: () -> Unit,
    onSnapGuideChange: (Float?) -> Unit,
    onMoveAudioClip: (String, Float) -> Unit,
    onTrimAudioClip: (String, Float, Float, Float) -> Unit
) {
    val widthDp = dpPerSecDp * durationSec.coerceAtLeast(1f)
    Box(
        modifier = Modifier
            .width(widthDp)
            .height(AUDIO_ROW_HEIGHT)
            .background(StudioSurface)
            .border(0.5.dp, SubtleDivider.copy(alpha = 0.5f))
            .pointerInput(Unit) {
                detectTapGestures { onDeselectAll() }
            }
    ) {
        if (audioClips.isEmpty()) {
            Text(
                text = "Audio / Voiceover Track",
                color = TextMuted,
                fontSize = 10.sp,
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .padding(start = 10.dp)
            )
        }

        for (audioClip in audioClips) {
            val otherEdgesSec = remember(audioClips, allVideoClips, audioClip.id) {
                audioClips
                    .filter { it.id != audioClip.id }
                    .flatMap { listOf(it.startTimeSec, it.startTimeSec + it.durationSec) } +
                    allVideoClips.flatMap { listOf(it.startTimeSec, it.startTimeSec + it.durationSec) }
            }
            key(audioClip.id) {
                AudioClipBlock(
                    clip = audioClip,
                    isSelected = audioClip.id == selectedAudioClipId,
                    dpPerSecDp = dpPerSecDp,
                    pxPerSec = pxPerSec,
                    snapEnabled = snapEnabled,
                    snapThresholdSec = snapThresholdSec,
                    playheadSecProvider = playheadSecProvider,
                    otherEdgesSec = otherEdgesSec,
                    onSelect = { onSelectAudioClip(audioClip.id) },
                    onBeginGestureEdit = onBeginGestureEdit,
                    onCommitGestureEdit = onCommitGestureEdit,
                    onSnapGuideChange = onSnapGuideChange,
                    onMove = { newStart -> onMoveAudioClip(audioClip.id, newStart) },
                    onTrim = { newStart, newTrimStart, newDur ->
                        onTrimAudioClip(audioClip.id, newStart, newTrimStart, newDur)
                    }
                )
            }
        }
    }
}

@Composable
private fun AudioClipBlock(
    clip: AudioClip,
    isSelected: Boolean,
    dpPerSecDp: Dp,
    pxPerSec: Float,
    snapEnabled: Boolean,
    snapThresholdSec: Float,
    playheadSecProvider: () -> Float,
    otherEdgesSec: List<Float>,
    onSelect: () -> Unit,
    onBeginGestureEdit: () -> Unit,
    onCommitGestureEdit: () -> Unit,
    onSnapGuideChange: (Float?) -> Unit,
    onMove: (newStartSec: Float) -> Unit,
    onTrim: (newStartSec: Float, newTrimStartSec: Float, newDurationSec: Float) -> Unit
) {
    val density = LocalDensity.current
    val trimHitPx = with(density) { TRIM_HANDLE_WIDTH.toPx() }

    val latestClip by rememberUpdatedState(clip)
    val latestIsSelected by rememberUpdatedState(isSelected)
    val latestSnapEnabled by rememberUpdatedState(snapEnabled)
    val latestSnapThreshold by rememberUpdatedState(snapThresholdSec)
    val latestPlayheadProvider by rememberUpdatedState(playheadSecProvider)
    val latestOtherEdges by rememberUpdatedState(otherEdgesSec)
    val latestOnSelect by rememberUpdatedState(onSelect)
    val latestOnBeginEdit by rememberUpdatedState(onBeginGestureEdit)
    val latestOnCommitEdit by rememberUpdatedState(onCommitGestureEdit)
    val latestOnSnapGuideChange by rememberUpdatedState(onSnapGuideChange)
    val latestOnMove by rememberUpdatedState(onMove)
    val latestOnTrim by rememberUpdatedState(onTrim)

    val xOffsetPx = (clip.startTimeSec * pxPerSec).roundToInt()
    val widthDp = dpPerSecDp * clip.durationSec

    val bodyColor = AudioTeal.copy(alpha = if (isSelected) 0.22f else 0.16f).compositeOver(TimelineBlockBase)
    val borderColor = if (isSelected) Color.White else SubtleDivider
    val shape = RoundedCornerShape(8.dp)

    Box(
        modifier = Modifier
            .offset { IntOffset(xOffsetPx, 0) }
            .width(widthDp)
            .height(AUDIO_ROW_HEIGHT)
            .padding(vertical = 3.dp)
            .clip(shape)
            .background(bodyColor)
            .border(
                BorderStroke(if (isSelected) 1.5.dp else 0.5.dp, borderColor),
                shape
            )
            .pointerInput(clip.id, pxPerSec) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val currentlySelected = latestIsSelected
                    val w = size.width.toFloat()
                    val effectiveTrimHitPx = min(trimHitPx, w * 0.34f)
                    val candidate = if (currentlySelected) {
                        when {
                            down.position.x <= effectiveTrimHitPx -> ClipDragKind.TRIM_LEFT
                            down.position.x >= w - effectiveTrimHitPx -> ClipDragKind.TRIM_RIGHT
                            else -> ClipDragKind.MOVE
                        }
                    } else {
                        ClipDragKind.NONE
                    }

                    val touchSlop = viewConfiguration.touchSlop
                    var movedPastSlop = false
                    var sawMultiTouch = false
                    var gestureBegun = false
                    var lastChanges: List<PointerInputChange>? = null
                    val origStart = latestClip.startTimeSec
                    val origTrimStart = latestClip.trimStartSec
                    val origDuration = latestClip.durationSec
                    val origEnd = origStart + origDuration
                    val maxSrcDur = latestClip.sourceDurationSec.coerceAtLeast(EditorViewModel.MIN_CLIP_DURATION_SEC)
                    val downTimelineX = origStart * pxPerSec + down.position.x

                    try {
                        while (true) {
                            val event = awaitPointerEvent()
                            val pressed = event.changes.filter { it.pressed }
                            if (pressed.isEmpty()) {
                                lastChanges = event.changes
                                break
                            }
                            if (pressed.size >= 2) {
                                sawMultiTouch = true
                                break
                            }

                            val change = pressed.first()
                            val curTimelineX = latestClip.startTimeSec * pxPerSec + change.position.x
                            val dx = curTimelineX - downTimelineX

                            if (!movedPastSlop && abs(dx) > touchSlop) {
                                movedPastSlop = true
                                if (candidate != ClipDragKind.NONE) {
                                    gestureBegun = true
                                    latestOnBeginEdit()
                                }
                            }

                            if (candidate == ClipDragKind.NONE && movedPastSlop) {
                                break
                            }

                            if (movedPastSlop) {
                                change.consume()
                                when (candidate) {
                                    ClipDragKind.MOVE -> {
                                        val rawStart = (origStart + dx / pxPerSec).coerceAtLeast(0f)
                                        val (snappedStart, guideSec) = computeMoveSnap(
                                            rawStart = rawStart,
                                            duration = origDuration,
                                            thresholdSec = latestSnapThreshold,
                                            playheadSec = latestPlayheadProvider(),
                                            otherEdgesSec = latestOtherEdges,
                                            snapEnabled = latestSnapEnabled
                                        )
                                        latestOnSnapGuideChange(guideSec)
                                        latestOnMove(snappedStart)
                                    }

                                    ClipDragKind.TRIM_LEFT -> {
                                        val minStart = (origStart - origTrimStart).coerceAtLeast(0f)
                                        val maxStart = origEnd - EditorViewModel.MIN_CLIP_DURATION_SEC
                                        val rawStart = (origStart + dx / pxPerSec).coerceIn(minStart, maxStart)
                                        val (snapped, guide) = snapTimelineEdge(
                                            rawSec = rawStart,
                                            thresholdSec = latestSnapThreshold,
                                            playheadSec = latestPlayheadProvider(),
                                            otherEdgesSec = latestOtherEdges,
                                            snapEnabled = latestSnapEnabled
                                        )
                                        val finalStart = snapped.coerceIn(minStart, maxStart)
                                        val activeGuide = if (guide != null && abs(finalStart - guide) < 1e-4f) guide else null
                                        val newTrimStart = (origTrimStart + (finalStart - origStart)).coerceAtLeast(0f)
                                        val newDur = (origEnd - finalStart).coerceAtLeast(EditorViewModel.MIN_CLIP_DURATION_SEC)
                                        latestOnSnapGuideChange(activeGuide)
                                        latestOnTrim(finalStart, newTrimStart, newDur)
                                    }

                                    ClipDragKind.TRIM_RIGHT -> {
                                        val maxAvailDur = (maxSrcDur - origTrimStart)
                                            .coerceAtLeast(EditorViewModel.MIN_CLIP_DURATION_SEC)
                                        val rawDur = (origDuration + dx / pxPerSec)
                                            .coerceIn(EditorViewModel.MIN_CLIP_DURATION_SEC, maxAvailDur)
                                        val rawEnd = origStart + rawDur
                                        val (snappedEnd, guide) = snapTimelineEdge(
                                            rawSec = rawEnd,
                                            thresholdSec = latestSnapThreshold,
                                            playheadSec = latestPlayheadProvider(),
                                            otherEdgesSec = latestOtherEdges,
                                            snapEnabled = latestSnapEnabled
                                        )
                                        val clampedEnd = snappedEnd.coerceIn(
                                            origStart + EditorViewModel.MIN_CLIP_DURATION_SEC,
                                            origStart + maxAvailDur
                                        )
                                        val activeGuide = if (guide != null && abs(clampedEnd - guide) < 1e-4f) guide else null
                                        latestOnSnapGuideChange(activeGuide)
                                        latestOnTrim(origStart, origTrimStart, clampedEnd - origStart)
                                    }

                                    ClipDragKind.NONE -> Unit
                                }
                            }
                        }

                        if (!movedPastSlop && !sawMultiTouch) {
                            lastChanges?.forEach { it.consume() }
                            latestOnSelect()
                        }
                    } finally {
                        latestOnSnapGuideChange(null)
                        if (gestureBegun) {
                            latestOnCommitEdit()
                        }
                    }
                }
            }
    ) {
        // Waveform Canvas sliced proportionally to trimStartSec & durationSec
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 4.dp, vertical = 4.dp)
        ) {
            val peaks = clip.waveformPeaks
            val srcDur = clip.sourceDurationSec.coerceAtLeast(0.01f)
            val startFrac = (clip.trimStartSec / srcDur).coerceIn(0f, 1f)
            val endFrac = ((clip.trimStartSec + clip.durationSec) / srcDur).coerceIn(startFrac, 1f)
            val barStep = 3.dp.toPx()
            val barWidth = 1.6.dp.toPx()
            val barCount = (size.width / barStep).toInt().coerceAtLeast(1)
            val cy = size.height * 0.5f
            val waveColor = if (clip.isMuted) {
                Color(0xFF64748B).copy(alpha = 0.45f)
            } else {
                Color(0xFF2DD4BF).copy(alpha = 0.65f)
            }
            val volScale = clip.volume.coerceIn(0.2f, 1.35f)

            for (i in 0 until barCount) {
                val u = if (barCount <= 1) 0f else i.toFloat() / (barCount - 1)
                val frac = startFrac + u * (endFrac - startFrac)
                val rawAmp = if (peaks.isEmpty()) {
                    0.3f
                } else {
                    val idxFloat = frac * (peaks.size - 1)
                    val lo = idxFloat.toInt().coerceIn(0, peaks.lastIndex)
                    val hi = (lo + 1).coerceIn(0, peaks.lastIndex)
                    val t = idxFloat - lo
                    peaks[lo] + (peaks[hi] - peaks[lo]) * t
                }
                val halfH = (rawAmp * volScale * size.height * 0.45f).coerceIn(2f, size.height * 0.48f)
                val x = i * barStep + barWidth * 0.5f
                drawLine(
                    color = waveColor,
                    start = Offset(x, cy - halfH),
                    end = Offset(x, cy + halfH),
                    strokeWidth = barWidth
                )
            }
        }

        // 4.dp left teal accent bar
        Box(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .width(4.dp)
                .fillMaxHeight()
                .background(AudioTeal)
        )

        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(
                    start = if (isSelected) TRIM_HANDLE_WIDTH + 4.dp else 10.dp,
                    end = if (isSelected) TRIM_HANDLE_WIDTH + 4.dp else 8.dp
                ),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = if (clip.isMuted) Icons.AutoMirrored.Rounded.VolumeOff else Icons.Rounded.GraphicEq,
                contentDescription = null,
                tint = if (clip.isMuted) TextSecondary else Color(0xFF5EEAD4),
                modifier = Modifier.size(13.dp)
            )
            Spacer(Modifier.width(5.dp))
            Text(
                text = clip.name,
                color = TextPrimary,
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        if (isSelected) {
            Box(
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .width(TRIM_HANDLE_WIDTH)
                    .fillMaxHeight()
                    .padding(start = 1.dp, top = 2.dp, bottom = 2.dp),
                contentAlignment = Alignment.CenterStart
            ) {
                Box(
                    modifier = Modifier
                        .width(12.dp)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(topStart = 6.dp, bottomStart = 6.dp, topEnd = 4.dp, bottomEnd = 4.dp))
                        .background(Color.White.copy(alpha = 0.94f)),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .width(2.5.dp)
                            .height(14.dp)
                            .clip(CircleShape)
                            .background(StudioBlack)
                    )
                }
            }

            Box(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .width(TRIM_HANDLE_WIDTH)
                    .fillMaxHeight()
                    .padding(end = 1.dp, top = 2.dp, bottom = 2.dp),
                contentAlignment = Alignment.CenterEnd
            ) {
                Box(
                    modifier = Modifier
                        .width(12.dp)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(topStart = 4.dp, bottomStart = 4.dp, topEnd = 6.dp, bottomEnd = 6.dp))
                        .background(Color.White.copy(alpha = 0.94f)),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .width(2.5.dp)
                            .height(14.dp)
                            .clip(CircleShape)
                            .background(StudioBlack)
                    )
                }
            }
        }
    }
}

@Composable
private fun CameraTimelineRow(
    durationSec: Float,
    keyframes: List<CameraKeyframe>,
    isSelected: Boolean,
    dpPerSecDp: Dp,
    pxPerSec: Float,
    onSelect: () -> Unit
) {
    val widthDp = dpPerSecDp * durationSec.coerceAtLeast(1f)
    Box(
        modifier = Modifier
            .width(widthDp)
            .height(CAMERA_ROW_HEIGHT)
            .background(if (isSelected) CardSurfaceActive else StudioSurface)
            .border(
                width = if (isSelected) 1.dp else 0.5.dp,
                color = if (isSelected) AccentPrimary else SubtleDivider.copy(alpha = 0.5f)
            )
            .clickable(onClick = onSelect)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cy = size.height * 0.5f
            val r = 4.5.dp.toPx()
            keyframes.forEach { kf ->
                val cx = (kf.timeSec * pxPerSec).coerceIn(r, size.width - r)
                drawDiamond(cx, cy, r, AccentGold)
            }
        }
    }
}

@Composable
private fun ParameterTimelineRow(
    param: MathParameter,
    durationSec: Float,
    timeState: State<Float>,
    isSelected: Boolean,
    dpPerSecDp: Dp,
    pxPerSec: Float,
    onSelect: () -> Unit
) {
    val widthDp = dpPerSecDp * durationSec.coerceAtLeast(1f)

    Box(
        modifier = Modifier
            .width(widthDp)
            .height(PARAM_ROW_HEIGHT)
            .background(if (isSelected) CardSurfaceActive else TimelineAltRow)
            .border(
                width = if (isSelected) 1.dp else 0.5.dp,
                color = if (isSelected) AccentGold else SubtleDivider.copy(alpha = 0.5f)
            )
            .clickable(onClick = onSelect)
    ) {
        ParameterLiveValueText(
            param = param,
            timeState = timeState,
            modifier = Modifier
                .align(Alignment.CenterStart)
                .padding(start = 8.dp)
        )

        Canvas(modifier = Modifier.fillMaxSize()) {
            val cy = size.height * 0.5f
            val r = 4.dp.toPx()
            param.keyframes.forEach { kf ->
                val cx = (kf.timeSec * pxPerSec).coerceIn(r, size.width - r)
                drawDiamond(cx, cy, r, AccentGold)
            }
        }
    }
}

@Composable
private fun ParameterLiveValueText(
    param: MathParameter,
    timeState: State<Float>,
    modifier: Modifier = Modifier
) {
    val liveVal = ParameterEngine.evaluateParameter(param, timeState.value)
    Text(
        text = "${param.name} = ${String.format(Locale.US, "%.2f", liveVal)}",
        color = AccentGold,
        fontSize = 10.sp,
        style = TextStyle(
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.SemiBold,
            fontFeatureSettings = "tnum"
        ),
        modifier = modifier
    )
}

@Composable
private fun TimelineRuler(
    totalSeconds: Int,
    pxPerSec: Float,
    dpPerSecDp: Dp,
    onSeek: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current
    val latestOnSeek by rememberUpdatedState(onSeek)
    val labelPaint = remember(density) {
        android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
            color = TextSecondary.toArgb()
            textSize = with(density) { 9.sp.toPx() }
            typeface = android.graphics.Typeface.MONOSPACE
        }
    }

    Box(
        modifier = modifier
            .background(StudioSurface)
            .pointerInput(pxPerSec) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    latestOnSeek((down.position.x / pxPerSec).coerceAtLeast(0f))
                    down.consume()
                    while (true) {
                        val event = awaitPointerEvent()
                        val pressed = event.changes.filter { it.pressed }
                        if (pressed.isEmpty()) break
                        if (pressed.size >= 2) break
                        val change = pressed.first()
                        change.consume()
                        latestOnSeek((change.position.x / pxPerSec).coerceAtLeast(0f))
                    }
                }
            }
    ) {
        val labelStep = if (dpPerSecDp < 55.dp) 2 else 1
        Canvas(modifier = Modifier.fillMaxSize()) {
            val bottom = size.height
            val labelXPad = 4.dp.toPx()
            val labelBaseline = 11.dp.toPx()
            for (sec in 0..totalSeconds) {
                val x = sec * pxPerSec
                drawLine(
                    color = TextSecondary.copy(alpha = 0.65f),
                    start = Offset(x, bottom - 8.dp.toPx()),
                    end = Offset(x, bottom),
                    strokeWidth = 1.dp.toPx()
                )
                val halfX = x + pxPerSec * 0.5f
                if (halfX <= size.width) {
                    drawLine(
                        color = TextMuted.copy(alpha = 0.45f),
                        start = Offset(halfX, bottom - 4.dp.toPx()),
                        end = Offset(halfX, bottom),
                        strokeWidth = 0.75.dp.toPx()
                    )
                }
                if (sec % labelStep == 0) {
                    drawContext.canvas.nativeCanvas.drawText(
                        "${sec}s",
                        x + labelXPad,
                        labelBaseline,
                        labelPaint
                    )
                }
            }
        }
    }
}

private enum class ClipDragKind {
    NONE,
    MOVE,
    TRIM_LEFT,
    TRIM_RIGHT
}

private fun snapTimelineEdge(
    rawSec: Float,
    thresholdSec: Float,
    playheadSec: Float,
    otherEdgesSec: List<Float>,
    snapEnabled: Boolean
): Pair<Float, Float?> {
    if (!snapEnabled) return rawSec to null
    var bestTarget: Float? = null
    var bestDist = thresholdSec

    val playheadDist = abs(rawSec - playheadSec)
    if (playheadDist <= bestDist) {
        bestDist = playheadDist
        bestTarget = playheadSec
    }

    for (edge in otherEdgesSec) {
        val d = abs(rawSec - edge)
        if (d < bestDist) {
            bestDist = d
            bestTarget = edge
        }
    }

    val wholeSec = round(rawSec).coerceAtLeast(0f)
    val wholeDist = abs(rawSec - wholeSec)
    if (wholeDist < bestDist) {
        bestTarget = wholeSec
    }

    return if (bestTarget != null) bestTarget to bestTarget else rawSec to null
}

private fun computeMoveSnap(
    rawStart: Float,
    duration: Float,
    thresholdSec: Float,
    playheadSec: Float,
    otherEdgesSec: List<Float>,
    snapEnabled: Boolean
): Pair<Float, Float?> {
    if (!snapEnabled) return rawStart to null
    val rawEnd = rawStart + duration
    val (startSnapped, startGuide) = snapTimelineEdge(
        rawSec = rawStart,
        thresholdSec = thresholdSec,
        playheadSec = playheadSec,
        otherEdgesSec = otherEdgesSec,
        snapEnabled = true
    )
    val (endSnapped, endGuide) = snapTimelineEdge(
        rawSec = rawEnd,
        thresholdSec = thresholdSec,
        playheadSec = playheadSec,
        otherEdgesSec = otherEdgesSec,
        snapEnabled = true
    )
    return when {
        startGuide != null && endGuide != null -> {
            if (abs(startSnapped - rawStart) <= abs(endSnapped - rawEnd)) {
                startSnapped to startGuide
            } else {
                (endSnapped - duration).coerceAtLeast(0f) to endGuide
            }
        }
        startGuide != null -> startSnapped to startGuide
        endGuide != null -> (endSnapped - duration).coerceAtLeast(0f) to endGuide
        else -> rawStart to null
    }
}

@Composable
private fun TimelineClipBlock(
    clip: MathClip,
    isSelected: Boolean,
    dpPerSecDp: Dp,
    pxPerSec: Float,
    trackHeightPx: Float,
    snapEnabled: Boolean,
    snapThresholdSec: Float,
    playheadSecProvider: () -> Float,
    otherEdgesSec: List<Float>,
    onSelect: () -> Unit,
    onBeginGestureEdit: () -> Unit,
    onCommitGestureEdit: () -> Unit,
    onSnapGuideChange: (Float?) -> Unit,
    onMove: (newStartSec: Float, newTrackIndex: Int) -> Unit,
    onTrim: (newStartSec: Float, newDurationSec: Float) -> Unit
) {
    val density = LocalDensity.current
    val trimHitPx = with(density) { TRIM_HANDLE_WIDTH.toPx() }

    val latestClip by rememberUpdatedState(clip)
    val latestIsSelected by rememberUpdatedState(isSelected)
    val latestSnapEnabled by rememberUpdatedState(snapEnabled)
    val latestSnapThreshold by rememberUpdatedState(snapThresholdSec)
    val latestPlayheadProvider by rememberUpdatedState(playheadSecProvider)
    val latestOtherEdges by rememberUpdatedState(otherEdgesSec)
    val latestOnSelect by rememberUpdatedState(onSelect)
    val latestOnBeginEdit by rememberUpdatedState(onBeginGestureEdit)
    val latestOnCommitEdit by rememberUpdatedState(onCommitGestureEdit)
    val latestOnSnapGuideChange by rememberUpdatedState(onSnapGuideChange)
    val latestOnMove by rememberUpdatedState(onMove)
    val latestOnTrim by rememberUpdatedState(onTrim)

    val xOffsetPx = (clip.startTimeSec * pxPerSec).roundToInt()
    val yOffsetPx = (clip.trackIndex * trackHeightPx).roundToInt()
    val widthDp = dpPerSecDp * clip.durationSec

    val accentColor = Color(clip.color)
    val bodyColor = accentColor.copy(alpha = if (isSelected) 0.22f else 0.16f).compositeOver(TimelineBlockBase)
    val borderColor = if (isSelected) Color.White else SubtleDivider
    val shape = RoundedCornerShape(8.dp)

    Box(
        modifier = Modifier
            .offset { IntOffset(xOffsetPx, yOffsetPx) }
            .width(widthDp)
            .height(TRACK_HEIGHT)
            .padding(vertical = 3.dp)
            .clip(shape)
            .background(bodyColor)
            .border(
                BorderStroke(if (isSelected) 1.5.dp else 0.5.dp, borderColor),
                shape
            )
            .pointerInput(clip.id, pxPerSec, trackHeightPx) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val currentlySelected = latestIsSelected
                    val w = size.width.toFloat()
                    val effectiveTrimHitPx = min(trimHitPx, w * 0.34f)
                    val candidate = if (currentlySelected) {
                        when {
                            down.position.x <= effectiveTrimHitPx -> ClipDragKind.TRIM_LEFT
                            down.position.x >= w - effectiveTrimHitPx -> ClipDragKind.TRIM_RIGHT
                            else -> ClipDragKind.MOVE
                        }
                    } else {
                        ClipDragKind.NONE
                    }

                    val touchSlop = viewConfiguration.touchSlop
                    var movedPastSlop = false
                    var sawMultiTouch = false
                    var gestureBegun = false
                    var lastChanges: List<PointerInputChange>? = null
                    val origStart = latestClip.startTimeSec
                    val origDuration = latestClip.durationSec
                    val origEnd = origStart + origDuration
                    val origTrack = latestClip.trackIndex
                    val downTimelineX = origStart * pxPerSec + down.position.x
                    val downTimelineY = origTrack * trackHeightPx + down.position.y

                    try {
                        while (true) {
                            val event = awaitPointerEvent()
                            val pressed = event.changes.filter { it.pressed }
                            if (pressed.isEmpty()) {
                                lastChanges = event.changes
                                break
                            }
                            if (pressed.size >= 2) {
                                sawMultiTouch = true
                                break
                            }

                            val change = pressed.first()
                            val curTimelineX = latestClip.startTimeSec * pxPerSec + change.position.x
                            val curTimelineY = latestClip.trackIndex * trackHeightPx + change.position.y
                            val dx = curTimelineX - downTimelineX
                            val dy = curTimelineY - downTimelineY

                            if (!movedPastSlop && hypot(dx, dy) > touchSlop) {
                                movedPastSlop = true
                                if (candidate != ClipDragKind.NONE) {
                                    gestureBegun = true
                                    latestOnBeginEdit()
                                }
                            }

                            if (candidate == ClipDragKind.NONE && movedPastSlop) {
                                break
                            }

                            if (movedPastSlop) {
                                change.consume()
                                when (candidate) {
                                    ClipDragKind.MOVE -> {
                                        val rawStart = (origStart + dx / pxPerSec).coerceAtLeast(0f)
                                        val trackDelta = (dy / trackHeightPx).roundToInt()
                                        val newTrack = (origTrack + trackDelta)
                                            .coerceIn(0, EditorViewModel.MAX_TRACKS - 1)
                                        val (snappedStart, guideSec) = computeMoveSnap(
                                            rawStart = rawStart,
                                            duration = origDuration,
                                            thresholdSec = latestSnapThreshold,
                                            playheadSec = latestPlayheadProvider(),
                                            otherEdgesSec = latestOtherEdges,
                                            snapEnabled = latestSnapEnabled
                                        )
                                        latestOnSnapGuideChange(guideSec)
                                        latestOnMove(snappedStart, newTrack)
                                    }

                                    ClipDragKind.TRIM_LEFT -> {
                                        val maxStart = origEnd - EditorViewModel.MIN_CLIP_DURATION_SEC
                                        val rawStart = (origStart + dx / pxPerSec).coerceIn(0f, maxStart)
                                        val (snapped, guide) = snapTimelineEdge(
                                            rawSec = rawStart,
                                            thresholdSec = latestSnapThreshold,
                                            playheadSec = latestPlayheadProvider(),
                                            otherEdgesSec = latestOtherEdges,
                                            snapEnabled = latestSnapEnabled
                                        )
                                        val finalStart = snapped.coerceIn(0f, maxStart)
                                        val activeGuide = if (guide != null && abs(finalStart - guide) < 1e-4f) guide else null
                                        latestOnSnapGuideChange(activeGuide)
                                        latestOnTrim(
                                            finalStart,
                                            (origEnd - finalStart).coerceAtLeast(EditorViewModel.MIN_CLIP_DURATION_SEC)
                                        )
                                    }

                                    ClipDragKind.TRIM_RIGHT -> {
                                        val rawDur = (origDuration + dx / pxPerSec)
                                            .coerceAtLeast(EditorViewModel.MIN_CLIP_DURATION_SEC)
                                        val rawEnd = origStart + rawDur
                                        val (snappedEnd, guide) = snapTimelineEdge(
                                            rawSec = rawEnd,
                                            thresholdSec = latestSnapThreshold,
                                            playheadSec = latestPlayheadProvider(),
                                            otherEdgesSec = latestOtherEdges,
                                            snapEnabled = latestSnapEnabled
                                        )
                                        val finalEnd = snappedEnd.coerceAtLeast(origStart + EditorViewModel.MIN_CLIP_DURATION_SEC)
                                        val activeGuide = if (guide != null && abs(finalEnd - guide) < 1e-4f) guide else null
                                        latestOnSnapGuideChange(activeGuide)
                                        latestOnTrim(origStart, finalEnd - origStart)
                                    }

                                    ClipDragKind.NONE -> Unit
                                }
                            }
                        }

                        if (!movedPastSlop && !sawMultiTouch) {
                            lastChanges?.forEach { it.consume() }
                            latestOnSelect()
                        }
                    } finally {
                        latestOnSnapGuideChange(null)
                        if (gestureBegun) {
                            latestOnCommitEdit()
                        }
                    }
                }
            }
    ) {
        // 4.dp left accent bar matching object color
        Box(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .width(4.dp)
                .fillMaxHeight()
                .background(accentColor)
        )

        val blockAlpha = if (clip.isVisible) 1f else 0.42f
        Row(
            modifier = Modifier
                .fillMaxSize()
                .alpha(blockAlpha)
                .padding(
                    start = if (isSelected) TRIM_HANDLE_WIDTH + 4.dp else 10.dp,
                    end = if (isSelected) TRIM_HANDLE_WIDTH + 4.dp else 8.dp
                ),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (clip.isLocked) {
                Icon(
                    imageVector = Icons.Rounded.Lock,
                    contentDescription = "Locked",
                    tint = Color(0xFFF59E0B),
                    modifier = Modifier.size(12.dp)
                )
                Spacer(Modifier.width(3.dp))
            }
            if (!clip.isVisible) {
                Icon(
                    imageVector = Icons.Rounded.VisibilityOff,
                    contentDescription = "Hidden",
                    tint = Color(0xFF94A3B8),
                    modifier = Modifier.size(12.dp)
                )
                Spacer(Modifier.width(3.dp))
            }
            Icon(
                imageVector = iconForObject(clip.mathObject),
                contentDescription = null,
                tint = accentColor,
                modifier = Modifier.size(13.dp)
            )
            Spacer(Modifier.width(5.dp))
            Text(
                text = clip.name,
                color = TextPrimary,
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        if (clip.keyframes.isNotEmpty()) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val cy = size.height - 5.dp.toPx()
                val r = 3.5.dp.toPx()
                clip.keyframes.forEach { kf ->
                    val cx = (kf.timeOffsetSec * pxPerSec).coerceIn(r, size.width - r)
                    drawDiamond(cx, cy, r, AccentGold)
                }
            }
        }

        if (isSelected) {
            // Left 18.dp generous trim hit zone with visible rounded pill grip
            Box(
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .width(TRIM_HANDLE_WIDTH)
                    .fillMaxHeight()
                    .padding(start = 1.dp, top = 2.dp, bottom = 2.dp),
                contentAlignment = Alignment.CenterStart
            ) {
                Box(
                    modifier = Modifier
                        .width(12.dp)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(topStart = 6.dp, bottomStart = 6.dp, topEnd = 4.dp, bottomEnd = 4.dp))
                        .background(Color.White.copy(alpha = 0.94f)),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .width(2.5.dp)
                            .height(14.dp)
                            .clip(CircleShape)
                            .background(StudioBlack)
                    )
                }
            }

            // Right 18.dp generous trim hit zone with visible rounded pill grip
            Box(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .width(TRIM_HANDLE_WIDTH)
                    .fillMaxHeight()
                    .padding(end = 1.dp, top = 2.dp, bottom = 2.dp),
                contentAlignment = Alignment.CenterEnd
            ) {
                Box(
                    modifier = Modifier
                        .width(12.dp)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(topStart = 4.dp, bottomStart = 4.dp, topEnd = 6.dp, bottomEnd = 6.dp))
                        .background(Color.White.copy(alpha = 0.94f)),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .width(2.5.dp)
                            .height(14.dp)
                            .clip(CircleShape)
                            .background(StudioBlack)
                    )
                }
            }
        }
    }
}

private fun DrawScope.drawDiamond(
    cx: Float,
    cy: Float,
    radius: Float,
    color: Color
) {
    val path = Path().apply {
        moveTo(cx, cy - radius)
        lineTo(cx + radius, cy)
        lineTo(cx, cy + radius)
        lineTo(cx - radius, cy)
        close()
    }
    drawPath(path, color = color)
}

private fun iconForObject(obj: MathObject): ImageVector = when (obj) {
    is MathObject.CoordinateGrid -> Icons.Rounded.GridOn
    is MathObject.FunctionGraph -> Icons.AutoMirrored.Rounded.ShowChart
    is MathObject.Surface3D -> Icons.Rounded.ViewInAr
    is MathObject.LatexEquation -> Icons.Rounded.Functions
    is MathObject.PlainText -> Icons.Rounded.Title
    is MathObject.MathVector -> Icons.Rounded.NorthEast
    is MathObject.GeometricShape -> Icons.Rounded.Category
    is MathObject.TangentSecantLine -> Icons.Rounded.Timeline
    is MathObject.RiemannIntegral -> Icons.Rounded.Layers
    is MathObject.DynamicalSystem -> Icons.Rounded.AllInclusive
    is MathObject.VectorField -> Icons.Rounded.Air
    is MathObject.WaveInterferenceField -> Icons.Rounded.Waves
    is MathObject.SmartConnector -> Icons.Rounded.Link
    is MathObject.ParametricCurve -> Icons.Rounded.Gesture
    is MathObject.AngleArc -> Icons.Rounded.Architecture
    is MathObject.NumberLine -> Icons.Rounded.Straighten
    is MathObject.MathMatrixTable -> Icons.Rounded.TableChart
    is MathObject.FreehandDrawing -> Icons.Rounded.Brush
    is MathObject.Solid3D -> Icons.Rounded.ViewInAr
}
