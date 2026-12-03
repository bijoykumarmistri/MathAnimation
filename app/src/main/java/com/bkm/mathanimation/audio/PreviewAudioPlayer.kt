package com.bkm.mathanimation.audio

import android.media.MediaPlayer
import com.bkm.mathanimation.model.AudioClip
import java.io.File
import kotlin.math.abs

class PreviewAudioPlayer {

    private class PlayerEntry(
        val filePath: String,
        val player: MediaPlayer,
        @Volatile var prepared: Boolean = false,
        @Volatile var failed: Boolean = false,
        @Volatile var shouldPlay: Boolean = false,
        @Volatile var pendingSeekMs: Int = 0,
        @Volatile var pendingVolume: Float = 1f
    )

    private val players = mutableMapOf<String, PlayerEntry>()
    private val failedPaths = mutableSetOf<String>()

    fun syncToPlayback(
        clips: List<AudioClip>,
        currentTimeSec: Float,
        isPlaying: Boolean
    ) {
        val activeIds = clips.mapTo(HashSet()) { it.id }
        val staleKeys = players.keys.filter { it !in activeIds }
        for (key in staleKeys) {
            players.remove(key)?.let { releaseEntry(it) }
        }

        if (!isPlaying) {
            for (entry in players.values) {
                entry.shouldPlay = false
                if (entry.prepared && !entry.failed) {
                    runCatching {
                        if (entry.player.isPlaying) {
                            entry.player.pause()
                        }
                    }
                }
            }
            return
        }

        for (clip in clips) {
            val isInWindow = !clip.isMuted &&
                clip.durationSec > 0f &&
                currentTimeSec >= clip.startTimeSec &&
                currentTimeSec <= clip.startTimeSec + clip.durationSec

            val existing = players[clip.id]
            if (!isInWindow) {
                if (existing != null) {
                    existing.shouldPlay = false
                    if (existing.prepared && !existing.failed) {
                        runCatching {
                            if (existing.player.isPlaying) {
                                existing.player.pause()
                            }
                        }
                    }
                }
                continue
            }

            if (clip.localFilePath in failedPaths) continue
            val file = File(clip.localFilePath)
            if (!file.exists() || file.length() == 0L) continue

            val targetAudioMs = ((currentTimeSec - clip.startTimeSec + clip.trimStartSec) * 1000f)
                .toInt()
                .coerceIn(0, (clip.sourceDurationSec * 1000f).toInt().coerceAtLeast(0))
            val vol = clip.volume.coerceIn(0f, 1f)

            val entry = if (existing == null || existing.filePath != clip.localFilePath || existing.failed) {
                if (existing != null) {
                    if (existing.failed) {
                        failedPaths.add(existing.filePath)
                    }
                    players.remove(clip.id)
                    releaseEntry(existing)
                    if (existing.failed && existing.filePath == clip.localFilePath) {
                        continue
                    }
                }
                createAsyncEntry(clip.localFilePath, vol, targetAudioMs)?.also {
                    players[clip.id] = it
                }
            } else {
                existing
            } ?: continue

            entry.pendingVolume = vol
            entry.pendingSeekMs = targetAudioMs
            entry.shouldPlay = true

            if (!entry.prepared || entry.failed) continue

            runCatching {
                val mp = entry.player
                mp.setVolume(vol, vol)
                if (!mp.isPlaying) {
                    mp.seekTo(targetAudioMs)
                    mp.start()
                } else {
                    val driftMs = abs(mp.currentPosition - targetAudioMs)
                    if (driftMs > DRIFT_THRESHOLD_MS) {
                        mp.seekTo(targetAudioMs)
                    }
                }
            }.onFailure {
                entry.failed = true
            }
        }
    }

    private fun createAsyncEntry(
        filePath: String,
        initialVolume: Float,
        initialSeekMs: Int
    ): PlayerEntry? {
        val mp = MediaPlayer()
        val entry = PlayerEntry(
            filePath = filePath,
            player = mp,
            prepared = false,
            failed = false,
            shouldPlay = true,
            pendingSeekMs = initialSeekMs,
            pendingVolume = initialVolume
        )
        return try {
            mp.setOnPreparedListener { readyMp ->
                entry.prepared = true
                if (entry.failed) return@setOnPreparedListener
                if (entry.shouldPlay) {
                    runCatching {
                        val v = entry.pendingVolume
                        readyMp.setVolume(v, v)
                        readyMp.seekTo(entry.pendingSeekMs)
                        readyMp.start()
                    }.onFailure {
                        entry.failed = true
                    }
                }
            }
            mp.setOnErrorListener { _, _, _ ->
                entry.failed = true
                entry.prepared = false
                failedPaths.add(filePath)
                true
            }
            mp.setDataSource(filePath)
            mp.prepareAsync()
            entry
        } catch (_: Throwable) {
            failedPaths.add(filePath)
            runCatching { mp.release() }
            null
        }
    }

    private fun releaseEntry(entry: PlayerEntry) {
        entry.shouldPlay = false
        if (entry.prepared) {
            runCatching {
                if (entry.player.isPlaying) {
                    entry.player.stop()
                }
            }
        }
        runCatching { entry.player.reset() }
        runCatching { entry.player.release() }
    }

    fun release() {
        for (entry in players.values) {
            releaseEntry(entry)
        }
        players.clear()
        failedPaths.clear()
    }

    companion object {
        private const val DRIFT_THRESHOLD_MS = 120
    }
}
