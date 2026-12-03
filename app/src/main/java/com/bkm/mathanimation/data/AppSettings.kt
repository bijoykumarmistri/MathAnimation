package com.bkm.mathanimation.data

import android.content.Context
import android.content.SharedPreferences
import androidx.core.content.edit
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class CanvasBackdropOption(
    val hex: Long,
    val label: String
)

data class AppSettings(
    val defaultSnapEnabled: Boolean = true,
    val hapticFeedbackEnabled: Boolean = true,
    val autoSaveOnExit: Boolean = true,
    val canvasBackgroundHex: Long = DEFAULT_CANVAS_BACKGROUND_HEX,
    val defaultExportResolution: String = DEFAULT_EXPORT_RESOLUTION,
    val defaultExportFps: Int = DEFAULT_EXPORT_FPS,
    val preview3DDetailCap: Int = DEFAULT_PREVIEW_3D_DETAIL_CAP
) {
    companion object {
        const val CANVAS_BG_PURE_BLACK: Long = 0xFF000000L
        const val CANVAS_BG_DEEP_SPACE: Long = 0xFF070B14L
        const val CANVAS_BG_CHALKBOARD: Long = 0xFF0E1614L

        const val DEFAULT_CANVAS_BACKGROUND_HEX: Long = CANVAS_BG_PURE_BLACK
        const val DEFAULT_EXPORT_RESOLUTION: String = "1080p"
        const val DEFAULT_EXPORT_FPS: Int = 30
        const val DEFAULT_PREVIEW_3D_DETAIL_CAP: Int = 24

        val BACKDROP_OPTIONS: List<CanvasBackdropOption> = listOf(
            CanvasBackdropOption(CANVAS_BG_PURE_BLACK, "Pure Black"),
            CanvasBackdropOption(CANVAS_BG_DEEP_SPACE, "Deep Space"),
            CanvasBackdropOption(CANVAS_BG_CHALKBOARD, "Chalkboard")
        )

        val VALID_DETAIL_CAPS: Set<Int> = setOf(16, 24, 32)
    }
}

class AppSettingsRepository internal constructor(
    private val prefs: SharedPreferences
) {
    constructor(context: Context) : this(
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    )

    private val _settings = MutableStateFlow(readFromPrefs())
    val settings: StateFlow<AppSettings> = _settings.asStateFlow()

    private fun readFromPrefs(): AppSettings {
        val rawRes = prefs.getString(KEY_DEFAULT_EXPORT_RESOLUTION, AppSettings.DEFAULT_EXPORT_RESOLUTION)
        val normalizedRes = if (rawRes == "720p") "720p" else "1080p"

        val rawFps = prefs.getInt(KEY_DEFAULT_EXPORT_FPS, AppSettings.DEFAULT_EXPORT_FPS)
        val normalizedFps = if (rawFps == 60) 60 else 30

        val rawCap = prefs.getInt(KEY_PREVIEW_3D_DETAIL_CAP, AppSettings.DEFAULT_PREVIEW_3D_DETAIL_CAP)
        val normalizedCap = if (rawCap in AppSettings.VALID_DETAIL_CAPS) rawCap else AppSettings.DEFAULT_PREVIEW_3D_DETAIL_CAP

        val rawBg = prefs.getLong(KEY_CANVAS_BACKGROUND_HEX, AppSettings.DEFAULT_CANVAS_BACKGROUND_HEX)
        val normalizedBg = if (AppSettings.BACKDROP_OPTIONS.any { it.hex == rawBg }) {
            rawBg
        } else {
            AppSettings.DEFAULT_CANVAS_BACKGROUND_HEX
        }

        return AppSettings(
            defaultSnapEnabled = prefs.getBoolean(KEY_DEFAULT_SNAP_ENABLED, true),
            hapticFeedbackEnabled = prefs.getBoolean(KEY_HAPTIC_FEEDBACK_ENABLED, true),
            autoSaveOnExit = prefs.getBoolean(KEY_AUTO_SAVE_ON_EXIT, true),
            canvasBackgroundHex = normalizedBg,
            defaultExportResolution = normalizedRes,
            defaultExportFps = normalizedFps,
            preview3DDetailCap = normalizedCap
        )
    }

    fun setDefaultSnapEnabled(enabled: Boolean) {
        prefs.edit { putBoolean(KEY_DEFAULT_SNAP_ENABLED, enabled) }
        _settings.value = _settings.value.copy(defaultSnapEnabled = enabled)
    }

    fun setHapticFeedbackEnabled(enabled: Boolean) {
        prefs.edit { putBoolean(KEY_HAPTIC_FEEDBACK_ENABLED, enabled) }
        _settings.value = _settings.value.copy(hapticFeedbackEnabled = enabled)
    }

    fun setAutoSaveOnExit(enabled: Boolean) {
        prefs.edit { putBoolean(KEY_AUTO_SAVE_ON_EXIT, enabled) }
        _settings.value = _settings.value.copy(autoSaveOnExit = enabled)
    }

    fun setCanvasBackgroundHex(hex: Long) {
        val normalized = if (AppSettings.BACKDROP_OPTIONS.any { it.hex == hex }) {
            hex
        } else {
            AppSettings.DEFAULT_CANVAS_BACKGROUND_HEX
        }
        prefs.edit { putLong(KEY_CANVAS_BACKGROUND_HEX, normalized) }
        _settings.value = _settings.value.copy(canvasBackgroundHex = normalized)
    }

    fun setDefaultExportResolution(resolution: String) {
        val normalized = if (resolution == "720p") "720p" else "1080p"
        prefs.edit { putString(KEY_DEFAULT_EXPORT_RESOLUTION, normalized) }
        _settings.value = _settings.value.copy(defaultExportResolution = normalized)
    }

    fun setDefaultExportFps(fps: Int) {
        val normalized = if (fps == 60) 60 else 30
        prefs.edit { putInt(KEY_DEFAULT_EXPORT_FPS, normalized) }
        _settings.value = _settings.value.copy(defaultExportFps = normalized)
    }

    fun setPreview3DDetailCap(cap: Int) {
        val normalized = if (cap in AppSettings.VALID_DETAIL_CAPS) {
            cap
        } else {
            AppSettings.DEFAULT_PREVIEW_3D_DETAIL_CAP
        }
        prefs.edit { putInt(KEY_PREVIEW_3D_DETAIL_CAP, normalized) }
        _settings.value = _settings.value.copy(preview3DDetailCap = normalized)
    }

    fun resetToDefaults() {
        val defaults = AppSettings()
        prefs.edit {
            putBoolean(KEY_DEFAULT_SNAP_ENABLED, defaults.defaultSnapEnabled)
            putBoolean(KEY_HAPTIC_FEEDBACK_ENABLED, defaults.hapticFeedbackEnabled)
            putBoolean(KEY_AUTO_SAVE_ON_EXIT, defaults.autoSaveOnExit)
            putLong(KEY_CANVAS_BACKGROUND_HEX, defaults.canvasBackgroundHex)
            putString(KEY_DEFAULT_EXPORT_RESOLUTION, defaults.defaultExportResolution)
            putInt(KEY_DEFAULT_EXPORT_FPS, defaults.defaultExportFps)
            putInt(KEY_PREVIEW_3D_DETAIL_CAP, defaults.preview3DDetailCap)
        }
        _settings.value = defaults
    }

    companion object {
        private const val PREFS_NAME = "mathmotion_settings"
        private const val KEY_DEFAULT_SNAP_ENABLED = "default_snap_enabled"
        private const val KEY_HAPTIC_FEEDBACK_ENABLED = "haptic_feedback_enabled"
        private const val KEY_AUTO_SAVE_ON_EXIT = "auto_save_on_exit"
        private const val KEY_CANVAS_BACKGROUND_HEX = "canvas_background_hex"
        private const val KEY_DEFAULT_EXPORT_RESOLUTION = "default_export_resolution"
        private const val KEY_DEFAULT_EXPORT_FPS = "default_export_fps"
        private const val KEY_PREVIEW_3D_DETAIL_CAP = "preview_3d_detail_cap"
    }
}
