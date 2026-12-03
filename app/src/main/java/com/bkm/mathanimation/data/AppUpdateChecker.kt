package com.bkm.mathanimation.data

import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale

data class GitHubReleaseInfo(
    val tagName: String,
    val versionName: String,
    val releaseTitle: String,
    val releaseNotes: String,
    val htmlUrl: String,
    val apkDownloadUrl: String? = null,
    val apkFileName: String? = null,
    val apkSizeBytes: Long? = null,
    val publishedDate: String? = null
)

sealed interface UpdateCheckState {
    data object Idle : UpdateCheckState
    data object Checking : UpdateCheckState
    data class UpdateAvailable(
        val release: GitHubReleaseInfo,
        val currentVersion: String
    ) : UpdateCheckState

    data class UpToDate(
        val currentVersion: String,
        val latestVersion: String?,
        val releaseUrl: String
    ) : UpdateCheckState

    data class NoReleasesYet(val currentVersion: String) : UpdateCheckState
    data class Error(val message: String) : UpdateCheckState
}

object AppUpdateChecker {

    const val GITHUB_REPO_URL = "https://github.com/bijoykumarmistri/MathAnimation"
    const val GITHUB_RELEASES_URL = "$GITHUB_REPO_URL/releases"
    private const val GITHUB_LATEST_RELEASE_API =
        "https://api.github.com/repos/bijoykumarmistri/MathAnimation/releases/latest"

    fun readInstalledVersionName(context: Context): String {
        return try {
            val info = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                context.packageManager.getPackageInfo(
                    context.packageName,
                    PackageManager.PackageInfoFlags.of(0L)
                )
            } else {
                @Suppress("DEPRECATION")
                context.packageManager.getPackageInfo(context.packageName, 0)
            }
            info.versionName?.takeIf { it.isNotBlank() } ?: "1.0"
        } catch (_: Throwable) {
            "1.0"
        }
    }

    suspend fun checkLatestRelease(currentVersion: String): UpdateCheckState =
        withContext(Dispatchers.IO) {
            var connection: HttpURLConnection? = null
            try {
                val url = URL(GITHUB_LATEST_RELEASE_API)
                connection = (url.openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    connectTimeout = 8000
                    readTimeout = 8000
                    setRequestProperty("Accept", "application/vnd.github+json")
                    setRequestProperty("User-Agent", "MathAnimation-Android/$currentVersion")
                }

                when (val code = connection.responseCode) {
                    HttpURLConnection.HTTP_OK -> {
                        val body = connection.inputStream.bufferedReader(Charsets.UTF_8).use {
                            it.readText()
                        }
                        val release = parseLatestReleaseJson(body)
                        if (isRemoteVersionNewer(release.versionName, currentVersion)) {
                            UpdateCheckState.UpdateAvailable(
                                release = release,
                                currentVersion = currentVersion
                            )
                        } else {
                            UpdateCheckState.UpToDate(
                                currentVersion = currentVersion,
                                latestVersion = release.versionName,
                                releaseUrl = release.htmlUrl
                            )
                        }
                    }

                    HttpURLConnection.HTTP_NOT_FOUND -> {
                        UpdateCheckState.NoReleasesYet(currentVersion = currentVersion)
                    }

                    HttpURLConnection.HTTP_FORBIDDEN -> {
                        UpdateCheckState.Error("GitHub rate limit reached. Open Releases in browser.")
                    }

                    else -> {
                        UpdateCheckState.Error("Could not check updates (HTTP $code)")
                    }
                }
            } catch (_: Throwable) {
                UpdateCheckState.Error("Unable to reach GitHub. Check your internet connection.")
            } finally {
                connection?.disconnect()
            }
        }

    internal fun parseLatestReleaseJson(rawJson: String): GitHubReleaseInfo {
        val obj = JSONObject(rawJson)
        val tagName = obj.optString("tag_name", "").trim()
        val normalizedVersion = normalizeVersionTag(tagName)
        val title = obj.optString("name", "").trim().ifBlank {
            if (tagName.isNotBlank()) tagName else "New Release"
        }
        val notes = obj.optString("body", "").trim()
        val htmlUrl = obj.optString("html_url", GITHUB_RELEASES_URL).trim()
            .ifBlank { GITHUB_RELEASES_URL }
        val publishedDate = obj.optString("published_at", "")
            .takeIf { it.length >= 10 }
            ?.substring(0, 10)

        var apkUrl: String? = null
        var apkName: String? = null
        var apkSize: Long? = null

        val assets = obj.optJSONArray("assets")
        if (assets != null) {
            for (i in 0 until assets.length()) {
                val asset = assets.optJSONObject(i) ?: continue
                val name = asset.optString("name", "")
                val downloadUrl = asset.optString("browser_download_url", "")
                if (name.endsWith(".apk", ignoreCase = true) && downloadUrl.isNotBlank()) {
                    apkName = name
                    apkUrl = downloadUrl
                    val rawSize = asset.optLong("size", -1L)
                    apkSize = rawSize.takeIf { it > 0L }
                    break
                }
            }
        }

        return GitHubReleaseInfo(
            tagName = tagName,
            versionName = normalizedVersion,
            releaseTitle = title,
            releaseNotes = notes,
            htmlUrl = htmlUrl,
            apkDownloadUrl = apkUrl,
            apkFileName = apkName,
            apkSizeBytes = apkSize,
            publishedDate = publishedDate
        )
    }

    internal fun normalizeVersionTag(raw: String): String {
        return raw.trim().removePrefix("v").removePrefix("V")
    }

    internal fun isRemoteVersionNewer(remoteVersion: String, currentVersion: String): Boolean {
        val remoteParts = parseNumericVersionParts(remoteVersion)
        val currentParts = parseNumericVersionParts(currentVersion)
        if (remoteParts.isEmpty() || currentParts.isEmpty()) return false

        val count = maxOf(remoteParts.size, currentParts.size)
        for (i in 0 until count) {
            val r = remoteParts.getOrElse(i) { 0 }
            val c = currentParts.getOrElse(i) { 0 }
            if (r != c) return r > c
        }
        return false
    }

    private fun parseNumericVersionParts(raw: String): List<Int> {
        val cleaned = normalizeVersionTag(raw)
            .substringBefore('-')
            .substringBefore('+')
            .trim()
        if (cleaned.isBlank()) return emptyList()
        return cleaned.split('.')
            .mapNotNull { segment ->
                val digits = segment.takeWhile { it.isDigit() }
                digits.toIntOrNull()
            }
    }

    fun formatCompactSize(bytes: Long): String {
        val mb = bytes / (1024.0 * 1024.0)
        return if (mb >= 1.0) {
            String.format(Locale.US, "%.1f MB", mb)
        } else {
            val kb = (bytes / 1024.0).coerceAtLeast(1.0)
            String.format(Locale.US, "%.0f KB", kb)
        }
    }
}
