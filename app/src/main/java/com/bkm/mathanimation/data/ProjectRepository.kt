package com.bkm.mathanimation.data

import android.content.Context
import com.bkm.mathanimation.model.MathProject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File
import java.util.UUID

data class SavedProjectMeta(
    val id: String,
    val title: String,
    val durationSec: Float,
    val clipCount: Int,
    val lastModifiedMs: Long,
    val is3DMode: Boolean = false,
    val audioCount: Int = 0
)

class ProjectRepository(context: Context) {

    private val projectsDir = File(context.filesDir, "projects").apply { mkdirs() }

    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    suspend fun saveProject(project: MathProject): Result<SavedProjectMeta> = withContext(Dispatchers.IO) {
        runCatching {
            val file = fileForId(project.id)
            file.writeText(json.encodeToString(project))
            SavedProjectMeta(
                id = project.id,
                title = project.title,
                durationSec = project.durationSec,
                clipCount = project.clips.size,
                lastModifiedMs = file.lastModified(),
                is3DMode = project.is3DMode,
                audioCount = project.audioClips.size
            )
        }
    }

    suspend fun loadProject(id: String): Result<MathProject> = withContext(Dispatchers.IO) {
        runCatching {
            val file = fileForId(id)
            json.decodeFromString<MathProject>(file.readText())
        }
    }

    suspend fun listProjects(): List<SavedProjectMeta> = withContext(Dispatchers.IO) {
        projectsDir.listFiles { f -> f.isFile && f.extension == "json" }
            .orEmpty()
            .mapNotNull { file ->
                runCatching {
                    val project = json.decodeFromString<MathProject>(file.readText())
                    SavedProjectMeta(
                        id = project.id,
                        title = project.title,
                        durationSec = project.durationSec,
                        clipCount = project.clips.size,
                        lastModifiedMs = file.lastModified(),
                        is3DMode = project.is3DMode,
                        audioCount = project.audioClips.size
                    )
                }.getOrNull()
            }
            .sortedByDescending { it.lastModifiedMs }
    }

    suspend fun deleteProject(id: String): Boolean = withContext(Dispatchers.IO) {
        fileForId(id).delete()
    }

    suspend fun listAllReferencedAudioPaths(): Set<String> = withContext(Dispatchers.IO) {
        val paths = HashSet<String>()
        projectsDir.listFiles { f -> f.isFile && f.extension == "json" }
            .orEmpty()
            .forEach { file ->
                runCatching {
                    val project = json.decodeFromString<MathProject>(file.readText())
                    project.audioClips.forEach { clip ->
                        if (clip.localFilePath.isNotBlank()) {
                            paths.add(clip.localFilePath)
                        }
                    }
                }
            }
        paths
    }

    fun createBlankProject(title: String = "Untitled Math Scene"): MathProject {
        return MathProject(
            id = UUID.randomUUID().toString(),
            title = title.trim().ifBlank { "Untitled Math Scene" },
            durationSec = 10f,
            clips = emptyList()
        )
    }

    private fun fileForId(id: String): File {
        val safeId = id.replace(Regex("[^a-zA-Z0-9_-]"), "_")
        return File(projectsDir, "$safeId.json")
    }
}
