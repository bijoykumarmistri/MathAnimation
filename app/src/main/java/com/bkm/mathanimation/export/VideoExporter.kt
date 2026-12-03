package com.bkm.mathanimation.export

import android.content.ContentValues
import android.content.Context
import android.media.MediaCodec
import android.media.MediaCodecInfo
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMuxer
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.view.Surface
import com.bkm.mathanimation.engine.MathSceneRenderer
import com.bkm.mathanimation.model.MathProject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.io.File
import java.nio.ByteBuffer
import kotlin.math.roundToInt

enum class ExportResolution(val label: String, val width: Int, val height: Int, val bitrate: Int) {
    HD_720P("720p", 1280, 720, 4_000_000),
    FHD_1080P("1080p", 1920, 1080, 8_000_000)
}

enum class ExportFps(val label: String, val fps: Int) {
    FPS_30("30 fps", 30),
    FPS_60("60 fps", 60)
}

class VideoExporter(private val context: Context) {

    suspend fun exportToGallery(
        project: MathProject,
        resolution: ExportResolution,
        exportFps: ExportFps,
        exportIn3D: Boolean = project.is3DMode,
        backgroundColorHex: Long = 0xFF000000L,
        onProgress: (Float) -> Unit
    ): Uri = withContext(Dispatchers.Default) {
        val exportProject = project.copy(is3DMode = exportIn3D)
        val width = resolution.width
        val height = resolution.height
        val fps = exportFps.fps
        val totalFrames = (exportProject.durationSec * fps).roundToInt().coerceAtLeast(1)

        val safeTitle = exportProject.title
            .replace(Regex("[^a-zA-Z0-9._-]"), "_")
            .ifBlank { "MathMotion" }
        val fileName = "${safeTitle}_${System.currentTimeMillis()}.mp4"
        val tempFile = File(context.cacheDir, "export_${System.currentTimeMillis()}.mp4")
        val tempAudioFile = File(context.cacheDir, "export_audio_${System.currentTimeMillis()}.m4a")

        val renderer = MathSceneRenderer()
        var codec: MediaCodec? = null
        var inputSurface: Surface? = null
        var muxer: MediaMuxer? = null
        var audioExtractor: MediaExtractor? = null
        var muxerStarted = false
        var videoTrackIndex = -1
        var audioTrackIndex = -1
        var encodedFrameCount = 0L
        var lastPtsUs = -1L

        try {
            // Step A (0% - 15%): Mix & encode audio clips to temporary AAC .m4a if any active
            var audioInputFormat: MediaFormat? = null
            val hasActiveAudio = exportProject.audioClips.any { clip ->
                !clip.isMuted &&
                    clip.durationSec > 0f &&
                    File(clip.localFilePath).let { it.exists() && it.length() > 0L }
            }
            if (hasActiveAudio) {
                val mixedOk = AudioMixerEncoder.mixAndEncodeToM4a(
                    clips = exportProject.audioClips,
                    projectDurationSec = exportProject.durationSec,
                    outputM4a = tempAudioFile,
                    onProgress = { p -> onProgress((p * 0.15f).coerceIn(0f, 0.15f)) }
                )
                if (mixedOk) {
                    val ext = MediaExtractor()
                    ext.setDataSource(tempAudioFile.absolutePath)
                    for (i in 0 until ext.trackCount) {
                        val fmt = ext.getTrackFormat(i)
                        val mime = fmt.getString(MediaFormat.KEY_MIME) ?: continue
                        if (mime.startsWith("audio/")) {
                            ext.selectTrack(i)
                            audioInputFormat = fmt
                            audioExtractor = ext
                            break
                        }
                    }
                    if (audioInputFormat == null) {
                        ext.release()
                    }
                }
            }

            val videoStartProgress = if (audioInputFormat != null) 0.15f else 0f
            val videoSpanProgress = if (audioInputFormat != null) 0.80f else 0.96f

            val format = MediaFormat.createVideoFormat(MediaFormat.MIMETYPE_VIDEO_AVC, width, height).apply {
                setInteger(
                    MediaFormat.KEY_COLOR_FORMAT,
                    MediaCodecInfo.CodecCapabilities.COLOR_FormatSurface
                )
                setInteger(MediaFormat.KEY_BIT_RATE, resolution.bitrate)
                setInteger(MediaFormat.KEY_FRAME_RATE, fps)
                setInteger(MediaFormat.KEY_I_FRAME_INTERVAL, 1)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    setInteger(MediaFormat.KEY_MAX_B_FRAMES, 0)
                }
            }

            codec = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_VIDEO_AVC).apply {
                configure(format, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
            }
            inputSurface = codec.createInputSurface()
            codec.start()

            muxer = MediaMuxer(tempFile.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
            val bufferInfo = MediaCodec.BufferInfo()

            fun drainEncoder(endOfStream: Boolean) {
                if (endOfStream) {
                    codec.signalEndOfInputStream()
                }
                var emptyPollsAfterEos = 0
                while (true) {
                    coroutineContext.ensureActive()
                    val outputIndex = codec.dequeueOutputBuffer(bufferInfo, TIMEOUT_US)
                    when {
                        outputIndex == MediaCodec.INFO_TRY_AGAIN_LATER -> {
                            if (!endOfStream) break
                            emptyPollsAfterEos++
                            if (emptyPollsAfterEos > 500) break
                        }
                        outputIndex == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                            emptyPollsAfterEos = 0
                            if (muxerStarted) error("MediaMuxer format changed twice")
                            videoTrackIndex = muxer.addTrack(codec.outputFormat)
                            if (audioInputFormat != null) {
                                audioTrackIndex = muxer.addTrack(audioInputFormat)
                            }
                            muxer.start()
                            muxerStarted = true
                        }
                        outputIndex >= 0 -> {
                            emptyPollsAfterEos = 0
                            val encodedData = codec.getOutputBuffer(outputIndex)
                                ?: error("Encoder output buffer $outputIndex was null")

                            if ((bufferInfo.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG) != 0) {
                                bufferInfo.size = 0
                            }

                            if (bufferInfo.size > 0 && muxerStarted) {
                                encodedData.position(bufferInfo.offset)
                                encodedData.limit(bufferInfo.offset + bufferInfo.size)

                                val targetPtsUs = (encodedFrameCount * 1_000_000L) / fps
                                val monotonicPtsUs = if (targetPtsUs <= lastPtsUs) lastPtsUs + 1L else targetPtsUs
                                bufferInfo.presentationTimeUs = monotonicPtsUs
                                lastPtsUs = monotonicPtsUs
                                encodedFrameCount++

                                muxer.writeSampleData(videoTrackIndex, encodedData, bufferInfo)
                            }

                            codec.releaseOutputBuffer(outputIndex, false)
                            if ((bufferInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) {
                                break
                            }
                        }
                    }
                }
            }

            // Step B (15% - 95%): Render & encode all H.264 video frames
            for (frameIndex in 0 until totalFrames) {
                coroutineContext.ensureActive()

                val frameTimeSec = frameIndex.toFloat() / fps.toFloat()
                val canvas = inputSurface.lockCanvas(null)
                try {
                    renderer.renderFrame(
                        canvas = canvas,
                        width = width,
                        height = height,
                        project = exportProject,
                        timeSec = frameTimeSec,
                        backgroundColorHex = backgroundColorHex,
                        surface3DDetailCap = null
                    )
                } finally {
                    inputSurface.unlockCanvasAndPost(canvas)
                }

                drainEncoder(endOfStream = false)
                val videoFrac = (frameIndex + 1).toFloat() / totalFrames
                onProgress((videoStartProgress + videoFrac * videoSpanProgress).coerceIn(0f, 0.95f))
            }

            coroutineContext.ensureActive()
            drainEncoder(endOfStream = true)

            // Step C (95% - 100%): Mux AAC audio samples into the final MP4
            if (muxerStarted && audioExtractor != null && audioTrackIndex >= 0) {
                val maxBufSize = audioInputFormat?.let { fmt ->
                    if (fmt.containsKey(MediaFormat.KEY_MAX_INPUT_SIZE)) {
                        fmt.getInteger(MediaFormat.KEY_MAX_INPUT_SIZE).coerceAtLeast(64 * 1024)
                    } else 256 * 1024
                } ?: (256 * 1024)
                val audioBuf = ByteBuffer.allocateDirect(maxBufSize)
                val audioBufInfo = MediaCodec.BufferInfo()
                val maxAudioPtsUs = (exportProject.durationSec * 1_000_000.0).toLong()
                var lastAudioPtsUs = -1L

                while (true) {
                    coroutineContext.ensureActive()
                    audioBuf.clear()
                    val sampleSize = audioExtractor.readSampleData(audioBuf, 0)
                    if (sampleSize < 0) break
                    val sampleTimeUs = audioExtractor.sampleTime.coerceAtLeast(0L)
                    if (sampleTimeUs > maxAudioPtsUs) break

                    val monotonicAudioPts = if (sampleTimeUs <= lastAudioPtsUs) lastAudioPtsUs + 1L else sampleTimeUs
                    lastAudioPtsUs = monotonicAudioPts

                    val extFlags = audioExtractor.sampleFlags
                    val codecFlags = if ((extFlags and MediaExtractor.SAMPLE_FLAG_SYNC) != 0) {
                        MediaCodec.BUFFER_FLAG_KEY_FRAME
                    } else 0

                    audioBuf.position(0)
                    audioBuf.limit(sampleSize)
                    audioBufInfo.set(0, sampleSize, monotonicAudioPts, codecFlags)
                    muxer.writeSampleData(audioTrackIndex, audioBuf, audioBufInfo)
                    audioExtractor.advance()
                }
                onProgress(0.98f)
            }

            if (muxerStarted) {
                muxer.stop()
                muxerStarted = false
            }

            val galleryUri = publishToMediaStore(tempFile, fileName)
            onProgress(1f)
            galleryUri
        } finally {
            renderer.release()
            runCatching { audioExtractor?.release() }
            runCatching { codec?.stop() }
            runCatching { codec?.release() }
            runCatching { inputSurface?.release() }
            if (muxerStarted) {
                runCatching { muxer?.stop() }
            }
            runCatching { muxer?.release() }
            tempFile.delete()
            tempAudioFile.delete()
        }
    }

    private fun publishToMediaStore(sourceFile: File, displayName: String): Uri {
        val resolver = context.contentResolver
        val values = ContentValues().apply {
            put(MediaStore.Video.Media.DISPLAY_NAME, displayName)
            put(MediaStore.Video.Media.MIME_TYPE, "video/mp4")
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                put(
                    MediaStore.Video.Media.RELATIVE_PATH,
                    "${Environment.DIRECTORY_MOVIES}/MathMotion"
                )
                put(MediaStore.Video.Media.IS_PENDING, 1)
            }
        }

        val collection = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            MediaStore.Video.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
        } else {
            MediaStore.Video.Media.EXTERNAL_CONTENT_URI
        }

        val uri = resolver.insert(collection, values)
            ?: error("Failed to create MediaStore video entry")

        try {
            resolver.openOutputStream(uri)?.use { out ->
                sourceFile.inputStream().use { input ->
                    input.copyTo(out)
                }
            } ?: error("Failed to open MediaStore output stream")

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val publishValues = ContentValues().apply {
                    put(MediaStore.Video.Media.IS_PENDING, 0)
                }
                resolver.update(uri, publishValues, null, null)
            }
            return uri
        } catch (t: Throwable) {
            resolver.delete(uri, null, null)
            throw t
        }
    }

    companion object {
        private const val TIMEOUT_US = 10_000L
    }
}
