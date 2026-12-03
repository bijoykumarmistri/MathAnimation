package com.bkm.mathanimation.audio

import android.content.Context
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.provider.OpenableColumns
import android.webkit.MimeTypeMap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID

object AudioStorageHelper {

    fun audioDir(context: Context): File =
        File(context.filesDir, "audio").apply { mkdirs() }

    suspend fun importFromUri(context: Context, uri: Uri): File = withContext(Dispatchers.IO) {
        val dir = audioDir(context)
        val ext = resolveExtension(context, uri)
        val destFile = File(dir, "${UUID.randomUUID()}.$ext")

        context.contentResolver.openInputStream(uri)?.use { input ->
            destFile.outputStream().use { output ->
                input.copyTo(output)
            }
        } ?: error("Unable to open selected audio file")

        if (!destFile.exists() || destFile.length() == 0L) {
            destFile.delete()
            error("Imported audio file is empty")
        }
        destFile
    }

    suspend fun readDurationSec(file: File): Float = withContext(Dispatchers.IO) {
        val retriever = MediaMetadataRetriever()
        try {
            retriever.setDataSource(file.absolutePath)
            val ms = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                ?.toLongOrNull() ?: 0L
            (ms / 1000f).coerceAtLeast(0.2f)
        } catch (_: Throwable) {
            1.0f
        } finally {
            runCatching { retriever.release() }
        }
    }

    suspend fun resolveDisplayName(context: Context, uri: Uri): String = withContext(Dispatchers.IO) {
        var name: String? = null
        runCatching {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
                ?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                        if (idx >= 0) name = cursor.getString(idx)
                    }
                }
        }
        val raw = name?.substringBeforeLast('.')?.trim()
        if (!raw.isNullOrBlank()) raw else "Audio Clip"
    }

    private fun resolveExtension(context: Context, uri: Uri): String {
        val mime = context.contentResolver.getType(uri)
        val fromMime = mime?.let { MimeTypeMap.getSingleton().getExtensionFromMimeType(it) }
        if (!fromMime.isNullOrBlank()) return fromMime.lowercase()

        var fromName: String? = null
        runCatching {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
                ?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                        if (idx >= 0) {
                            val fileName = cursor.getString(idx)
                            val ext = fileName?.substringAfterLast('.', "")
                            if (!ext.isNullOrBlank() && ext.length <= 5) {
                                fromName = ext.lowercase()
                            }
                        }
                    }
                }
        }
        return fromName ?: "m4a"
    }

    suspend fun pruneUnusedAudioFiles(
        context: Context,
        referencedPaths: Set<String>
    ) = withContext(Dispatchers.IO) {
        val dir = File(context.filesDir, "audio")
        if (!dir.exists() || !dir.isDirectory) return@withContext
        val nowMs = System.currentTimeMillis()
        dir.listFiles()?.forEach { file ->
            if (!file.isFile) return@forEach
            val path = file.absolutePath
            if (path !in referencedPaths && (nowMs - file.lastModified()) > 10_000L) {
                runCatching { file.delete() }
            }
        }
    }
}
