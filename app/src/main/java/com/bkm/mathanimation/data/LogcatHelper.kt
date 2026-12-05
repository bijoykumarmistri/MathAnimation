package com.bkm.mathanimation.data

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.widget.Toast
import androidx.core.content.FileProvider
import java.io.BufferedReader
import java.io.File
import java.io.InputStreamReader
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class LogLevelFilter(val label: String, val tagChar: Char?) {
    ALL("All", null),
    ERROR("Error", 'E'),
    WARN("Warn", 'W'),
    INFO("Info", 'I'),
    DEBUG("Debug", 'D'),
    VERBOSE("Verbose", 'V')
}

data class ParsedLogLine(
    val raw: String,
    val level: Char = 'I',
    val tag: String = "",
    val message: String = raw
)

object LogcatHelper {

    fun collectSystemInfo(context: Context): String {
        val packageManager = context.packageManager
        val versionName = try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                packageManager.getPackageInfo(
                    context.packageName,
                    PackageManager.PackageInfoFlags.of(0L)
                ).versionName
            } else {
                @Suppress("DEPRECATION")
                packageManager.getPackageInfo(context.packageName, 0).versionName
            }
        } catch (_: Exception) {
            "1.0"
        }

        val versionCode = try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                packageManager.getPackageInfo(
                    context.packageName,
                    PackageManager.PackageInfoFlags.of(0L)
                ).longVersionCode
            } else {
                @Suppress("DEPRECATION")
                packageManager.getPackageInfo(context.packageName, 0).versionCode.toLong()
            }
        } catch (_: Exception) {
            1L
        }

        val runtime = Runtime.getRuntime()
        val maxMemoryMb = runtime.maxMemory() / (1024 * 1024)
        val totalMemoryMb = runtime.totalMemory() / (1024 * 1024)
        val freeMemoryMb = runtime.freeMemory() / (1024 * 1024)
        val allocatedMemoryMb = totalMemoryMb - freeMemoryMb

        val displayMetrics = context.resources.displayMetrics
        val dateStr = SimpleDateFormat("yyyy-MM-dd HH:mm:ss z", Locale.US).format(Date())

        return """
            ================================================================
            MATH ANIMATION STUDIO - DIAGNOSTICS & LOGCAT REPORT
            ================================================================
            Generated At: $dateStr
            
            [APP DETAILS]
            App Package: ${context.packageName}
            Version Name: $versionName
            Version Code: $versionCode
            
            [DEVICE DETAILS]
            Brand / Manufacturer: ${Build.BRAND} / ${Build.MANUFACTURER}
            Model: ${Build.MODEL} (${Build.DEVICE})
            Product: ${Build.PRODUCT}
            Hardware: ${Build.HARDWARE}
            Supported ABIs: ${Build.SUPPORTED_ABIS.joinToString(", ")}
            
            [SYSTEM DETAILS]
            Android Version: ${Build.VERSION.RELEASE} (API Level ${Build.VERSION.SDK_INT})
            Build Display: ${Build.DISPLAY}
            Build ID: ${Build.ID}
            Display Density: ${displayMetrics.densityDpi} dpi (${displayMetrics.widthPixels}x${displayMetrics.heightPixels})
            
            [MEMORY STATS]
            Max Heap Memory: ${maxMemoryMb} MB
            Allocated Heap: ${allocatedMemoryMb} MB
            Free Heap: ${freeMemoryMb} MB
            ================================================================
            
        """.trimIndent()
    }

    fun captureLogcat(maxLines: Int = 2000): List<String> {
        val safeMax = maxLines.coerceAtLeast(1)
        val buffer = ArrayDeque<String>(minOf(safeMax + 1, 4096))
        var process: java.lang.Process? = null
        try {
            process = Runtime.getRuntime().exec(arrayOf("logcat", "-d", "-v", "threadtime"))
            runCatching { process.outputStream.close() }
            runCatching { process.errorStream.close() }
            BufferedReader(InputStreamReader(process.inputStream)).use { reader ->
                while (true) {
                    val line = reader.readLine() ?: break
                    buffer.addLast(line)
                    if (buffer.size > safeMax) {
                        buffer.removeFirst()
                    }
                }
            }
            process.waitFor()
        } catch (e: Exception) {
            buffer.addLast("[LOGCAT READ ERROR]: ${e.localizedMessage}")
        } finally {
            runCatching { process?.destroy() }
        }

        return buffer.toList()
    }

    fun clearLogcat(): Boolean {
        return try {
            val process = Runtime.getRuntime().exec(arrayOf("logcat", "-c"))
            process.waitFor() == 0
        } catch (_: Exception) {
            false
        }
    }

    fun parseLine(rawLine: String): ParsedLogLine {
        if (rawLine.isBlank()) return ParsedLogLine(rawLine)

        // Format threadtime: "MM-DD HH:MM:SS.ms  PID  TID Level Tag: message"
        // E.g.: "02-23 15:30:45.123 12345 12345 D MathCanvas: Rendering frame..."
        // Or standard: "D/MathCanvas(12345): Rendering frame..."
        if (rawLine.length > 30 && rawLine[0].isDigit()) {
            val parts = rawLine.split(Regex("\\s+"), limit = 6)
            if (parts.size >= 6) {
                val levelStr = parts[4]
                val level = if (levelStr.isNotEmpty()) levelStr[0] else 'I'
                val tagAndMsg = parts[5]
                val colonIdx = tagAndMsg.indexOf(':')
                return if (colonIdx > 0) {
                    ParsedLogLine(
                        raw = rawLine,
                        level = level,
                        tag = tagAndMsg.substring(0, colonIdx).trim(),
                        message = tagAndMsg.substring(colonIdx + 1).trim()
                    )
                } else {
                    ParsedLogLine(raw = rawLine, level = level, message = tagAndMsg)
                }
            }
        } else if (rawLine.length > 2 && rawLine[1] == '/') {
            val level = rawLine[0]
            val rest = rawLine.substring(2)
            val colonIdx = rest.indexOf(':')
            return if (colonIdx > 0) {
                ParsedLogLine(
                    raw = rawLine,
                    level = level,
                    tag = rest.substring(0, colonIdx).trim(),
                    message = rest.substring(colonIdx + 1).trim()
                )
            } else {
                ParsedLogLine(raw = rawLine, level = level, message = rest)
            }
        }

        // Infer error/warning from text if line doesn't match standard logcat header
        val inferredLevel = when {
            rawLine.contains(" E ", ignoreCase = false) || rawLine.contains("Exception") || rawLine.contains("Error") -> 'E'
            rawLine.contains(" W ", ignoreCase = false) || rawLine.contains("Warning") || rawLine.contains("Warn") -> 'W'
            rawLine.contains(" D ", ignoreCase = false) -> 'D'
            else -> 'I'
        }
        return ParsedLogLine(raw = rawLine, level = inferredLevel, message = rawLine)
    }

    fun generateLogReport(context: Context, maxLines: Int = 2000): String {
        val sysInfo = collectSystemInfo(context)
        val logLines = captureLogcat(maxLines)
        val sb = StringBuilder()
        sb.append(sysInfo)
        sb.append("\n[LOGCAT MESSAGES - Captured ${logLines.size} lines]\n")
        sb.append("----------------------------------------------------------------\n")
        logLines.forEach { line ->
            sb.append(line).append("\n")
        }
        sb.append("----------------------------------------------------------------\n")
        sb.append("END OF DIAGNOSTIC LOG REPORT\n")
        return sb.toString()
    }

    fun saveLogReportToFile(context: Context, reportText: String): File {
        val logsDir = File(context.cacheDir, "logs")
        if (!logsDir.exists()) {
            logsDir.mkdirs()
        }
        // Delete old log files (>24 hrs)
        val now = System.currentTimeMillis()
        logsDir.listFiles()?.forEach { file ->
            if (now - file.lastModified() > 24 * 60 * 60 * 1000) {
                file.delete()
            }
        }

        val timestamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
        val logFile = File(logsDir, "math_animation_logcat_$timestamp.txt")
        logFile.writeText(reportText)
        return logFile
    }

    fun shareLogcat(context: Context, maxLines: Int = 2000) {
        try {
            val reportText = generateLogReport(context, maxLines)
            val logFile = saveLogReportToFile(context, reportText)
            val authority = "${context.packageName}.fileprovider"

            val contentUri: Uri = try {
                FileProvider.getUriForFile(context, authority, logFile)
            } catch (e: Exception) {
                shareAsText(context, reportText)
                return
            }

            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_SUBJECT, "Math Animation Studio Logcat & Diagnostics")
                putExtra(
                    Intent.EXTRA_TEXT,
                    "Attached is the diagnostic logcat file from Math Animation Studio to help analyze performance and optimize the app."
                )
                putExtra(Intent.EXTRA_STREAM, contentUri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }

            val chooserIntent = Intent.createChooser(shareIntent, "Share Logcat File via")
            chooserIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(chooserIntent)
        } catch (e: Exception) {
            Toast.makeText(
                context,
                "Failed to share logcat: ${e.localizedMessage}",
                Toast.LENGTH_LONG
            ).show()
        }
    }

    private fun shareAsText(context: Context, reportText: String) {
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "Math Animation Studio Logcat & Diagnostics")
            putExtra(Intent.EXTRA_TEXT, reportText.take(100000))
        }
        val chooser = Intent.createChooser(shareIntent, "Share Logcat Text via")
        chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(chooser)
    }

    fun copyLogcatToClipboard(context: Context, maxLines: Int = 2000) {
        val reportText = generateLogReport(context, maxLines)
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        val clip = ClipData.newPlainText("Math Animation Logcat", reportText)
        clipboard?.setPrimaryClip(clip)
        Toast.makeText(context, "Logcat & system diagnostics copied to clipboard", Toast.LENGTH_SHORT).show()
    }
}
