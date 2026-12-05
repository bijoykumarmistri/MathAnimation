package com.bkm.mathanimation.viewmodel

import android.app.Application
import android.net.Uri
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.platform.AndroidUiDispatcher
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.bkm.mathanimation.audio.AudioStorageHelper
import com.bkm.mathanimation.audio.PreviewAudioPlayer
import com.bkm.mathanimation.audio.VoiceoverRecorder
import com.bkm.mathanimation.audio.WaveformExtractor
import com.bkm.mathanimation.data.AppSettings
import com.bkm.mathanimation.data.AppSettingsRepository
import com.bkm.mathanimation.data.AppUpdateChecker
import com.bkm.mathanimation.data.ProjectBackupManager
import com.bkm.mathanimation.data.ProjectRepository
import com.bkm.mathanimation.data.SavedProjectMeta
import com.bkm.mathanimation.data.SceneTemplate
import com.bkm.mathanimation.data.UpdateCheckState
import com.bkm.mathanimation.engine.CameraState
import com.bkm.mathanimation.engine.HierarchyResolver
import com.bkm.mathanimation.engine.KeyframeEvaluator
import com.bkm.mathanimation.engine.LatexBitmapCache
import com.bkm.mathanimation.engine.ParameterEngine
import com.bkm.mathanimation.export.ExportFps
import com.bkm.mathanimation.export.ExportResolution
import com.bkm.mathanimation.export.VideoExporter
import com.bkm.mathanimation.model.AnimationType
import com.bkm.mathanimation.model.AudioClip
import com.bkm.mathanimation.model.CameraKeyframe
import com.bkm.mathanimation.model.DrawToolMode
import com.bkm.mathanimation.model.EasingType
import com.bkm.mathanimation.model.EquationStage
import com.bkm.mathanimation.model.InkBrushStyle
import com.bkm.mathanimation.model.InkStroke
import com.bkm.mathanimation.model.IntegralStyle
import com.bkm.mathanimation.model.MathClip
import com.bkm.mathanimation.model.MathObject
import com.bkm.mathanimation.model.MathParameter
import com.bkm.mathanimation.model.MathProject
import com.bkm.mathanimation.model.ScalarKeyframe
import com.bkm.mathanimation.model.ShapeMorphStage
import com.bkm.mathanimation.model.ShapeType
import com.bkm.mathanimation.model.TextMorphStage
import com.bkm.mathanimation.model.TransformKeyframe
import com.bkm.mathanimation.ui.ExportUiState
import com.bkm.mathanimation.ui.theme.MathPalette
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.UUID

enum class ClipAddType(val label: String) {
    GRID("Grid"),
    GRAPH("Graph f(x)"),
    SURFACE_3D("3D Surface"),
    LATEX("LaTeX"),
    TEXT("Text"),
    VECTOR("Vector"),
    SHAPE("Shape"),
    TANGENT("Tangent"),
    INTEGRAL("Integral"),
    DYNAMICAL_SYSTEM("Chaos / ODE"),
    VECTOR_FIELD("Vector Field"),
    WAVE_INTERFERENCE("Double-Slit"),
    SMART_CONNECTOR("Connector"),
    PARAMETRIC("Parametric"),
    ANGLE_ARC("Angle Arc"),
    NUMBER_LINE("Number Line"),
    MATRIX_TABLE("Matrix / Table"),
    FREEHAND_DRAWING("Sketch / Chalk"),
    SOLID_3D("3D Shape")
}

class EditorViewModel(application: Application) : AndroidViewModel(application) {

    private val videoExporter = VideoExporter(application.applicationContext)
    private val projectRepository = ProjectRepository(application.applicationContext)
    private val settingsRepository = AppSettingsRepository(application.applicationContext)
    private val previewAudioPlayer = PreviewAudioPlayer()
    private val voiceoverRecorder = VoiceoverRecorder(application.applicationContext)

    val latexCache = LatexBitmapCache()

    val appSettings: StateFlow<AppSettings> = settingsRepository.settings

    private val _uiFeedbackMessage = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val uiFeedbackMessage: SharedFlow<String> = _uiFeedbackMessage.asSharedFlow()

    private val _project = MutableStateFlow(projectRepository.createBlankProject())
    val project: StateFlow<MathProject> = _project.asStateFlow()

    private val _currentTimeSec = MutableStateFlow(0f)
    val currentTimeSec: StateFlow<Float> = _currentTimeSec.asStateFlow()

    private val _isPlaying = MutableStateFlow(false)
    val isPlaying: StateFlow<Boolean> = _isPlaying.asStateFlow()

    private val _selectedClipId = MutableStateFlow<String?>(null)
    val selectedClipId: StateFlow<String?> = _selectedClipId.asStateFlow()

    private val _selectedAudioClipId = MutableStateFlow<String?>(null)
    val selectedAudioClipId: StateFlow<String?> = _selectedAudioClipId.asStateFlow()

    private val _isCameraTrackSelected = MutableStateFlow(false)
    val isCameraTrackSelected: StateFlow<Boolean> = _isCameraTrackSelected.asStateFlow()

    private val _selectedParameterId = MutableStateFlow<String?>(null)
    val selectedParameterId: StateFlow<String?> = _selectedParameterId.asStateFlow()

    private val _isDrawMode = MutableStateFlow(false)
    val isDrawMode: StateFlow<Boolean> = _isDrawMode.asStateFlow()

    private val _activeDrawTool = MutableStateFlow(DrawToolMode.FREEHAND)
    val activeDrawTool: StateFlow<DrawToolMode> = _activeDrawTool.asStateFlow()

    private val _activeBrushStyle = MutableStateFlow(InkBrushStyle.SMOOTH_INK)
    val activeBrushStyle: StateFlow<InkBrushStyle> = _activeBrushStyle.asStateFlow()

    private val _activeInkColorHex = MutableStateFlow(MathPalette.YELLOW_HEX)
    val activeInkColorHex: StateFlow<Long> = _activeInkColorHex.asStateFlow()

    private val _activeInkWidthScale = MutableStateFlow(1.0f)
    val activeInkWidthScale: StateFlow<Float> = _activeInkWidthScale.asStateFlow()

    private val _isRecordingVoiceover = MutableStateFlow(false)
    val isRecordingVoiceover: StateFlow<Boolean> = _isRecordingVoiceover.asStateFlow()

    private val _recordingElapsedSec = MutableStateFlow(0f)
    val recordingElapsedSec: StateFlow<Float> = _recordingElapsedSec.asStateFlow()

    private val _recordingAmplitude = MutableStateFlow(0f)
    val recordingAmplitude: StateFlow<Float> = _recordingAmplitude.asStateFlow()

    private val _exportState = MutableStateFlow<ExportUiState>(ExportUiState.Idle)
    val exportState: StateFlow<ExportUiState> = _exportState.asStateFlow()

    private val _savedProjects = MutableStateFlow<List<SavedProjectMeta>>(emptyList())
    val savedProjects: StateFlow<List<SavedProjectMeta>> = _savedProjects.asStateFlow()

    private val _updateCheckState = MutableStateFlow<UpdateCheckState>(UpdateCheckState.Idle)
    val updateCheckState: StateFlow<UpdateCheckState> = _updateCheckState.asStateFlow()

    private val undoStack = ArrayDeque<MathProject>()
    private val redoStack = ArrayDeque<MathProject>()

    private val _canUndo = MutableStateFlow(false)
    val canUndo: StateFlow<Boolean> = _canUndo.asStateFlow()

    private val _canRedo = MutableStateFlow(false)
    val canRedo: StateFlow<Boolean> = _canRedo.asStateFlow()

    private var playbackJob: Job? = null
    private var exportJob: Job? = null
    private var recordingJob: Job? = null
    private var updateCheckJob: Job? = null
    private var recordingStartTimeSec: Float = 0f

    init {
        pruneOrphanedAudioFilesAsync()
        checkForUpdates(silent = true)
    }

    // -------------------------------------------------------------------------
    // Lifecycle & App Settings
    // -------------------------------------------------------------------------
    fun onAppBackgrounded() {
        pause()
        if (_isRecordingVoiceover.value) {
            stopVoiceoverRecording()
        }
        if (settingsRepository.settings.value.autoSaveOnExit) {
            val snapshot = _project.value
            viewModelScope.launch {
                withContext(NonCancellable) {
                    autoSaveProjectIfNeeded(snapshot)
                }
            }
        }
    }

    fun setDefaultSnapEnabled(enabled: Boolean) = settingsRepository.setDefaultSnapEnabled(enabled)
    fun setHapticFeedbackEnabled(enabled: Boolean) = settingsRepository.setHapticFeedbackEnabled(enabled)
    fun setAutoSaveOnExit(enabled: Boolean) = settingsRepository.setAutoSaveOnExit(enabled)
    fun setCanvasBackgroundHex(hex: Long) = settingsRepository.setCanvasBackgroundHex(hex)
    fun setDefaultExportResolution(resolution: String) = settingsRepository.setDefaultExportResolution(resolution)
    fun setDefaultExportFps(fps: Int) = settingsRepository.setDefaultExportFps(fps)
    fun setPreview3DDetailCap(cap: Int) = settingsRepository.setPreview3DDetailCap(cap)

    fun resetAppSettingsToDefaults() {
        settingsRepository.resetToDefaults()
    }

    fun clearLatexCache() {
        latexCache.clear()
        _uiFeedbackMessage.tryEmit("Cache cleared")
    }

    fun checkForUpdates(silent: Boolean = false) {
        if (updateCheckJob?.isActive == true) return
        if (!silent) {
            _updateCheckState.value = UpdateCheckState.Checking
        }
        val currentVersion = AppUpdateChecker.readInstalledVersionName(getApplication())
        updateCheckJob = viewModelScope.launch {
            val result = AppUpdateChecker.checkLatestRelease(currentVersion)
            if (!silent || result is UpdateCheckState.UpdateAvailable) {
                _updateCheckState.value = result
            }
        }
    }

    // -------------------------------------------------------------------------
    // Playback
    // -------------------------------------------------------------------------
    fun togglePlay() {
        if (_isPlaying.value) pause() else play()
    }

    fun play() {
        if (_isPlaying.value) return
        if (_isRecordingVoiceover.value) stopVoiceoverRecording()
        val duration = _project.value.durationSec.coerceAtLeast(0.1f)
        if (_currentTimeSec.value >= duration - 0.01f) {
            _currentTimeSec.value = 0f
        }
        _isPlaying.value = true
        previewAudioPlayer.syncToPlayback(_project.value.audioClips, _currentTimeSec.value, true)

        playbackJob?.cancel()
        playbackJob = viewModelScope.launch(AndroidUiDispatcher.Main) {
            var lastFrameNanos = withFrameNanos { it }
            while (isActive && _isPlaying.value) {
                val nowNanos = withFrameNanos { it }
                val dtSec = ((nowNanos - lastFrameNanos) / 1_000_000_000f).coerceIn(0f, 0.1f)
                lastFrameNanos = nowNanos

                val proj = _project.value
                val totalDuration = proj.durationSec.coerceAtLeast(0.1f)
                val nextTime = _currentTimeSec.value + dtSec
                val wrappedTime = if (nextTime >= totalDuration) {
                    nextTime % totalDuration
                } else {
                    nextTime
                }
                _currentTimeSec.value = wrappedTime
                previewAudioPlayer.syncToPlayback(proj.audioClips, wrappedTime, true)
            }
        }
    }

    fun pause() {
        _isPlaying.value = false
        playbackJob?.cancel()
        playbackJob = null
        previewAudioPlayer.syncToPlayback(_project.value.audioClips, _currentTimeSec.value, false)
    }

    fun seekTo(timeSec: Float) {
        val maxTime = _project.value.durationSec.coerceAtLeast(0.1f)
        val clamped = timeSec.coerceIn(0f, maxTime)
        _currentTimeSec.value = clamped
        previewAudioPlayer.syncToPlayback(_project.value.audioClips, clamped, _isPlaying.value)
    }

    fun resetToStart() {
        pause()
        _currentTimeSec.value = 0f
        previewAudioPlayer.syncToPlayback(_project.value.audioClips, 0f, false)
    }

    // -------------------------------------------------------------------------
    // Selection & Draw Mode
    // -------------------------------------------------------------------------
    fun selectClip(id: String?) {
        if (id != _selectedClipId.value) {
            _isDrawMode.value = false
        }
        _selectedClipId.value = id
        if (id != null) {
            _selectedAudioClipId.value = null
            _isCameraTrackSelected.value = false
            _selectedParameterId.value = null
        }
    }

    fun setDrawTool(tool: DrawToolMode) {
        _activeDrawTool.value = tool
    }

    fun setBrushStyle(style: InkBrushStyle) {
        _activeBrushStyle.value = style
    }

    fun setInkColorHex(hex: Long) {
        _activeInkColorHex.value = hex
    }

    fun setInkWidthScale(scale: Float) {
        _activeInkWidthScale.value = scale.coerceIn(0.4f, 4.0f)
    }

    fun enterDrawMode(clipId: String) {
        selectClip(clipId)
        _isDrawMode.value = true
    }

    fun exitDrawMode() {
        _isDrawMode.value = false
    }

    fun selectAudioClip(id: String?) {
        _isDrawMode.value = false
        _selectedAudioClipId.value = id
        if (id != null) {
            _selectedClipId.value = null
            _isCameraTrackSelected.value = false
            _selectedParameterId.value = null
        }
    }

    fun selectCameraTrack() {
        _isDrawMode.value = false
        _selectedClipId.value = null
        _selectedAudioClipId.value = null
        _selectedParameterId.value = null
        _isCameraTrackSelected.value = true
    }

    fun selectParameter(id: String?) {
        _isDrawMode.value = false
        _selectedParameterId.value = id
        if (id != null) {
            _selectedClipId.value = null
            _selectedAudioClipId.value = null
            _isCameraTrackSelected.value = false
        }
    }

    fun deselectAll() {
        _isDrawMode.value = false
        _selectedClipId.value = null
        _selectedAudioClipId.value = null
        _selectedParameterId.value = null
        _isCameraTrackSelected.value = false
    }

    // -------------------------------------------------------------------------
    // Undo / Redo
    // -------------------------------------------------------------------------
    fun beginGestureEdit() {
        pushUndoSnapshot(_project.value)
    }

    fun commitGestureEdit() {
        val last = undoStack.lastOrNull()
        if (last != null && last == _project.value) {
            undoStack.removeLastOrNull()
            syncUndoRedoFlags()
        }
    }

    fun undo() {
        val previous = undoStack.removeLastOrNull() ?: return
        redoStack.addLast(_project.value)
        _project.value = previous
        validateSelections(previous)
        syncUndoRedoFlags()
        previewAudioPlayer.syncToPlayback(previous.audioClips, _currentTimeSec.value, _isPlaying.value)
    }

    fun redo() {
        val next = redoStack.removeLastOrNull() ?: return
        undoStack.addLast(_project.value)
        _project.value = next
        validateSelections(next)
        syncUndoRedoFlags()
        previewAudioPlayer.syncToPlayback(next.audioClips, _currentTimeSec.value, _isPlaying.value)
    }

    private fun validateSelections(project: MathProject) {
        val selected = _selectedClipId.value?.let { id -> project.clips.firstOrNull { it.id == id } }
        if (selected == null) {
            _selectedClipId.value = null
            _isDrawMode.value = false
        } else if (selected.mathObject !is MathObject.FreehandDrawing) {
            _isDrawMode.value = false
        }
        if (_selectedAudioClipId.value != null && project.audioClips.none { it.id == _selectedAudioClipId.value }) {
            _selectedAudioClipId.value = null
        }
        if (_selectedParameterId.value != null && project.parameters.none { it.id == _selectedParameterId.value }) {
            _selectedParameterId.value = null
        }
    }

    // -------------------------------------------------------------------------
    // Clip CRUD
    // -------------------------------------------------------------------------
    fun addClip(type: ClipAddType) {
        val currentProject = _project.value
        pushUndoSnapshot(currentProject)

        val startSec = _currentTimeSec.value.coerceAtLeast(0f)
        val defaultDuration = 3.0f
        val openTrack = findOpenTrack(currentProject.clips, startSec, defaultDuration)
        val newId = UUID.randomUUID().toString()

        val newClip = when (type) {
            ClipAddType.GRID -> MathClip(
                id = newId,
                name = "Coordinate Grid",
                trackIndex = openTrack,
                startTimeSec = startSec,
                durationSec = defaultDuration,
                color = MathPalette.BLUE_INT,
                entryAnim = AnimationType.DRAW_ON,
                easing = EasingType.EASE_OUT_CUBIC,
                mathObject = MathObject.CoordinateGrid(
                    showSubGrid = true,
                    animateTransform = false,
                    iHatX = 1f, iHatY = 0f,
                    jHatX = 0f, jHatY = 1f
                )
            )
            ClipAddType.GRAPH -> MathClip(
                id = newId,
                name = "sin(x)",
                trackIndex = openTrack,
                startTimeSec = startSec,
                durationSec = defaultDuration,
                color = MathPalette.GREEN_INT,
                entryAnim = AnimationType.DRAW_ON,
                easing = EasingType.EASE_IN_OUT_CUBIC,
                mathObject = MathObject.FunctionGraph(
                    expression = "sin(x)",
                    xMin = -6f,
                    xMax = 6f,
                    strokeWidthPx = 5f
                )
            )
            ClipAddType.SURFACE_3D -> MathClip(
                id = newId,
                name = "3D Surface",
                trackIndex = openTrack,
                startTimeSec = startSec,
                durationSec = defaultDuration,
                color = MathPalette.BLUE_INT,
                entryAnim = AnimationType.DRAW_ON,
                easing = EasingType.SMOOTH,
                mathObject = MathObject.Surface3D()
            )
            ClipAddType.LATEX -> MathClip(
                id = newId,
                name = "Equation",
                trackIndex = openTrack,
                startTimeSec = startSec,
                durationSec = defaultDuration,
                color = MathPalette.YELLOW_INT,
                entryAnim = AnimationType.DRAW_ON,
                easing = EasingType.EASE_OUT_CUBIC,
                mathObject = MathObject.LatexEquation(
                    latex = "e^{i\\pi} + 1 = 0",
                    x = 0f,
                    y = 2.2f,
                    fontSizePx = 72f
                )
            )
            ClipAddType.TEXT -> MathClip(
                id = newId,
                name = "Text",
                trackIndex = openTrack,
                startTimeSec = startSec,
                durationSec = defaultDuration,
                color = MathPalette.WHITE_INT,
                entryAnim = AnimationType.FADE_IN,
                easing = EasingType.SMOOTH,
                mathObject = MathObject.PlainText(
                    text = "New Text",
                    x = 0f,
                    y = 0f,
                    fontSizeSp = 52f
                )
            )
            ClipAddType.VECTOR -> MathClip(
                id = newId,
                name = "Vector v",
                trackIndex = openTrack,
                startTimeSec = startSec,
                durationSec = defaultDuration,
                color = MathPalette.RED_INT,
                entryAnim = AnimationType.DRAW_ON,
                easing = EasingType.EASE_OUT_CUBIC,
                mathObject = MathObject.MathVector(
                    startX = 0f,
                    startY = 0f,
                    endX = 2.5f,
                    endY = 1.8f,
                    strokeWidthPx = 6f
                )
            )
            ClipAddType.SHAPE -> MathClip(
                id = newId,
                name = "Circle",
                trackIndex = openTrack,
                startTimeSec = startSec,
                durationSec = defaultDuration,
                color = MathPalette.PURPLE_INT,
                entryAnim = AnimationType.DRAW_ON,
                easing = EasingType.EASE_OUT_CUBIC,
                mathObject = MathObject.GeometricShape(
                    shapeType = ShapeType.CIRCLE,
                    x = 0f,
                    y = 0f,
                    radius = 1.5f,
                    width = 2.4f,
                    height = 1.6f,
                    sides = 6,
                    strokeWidthPx = 5f,
                    fillAlpha = 0.22f
                )
            )
            ClipAddType.TANGENT -> MathClip(
                id = newId,
                name = "Tangent Line",
                trackIndex = openTrack,
                startTimeSec = startSec,
                durationSec = defaultDuration,
                color = MathPalette.YELLOW_INT,
                entryAnim = AnimationType.DRAW_ON,
                easing = EasingType.SMOOTH,
                mathObject = MathObject.TangentSecantLine(
                    targetGraphClipId = resolveDefaultGraphClipId(currentProject)
                )
            )
            ClipAddType.INTEGRAL -> MathClip(
                id = newId,
                name = "Riemann Integral",
                trackIndex = openTrack,
                startTimeSec = startSec,
                durationSec = defaultDuration,
                color = MathPalette.BLUE_INT,
                entryAnim = AnimationType.DRAW_ON,
                easing = EasingType.SMOOTH,
                mathObject = MathObject.RiemannIntegral(
                    targetGraphClipId = resolveDefaultGraphClipId(currentProject)
                )
            )
            ClipAddType.DYNAMICAL_SYSTEM -> MathClip(
                id = newId,
                name = "Lorenz Attractor",
                trackIndex = openTrack,
                startTimeSec = startSec,
                durationSec = 6.0f,
                color = MathPalette.BLUE_INT,
                entryAnim = AnimationType.FADE_IN,
                easing = EasingType.SMOOTH,
                mathObject = MathObject.DynamicalSystem()
            )
            ClipAddType.VECTOR_FIELD -> MathClip(
                id = newId,
                name = "Vector Field",
                trackIndex = openTrack,
                startTimeSec = startSec,
                durationSec = 4.0f,
                color = MathPalette.BLUE_INT,
                entryAnim = AnimationType.FADE_IN,
                easing = EasingType.SMOOTH,
                mathObject = MathObject.VectorField()
            )
            ClipAddType.WAVE_INTERFERENCE -> MathClip(
                id = newId,
                name = "Double-Slit Wave",
                trackIndex = openTrack,
                startTimeSec = startSec,
                durationSec = 5.0f,
                color = MathPalette.BLUE_INT,
                entryAnim = AnimationType.FADE_IN,
                easing = EasingType.SMOOTH,
                mathObject = MathObject.WaveInterferenceField()
            )
            ClipAddType.SMART_CONNECTOR -> {
                val nonGridClips = currentProject.clips.filter { it.mathObject !is MathObject.CoordinateGrid }
                val (fromId, toId) = if (nonGridClips.size >= 2) {
                    nonGridClips[nonGridClips.size - 2].id to nonGridClips[nonGridClips.size - 1].id
                } else {
                    "" to ""
                }
                val maxZ = currentProject.clips.maxOfOrNull { it.zOrder } ?: 0
                MathClip(
                    id = newId,
                    name = "Connector",
                    trackIndex = openTrack,
                    startTimeSec = startSec,
                    durationSec = 4.0f,
                    color = MathPalette.BLUE_INT,
                    entryAnim = AnimationType.DRAW_ON,
                    easing = EasingType.SMOOTH,
                    zOrder = maxZ + 1,
                    mathObject = MathObject.SmartConnector(
                        fromClipId = fromId,
                        toClipId = toId
                    )
                )
            }
            ClipAddType.PARAMETRIC -> MathClip(
                id = newId,
                name = "Parametric Curve",
                trackIndex = openTrack,
                startTimeSec = startSec,
                durationSec = 4.0f,
                color = MathPalette.TEAL_INT,
                entryAnim = AnimationType.DRAW_ON,
                easing = EasingType.SMOOTH,
                mathObject = MathObject.ParametricCurve()
            )
            ClipAddType.ANGLE_ARC -> {
                val vectors = currentProject.clips.filter { it.mathObject is MathObject.MathVector }
                val (vecAId, vecBId) = if (vectors.size >= 2) {
                    vectors[vectors.size - 2].id to vectors[vectors.size - 1].id
                } else {
                    "" to ""
                }
                val maxZ = currentProject.clips.maxOfOrNull { it.zOrder } ?: 0
                MathClip(
                    id = newId,
                    name = "Angle Arc",
                    trackIndex = openTrack,
                    startTimeSec = startSec,
                    durationSec = 4.0f,
                    color = MathPalette.YELLOW_INT,
                    entryAnim = AnimationType.DRAW_ON,
                    easing = EasingType.SMOOTH,
                    zOrder = maxZ + 1,
                    mathObject = MathObject.AngleArc(
                        vectorAClipId = vecAId,
                        vectorBClipId = vecBId
                    )
                )
            }
            ClipAddType.NUMBER_LINE -> MathClip(
                id = newId,
                name = "Number Line",
                trackIndex = openTrack,
                startTimeSec = startSec,
                durationSec = 4.0f,
                color = MathPalette.BLUE_INT,
                entryAnim = AnimationType.DRAW_ON,
                easing = EasingType.SMOOTH,
                mathObject = MathObject.NumberLine(
                    pointers = listOf(
                        com.bkm.mathanimation.model.NumberLinePointer(
                            valueExpr = "0",
                            colorHex = MathPalette.YELLOW_HEX,
                            showValueBadge = true,
                            showAbove = true
                        )
                    )
                )
            )
            ClipAddType.MATRIX_TABLE -> MathClip(
                id = newId,
                name = "Matrix / Table",
                trackIndex = openTrack,
                startTimeSec = startSec,
                durationSec = 4.0f,
                color = MathPalette.WHITE_INT,
                entryAnim = AnimationType.DRAW_ON,
                easing = EasingType.SMOOTH,
                mathObject = MathObject.MathMatrixTable()
            )
            ClipAddType.FREEHAND_DRAWING -> {
                val maxZ = currentProject.clips.maxOfOrNull { it.zOrder } ?: 0
                MathClip(
                    id = newId,
                    name = "Sketch / Chalk",
                    trackIndex = openTrack,
                    startTimeSec = startSec,
                    durationSec = 4.0f,
                    color = MathPalette.YELLOW_INT,
                    entryAnim = AnimationType.DRAW_ON,
                    easing = EasingType.SMOOTH,
                    zOrder = maxZ + 1,
                    mathObject = MathObject.FreehandDrawing()
                )
            }
            ClipAddType.SOLID_3D -> {
                val maxZ = currentProject.clips.maxOfOrNull { it.zOrder } ?: 0
                MathClip(
                    id = newId,
                    name = "3D Cube",
                    trackIndex = openTrack,
                    startTimeSec = startSec,
                    durationSec = 4.0f,
                    color = MathPalette.BLUE_INT,
                    entryAnim = AnimationType.DRAW_ON,
                    easing = EasingType.SMOOTH,
                    zOrder = maxZ + 1,
                    mathObject = MathObject.Solid3D()
                )
            }
        }

        val updatedClips = currentProject.clips + newClip
        val updatedDuration = maxOf(currentProject.durationSec, newClip.startTimeSec + newClip.durationSec)
        val enable3D = currentProject.is3DMode ||
            type == ClipAddType.SURFACE_3D ||
            type == ClipAddType.DYNAMICAL_SYSTEM ||
            type == ClipAddType.SOLID_3D
        val updatedPitch = if (enable3D && currentProject.cameraPitchDeg < 1f) 55f else currentProject.cameraPitchDeg
        _project.value = currentProject.copy(
            clips = updatedClips,
            durationSec = updatedDuration,
            is3DMode = enable3D,
            cameraPitchDeg = updatedPitch
        )
        selectClip(newId)
        if (type == ClipAddType.FREEHAND_DRAWING) {
            _isDrawMode.value = true
        }
    }

    private fun resolveDefaultGraphClipId(project: MathProject): String {
        val selected = project.clips.firstOrNull { it.id == _selectedClipId.value }
        if (selected?.mathObject is MathObject.FunctionGraph) return selected.id
        return project.clips.firstOrNull { it.mathObject is MathObject.FunctionGraph }?.id ?: ""
    }

    fun addSmartConnector() {
        addClip(ClipAddType.SMART_CONNECTOR)
    }

    fun addFreehandDrawing() {
        addClip(ClipAddType.FREEHAND_DRAWING)
    }

    fun addSolid3D() {
        addClip(ClipAddType.SOLID_3D)
    }

    fun addStrokeToDrawing(clipId: String, stroke: InkStroke) {
        val currentProject = _project.value
        if (currentProject.clips.none { it.id == clipId && it.mathObject is MathObject.FreehandDrawing }) return
        pushUndoSnapshot(currentProject)
        _project.value = currentProject.copy(
            clips = currentProject.clips.map { clip ->
                val obj = clip.mathObject
                if (clip.id == clipId && obj is MathObject.FreehandDrawing) {
                    clip.copy(mathObject = obj.copy(strokes = obj.strokes + stroke))
                } else clip
            }
        )
    }

    fun eraseStrokeFromDrawing(clipId: String, strokeId: String) {
        val currentProject = _project.value
        val target = currentProject.clips.firstOrNull { it.id == clipId }
        val drawing = target?.mathObject as? MathObject.FreehandDrawing ?: return
        if (drawing.strokes.none { it.id == strokeId }) return
        pushUndoSnapshot(currentProject)
        _project.value = currentProject.copy(
            clips = currentProject.clips.map { clip ->
                val obj = clip.mathObject
                if (clip.id == clipId && obj is MathObject.FreehandDrawing) {
                    clip.copy(mathObject = obj.copy(strokes = obj.strokes.filterNot { it.id == strokeId }))
                } else clip
            }
        )
    }

    fun undoLastStroke(clipId: String) {
        val currentProject = _project.value
        val target = currentProject.clips.firstOrNull { it.id == clipId }
        val drawing = target?.mathObject as? MathObject.FreehandDrawing ?: return
        if (drawing.strokes.isEmpty()) return
        pushUndoSnapshot(currentProject)
        _project.value = currentProject.copy(
            clips = currentProject.clips.map { clip ->
                val obj = clip.mathObject
                if (clip.id == clipId && obj is MathObject.FreehandDrawing && obj.strokes.isNotEmpty()) {
                    clip.copy(mathObject = obj.copy(strokes = obj.strokes.dropLast(1)))
                } else clip
            }
        )
    }

    fun clearAllStrokes(clipId: String) {
        val currentProject = _project.value
        val target = currentProject.clips.firstOrNull { it.id == clipId }
        val drawing = target?.mathObject as? MathObject.FreehandDrawing ?: return
        if (drawing.strokes.isEmpty()) return
        pushUndoSnapshot(currentProject)
        _project.value = currentProject.copy(
            clips = currentProject.clips.map { clip ->
                val obj = clip.mathObject
                if (clip.id == clipId && obj is MathObject.FreehandDrawing) {
                    clip.copy(mathObject = obj.copy(strokes = emptyList()))
                } else clip
            }
        )
    }

    fun toggleClipLock(clipId: String) {
        val currentProject = _project.value
        if (currentProject.clips.none { it.id == clipId }) return
        pushUndoSnapshot(currentProject)
        _project.value = currentProject.copy(
            clips = currentProject.clips.map { clip ->
                if (clip.id == clipId) clip.copy(isLocked = !clip.isLocked) else clip
            }
        )
    }

    fun toggleClipVisibility(clipId: String) {
        val currentProject = _project.value
        if (currentProject.clips.none { it.id == clipId }) return
        pushUndoSnapshot(currentProject)
        _project.value = currentProject.copy(
            clips = currentProject.clips.map { clip ->
                if (clip.id == clipId) clip.copy(isVisible = !clip.isVisible) else clip
            }
        )
    }

    fun bringClipForward(clipId: String) {
        val currentProject = _project.value
        val target = currentProject.clips.firstOrNull { it.id == clipId } ?: return
        val nextHigher = currentProject.clips
            .filter { it.id != clipId && it.zOrder >= target.zOrder }
            .minByOrNull { it.zOrder }
        val newZ = if (nextHigher != null) nextHigher.zOrder + 1 else target.zOrder + 1
        pushUndoSnapshot(currentProject)
        _project.value = currentProject.copy(
            clips = currentProject.clips.map { clip ->
                if (clip.id == clipId) clip.copy(zOrder = newZ) else clip
            }
        )
    }

    fun sendClipBackward(clipId: String) {
        val currentProject = _project.value
        val target = currentProject.clips.firstOrNull { it.id == clipId } ?: return
        val nextLower = currentProject.clips
            .filter { it.id != clipId && it.zOrder <= target.zOrder }
            .maxByOrNull { it.zOrder }
        val newZ = if (nextLower != null) nextLower.zOrder - 1 else target.zOrder - 1
        pushUndoSnapshot(currentProject)
        _project.value = currentProject.copy(
            clips = currentProject.clips.map { clip ->
                if (clip.id == clipId) clip.copy(zOrder = newZ) else clip
            }
        )
    }

    fun setClipParent(clipId: String, parentId: String) {
        val currentProject = _project.value
        if (currentProject.clips.none { it.id == clipId }) return
        if (HierarchyResolver.wouldCreateCycle(clipId, parentId, currentProject.clips)) {
            _uiFeedbackMessage.tryEmit("Cannot parent to self or descendant")
            return
        }
        pushUndoSnapshot(currentProject)
        _project.value = currentProject.copy(
            clips = currentProject.clips.map { clip ->
                if (clip.id == clipId) clip.copy(parentClipId = parentId) else clip
            }
        )
    }

    fun setClipFollowPath(clipId: String, pathClipId: String) {
        val currentProject = _project.value
        if (currentProject.clips.none { it.id == clipId }) return
        if (pathClipId.isNotBlank() &&
            HierarchyResolver.wouldCreateCycle(clipId, pathClipId, currentProject.clips)
        ) {
            _uiFeedbackMessage.tryEmit("Cannot follow self or dependent path")
            return
        }
        pushUndoSnapshot(currentProject)
        _project.value = currentProject.copy(
            clips = currentProject.clips.map { clip ->
                if (clip.id == clipId) clip.copy(followPathClipId = pathClipId) else clip
            }
        )
    }

    fun deleteSelectedClip() {
        val targetId = _selectedClipId.value ?: return
        val currentProject = _project.value
        if (currentProject.clips.none { it.id == targetId }) return

        pushUndoSnapshot(currentProject)
        _project.value = currentProject.copy(
            clips = currentProject.clips
                .filterNot { it.id == targetId }
                .map { clip ->
                    var updated = clip
                    if (updated.parentClipId == targetId) updated = updated.copy(parentClipId = "")
                    if (updated.followPathClipId == targetId) updated = updated.copy(followPathClipId = "")
                    updated
                }
        )
        _selectedClipId.value = null
        _isDrawMode.value = false
    }

    fun duplicateSelectedClip() {
        val targetId = _selectedClipId.value ?: return
        val currentProject = _project.value
        val source = currentProject.clips.firstOrNull { it.id == targetId } ?: return

        pushUndoSnapshot(currentProject)
        val newStart = source.startTimeSec + 0.5f
        val openTrack = findOpenTrack(currentProject.clips, newStart, source.durationSec)
        val copyId = UUID.randomUUID().toString()
        val copyClip = source.copy(
            id = copyId,
            name = "${source.name} Copy",
            trackIndex = openTrack,
            startTimeSec = newStart
        )

        val updatedDuration = maxOf(currentProject.durationSec, copyClip.startTimeSec + copyClip.durationSec)
        _project.value = currentProject.copy(
            clips = currentProject.clips + copyClip,
            durationSec = updatedDuration
        )
        selectClip(copyId)
    }

    fun updateClip(clip: MathClip, recordUndo: Boolean = true) {
        val currentProject = _project.value
        if (recordUndo) pushUndoSnapshot(currentProject)
        _project.value = currentProject.copy(
            clips = currentProject.clips.map { if (it.id == clip.id) clip else it }
        )
    }

    fun moveClip(id: String, newStartSec: Float, newTrackIndex: Int) {
        val clampedStart = newStartSec.coerceAtLeast(0f)
        val clampedTrack = newTrackIndex.coerceIn(0, MAX_TRACKS - 1)

        _project.update { current ->
            val updatedClips = current.clips.map { clip ->
                if (clip.id == id) {
                    clip.copy(startTimeSec = clampedStart, trackIndex = clampedTrack)
                } else {
                    clip
                }
            }
            val maxEnd = updatedClips.maxOfOrNull { it.startTimeSec + it.durationSec } ?: current.durationSec
            current.copy(
                clips = updatedClips,
                durationSec = maxOf(current.durationSec, maxEnd)
            )
        }
    }

    fun trimClip(id: String, newStartSec: Float, newDurationSec: Float) {
        val clampedStart = newStartSec.coerceAtLeast(0f)
        val clampedDuration = newDurationSec.coerceAtLeast(MIN_CLIP_DURATION_SEC)

        _project.update { current ->
            val updatedClips = current.clips.map { clip ->
                if (clip.id == id) {
                    clip.copy(startTimeSec = clampedStart, durationSec = clampedDuration)
                } else {
                    clip
                }
            }
            val maxEnd = updatedClips.maxOfOrNull { it.startTimeSec + it.durationSec } ?: current.durationSec
            current.copy(
                clips = updatedClips,
                durationSec = maxOf(current.durationSec, maxEnd)
            )
        }
    }

    fun splitSelectedAtPlayhead() {
        val t = _currentTimeSec.value
        val targetClipId = _selectedClipId.value
        if (targetClipId != null) {
            val currentProject = _project.value
            val clip = currentProject.clips.firstOrNull { it.id == targetClipId } ?: return
            val (leftClip, rightClip) = splitClipAtTime(clip, t) ?: return

            pushUndoSnapshot(currentProject)
            val updatedClips = currentProject.clips.flatMap { existing ->
                if (existing.id == clip.id) listOf(leftClip, rightClip) else listOf(existing)
            }
            _project.value = currentProject.copy(clips = updatedClips)
            selectClip(rightClip.id)
            return
        }

        val targetAudioId = _selectedAudioClipId.value ?: return
        val currentProject = _project.value
        val audioClip = currentProject.audioClips.firstOrNull { it.id == targetAudioId } ?: return
        val (leftAudio, rightAudio) = splitAudioClipAtTime(audioClip, t) ?: return

        pushUndoSnapshot(currentProject)
        val updatedAudio = currentProject.audioClips.flatMap { existing ->
            if (existing.id == audioClip.id) listOf(leftAudio, rightAudio) else listOf(existing)
        }
        _project.value = currentProject.copy(audioClips = updatedAudio)
        selectAudioClip(rightAudio.id)
    }

    fun trimSelectedLeftToPlayhead() {
        val t = _currentTimeSec.value
        val targetClipId = _selectedClipId.value
        if (targetClipId != null) {
            val currentProject = _project.value
            val clip = currentProject.clips.firstOrNull { it.id == targetClipId } ?: return
            val updatedClip = trimClipLeftAtTime(clip, t) ?: return

            pushUndoSnapshot(currentProject)
            _project.value = currentProject.copy(
                clips = currentProject.clips.map { if (it.id == clip.id) updatedClip else it }
            )
            return
        }

        val targetAudioId = _selectedAudioClipId.value ?: return
        val currentProject = _project.value
        val audioClip = currentProject.audioClips.firstOrNull { it.id == targetAudioId } ?: return
        val updatedAudio = trimAudioClipLeftAtTime(audioClip, t) ?: return

        pushUndoSnapshot(currentProject)
        _project.value = currentProject.copy(
            audioClips = currentProject.audioClips.map { if (it.id == audioClip.id) updatedAudio else it }
        )
    }

    fun trimSelectedRightToPlayhead() {
        val t = _currentTimeSec.value
        val targetClipId = _selectedClipId.value
        if (targetClipId != null) {
            val currentProject = _project.value
            val clip = currentProject.clips.firstOrNull { it.id == targetClipId } ?: return
            val updatedClip = trimClipRightAtTime(clip, t) ?: return

            pushUndoSnapshot(currentProject)
            _project.value = currentProject.copy(
                clips = currentProject.clips.map { if (it.id == clip.id) updatedClip else it }
            )
            return
        }

        val targetAudioId = _selectedAudioClipId.value ?: return
        val currentProject = _project.value
        val audioClip = currentProject.audioClips.firstOrNull { it.id == targetAudioId } ?: return
        val updatedAudio = trimAudioClipRightAtTime(audioClip, t) ?: return

        pushUndoSnapshot(currentProject)
        _project.value = currentProject.copy(
            audioClips = currentProject.audioClips.map { if (it.id == audioClip.id) updatedAudio else it }
        )
    }

    // -------------------------------------------------------------------------
    // Audio & Voiceover CRUD
    // -------------------------------------------------------------------------
    fun importAudioFromUri(uri: Uri) {
        val appContext = getApplication<Application>().applicationContext
        viewModelScope.launch {
            runCatching {
                val localFile = AudioStorageHelper.importFromUri(appContext, uri)
                val duration = AudioStorageHelper.readDurationSec(localFile)
                val displayName = AudioStorageHelper.resolveDisplayName(appContext, uri)
                val peaks = WaveformExtractor.extractPeaks(localFile)
                val startSec = _currentTimeSec.value.coerceAtLeast(0f)
                val clip = AudioClip(
                    id = UUID.randomUUID().toString(),
                    name = displayName,
                    localFilePath = localFile.absolutePath,
                    startTimeSec = startSec,
                    trimStartSec = 0f,
                    durationSec = duration,
                    sourceDurationSec = duration,
                    volume = 1f,
                    isMuted = false,
                    waveformPeaks = peaks
                )
                val current = _project.value
                pushUndoSnapshot(current)
                _project.value = current.copy(
                    audioClips = current.audioClips + clip,
                    durationSec = maxOf(current.durationSec, clip.startTimeSec + clip.durationSec)
                )
                selectAudioClip(clip.id)
            }
        }
    }

    fun startVoiceoverRecording() {
        if (_isRecordingVoiceover.value) return
        pause()
        recordingStartTimeSec = _currentTimeSec.value.coerceAtLeast(0f)
        try {
            voiceoverRecorder.startRecording()
        } catch (_: Throwable) {
            _isRecordingVoiceover.value = false
            return
        }

        _isRecordingVoiceover.value = true
        _recordingElapsedSec.value = 0f
        _recordingAmplitude.value = 0f
        val startNanos = System.nanoTime()

        recordingJob?.cancel()
        recordingJob = viewModelScope.launch {
            while (isActive && _isRecordingVoiceover.value) {
                delay(50L)
                _recordingElapsedSec.value = ((System.nanoTime() - startNanos) / 1_000_000_000f)
                    .coerceAtLeast(0f)
                _recordingAmplitude.value = voiceoverRecorder.maxAmplitude()
            }
        }
    }

    fun stopVoiceoverRecording() {
        if (!_isRecordingVoiceover.value) return
        _isRecordingVoiceover.value = false
        recordingJob?.cancel()
        recordingJob = null
        val file = voiceoverRecorder.stopRecording()
        _recordingElapsedSec.value = 0f
        _recordingAmplitude.value = 0f
        if (file == null || !file.exists() || file.length() == 0L) return

        viewModelScope.launch {
            val duration = AudioStorageHelper.readDurationSec(file)
            val peaks = WaveformExtractor.extractPeaks(file)
            val current = _project.value
            val voIndex = current.audioClips.count { it.name.startsWith("Voiceover") } + 1
            val clip = AudioClip(
                id = UUID.randomUUID().toString(),
                name = "Voiceover $voIndex",
                localFilePath = file.absolutePath,
                startTimeSec = recordingStartTimeSec,
                trimStartSec = 0f,
                durationSec = duration,
                sourceDurationSec = duration,
                volume = 1f,
                isMuted = false,
                waveformPeaks = peaks
            )
            pushUndoSnapshot(current)
            _project.value = current.copy(
                audioClips = current.audioClips + clip,
                durationSec = maxOf(current.durationSec, clip.startTimeSec + clip.durationSec)
            )
            selectAudioClip(clip.id)
        }
    }

    fun updateAudioClip(clip: AudioClip, recordUndo: Boolean = true) {
        val currentProject = _project.value
        if (recordUndo) pushUndoSnapshot(currentProject)
        val updated = currentProject.copy(
            audioClips = currentProject.audioClips.map { if (it.id == clip.id) clip else it }
        )
        _project.value = updated
        previewAudioPlayer.syncToPlayback(updated.audioClips, _currentTimeSec.value, _isPlaying.value)
    }

    fun moveAudioClip(id: String, newStartSec: Float) {
        val clampedStart = newStartSec.coerceAtLeast(0f)
        _project.update { current ->
            val updatedAudio = current.audioClips.map { clip ->
                if (clip.id == id) clip.copy(startTimeSec = clampedStart) else clip
            }
            val maxEnd = updatedAudio.maxOfOrNull { it.startTimeSec + it.durationSec } ?: current.durationSec
            current.copy(
                audioClips = updatedAudio,
                durationSec = maxOf(current.durationSec, maxEnd)
            )
        }
    }

    fun trimAudioClip(
        id: String,
        newStartSec: Float,
        newTrimStartSec: Float,
        newDurationSec: Float
    ) {
        val clampedStart = newStartSec.coerceAtLeast(0f)
        _project.update { current ->
            val updatedAudio = current.audioClips.map { clip ->
                if (clip.id == id) {
                    val maxTrimStart = (clip.sourceDurationSec - MIN_CLIP_DURATION_SEC).coerceAtLeast(0f)
                    val clampedTrim = newTrimStartSec.coerceIn(0f, maxTrimStart)
                    val maxDur = (clip.sourceDurationSec - clampedTrim).coerceAtLeast(MIN_CLIP_DURATION_SEC)
                    val clampedDur = newDurationSec.coerceIn(MIN_CLIP_DURATION_SEC, maxDur)
                    clip.copy(
                        startTimeSec = clampedStart,
                        trimStartSec = clampedTrim,
                        durationSec = clampedDur
                    )
                } else {
                    clip
                }
            }
            val maxEnd = updatedAudio.maxOfOrNull { it.startTimeSec + it.durationSec } ?: current.durationSec
            current.copy(
                audioClips = updatedAudio,
                durationSec = maxOf(current.durationSec, maxEnd)
            )
        }
    }

    fun duplicateSelectedAudioClip() {
        val targetId = _selectedAudioClipId.value ?: return
        val currentProject = _project.value
        val source = currentProject.audioClips.firstOrNull { it.id == targetId } ?: return

        pushUndoSnapshot(currentProject)
        val copyId = UUID.randomUUID().toString()
        val copyClip = source.copy(
            id = copyId,
            name = "${source.name} Copy",
            startTimeSec = source.startTimeSec + source.durationSec
        )
        _project.value = currentProject.copy(
            audioClips = currentProject.audioClips + copyClip,
            durationSec = maxOf(currentProject.durationSec, copyClip.startTimeSec + copyClip.durationSec)
        )
        selectAudioClip(copyId)
    }

    fun deleteSelectedAudioClip() {
        val targetId = _selectedAudioClipId.value ?: return
        val currentProject = _project.value
        if (currentProject.audioClips.none { it.id == targetId }) return

        pushUndoSnapshot(currentProject)
        val updated = currentProject.copy(
            audioClips = currentProject.audioClips.filterNot { it.id == targetId }
        )
        _project.value = updated
        _selectedAudioClipId.value = null
        previewAudioPlayer.syncToPlayback(updated.audioClips, _currentTimeSec.value, _isPlaying.value)
    }

    // -------------------------------------------------------------------------
    // Clip Transform & Keyframes
    // -------------------------------------------------------------------------
    fun updateSelectedClipTransform(
        x: Float,
        y: Float,
        scale: Float,
        rotationDeg: Float,
        recordUndo: Boolean = true
    ) {
        val targetId = _selectedClipId.value ?: return
        val currentProject = _project.value
        val clip = currentProject.clips.firstOrNull { it.id == targetId } ?: return
        if (recordUndo) pushUndoSnapshot(currentProject)

        val updatedClip = if (clip.keyframes.isEmpty()) {
            clip.copy(x = x, y = y, scale = scale, rotationDeg = rotationDeg)
        } else {
            val localTime = (_currentTimeSec.value - clip.startTimeSec).coerceIn(0f, clip.durationSec)
            val newKeyframes = upsertClipKeyframe(
                existing = clip.keyframes,
                localTimeSec = localTime,
                x = x,
                y = y,
                scale = scale,
                rotationDeg = rotationDeg
            )
            clip.copy(keyframes = newKeyframes)
        }

        _project.value = currentProject.copy(
            clips = currentProject.clips.map { if (it.id == targetId) updatedClip else it }
        )
    }

    fun translateSelectedClipWorld(dxWorld: Float, dyWorld: Float) {
        val targetId = _selectedClipId.value ?: return
        val clip = _project.value.clips.firstOrNull { it.id == targetId } ?: return
        val localTime = (_currentTimeSec.value - clip.startTimeSec).coerceIn(0f, clip.durationSec)
        val current = KeyframeEvaluator.evaluateClipTransform(clip, localTime)
        updateSelectedClipTransform(
            x = current.x + dxWorld,
            y = current.y + dyWorld,
            scale = current.scale,
            rotationDeg = current.rotationDeg,
            recordUndo = false
        )
    }

    fun addOrUpdateClipKeyframe(
        clipId: String,
        timeSec: Float,
        easing: EasingType? = null
    ) {
        val currentProject = _project.value
        val clip = currentProject.clips.firstOrNull { it.id == clipId } ?: return
        pushUndoSnapshot(currentProject)

        val localTime = (timeSec - clip.startTimeSec).coerceIn(0f, clip.durationSec)
        val evaluated = KeyframeEvaluator.evaluateClipTransform(clip, localTime)
        val newKeyframes = upsertClipKeyframe(
            existing = clip.keyframes,
            localTimeSec = localTime,
            x = evaluated.x,
            y = evaluated.y,
            scale = evaluated.scale,
            rotationDeg = evaluated.rotationDeg,
            easingOverride = easing
        )
        val updated = clip.copy(keyframes = newKeyframes)
        _project.value = currentProject.copy(
            clips = currentProject.clips.map { if (it.id == clipId) updated else it }
        )
    }

    fun removeClipKeyframeAt(clipId: String, timeSec: Float, toleranceSec: Float = KEYFRAME_TOLERANCE_SEC) {
        val currentProject = _project.value
        val clip = currentProject.clips.firstOrNull { it.id == clipId } ?: return
        val localTime = timeSec - clip.startTimeSec
        val toRemove = clip.keyframes.minByOrNull { kotlin.math.abs(it.timeOffsetSec - localTime) }
            ?.takeIf { kotlin.math.abs(it.timeOffsetSec - localTime) <= toleranceSec } ?: return

        pushUndoSnapshot(currentProject)
        val updated = clip.copy(keyframes = clip.keyframes.filterNot { it === toRemove })
        _project.value = currentProject.copy(
            clips = currentProject.clips.map { if (it.id == clipId) updated else it }
        )
    }

    fun updateVectorEndpoint(
        clipId: String,
        isStart: Boolean,
        localX: Float,
        localY: Float,
        pushUndo: Boolean = false
    ) {
        val currentProject = _project.value
        val clip = currentProject.clips.firstOrNull { it.id == clipId } ?: return
        val vector = clip.mathObject as? MathObject.MathVector ?: return
        if (pushUndo) pushUndoSnapshot(currentProject)

        val updatedVector = if (isStart) {
            vector.copy(startX = localX, startY = localY)
        } else {
            vector.copy(endX = localX, endY = localY)
        }
        val updatedClip = clip.copy(mathObject = updatedVector)
        _project.value = currentProject.copy(
            clips = currentProject.clips.map { if (it.id == clipId) updatedClip else it }
        )
    }

    // -------------------------------------------------------------------------
    // Camera Track Keyframes, 3D Mode & Base Camera
    // -------------------------------------------------------------------------
    fun set3DMode(enabled: Boolean) {
        val current = _project.value
        if (current.is3DMode == enabled) return
        pushUndoSnapshot(current)

        val updatedCameraKfs = if (enabled && current.cameraKeyframes.isNotEmpty() &&
            current.cameraKeyframes.all { it.pitchDeg < 1f }
        ) {
            current.cameraKeyframes.map { it.copy(pitchDeg = 55f, yawDeg = -45f) }
        } else {
            current.cameraKeyframes
        }
        val updatedBasePitch = if (enabled && current.cameraPitchDeg < 1f) 55f else current.cameraPitchDeg

        _project.value = current.copy(
            is3DMode = enabled,
            cameraPitchDeg = updatedBasePitch,
            cameraKeyframes = updatedCameraKfs
        )
    }

    fun getEffectiveCamera(timeSec: Float = _currentTimeSec.value): CameraState {
        val p = _project.value
        return KeyframeEvaluator.evaluateCamera(
            keyframes = p.cameraKeyframes,
            timeSec = timeSec,
            baseCamera = CameraState(
                centerX = p.cameraCenterX,
                centerY = p.cameraCenterY,
                zoom = p.cameraZoom,
                pitchDeg = p.cameraPitchDeg,
                yawDeg = p.cameraYawDeg,
                perspectiveStrength = p.cameraPerspectiveStrength
            )
        )
    }

    fun updateCameraAtCurrentTime(
        centerX: Float,
        centerY: Float,
        zoom: Float,
        pitchDeg: Float? = null,
        yawDeg: Float? = null,
        perspectiveStrength: Float? = null,
        pushUndo: Boolean = false
    ) {
        val currentProject = _project.value
        val t = _currentTimeSec.value
        val cur = getEffectiveCamera(t)
        val cx = centerX.coerceIn(-12f, 12f)
        val cy = centerY.coerceIn(-12f, 12f)
        val z = zoom.coerceIn(0.3f, 6.0f)
        val pitch = (pitchDeg ?: cur.pitchDeg).coerceIn(0f, 88f)
        val yaw = yawDeg ?: cur.yawDeg
        val persp = (perspectiveStrength ?: cur.perspectiveStrength).coerceIn(4f, 40f)

        if (currentProject.cameraKeyframes.isEmpty()) {
            if (pushUndo) pushUndoSnapshot(currentProject)
            _project.value = currentProject.copy(
                cameraCenterX = cx,
                cameraCenterY = cy,
                cameraZoom = z,
                cameraPitchDeg = pitch,
                cameraYawDeg = yaw,
                cameraPerspectiveStrength = persp
            )
        } else {
            val nearest = currentProject.cameraKeyframes.firstOrNull {
                kotlin.math.abs(it.timeSec - t) <= KEYFRAME_TOLERANCE_SEC
            }
            addOrUpdateCameraKeyframe(
                timeSec = t,
                centerX = cx,
                centerY = cy,
                zoom = z,
                pitchDeg = pitch,
                yawDeg = yaw,
                perspectiveStrength = persp,
                easing = nearest?.easingToNext ?: EasingType.SMOOTH,
                recordUndo = pushUndo
            )
        }
    }

    fun orbitCameraBy(deltaYawDeg: Float, deltaPitchDeg: Float) {
        val cam = getEffectiveCamera(_currentTimeSec.value)
        updateCameraAtCurrentTime(
            centerX = cam.centerX,
            centerY = cam.centerY,
            zoom = cam.zoom,
            pitchDeg = (cam.pitchDeg + deltaPitchDeg).coerceIn(0f, 88f),
            yawDeg = normalizeAngleDeg(cam.yawDeg + deltaYawDeg),
            perspectiveStrength = cam.perspectiveStrength,
            pushUndo = false
        )
    }

    fun zoomCameraBy(scaleFactor: Float) {
        val cam = getEffectiveCamera(_currentTimeSec.value)
        updateCameraAtCurrentTime(
            centerX = cam.centerX,
            centerY = cam.centerY,
            zoom = (cam.zoom * scaleFactor).coerceIn(0.3f, 6.0f),
            pitchDeg = cam.pitchDeg,
            yawDeg = cam.yawDeg,
            perspectiveStrength = cam.perspectiveStrength,
            pushUndo = false
        )
    }

    fun setCameraAngles(pitchDeg: Float, yawDeg: Float, recordUndo: Boolean = true) {
        val cam = getEffectiveCamera(_currentTimeSec.value)
        updateCameraAtCurrentTime(
            centerX = cam.centerX,
            centerY = cam.centerY,
            zoom = cam.zoom,
            pitchDeg = pitchDeg.coerceIn(0f, 88f),
            yawDeg = normalizeAngleDeg(yawDeg),
            perspectiveStrength = cam.perspectiveStrength,
            pushUndo = recordUndo
        )
    }

    fun setCameraPerspective(perspectiveStrength: Float, recordUndo: Boolean = false) {
        val cam = getEffectiveCamera(_currentTimeSec.value)
        updateCameraAtCurrentTime(
            centerX = cam.centerX,
            centerY = cam.centerY,
            zoom = cam.zoom,
            pitchDeg = cam.pitchDeg,
            yawDeg = cam.yawDeg,
            perspectiveStrength = perspectiveStrength.coerceIn(4f, 40f),
            pushUndo = recordUndo
        )
    }

    fun resetCameraView() {
        updateCameraAtCurrentTime(
            centerX = 0f,
            centerY = 0f,
            zoom = 1f,
            pitchDeg = 55f,
            yawDeg = -45f,
            perspectiveStrength = 14f,
            pushUndo = true
        )
    }

    fun addOrUpdateCameraKeyframe(
        timeSec: Float,
        centerX: Float,
        centerY: Float,
        zoom: Float,
        pitchDeg: Float = getEffectiveCamera(timeSec).pitchDeg,
        yawDeg: Float = getEffectiveCamera(timeSec).yawDeg,
        perspectiveStrength: Float = getEffectiveCamera(timeSec).perspectiveStrength,
        easing: EasingType = EasingType.SMOOTH,
        recordUndo: Boolean = true
    ) {
        val currentProject = _project.value
        if (recordUndo) pushUndoSnapshot(currentProject)

        val clampedTime = timeSec.coerceIn(0f, currentProject.durationSec)
        val clampedPitch = pitchDeg.coerceIn(0f, 88f)
        val clampedPersp = perspectiveStrength.coerceIn(4f, 40f)
        val existingIdx = currentProject.cameraKeyframes.indexOfFirst {
            kotlin.math.abs(it.timeSec - clampedTime) <= KEYFRAME_TOLERANCE_SEC
        }

        val updatedList = if (existingIdx >= 0) {
            currentProject.cameraKeyframes.mapIndexed { idx, kf ->
                if (idx == existingIdx) {
                    kf.copy(
                        centerX = centerX,
                        centerY = centerY,
                        zoom = zoom.coerceIn(0.3f, 6.0f),
                        pitchDeg = clampedPitch,
                        yawDeg = yawDeg,
                        perspectiveStrength = clampedPersp,
                        easingToNext = easing
                    )
                } else kf
            }
        } else {
            (currentProject.cameraKeyframes + CameraKeyframe(
                timeSec = clampedTime,
                centerX = centerX,
                centerY = centerY,
                zoom = zoom.coerceIn(0.3f, 6.0f),
                pitchDeg = clampedPitch,
                yawDeg = yawDeg,
                perspectiveStrength = clampedPersp,
                easingToNext = easing
            )).sortedBy { it.timeSec }
        }

        _project.value = currentProject.copy(cameraKeyframes = updatedList)
    }

    fun removeCameraKeyframeAt(timeSec: Float, toleranceSec: Float = KEYFRAME_TOLERANCE_SEC) {
        val currentProject = _project.value
        val toRemove = currentProject.cameraKeyframes.minByOrNull { kotlin.math.abs(it.timeSec - timeSec) }
            ?.takeIf { kotlin.math.abs(it.timeSec - timeSec) <= toleranceSec } ?: return

        pushUndoSnapshot(currentProject)
        _project.value = currentProject.copy(
            cameraKeyframes = currentProject.cameraKeyframes.filterNot { it === toRemove }
        )
    }

    fun panCameraBy(dxWorld: Float, dyWorld: Float) {
        val cam = getEffectiveCamera(_currentTimeSec.value)
        updateCameraAtCurrentTime(
            centerX = cam.centerX - dxWorld,
            centerY = cam.centerY - dyWorld,
            zoom = cam.zoom,
            pushUndo = false
        )
    }

    fun jumpToPreviousKeyframe() {
        val t = _currentTimeSec.value
        when {
            _isCameraTrackSelected.value -> {
                val prev = _project.value.cameraKeyframes
                    .map { it.timeSec }
                    .filter { it < t - KEYFRAME_TOLERANCE_SEC }
                    .maxOrNull() ?: return
                seekTo(prev)
            }
            _selectedParameterId.value != null -> {
                val param = _project.value.parameters.firstOrNull { it.id == _selectedParameterId.value } ?: return
                val prev = param.keyframes
                    .map { it.timeSec }
                    .filter { it < t - KEYFRAME_TOLERANCE_SEC }
                    .maxOrNull() ?: return
                seekTo(prev)
            }
            else -> {
                val clip = _project.value.clips.firstOrNull { it.id == _selectedClipId.value } ?: return
                val prev = clip.keyframes
                    .map { clip.startTimeSec + it.timeOffsetSec }
                    .filter { it < t - KEYFRAME_TOLERANCE_SEC }
                    .maxOrNull() ?: return
                seekTo(prev)
            }
        }
    }

    fun jumpToNextKeyframe() {
        val t = _currentTimeSec.value
        when {
            _isCameraTrackSelected.value -> {
                val next = _project.value.cameraKeyframes
                    .map { it.timeSec }
                    .filter { it > t + KEYFRAME_TOLERANCE_SEC }
                    .minOrNull() ?: return
                seekTo(next)
            }
            _selectedParameterId.value != null -> {
                val param = _project.value.parameters.firstOrNull { it.id == _selectedParameterId.value } ?: return
                val next = param.keyframes
                    .map { it.timeSec }
                    .filter { it > t + KEYFRAME_TOLERANCE_SEC }
                    .minOrNull() ?: return
                seekTo(next)
            }
            else -> {
                val clip = _project.value.clips.firstOrNull { it.id == _selectedClipId.value } ?: return
                val next = clip.keyframes
                    .map { clip.startTimeSec + it.timeOffsetSec }
                    .filter { it > t + KEYFRAME_TOLERANCE_SEC }
                    .minOrNull() ?: return
                seekTo(next)
            }
        }
    }

    private fun upsertClipKeyframe(
        existing: List<TransformKeyframe>,
        localTimeSec: Float,
        x: Float,
        y: Float,
        scale: Float,
        rotationDeg: Float,
        easingOverride: EasingType? = null
    ): List<TransformKeyframe> {
        val idx = existing.indexOfFirst {
            kotlin.math.abs(it.timeOffsetSec - localTimeSec) <= KEYFRAME_TOLERANCE_SEC
        }
        return if (idx >= 0) {
            existing.mapIndexed { i, kf ->
                if (i == idx) {
                    kf.copy(
                        x = x,
                        y = y,
                        scale = scale,
                        rotationDeg = rotationDeg,
                        easingToNext = easingOverride ?: kf.easingToNext
                    )
                } else kf
            }
        } else {
            (existing + TransformKeyframe(
                timeOffsetSec = localTimeSec,
                x = x,
                y = y,
                scale = scale,
                rotationDeg = rotationDeg,
                easingToNext = easingOverride ?: EasingType.SMOOTH
            )).sortedBy { it.timeOffsetSec }
        }
    }

    // -------------------------------------------------------------------------
    // MathParameter CRUD & Keyframes
    // -------------------------------------------------------------------------
    fun addParameter(name: String, defaultValue: Float, min: Float, max: Float): Boolean {
        val cleanName = name.trim()
        if (!ParameterEngine.isValidParameterName(cleanName)) return false
        val current = _project.value
        if (current.parameters.any { it.name == cleanName }) return false

        pushUndoSnapshot(current)
        val param = MathParameter(
            id = UUID.randomUUID().toString(),
            name = cleanName,
            defaultValue = defaultValue.coerceIn(min, max),
            minValue = min,
            maxValue = max
        )
        _project.value = current.copy(parameters = current.parameters + param)
        selectParameter(param.id)
        return true
    }

    fun deleteParameter(id: String) {
        val current = _project.value
        if (current.parameters.none { it.id == id }) return
        pushUndoSnapshot(current)
        _project.value = current.copy(parameters = current.parameters.filterNot { it.id == id })
        if (_selectedParameterId.value == id) _selectedParameterId.value = null
    }

    fun updateParameterBounds(id: String, min: Float, max: Float) {
        if (max <= min) return
        val current = _project.value
        pushUndoSnapshot(current)
        _project.value = current.copy(
            parameters = current.parameters.map { p ->
                if (p.id == id) {
                    p.copy(
                        minValue = min,
                        maxValue = max,
                        defaultValue = p.defaultValue.coerceIn(min, max)
                    )
                } else p
            }
        )
    }

    fun updateParameterValue(id: String, value: Float, recordUndo: Boolean = false) {
        val current = _project.value
        val param = current.parameters.firstOrNull { it.id == id } ?: return
        if (recordUndo) pushUndoSnapshot(current)

        val clamped = value.coerceIn(param.minValue, param.maxValue)
        val updated = if (param.keyframes.isEmpty()) {
            param.copy(defaultValue = clamped)
        } else {
            upsertScalarKeyframe(param, _currentTimeSec.value, clamped, easingOverride = null)
        }
        _project.value = current.copy(
            parameters = current.parameters.map { if (it.id == id) updated else it }
        )
    }

    fun addOrUpdateParameterKeyframe(id: String, timeSec: Float, easing: EasingType? = null) {
        val current = _project.value
        val param = current.parameters.firstOrNull { it.id == id } ?: return
        pushUndoSnapshot(current)

        val evalVal = ParameterEngine.evaluateParameter(param, timeSec).toFloat()
        val updated = upsertScalarKeyframe(param, timeSec, evalVal, easingOverride = easing)
        _project.value = current.copy(
            parameters = current.parameters.map { if (it.id == id) updated else it }
        )
    }

    fun removeParameterKeyframeAt(id: String, timeSec: Float, toleranceSec: Float = KEYFRAME_TOLERANCE_SEC) {
        val current = _project.value
        val param = current.parameters.firstOrNull { it.id == id } ?: return
        val target = param.keyframes.minByOrNull { kotlin.math.abs(it.timeSec - timeSec) }
            ?.takeIf { kotlin.math.abs(it.timeSec - timeSec) <= toleranceSec } ?: return

        pushUndoSnapshot(current)
        val updated = param.copy(keyframes = param.keyframes.filterNot { it === target })
        _project.value = current.copy(
            parameters = current.parameters.map { if (it.id == id) updated else it }
        )
    }

    private fun upsertScalarKeyframe(
        param: MathParameter,
        timeSec: Float,
        value: Float,
        easingOverride: EasingType?
    ): MathParameter {
        val t = timeSec.coerceIn(0f, _project.value.durationSec)
        val idx = param.keyframes.indexOfFirst {
            kotlin.math.abs(it.timeSec - t) <= KEYFRAME_TOLERANCE_SEC
        }
        val newKfs = if (idx >= 0) {
            param.keyframes.mapIndexed { i, kf ->
                if (i == idx) kf.copy(value = value, easingToNext = easingOverride ?: kf.easingToNext)
                else kf
            }
        } else {
            (param.keyframes + ScalarKeyframe(t, value, easingOverride ?: EasingType.SMOOTH))
                .sortedBy { it.timeSec }
        }
        return param.copy(keyframes = newKfs)
    }

    // -------------------------------------------------------------------------
    // Equation Morph Stage CRUD
    // -------------------------------------------------------------------------
    fun addEquationStage(clipId: String, latex: String, timeOffsetSec: Float) {
        val current = _project.value
        val clip = current.clips.firstOrNull { it.id == clipId } ?: return
        val eq = clip.mathObject as? MathObject.LatexEquation ?: return
        pushUndoSnapshot(current)

        val baseStages = if (eq.stages.isEmpty()) {
            listOf(EquationStage(timeOffsetSec = 0f, latex = eq.latex))
        } else {
            eq.stages
        }
        val newStage = EquationStage(
            timeOffsetSec = timeOffsetSec.coerceIn(0f, clip.durationSec),
            latex = latex
        )
        val updatedClip = clip.copy(
            mathObject = eq.copy(stages = (baseStages + newStage).sortedBy { it.timeOffsetSec })
        )
        _project.value = current.copy(
            clips = current.clips.map { if (it.id == clipId) updatedClip else it }
        )
    }

    fun updateEquationStage(
        clipId: String,
        stageIndex: Int,
        updatedStage: EquationStage,
        recordUndo: Boolean = false
    ) {
        val current = _project.value
        val clip = current.clips.firstOrNull { it.id == clipId } ?: return
        val eq = clip.mathObject as? MathObject.LatexEquation ?: return
        if (stageIndex !in eq.stages.indices) return
        if (recordUndo) pushUndoSnapshot(current)

        val newStages = eq.stages.mapIndexed { i, s -> if (i == stageIndex) updatedStage else s }
        val updatedClip = clip.copy(mathObject = eq.copy(stages = newStages))
        _project.value = current.copy(
            clips = current.clips.map { if (it.id == clipId) updatedClip else it }
        )
    }

    fun removeEquationStage(clipId: String, stageIndex: Int) {
        val current = _project.value
        val clip = current.clips.firstOrNull { it.id == clipId } ?: return
        val eq = clip.mathObject as? MathObject.LatexEquation ?: return
        if (stageIndex !in eq.stages.indices) return
        pushUndoSnapshot(current)

        val remaining = eq.stages.filterIndexed { i, _ -> i != stageIndex }
        val updatedClip = clip.copy(mathObject = eq.copy(stages = remaining))
        _project.value = current.copy(
            clips = current.clips.map { if (it.id == clipId) updatedClip else it }
        )
    }

    // -------------------------------------------------------------------------
    // Shape Morph Stage CRUD
    // -------------------------------------------------------------------------
    fun addShapeMorphStage(clipId: String, timeOffsetSec: Float) {
        val current = _project.value
        val clip = current.clips.firstOrNull { it.id == clipId } ?: return
        val shape = clip.mathObject as? MathObject.GeometricShape ?: return
        pushUndoSnapshot(current)

        val baseParamA = if (shape.shapeType == ShapeType.RECTANGLE) shape.width * 0.5f else shape.radius
        val baseParamB = if (shape.shapeType == ShapeType.RECTANGLE) shape.height * 0.5f else shape.radius
        val baseColorHex = clip.color.toLong() and 0xFFFFFFFFL

        val baseStages = if (shape.morphStages.isEmpty()) {
            listOf(
                ShapeMorphStage(
                    timeOffsetSec = 0f,
                    shapeType = shape.shapeType,
                    paramA = baseParamA,
                    paramB = baseParamB,
                    sides = shape.sides.coerceIn(3, 64),
                    colorHex = baseColorHex
                )
            )
        } else {
            shape.morphStages
        }

        val lastStage = baseStages.maxByOrNull { it.timeOffsetSec }
        val nextShapeType = when (lastStage?.shapeType ?: shape.shapeType) {
            ShapeType.POLYGON -> ShapeType.RECTANGLE
            ShapeType.RECTANGLE -> ShapeType.CIRCLE
            ShapeType.CIRCLE -> ShapeType.STAR
            ShapeType.STAR -> ShapeType.POLYGON
            else -> ShapeType.CIRCLE
        }
        val nextOffset = timeOffsetSec.coerceIn(0f, clip.durationSec).let { t ->
            if (baseStages.any { kotlin.math.abs(it.timeOffsetSec - t) < 0.05f }) {
                (t + 1.0f).coerceAtMost(clip.durationSec)
            } else t
        }
        val newStage = ShapeMorphStage(
            timeOffsetSec = nextOffset,
            shapeType = nextShapeType,
            paramA = lastStage?.paramA ?: baseParamA,
            paramB = lastStage?.paramB ?: baseParamB,
            sides = lastStage?.sides ?: shape.sides.coerceIn(3, 64),
            colorHex = lastStage?.colorHex ?: baseColorHex
        )
        val updatedClip = clip.copy(
            mathObject = shape.copy(morphStages = (baseStages + newStage).sortedBy { it.timeOffsetSec })
        )
        _project.value = current.copy(
            clips = current.clips.map { if (it.id == clipId) updatedClip else it }
        )
    }

    fun updateShapeMorphStage(
        clipId: String,
        stageIndex: Int,
        updatedStage: ShapeMorphStage,
        recordUndo: Boolean = false
    ) {
        val current = _project.value
        val clip = current.clips.firstOrNull { it.id == clipId } ?: return
        val shape = clip.mathObject as? MathObject.GeometricShape ?: return
        if (stageIndex !in shape.morphStages.indices) return
        if (recordUndo) pushUndoSnapshot(current)

        val newStages = shape.morphStages
            .mapIndexed { i, s -> if (i == stageIndex) updatedStage else s }
            .sortedBy { it.timeOffsetSec }
        val updatedClip = clip.copy(mathObject = shape.copy(morphStages = newStages))
        _project.value = current.copy(
            clips = current.clips.map { if (it.id == clipId) updatedClip else it }
        )
    }

    fun removeShapeMorphStage(clipId: String, stageIndex: Int) {
        val current = _project.value
        val clip = current.clips.firstOrNull { it.id == clipId } ?: return
        val shape = clip.mathObject as? MathObject.GeometricShape ?: return
        if (stageIndex !in shape.morphStages.indices) return
        pushUndoSnapshot(current)

        val remaining = shape.morphStages.filterIndexed { i, _ -> i != stageIndex }
        val updatedClip = clip.copy(mathObject = shape.copy(morphStages = remaining))
        _project.value = current.copy(
            clips = current.clips.map { if (it.id == clipId) updatedClip else it }
        )
    }

    // -------------------------------------------------------------------------
    // Plain Text Morph Stage CRUD
    // -------------------------------------------------------------------------
    fun addTextMorphStage(clipId: String, text: String, timeOffsetSec: Float) {
        val current = _project.value
        val clip = current.clips.firstOrNull { it.id == clipId } ?: return
        val plain = clip.mathObject as? MathObject.PlainText ?: return
        pushUndoSnapshot(current)

        val baseStages = if (plain.morphStages.isEmpty()) {
            listOf(TextMorphStage(timeOffsetSec = 0f, text = plain.text))
        } else {
            plain.morphStages
        }
        val nextOffset = timeOffsetSec.coerceIn(0f, clip.durationSec).let { t ->
            if (baseStages.any { kotlin.math.abs(it.timeOffsetSec - t) < 0.05f }) {
                (t + 1.0f).coerceAtMost(clip.durationSec)
            } else t
        }
        val newStage = TextMorphStage(
            timeOffsetSec = nextOffset,
            text = text
        )
        val updatedClip = clip.copy(
            mathObject = plain.copy(morphStages = (baseStages + newStage).sortedBy { it.timeOffsetSec })
        )
        _project.value = current.copy(
            clips = current.clips.map { if (it.id == clipId) updatedClip else it }
        )
    }

    fun updateTextMorphStage(
        clipId: String,
        stageIndex: Int,
        updatedStage: TextMorphStage,
        recordUndo: Boolean = false
    ) {
        val current = _project.value
        val clip = current.clips.firstOrNull { it.id == clipId } ?: return
        val plain = clip.mathObject as? MathObject.PlainText ?: return
        if (stageIndex !in plain.morphStages.indices) return
        if (recordUndo) pushUndoSnapshot(current)

        val newStages = plain.morphStages
            .mapIndexed { i, s -> if (i == stageIndex) updatedStage else s }
            .sortedBy { it.timeOffsetSec }
        val updatedClip = clip.copy(mathObject = plain.copy(morphStages = newStages))
        _project.value = current.copy(
            clips = current.clips.map { if (it.id == clipId) updatedClip else it }
        )
    }

    fun removeTextMorphStage(clipId: String, stageIndex: Int) {
        val current = _project.value
        val clip = current.clips.firstOrNull { it.id == clipId } ?: return
        val plain = clip.mathObject as? MathObject.PlainText ?: return
        if (stageIndex !in plain.morphStages.indices) return
        pushUndoSnapshot(current)

        val remaining = plain.morphStages.filterIndexed { i, _ -> i != stageIndex }
        val updatedClip = clip.copy(mathObject = plain.copy(morphStages = remaining))
        _project.value = current.copy(
            clips = current.clips.map { if (it.id == clipId) updatedClip else it }
        )
    }

    // -------------------------------------------------------------------------
    // Project Persistence & MP4 Export
    // -------------------------------------------------------------------------
    fun refreshSavedProjects() {
        viewModelScope.launch {
            _savedProjects.value = projectRepository.listProjects()
            pruneOrphanedAudioFilesAsync()
        }
    }

    fun saveCurrentProject() {
        viewModelScope.launch {
            projectRepository.saveProject(_project.value)
            _savedProjects.value = projectRepository.listProjects()
        }
    }

    fun createBlankProject(title: String = "Untitled Math Scene") {
        val previous = _project.value
        val blank = projectRepository.createBlankProject(title)
        switchProjectCleanly(blank)
        viewModelScope.launch {
            autoSaveProjectIfNeeded(previous)
            _savedProjects.value = projectRepository.listProjects()
        }
    }

    fun renameCurrentProject(newTitle: String) {
        val trimmed = newTitle.trim()
        if (trimmed.isBlank()) return
        val current = _project.value
        if (current.title == trimmed) return
        pushUndoSnapshot(current)
        _project.value = current.copy(title = trimmed)
    }

    fun createNewProject(title: String) {
        createBlankProject(title)
    }

    fun loadTemplate(template: SceneTemplate) {
        val previous = _project.value
        val nextProject = template.buildProject()
        switchProjectCleanly(nextProject)
        viewModelScope.launch {
            autoSaveProjectIfNeeded(previous)
            _savedProjects.value = projectRepository.listProjects()
        }
    }

    fun importProjectFromJson(project: MathProject) {
        val previous = _project.value
        switchProjectCleanly(project)
        viewModelScope.launch {
            autoSaveProjectIfNeeded(previous)
            projectRepository.saveProject(project)
            _savedProjects.value = projectRepository.listProjects()
        }
    }

    fun importProjectFromUri(
        uri: Uri,
        onResult: (Result<MathProject>) -> Unit
    ) {
        viewModelScope.launch {
            val result = ProjectBackupManager.importProjectFromUri(getApplication(), uri)
            result.onSuccess { imported ->
                val previous = _project.value
                switchProjectCleanly(imported)
                autoSaveProjectIfNeeded(previous)
                projectRepository.saveProject(imported)
                _savedProjects.value = projectRepository.listProjects()
            }
            onResult(result)
        }
    }

    fun exportProjectToUri(
        projectId: String,
        uri: Uri,
        onResult: (Result<Unit>) -> Unit
    ) {
        viewModelScope.launch {
            val active = _project.value
            val targetResult = if (projectId == active.id) {
                Result.success(active)
            } else {
                projectRepository.loadProject(projectId)
            }
            val exportResult = targetResult.fold(
                onSuccess = { proj ->
                    ProjectBackupManager.exportProjectToUri(getApplication(), proj, uri)
                },
                onFailure = { err ->
                    Result.failure(err)
                }
            )
            onResult(exportResult)
        }
    }

    fun openSavedProject(id: String) {
        viewModelScope.launch {
            projectRepository.loadProject(id).onSuccess { loaded ->
                val previous = _project.value
                switchProjectCleanly(loaded)
                if (previous.id != loaded.id) {
                    autoSaveProjectIfNeeded(previous)
                    _savedProjects.value = projectRepository.listProjects()
                }
            }
        }
    }

    fun applyAiSceneReplace(parsedProject: MathProject) {
        pause()
        if (_isRecordingVoiceover.value) stopVoiceoverRecording()
        val previous = _project.value
        if (previous.clips.isNotEmpty() || previous.audioClips.isNotEmpty()) {
            viewModelScope.launch {
                autoSaveProjectIfNeeded(previous)
                _savedProjects.value = projectRepository.listProjects()
            }
        }
        pushUndoSnapshot(previous)
        deselectAll()
        _currentTimeSec.value = 0f
        _project.value = parsedProject
        previewAudioPlayer.syncToPlayback(parsedProject.audioClips, 0f, false)
        _uiFeedbackMessage.tryEmit("AI Scene built — tap Play or drag anything to edit!")
    }

    fun applyAiSceneMergeAtPlayhead(parsedProject: MathProject) {
        pause()
        if (_isRecordingVoiceover.value) stopVoiceoverRecording()
        val current = _project.value
        pushUndoSnapshot(current)

        val offset = _currentTimeSec.value.coerceAtLeast(0f)
        val baseZOffset = (current.clips.maxOfOrNull { it.zOrder } ?: 0) + 1

        val placedClips = ArrayList<MathClip>(current.clips.size + parsedProject.clips.size)
        placedClips.addAll(current.clips)

        val shiftedClips = parsedProject.clips.mapIndexed { idx, clip ->
            val shiftedStart = clip.startTimeSec + offset
            val openTrack = findOpenTrack(placedClips, shiftedStart, clip.durationSec)
            val shifted = clip.copy(
                startTimeSec = shiftedStart,
                trackIndex = openTrack,
                zOrder = baseZOffset + idx
            )
            placedClips.add(shifted)
            shifted
        }

        val existingParamNames = current.parameters.map { it.name }.toSet()
        val mergedParams = current.parameters + parsedProject.parameters
            .filterNot { it.name in existingParamNames }
            .map { param ->
                param.copy(
                    keyframes = param.keyframes.map { k -> k.copy(timeSec = k.timeSec + offset) }
                )
            }

        val shiftedCamKeys = parsedProject.cameraKeyframes.map { k ->
            k.copy(timeSec = k.timeSec + offset)
        }
        val mergedCamKeys = (current.cameraKeyframes + shiftedCamKeys).sortedBy { it.timeSec }

        val newDuration = maxOf(
            current.durationSec,
            shiftedClips.maxOfOrNull { it.startTimeSec + it.durationSec } ?: current.durationSec
        )

        _project.value = current.copy(
            durationSec = newDuration,
            is3DMode = current.is3DMode || parsedProject.is3DMode,
            parameters = mergedParams,
            cameraKeyframes = mergedCamKeys,
            clips = current.clips + shiftedClips
        )
        _uiFeedbackMessage.tryEmit(
            "Added ${parsedProject.clips.size} AI clips at ${String.format(java.util.Locale.US, "%.1fs", offset)}"
        )
    }

    private fun switchProjectCleanly(nextProject: MathProject) {
        pause()
        if (_isRecordingVoiceover.value) stopVoiceoverRecording()
        undoStack.clear()
        redoStack.clear()
        syncUndoRedoFlags()
        deselectAll()
        _currentTimeSec.value = 0f
        _project.value = nextProject
        previewAudioPlayer.syncToPlayback(nextProject.audioClips, 0f, false)
    }

    private suspend fun autoSaveProjectIfNeeded(candidate: MathProject) {
        if (candidate.clips.isNotEmpty() || candidate.audioClips.isNotEmpty()) {
            projectRepository.saveProject(candidate)
        }
    }

    fun deleteSavedProject(id: String) {
        viewModelScope.launch {
            projectRepository.deleteProject(id)
            _savedProjects.value = projectRepository.listProjects()
            pruneOrphanedAudioFilesAsync()
        }
    }

    private fun pruneOrphanedAudioFilesAsync() {
        val appContext = getApplication<Application>().applicationContext
        val referencedInMemory = buildSet {
            _project.value.audioClips.forEach { if (it.localFilePath.isNotBlank()) add(it.localFilePath) }
            undoStack.forEach { proj ->
                proj.audioClips.forEach { if (it.localFilePath.isNotBlank()) add(it.localFilePath) }
            }
            redoStack.forEach { proj ->
                proj.audioClips.forEach { if (it.localFilePath.isNotBlank()) add(it.localFilePath) }
            }
        }
        viewModelScope.launch {
            val savedPaths = projectRepository.listAllReferencedAudioPaths()
            AudioStorageHelper.pruneUnusedAudioFiles(appContext, referencedInMemory + savedPaths)
        }
    }

    fun startExport(
        resolution: ExportResolution,
        fps: ExportFps,
        exportIn3D: Boolean = _project.value.is3DMode
    ) {
        if (exportJob?.isActive == true) return
        pause()
        _exportState.value = ExportUiState.Exporting(0f)

        exportJob = viewModelScope.launch {
            try {
                val uri = videoExporter.exportToGallery(
                    project = _project.value,
                    resolution = resolution,
                    exportFps = fps,
                    exportIn3D = exportIn3D,
                    backgroundColorHex = settingsRepository.settings.value.canvasBackgroundHex,
                    onProgress = { progress ->
                        _exportState.value = ExportUiState.Exporting(progress)
                    }
                )
                _exportState.value = ExportUiState.Success(uri)
            } catch (_: CancellationException) {
                _exportState.value = ExportUiState.Idle
            } catch (t: Throwable) {
                _exportState.value = ExportUiState.Error(t.message ?: "Unknown export error")
            }
        }
    }

    fun cancelExport() {
        exportJob?.cancel()
        exportJob = null
        _exportState.value = ExportUiState.Idle
    }

    fun resetExportState() {
        if (exportJob?.isActive != true) {
            _exportState.value = ExportUiState.Idle
        }
    }

    // -------------------------------------------------------------------------
    // Helpers
    // -------------------------------------------------------------------------
    private fun findOpenTrack(clips: List<MathClip>, startSec: Float, durationSec: Float): Int {
        val endSec = startSec + durationSec
        for (track in 0 until MAX_TRACKS) {
            val overlaps = clips.any { existing ->
                existing.trackIndex == track &&
                    startSec < (existing.startTimeSec + existing.durationSec) &&
                    endSec > existing.startTimeSec
            }
            if (!overlaps) return track
        }
        return (clips.size % MAX_TRACKS)
    }

    private fun pushUndoSnapshot(snapshot: MathProject) {
        undoStack.addLast(snapshot)
        if (undoStack.size > MAX_UNDO_HISTORY) {
            undoStack.removeFirst()
        }
        redoStack.clear()
        syncUndoRedoFlags()
    }

    private fun syncUndoRedoFlags() {
        _canUndo.value = undoStack.isNotEmpty()
        _canRedo.value = redoStack.isNotEmpty()
    }

    private fun normalizeAngleDeg(deg: Float): Float {
        var d = deg % 360f
        if (d > 180f) d -= 360f
        if (d < -180f) d += 360f
        return d
    }

    override fun onCleared() {
        pause()
        cancelExport()
        recordingJob?.cancel()
        recordingJob = null
        updateCheckJob?.cancel()
        updateCheckJob = null
        voiceoverRecorder.release()
        previewAudioPlayer.release()
        latexCache.clear()
    }

    companion object {
        const val MAX_TRACKS = 5
        const val MIN_CLIP_DURATION_SEC = 0.2f
        const val KEYFRAME_TOLERANCE_SEC = 0.06f
        private const val MAX_UNDO_HISTORY = 40

        fun canSplitClipAt(clip: MathClip?, timeSec: Float): Boolean =
            clip != null &&
                timeSec >= clip.startTimeSec + MIN_CLIP_DURATION_SEC &&
                timeSec <= clip.startTimeSec + clip.durationSec - MIN_CLIP_DURATION_SEC

        fun canTrimLeftAt(clip: MathClip?, timeSec: Float): Boolean =
            clip != null &&
                timeSec > clip.startTimeSec + 0.01f &&
                (clip.startTimeSec + clip.durationSec - timeSec) >= MIN_CLIP_DURATION_SEC

        fun canTrimRightAt(clip: MathClip?, timeSec: Float): Boolean =
            clip != null &&
                timeSec < clip.startTimeSec + clip.durationSec - 0.01f &&
                (timeSec - clip.startTimeSec) >= MIN_CLIP_DURATION_SEC

        fun canSplitAudioClipAt(clip: AudioClip?, timeSec: Float): Boolean =
            clip != null &&
                timeSec >= clip.startTimeSec + MIN_CLIP_DURATION_SEC &&
                timeSec <= clip.startTimeSec + clip.durationSec - MIN_CLIP_DURATION_SEC

        fun canTrimAudioLeftAt(clip: AudioClip?, timeSec: Float): Boolean =
            clip != null &&
                timeSec > clip.startTimeSec + 0.01f &&
                (clip.startTimeSec + clip.durationSec - timeSec) >= MIN_CLIP_DURATION_SEC

        fun canTrimAudioRightAt(clip: AudioClip?, timeSec: Float): Boolean =
            clip != null &&
                timeSec < clip.startTimeSec + clip.durationSec - 0.01f &&
                (timeSec - clip.startTimeSec) >= MIN_CLIP_DURATION_SEC

        fun splitAudioClipAtTime(
            clip: AudioClip,
            timeSec: Float,
            newRightId: String = UUID.randomUUID().toString()
        ): Pair<AudioClip, AudioClip>? {
            if (!canSplitAudioClipAt(clip, timeSec)) return null
            val splitOffset = timeSec - clip.startTimeSec
            val rightDuration = clip.durationSec - splitOffset
            val maxTrimStart = (clip.sourceDurationSec - MIN_CLIP_DURATION_SEC).coerceAtLeast(0f)
            val leftClip = clip.copy(durationSec = splitOffset)
            val rightClip = clip.copy(
                id = newRightId,
                startTimeSec = timeSec,
                trimStartSec = (clip.trimStartSec + splitOffset).coerceIn(0f, maxTrimStart),
                durationSec = rightDuration
            )
            return leftClip to rightClip
        }

        fun trimAudioClipLeftAtTime(clip: AudioClip, timeSec: Float): AudioClip? {
            if (!canTrimAudioLeftAt(clip, timeSec)) return null
            val trimDelta = timeSec - clip.startTimeSec
            val newDuration = clip.durationSec - trimDelta
            val maxTrimStart = (clip.sourceDurationSec - MIN_CLIP_DURATION_SEC).coerceAtLeast(0f)
            return clip.copy(
                startTimeSec = timeSec,
                trimStartSec = (clip.trimStartSec + trimDelta).coerceIn(0f, maxTrimStart),
                durationSec = newDuration
            )
        }

        fun trimAudioClipRightAtTime(clip: AudioClip, timeSec: Float): AudioClip? {
            if (!canTrimAudioRightAt(clip, timeSec)) return null
            val newDuration = timeSec - clip.startTimeSec
            return clip.copy(durationSec = newDuration)
        }

        fun splitClipAtTime(
            clip: MathClip,
            timeSec: Float,
            newRightId: String = UUID.randomUUID().toString()
        ): Pair<MathClip, MathClip>? {
            if (!canSplitClipAt(clip, timeSec)) return null
            val splitOffset = timeSec - clip.startTimeSec
            val rightDuration = clip.durationSec - splitOffset

            val (leftKeyframes, rightKeyframes) = if (clip.keyframes.isEmpty()) {
                emptyList<TransformKeyframe>() to emptyList()
            } else {
                val splitTf = KeyframeEvaluator.evaluateClipTransform(clip, splitOffset)
                val sortedKfs = clip.keyframes.sortedBy { it.timeOffsetSec }
                val activeEasing = sortedKfs.lastOrNull { it.timeOffsetSec <= splitOffset }
                    ?.easingToNext ?: EasingType.SMOOTH
                val left = sortedKfs.filter { it.timeOffsetSec < splitOffset - 1e-4f } +
                    TransformKeyframe(
                        timeOffsetSec = splitOffset,
                        x = splitTf.x,
                        y = splitTf.y,
                        scale = splitTf.scale,
                        rotationDeg = splitTf.rotationDeg,
                        easingToNext = EasingType.SMOOTH
                    )
                val right = listOf(
                    TransformKeyframe(
                        timeOffsetSec = 0f,
                        x = splitTf.x,
                        y = splitTf.y,
                        scale = splitTf.scale,
                        rotationDeg = splitTf.rotationDeg,
                        easingToNext = activeEasing
                    )
                ) + sortedKfs
                    .filter { it.timeOffsetSec > splitOffset + 1e-4f }
                    .map { it.copy(timeOffsetSec = it.timeOffsetSec - splitOffset) }
                left to right
            }

            val (leftObject, rightObject) = splitMathObjectStages(clip.mathObject, splitOffset)
            val remainingEntryDur = (clip.entryDurationSec - splitOffset).coerceAtLeast(0f)

            val leftClip = clip.copy(
                durationSec = splitOffset,
                exitAnim = AnimationType.NONE,
                keyframes = leftKeyframes,
                mathObject = leftObject
            )
            val rightClip = clip.copy(
                id = newRightId,
                startTimeSec = timeSec,
                durationSec = rightDuration,
                entryAnim = if (remainingEntryDur <= 0.01f) AnimationType.NONE else clip.entryAnim,
                entryDurationSec = remainingEntryDur,
                keyframes = rightKeyframes,
                mathObject = rightObject
            )
            return leftClip to rightClip
        }

        fun trimClipLeftAtTime(clip: MathClip, timeSec: Float): MathClip? {
            if (!canTrimLeftAt(clip, timeSec)) return null
            val trimDelta = timeSec - clip.startTimeSec
            val newDuration = clip.durationSec - trimDelta

            val newKeyframes = if (clip.keyframes.isEmpty()) {
                emptyList()
            } else {
                val startTf = KeyframeEvaluator.evaluateClipTransform(clip, trimDelta)
                val sortedKfs = clip.keyframes.sortedBy { it.timeOffsetSec }
                val activeEasing = sortedKfs.lastOrNull { it.timeOffsetSec <= trimDelta }
                    ?.easingToNext ?: EasingType.SMOOTH
                listOf(
                    TransformKeyframe(
                        timeOffsetSec = 0f,
                        x = startTf.x,
                        y = startTf.y,
                        scale = startTf.scale,
                        rotationDeg = startTf.rotationDeg,
                        easingToNext = activeEasing
                    )
                ) + sortedKfs
                    .filter { it.timeOffsetSec > trimDelta + 1e-4f }
                    .map { it.copy(timeOffsetSec = it.timeOffsetSec - trimDelta) }
            }

            val (_, trimmedObject) = splitMathObjectStages(clip.mathObject, trimDelta)
            val remainingEntryDur = (clip.entryDurationSec - trimDelta).coerceAtLeast(0f)

            return clip.copy(
                startTimeSec = timeSec,
                durationSec = newDuration,
                entryAnim = if (remainingEntryDur <= 0.01f) AnimationType.NONE else clip.entryAnim,
                entryDurationSec = remainingEntryDur,
                keyframes = newKeyframes,
                mathObject = trimmedObject
            )
        }

        fun trimClipRightAtTime(clip: MathClip, timeSec: Float): MathClip? {
            if (!canTrimRightAt(clip, timeSec)) return null
            val newDuration = timeSec - clip.startTimeSec

            val newKeyframes = if (clip.keyframes.isEmpty()) {
                emptyList()
            } else {
                val sortedKfs = clip.keyframes.sortedBy { it.timeOffsetSec }
                val hadAfter = sortedKfs.any { it.timeOffsetSec > newDuration + 1e-4f }
                val kept = sortedKfs.filter { it.timeOffsetSec <= newDuration + 1e-4f }
                if (hadAfter) {
                    val endTf = KeyframeEvaluator.evaluateClipTransform(clip, newDuration)
                    val withoutExactEnd = kept.filter { it.timeOffsetSec < newDuration - 1e-4f }
                    withoutExactEnd + TransformKeyframe(
                        timeOffsetSec = newDuration,
                        x = endTf.x,
                        y = endTf.y,
                        scale = endTf.scale,
                        rotationDeg = endTf.rotationDeg,
                        easingToNext = EasingType.SMOOTH
                    )
                } else {
                    kept
                }
            }

            val (trimmedObject, _) = splitMathObjectStages(clip.mathObject, newDuration)
            return clip.copy(
                durationSec = newDuration,
                exitDurationSec = clip.exitDurationSec.coerceAtMost(newDuration),
                keyframes = newKeyframes,
                mathObject = trimmedObject
            )
        }

        private fun splitMathObjectStages(
            obj: MathObject,
            splitOffset: Float
        ): Pair<MathObject, MathObject> = when (obj) {
            is MathObject.LatexEquation -> {
                if (obj.stages.isEmpty()) {
                    obj to obj
                } else {
                    val sorted = obj.stages.sortedBy { it.timeOffsetSec }
                    val leftStages = sorted.filter { it.timeOffsetSec < splitOffset }
                    val active = sorted.lastOrNull { it.timeOffsetSec <= splitOffset }
                    val rightFuture = sorted
                        .filter { it.timeOffsetSec > splitOffset }
                        .map { it.copy(timeOffsetSec = it.timeOffsetSec - splitOffset) }
                    val rightStages = if (active != null) {
                        val boundaryDur = if (kotlin.math.abs(active.timeOffsetSec - splitOffset) <= 1e-4f) {
                            active.morphDurationSec
                        } else 0f
                        listOf(active.copy(timeOffsetSec = 0f, morphDurationSec = boundaryDur)) + rightFuture
                    } else {
                        rightFuture
                    }
                    val rightObj = obj.copy(
                        latex = active?.latex ?: obj.latex,
                        stages = rightStages
                    )
                    obj.copy(stages = leftStages) to rightObj
                }
            }

            is MathObject.GeometricShape -> {
                if (obj.morphStages.isEmpty()) {
                    obj to obj
                } else {
                    val sorted = obj.morphStages.sortedBy { it.timeOffsetSec }
                    val leftStages = sorted.filter { it.timeOffsetSec < splitOffset }
                    val active = sorted.lastOrNull { it.timeOffsetSec <= splitOffset }
                    val rightFuture = sorted
                        .filter { it.timeOffsetSec > splitOffset }
                        .map { it.copy(timeOffsetSec = it.timeOffsetSec - splitOffset) }
                    val rightStages = if (active != null) {
                        val boundaryDur = if (kotlin.math.abs(active.timeOffsetSec - splitOffset) <= 1e-4f) {
                            active.morphDurationSec
                        } else 0f
                        listOf(active.copy(timeOffsetSec = 0f, morphDurationSec = boundaryDur)) + rightFuture
                    } else {
                        rightFuture
                    }
                    val rightObj = if (active != null) {
                        obj.copy(
                            shapeType = active.shapeType,
                            sides = active.sides,
                            radius = active.paramA,
                            width = if (active.shapeType == ShapeType.RECTANGLE) active.paramA * 2f else obj.width,
                            height = if (active.shapeType == ShapeType.RECTANGLE) active.paramB * 2f else obj.height,
                            morphStages = rightStages
                        )
                    } else {
                        obj.copy(morphStages = rightStages)
                    }
                    obj.copy(morphStages = leftStages) to rightObj
                }
            }

            is MathObject.PlainText -> {
                if (obj.morphStages.isEmpty()) {
                    obj to obj
                } else {
                    val sorted = obj.morphStages.sortedBy { it.timeOffsetSec }
                    val leftStages = sorted.filter { it.timeOffsetSec < splitOffset }
                    val active = sorted.lastOrNull { it.timeOffsetSec <= splitOffset }
                    val rightFuture = sorted
                        .filter { it.timeOffsetSec > splitOffset }
                        .map { it.copy(timeOffsetSec = it.timeOffsetSec - splitOffset) }
                    val rightStages = if (active != null) {
                        val boundaryDur = if (kotlin.math.abs(active.timeOffsetSec - splitOffset) <= 1e-4f) {
                            active.morphDurationSec
                        } else 0f
                        listOf(active.copy(timeOffsetSec = 0f, morphDurationSec = boundaryDur)) + rightFuture
                    } else {
                        rightFuture
                    }
                    val rightObj = obj.copy(
                        text = active?.text ?: obj.text,
                        morphStages = rightStages
                    )
                    obj.copy(morphStages = leftStages) to rightObj
                }
            }

            else -> obj to obj
        }
    }
}
