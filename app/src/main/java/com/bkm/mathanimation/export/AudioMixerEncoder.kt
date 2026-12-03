package com.bkm.mathanimation.export

import android.media.MediaCodec
import android.media.MediaCodecInfo
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMuxer
import com.bkm.mathanimation.model.AudioClip
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.io.File
import java.nio.ByteOrder
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.tanh

object AudioMixerEncoder {

    const val SAMPLE_RATE = 44_100
    const val CHANNELS = 2
    private const val BIT_RATE = 128_000
    private const val TIMEOUT_US = 10_000L
    private const val MAX_DURATION_SEC = 300f

    suspend fun mixAndEncodeToM4a(
        clips: List<AudioClip>,
        projectDurationSec: Float,
        outputM4a: File,
        onProgress: (Float) -> Unit
    ): Boolean = withContext(Dispatchers.Default) {
        val activeClips = clips.filter { clip ->
            !clip.isMuted &&
                clip.durationSec > 0f &&
                File(clip.localFilePath).let { it.exists() && it.length() > 0L }
        }
        if (activeClips.isEmpty()) return@withContext false

        val clampedDurationSec = projectDurationSec.coerceIn(0.1f, MAX_DURATION_SEC)
        val totalFrames = (clampedDurationSec * SAMPLE_RATE).toInt().coerceAtLeast(1)
        val maxClipEndSec = activeClips.maxOf {
            (it.startTimeSec.coerceAtLeast(0f) + it.durationSec).coerceIn(0f, clampedDurationSec)
        }
        val mixedFrames = (maxClipEndSec * SAMPLE_RATE).toInt().coerceIn(1, totalFrames)
        val mixBuffer = FloatArray(mixedFrames * CHANNELS)

        try {
            activeClips.forEachIndexed { idx, clip ->
                currentCoroutineContext().ensureActive()
                decodeAndMixClip(clip, mixBuffer, mixedFrames)
                onProgress(((idx + 1).toFloat() / activeClips.size) * 0.60f)
            }

            encodeMixToAacM4a(mixBuffer, mixedFrames, totalFrames, outputM4a) { encodeFrac ->
                onProgress(0.60f + encodeFrac * 0.40f)
            }
            outputM4a.exists() && outputM4a.length() > 0L
        } catch (t: Throwable) {
            runCatching { outputM4a.delete() }
            throw t
        }
    }

    private suspend fun decodeAndMixClip(
        clip: AudioClip,
        mixBuffer: FloatArray,
        totalDstFrames: Int
    ) {
        val extractor = MediaExtractor()
        var decoder: MediaCodec? = null

        try {
            extractor.setDataSource(clip.localFilePath)
            var audioTrackIndex = -1
            var trackFormat: MediaFormat? = null
            for (i in 0 until extractor.trackCount) {
                val fmt = extractor.getTrackFormat(i)
                val mime = fmt.getString(MediaFormat.KEY_MIME) ?: continue
                if (mime.startsWith("audio/")) {
                    audioTrackIndex = i
                    trackFormat = fmt
                    break
                }
            }
            if (audioTrackIndex < 0 || trackFormat == null) return

            extractor.selectTrack(audioTrackIndex)
            val mime = trackFormat.getString(MediaFormat.KEY_MIME) ?: return

            var srcSampleRate = if (trackFormat.containsKey(MediaFormat.KEY_SAMPLE_RATE)) {
                trackFormat.getInteger(MediaFormat.KEY_SAMPLE_RATE).coerceAtLeast(8000)
            } else SAMPLE_RATE
            var srcChannels = if (trackFormat.containsKey(MediaFormat.KEY_CHANNEL_COUNT)) {
                trackFormat.getInteger(MediaFormat.KEY_CHANNEL_COUNT).coerceAtLeast(1)
            } else 1

            decoder = MediaCodec.createDecoderByType(mime).apply {
                configure(trackFormat, null, null, 0)
                start()
            }

            val dstStartFrame = (clip.startTimeSec.coerceAtLeast(0f) * SAMPLE_RATE).toInt()
            val dstEndFrame = min(
                totalDstFrames,
                dstStartFrame + (clip.durationSec * SAMPLE_RATE).roundToInt()
            )
            if (dstEndFrame <= dstStartFrame) return

            var trimStartFrame = clip.trimStartSec.coerceAtLeast(0f) * srcSampleRate.toDouble()
            var trimEndFrame = (clip.trimStartSec.coerceAtLeast(0f) + clip.durationSec) * srcSampleRate.toDouble()
            var step = srcSampleRate.toDouble() / SAMPLE_RATE.toDouble()

            var srcFrameIdx = 0L
            var hasPrev = false
            var prevL = 0f
            var prevR = 0f
            var nextDstFrame = dstStartFrame
            var targetSrcPos = trimStartFrame

            val bufferInfo = MediaCodec.BufferInfo()
            var inputDone = false
            var outputDone = false
            var emptyPollsAfterEos = 0

            while (!outputDone && nextDstFrame < dstEndFrame) {
                currentCoroutineContext().ensureActive()
                if (!inputDone) {
                    val inIdx = decoder.dequeueInputBuffer(TIMEOUT_US)
                    if (inIdx >= 0) {
                        val inBuf = decoder.getInputBuffer(inIdx)
                        if (inBuf != null) {
                            val sampleSize = extractor.readSampleData(inBuf, 0)
                            if (sampleSize < 0) {
                                decoder.queueInputBuffer(
                                    inIdx,
                                    0,
                                    0,
                                    0L,
                                    MediaCodec.BUFFER_FLAG_END_OF_STREAM
                                )
                                inputDone = true
                            } else {
                                decoder.queueInputBuffer(
                                    inIdx,
                                    0,
                                    sampleSize,
                                    extractor.sampleTime.coerceAtLeast(0L),
                                    0
                                )
                                extractor.advance()
                            }
                        }
                    }
                }

                val outIdx = decoder.dequeueOutputBuffer(bufferInfo, TIMEOUT_US)
                when {
                    outIdx == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                        val newFmt = decoder.outputFormat
                        if (newFmt.containsKey(MediaFormat.KEY_SAMPLE_RATE)) {
                            srcSampleRate = newFmt.getInteger(MediaFormat.KEY_SAMPLE_RATE).coerceAtLeast(8000)
                        }
                        if (newFmt.containsKey(MediaFormat.KEY_CHANNEL_COUNT)) {
                            srcChannels = newFmt.getInteger(MediaFormat.KEY_CHANNEL_COUNT).coerceAtLeast(1)
                        }
                        trimStartFrame = clip.trimStartSec.coerceAtLeast(0f) * srcSampleRate.toDouble()
                        trimEndFrame = (clip.trimStartSec.coerceAtLeast(0f) + clip.durationSec) * srcSampleRate.toDouble()
                        step = srcSampleRate.toDouble() / SAMPLE_RATE.toDouble()
                        targetSrcPos = trimStartFrame + (nextDstFrame - dstStartFrame) * step
                    }

                    outIdx >= 0 -> {
                        emptyPollsAfterEos = 0
                        val outBuf = decoder.getOutputBuffer(outIdx)
                        if (outBuf != null && bufferInfo.size > 0) {
                            outBuf.position(bufferInfo.offset)
                            outBuf.limit(bufferInfo.offset + bufferInfo.size)
                            val shortBuf = outBuf.order(ByteOrder.LITTLE_ENDIAN).asShortBuffer()

                            while (shortBuf.remaining() >= srcChannels && nextDstFrame < dstEndFrame) {
                                val curL: Float
                                val curR: Float
                                if (srcChannels == 1) {
                                    val s = shortBuf.get() / 32768f
                                    curL = s
                                    curR = s
                                } else {
                                    curL = shortBuf.get() / 32768f
                                    curR = shortBuf.get() / 32768f
                                    repeat(srcChannels - 2) {
                                        shortBuf.get()
                                    }
                                }

                                if (!hasPrev) {
                                    prevL = curL
                                    prevR = curR
                                    hasPrev = true
                                } else {
                                    while (nextDstFrame < dstEndFrame && targetSrcPos <= srcFrameIdx.toDouble()) {
                                        if (targetSrcPos >= (srcFrameIdx - 1).toDouble() && targetSrcPos <= trimEndFrame) {
                                            val frac = (targetSrcPos - (srcFrameIdx - 1)).toFloat().coerceIn(0f, 1f)
                                            val sampleL = (prevL + (curL - prevL) * frac) * clip.volume
                                            val sampleR = (prevR + (curR - prevR) * frac) * clip.volume
                                            val bufIdx = nextDstFrame * CHANNELS
                                            if (bufIdx >= 0 && bufIdx + 1 < mixBuffer.size) {
                                                mixBuffer[bufIdx] += sampleL
                                                mixBuffer[bufIdx + 1] += sampleR
                                            }
                                        }
                                        nextDstFrame++
                                        targetSrcPos = trimStartFrame + (nextDstFrame - dstStartFrame) * step
                                    }
                                    prevL = curL
                                    prevR = curR
                                }
                                srcFrameIdx++
                                if (srcFrameIdx > trimEndFrame + 8.0) {
                                    outputDone = true
                                    break
                                }
                            }
                        }
                        decoder.releaseOutputBuffer(outIdx, false)
                        if ((bufferInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) {
                            outputDone = true
                        }
                    }

                    outIdx == MediaCodec.INFO_TRY_AGAIN_LATER && inputDone -> {
                        emptyPollsAfterEos++
                        if (emptyPollsAfterEos > 150) outputDone = true
                    }
                }
            }

            // Flush trailing last frame if clip ends right at EOS
            if (hasPrev) {
                while (nextDstFrame < dstEndFrame && targetSrcPos <= (srcFrameIdx + 1).toDouble() && targetSrcPos <= trimEndFrame) {
                    val bufIdx = nextDstFrame * CHANNELS
                    if (bufIdx >= 0 && bufIdx + 1 < mixBuffer.size) {
                        mixBuffer[bufIdx] += prevL * clip.volume
                        mixBuffer[bufIdx + 1] += prevR * clip.volume
                    }
                    nextDstFrame++
                    targetSrcPos = trimStartFrame + (nextDstFrame - dstStartFrame) * step
                }
            }
        } catch (_: Throwable) {
            // Skip unreadable clip cleanly
        } finally {
            runCatching { decoder?.stop() }
            runCatching { decoder?.release() }
            runCatching { extractor.release() }
        }
    }

    private suspend fun encodeMixToAacM4a(
        mixBuffer: FloatArray,
        mixedFrames: Int,
        totalFrames: Int,
        outputM4a: File,
        onProgress: (Float) -> Unit
    ) {
        var encoder: MediaCodec? = null
        var muxer: MediaMuxer? = null
        var muxerStarted = false
        var audioTrackIndex = -1

        try {
            val format = MediaFormat.createAudioFormat(
                MediaFormat.MIMETYPE_AUDIO_AAC,
                SAMPLE_RATE,
                CHANNELS
            ).apply {
                setInteger(MediaFormat.KEY_BIT_RATE, BIT_RATE)
                setInteger(MediaFormat.KEY_AAC_PROFILE, MediaCodecInfo.CodecProfileLevel.AACObjectLC)
                setInteger(MediaFormat.KEY_MAX_INPUT_SIZE, 16_384)
            }

            encoder = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_AUDIO_AAC).apply {
                configure(format, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
                start()
            }
            muxer = MediaMuxer(outputM4a.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)

            val bufferInfo = MediaCodec.BufferInfo()
            var frameCursor = 0
            var inputDone = false
            var outputDone = false
            var lastPtsUs = -1L

            while (!outputDone) {
                currentCoroutineContext().ensureActive()
                if (!inputDone) {
                    val inIdx = encoder.dequeueInputBuffer(TIMEOUT_US)
                    if (inIdx >= 0) {
                        val inBuf = encoder.getInputBuffer(inIdx)
                        if (inBuf != null) {
                            inBuf.clear()
                            if (frameCursor >= totalFrames) {
                                val eosPtsUs = (frameCursor.toLong() * 1_000_000L) / SAMPLE_RATE
                                encoder.queueInputBuffer(
                                    inIdx,
                                    0,
                                    0,
                                    eosPtsUs,
                                    MediaCodec.BUFFER_FLAG_END_OF_STREAM
                                )
                                inputDone = true
                            } else {
                                val maxFramesInBuf = (inBuf.remaining() / (CHANNELS * 2)).coerceAtLeast(1)
                                inBuf.order(ByteOrder.LITTLE_ENDIAN)
                                val ptsUs = (frameCursor.toLong() * 1_000_000L) / SAMPLE_RATE
                                val framesToWrite: Int
                                val sampleCount: Int

                                if (frameCursor < mixedFrames) {
                                    framesToWrite = min(maxFramesInBuf, mixedFrames - frameCursor)
                                    val startSample = frameCursor * CHANNELS
                                    sampleCount = framesToWrite * CHANNELS
                                    for (s in 0 until sampleCount) {
                                        val raw = mixBuffer[startSample + s]
                                        val softClipped = if (kotlin.math.abs(raw) > 0.9f) {
                                            tanh(raw.toDouble()).toFloat()
                                        } else {
                                            raw
                                        }.coerceIn(-1f, 1f)
                                        val pcm16 = (softClipped * 32767f).roundToInt().coerceIn(-32768, 32767).toShort()
                                        inBuf.putShort(pcm16)
                                    }
                                } else {
                                    framesToWrite = min(maxFramesInBuf, totalFrames - frameCursor)
                                    sampleCount = framesToWrite * CHANNELS
                                    repeat(sampleCount) {
                                        inBuf.putShort(0)
                                    }
                                }

                                encoder.queueInputBuffer(
                                    inIdx,
                                    0,
                                    sampleCount * 2,
                                    ptsUs,
                                    0
                                )
                                frameCursor += framesToWrite
                                onProgress((frameCursor.toFloat() / totalFrames).coerceIn(0f, 1f))
                            }
                        }
                    }
                }

                while (true) {
                    val outIdx = encoder.dequeueOutputBuffer(bufferInfo, TIMEOUT_US)
                    when {
                        outIdx == MediaCodec.INFO_TRY_AGAIN_LATER -> break
                        outIdx == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                            if (!muxerStarted) {
                                audioTrackIndex = muxer.addTrack(encoder.outputFormat)
                                muxer.start()
                                muxerStarted = true
                            }
                        }
                        outIdx >= 0 -> {
                            val outBuf = encoder.getOutputBuffer(outIdx)
                            if (outBuf != null) {
                                if ((bufferInfo.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG) != 0) {
                                    bufferInfo.size = 0
                                }
                                if (bufferInfo.size > 0 && muxerStarted && audioTrackIndex >= 0) {
                                    outBuf.position(bufferInfo.offset)
                                    outBuf.limit(bufferInfo.offset + bufferInfo.size)
                                    if (bufferInfo.presentationTimeUs <= lastPtsUs) {
                                        bufferInfo.presentationTimeUs = lastPtsUs + 1L
                                    }
                                    lastPtsUs = bufferInfo.presentationTimeUs
                                    muxer.writeSampleData(audioTrackIndex, outBuf, bufferInfo)
                                }
                            }
                            encoder.releaseOutputBuffer(outIdx, false)
                            if ((bufferInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) {
                                outputDone = true
                                break
                            }
                        }
                    }
                }
            }

            if (muxerStarted) {
                muxer.stop()
                muxerStarted = false
            }
        } finally {
            runCatching { encoder?.stop() }
            runCatching { encoder?.release() }
            if (muxerStarted) {
                runCatching { muxer?.stop() }
            }
            runCatching { muxer?.release() }
        }
    }
}
