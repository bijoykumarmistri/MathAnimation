package com.bkm.mathanimation.audio

import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.nio.ByteOrder
import kotlin.math.abs
import kotlin.math.max

object WaveformExtractor {

    private const val TIMEOUT_US = 10_000L
    private const val DEFAULT_BAR_COUNT = 150
    private const val WINDOW_SAMPLES = 1024

    suspend fun extractPeaks(
        file: File,
        targetBars: Int = DEFAULT_BAR_COUNT
    ): List<Float> = withContext(Dispatchers.IO) {
        val bars = targetBars.coerceIn(120, 160)
        if (!file.exists() || file.length() == 0L) {
            return@withContext fallbackBars(bars)
        }

        val extractor = MediaExtractor()
        var codec: MediaCodec? = null

        try {
            extractor.setDataSource(file.absolutePath)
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
            if (audioTrackIndex < 0 || trackFormat == null) {
                return@withContext fallbackBars(bars)
            }

            extractor.selectTrack(audioTrackIndex)
            val mime = trackFormat.getString(MediaFormat.KEY_MIME) ?: return@withContext fallbackBars(bars)
            codec = MediaCodec.createDecoderByType(mime).apply {
                configure(trackFormat, null, null, 0)
                start()
            }

            val windowPeaks = ArrayList<Float>(512)
            var currentWindowMax = 0
            var currentWindowCount = 0

            val bufferInfo = MediaCodec.BufferInfo()
            var inputDone = false
            var outputDone = false
            var emptyPollsAfterEos = 0

            while (!outputDone) {
                if (!inputDone) {
                    val inIdx = codec.dequeueInputBuffer(TIMEOUT_US)
                    if (inIdx >= 0) {
                        val inBuf = codec.getInputBuffer(inIdx)
                        if (inBuf != null) {
                            val sampleSize = extractor.readSampleData(inBuf, 0)
                            if (sampleSize < 0) {
                                codec.queueInputBuffer(
                                    inIdx,
                                    0,
                                    0,
                                    0L,
                                    MediaCodec.BUFFER_FLAG_END_OF_STREAM
                                )
                                inputDone = true
                            } else {
                                codec.queueInputBuffer(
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

                val outIdx = codec.dequeueOutputBuffer(bufferInfo, TIMEOUT_US)
                when {
                    outIdx >= 0 -> {
                        emptyPollsAfterEos = 0
                        val outBuf = codec.getOutputBuffer(outIdx)
                        if (outBuf != null && bufferInfo.size > 0) {
                            outBuf.position(bufferInfo.offset)
                            outBuf.limit(bufferInfo.offset + bufferInfo.size)
                            val shortBuf = outBuf.order(ByteOrder.LITTLE_ENDIAN).asShortBuffer()
                            while (shortBuf.hasRemaining()) {
                                val amp = abs(shortBuf.get().toInt())
                                if (amp > currentWindowMax) currentWindowMax = amp
                                currentWindowCount++
                                if (currentWindowCount >= WINDOW_SAMPLES) {
                                    windowPeaks.add(currentWindowMax.toFloat())
                                    currentWindowMax = 0
                                    currentWindowCount = 0
                                }
                            }
                        }
                        codec.releaseOutputBuffer(outIdx, false)
                        if ((bufferInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) {
                            outputDone = true
                        }
                    }
                    outIdx == MediaCodec.INFO_TRY_AGAIN_LATER && inputDone -> {
                        emptyPollsAfterEos++
                        if (emptyPollsAfterEos > 150) {
                            outputDone = true
                        }
                    }
                }
            }

            if (currentWindowCount > 0) {
                windowPeaks.add(currentWindowMax.toFloat())
            }

            if (windowPeaks.isEmpty()) {
                return@withContext fallbackBars(bars)
            }

            val globalMax = max(windowPeaks.maxOrNull() ?: 1f, 1_500f)
            List(bars) { barIdx ->
                val startIdx = (barIdx * windowPeaks.size) / bars
                val endIdx = (((barIdx + 1) * windowPeaks.size) / bars)
                    .coerceAtLeast(startIdx + 1)
                    .coerceAtMost(windowPeaks.size)
                var bucketMax = 0f
                for (j in startIdx until endIdx) {
                    if (windowPeaks[j] > bucketMax) bucketMax = windowPeaks[j]
                }
                (bucketMax / globalMax).coerceIn(0.05f, 1f)
            }
        } catch (_: Throwable) {
            fallbackBars(bars)
        } finally {
            runCatching { codec?.stop() }
            runCatching { codec?.release() }
            runCatching { extractor.release() }
        }
    }

    private fun fallbackBars(count: Int): List<Float> = List(count) { 0.3f }
}
