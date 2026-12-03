package com.bkm.mathanimation.audio

import android.content.Context
import android.media.MediaRecorder
import android.os.Build
import java.io.File
import kotlin.math.sqrt

class VoiceoverRecorder(private val context: Context) {

    private var recorder: MediaRecorder? = null
    private var activeFile: File? = null
    private var isRecording = false

    fun startRecording(): File {
        release()
        val outFile = File(AudioStorageHelper.audioDir(context), "vo_${System.currentTimeMillis()}.m4a")
        val mr = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            MediaRecorder(context)
        } else {
            @Suppress("DEPRECATION")
            MediaRecorder()
        }
        try {
            mr.setAudioSource(MediaRecorder.AudioSource.MIC)
            mr.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            mr.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
            mr.setAudioChannels(1)
            mr.setAudioSamplingRate(44_100)
            mr.setAudioEncodingBitRate(128_000)
            mr.setOutputFile(outFile.absolutePath)
            mr.prepare()
            mr.start()

            recorder = mr
            activeFile = outFile
            isRecording = true
            return outFile
        } catch (t: Throwable) {
            runCatching { mr.reset() }
            runCatching { mr.release() }
            runCatching { outFile.delete() }
            recorder = null
            activeFile = null
            isRecording = false
            throw t
        }
    }

    fun stopRecording(): File? {
        val mr = recorder
        val file = activeFile
        val wasRecording = isRecording
        recorder = null
        activeFile = null
        isRecording = false

        var valid = false
        try {
            if (mr != null && wasRecording) {
                mr.stop()
                valid = file != null && file.exists() && file.length() > 0L
            }
        } catch (_: Throwable) {
            valid = false
        } finally {
            runCatching { mr?.reset() }
            runCatching { mr?.release() }
            if (!valid) {
                runCatching { file?.delete() }
            }
        }
        return if (valid) file else null
    }

    fun maxAmplitude(): Float {
        val mr = recorder ?: return 0f
        if (!isRecording) return 0f
        return try {
            val raw = mr.maxAmplitude.coerceIn(0, 32_767)
            sqrt(raw / 32_767f).coerceIn(0f, 1f)
        } catch (_: Throwable) {
            0f
        }
    }

    fun release() {
        val mr = recorder
        val file = activeFile
        val wasRecording = isRecording
        recorder = null
        activeFile = null
        isRecording = false
        if (mr != null) {
            if (wasRecording) {
                runCatching { mr.stop() }
            }
            runCatching { mr.reset() }
            runCatching { mr.release() }
        }
        if (file != null && file.exists() && file.length() == 0L) {
            runCatching { file.delete() }
        }
    }
}
