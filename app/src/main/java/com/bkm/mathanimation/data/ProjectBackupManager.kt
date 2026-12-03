package com.bkm.mathanimation.data

import android.content.Context
import android.net.Uri
import com.bkm.mathanimation.model.MathProject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File
import java.util.UUID

object ProjectBackupManager {

    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    suspend fun exportProjectToUri(
        context: Context,
        project: MathProject,
        uri: Uri
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val encoded = encodeProjectToJson(project)
            context.contentResolver.openOutputStream(uri)?.use { stream ->
                stream.write(encoded.toByteArray(Charsets.UTF_8))
                stream.flush()
            } ?: error("Unable to open destination file for writing")
        }
    }

    suspend fun importProjectFromUri(
        context: Context,
        uri: Uri
    ): Result<MathProject> = withContext(Dispatchers.IO) {
        val rawText = runCatching {
            context.contentResolver.openInputStream(uri)?.use { stream ->
                stream.bufferedReader(Charsets.UTF_8).readText()
            } ?: error("Unable to read selected file")
        }.getOrElse {
            return@withContext Result.failure(
                IllegalArgumentException("Could not open the selected file.")
            )
        }
        parseAndSanitizeProjectJson(rawText)
    }

    fun encodeProjectToJson(project: MathProject): String = json.encodeToString(project)

    fun parseAndSanitizeProjectJson(
        rawJson: String,
        fileExists: (String) -> Boolean = { path -> File(path).exists() }
    ): Result<MathProject> {
        return try {
            if (rawJson.isBlank()) {
                return Result.failure(IllegalArgumentException("This file is not a valid MathMotion project"))
            }
            val decoded = json.decodeFromString<MathProject>(rawJson)
            val safeTitle = decoded.title.trim().ifBlank { "Imported Math Scene" }
            val validAudioClips = decoded.audioClips.filter { clip ->
                clip.localFilePath.isNotBlank() && fileExists(clip.localFilePath)
            }
            val sanitized = decoded.copy(
                id = UUID.randomUUID().toString(),
                title = safeTitle,
                durationSec = decoded.durationSec.coerceAtLeast(1f),
                audioClips = validAudioClips
            )
            Result.success(sanitized)
        } catch (_: Throwable) {
            Result.failure(IllegalArgumentException("This file is not a valid MathMotion project"))
        }
    }
}
