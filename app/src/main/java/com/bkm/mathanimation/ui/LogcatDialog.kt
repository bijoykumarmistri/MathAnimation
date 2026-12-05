package com.bkm.mathanimation.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.bkm.mathanimation.data.LogLevelFilter
import com.bkm.mathanimation.data.LogcatHelper
import com.bkm.mathanimation.data.ParsedLogLine
import com.bkm.mathanimation.ui.components.StudioHairlineDivider
import com.bkm.mathanimation.ui.components.StudioIconButton
import com.bkm.mathanimation.ui.components.StudioSegmentedToggle
import com.bkm.mathanimation.ui.theme.StudioTheme
import com.bkm.mathanimation.ui.theme.studioSurface
import com.bkm.mathanimation.ui.theme.studioSurfaceHigh
import com.bkm.mathanimation.ui.theme.studioSurfaceLow
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun LogcatDialog(
    onDismiss: () -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            dismissOnBackPress = true,
            dismissOnClickOutside = true
        )
    ) {
        LogcatDialogContent(onDismiss = onDismiss)
    }
}

@Composable
fun LogcatDialogContent(
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val cs = MaterialTheme.colorScheme

    var rawLines by remember { mutableStateOf<List<String>>(emptyList()) }
    var parsedLines by remember { mutableStateOf<List<ParsedLogLine>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }
    var searchQuery by remember { mutableStateOf("") }
    var selectedLevelFilter by remember { mutableStateOf(LogLevelFilter.ALL) }
    var statusMessage by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(statusMessage) {
        if (statusMessage != null) {
            delay(2000L)
            statusMessage = null
        }
    }

    fun refreshLogs() {
        isLoading = true
        coroutineScope.launch(Dispatchers.IO) {
            val logs = LogcatHelper.captureLogcat(maxLines = 2500)
            val parsed = logs.map { LogcatHelper.parseLine(it) }
            withContext(Dispatchers.Main) {
                rawLines = logs
                parsedLines = parsed
                isLoading = false
            }
        }
    }

    LaunchedEffect(Unit) {
        refreshLogs()
    }

    val filteredLines = remember(parsedLines, selectedLevelFilter, searchQuery) {
        parsedLines.filter { entry ->
            val matchesLevel = when (selectedLevelFilter) {
                LogLevelFilter.ALL -> true
                LogLevelFilter.ERROR -> entry.level == 'E' || entry.level == 'F'
                LogLevelFilter.WARN -> entry.level == 'W' || entry.level == 'E' || entry.level == 'F'
                LogLevelFilter.INFO -> entry.level == 'I' || entry.level == 'W' || entry.level == 'E' || entry.level == 'F'
                LogLevelFilter.DEBUG -> entry.level == 'D' || entry.level == 'I' || entry.level == 'W' || entry.level == 'E'
                LogLevelFilter.VERBOSE -> true
            }
            val matchesQuery = if (searchQuery.isBlank()) {
                true
            } else {
                entry.raw.contains(searchQuery, ignoreCase = true)
            }
            matchesLevel && matchesQuery
        }
    }

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = cs.studioSurface,
        border = BorderStroke(0.5.dp, cs.outlineVariant),
        modifier = Modifier
            .fillMaxWidth(0.94f)
            .fillMaxHeight(0.88f)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Header Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(cs.studioSurfaceLow)
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = cs.primaryContainer,
                        modifier = Modifier.size(32.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.BugReport,
                                contentDescription = null,
                                tint = cs.onPrimaryContainer,
                                modifier = Modifier.size(17.dp)
                            )
                        }
                    }
                    Column {
                        Text(
                            text = "Logcat & Diagnostics",
                            color = cs.onSurface,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = if (isLoading) "Capturing device logs..." else "${filteredLines.size} / ${rawLines.size} entries",
                            color = cs.onSurfaceVariant,
                            fontSize = 11.sp
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    StudioIconButton(
                        icon = Icons.Rounded.Refresh,
                        contentDescription = "Refresh Logs",
                        onClick = { refreshLogs() },
                        size = 34.dp,
                        iconSize = 18.dp
                    )
                    StudioIconButton(
                        icon = Icons.Rounded.Close,
                        contentDescription = "Close Logcat",
                        onClick = onDismiss,
                        size = 34.dp,
                        iconSize = 18.dp
                    )
                }
            }

            StudioHairlineDivider()

            // Portrait-friendly stacked Search + Level Filter Controls
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(cs.studioSurfaceLow)
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = cs.studioSurfaceHigh,
                    border = BorderStroke(0.5.dp, cs.outlineVariant),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(38.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = null,
                            tint = cs.onSurfaceVariant,
                            modifier = Modifier.size(16.dp)
                        )
                        BasicTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            singleLine = true,
                            cursorBrush = SolidColor(cs.primary),
                            textStyle = TextStyle(
                                color = cs.onSurface,
                                fontSize = 12.sp,
                                fontFamily = FontFamily.Monospace
                            ),
                            modifier = Modifier.weight(1f),
                            decorationBox = { innerTextField ->
                                Box(contentAlignment = Alignment.CenterStart) {
                                    if (searchQuery.isEmpty()) {
                                        Text(
                                            text = "Search logs (Error, Canvas, Exception)...",
                                            color = cs.onSurfaceVariant.copy(alpha = 0.65f),
                                            fontSize = 12.sp
                                        )
                                    }
                                    innerTextField()
                                }
                            }
                        )
                        if (searchQuery.isNotEmpty()) {
                            StudioIconButton(
                                icon = Icons.Rounded.Clear,
                                contentDescription = "Clear Search",
                                onClick = { searchQuery = "" },
                                size = 24.dp,
                                iconSize = 14.dp
                            )
                        }
                    }
                }

                StudioSegmentedToggle(
                    options = LogLevelFilter.entries.map { it to it.label },
                    selected = selectedLevelFilter,
                    onSelect = { selectedLevelFilter = it },
                    height = 32.dp,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            StudioHairlineDivider()

            // Log Console Output View (deep dark background for crisp monospace legibility)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .background(Color(0xFF0A0C10))
            ) {
                if (isLoading) {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.BugReport,
                            contentDescription = null,
                            tint = cs.primary,
                            modifier = Modifier.size(36.dp)
                        )
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = "Reading Logcat Buffer...",
                            color = Color.White,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                } else if (filteredLines.isEmpty()) {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Info,
                            contentDescription = null,
                            tint = cs.onSurfaceVariant,
                            modifier = Modifier.size(32.dp)
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = "No matching log entries found.",
                            color = cs.onSurfaceVariant,
                            fontSize = 13.sp
                        )
                    }
                } else {
                    val listState = rememberLazyListState()
                    val horizontalScrollState = rememberScrollState()

                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .horizontalScroll(horizontalScrollState)
                    ) {
                        LazyColumn(
                            state = listState,
                            contentPadding = PaddingValues(10.dp),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            itemsIndexed(filteredLines) { _, entry ->
                                val (lineColor, bgAlpha) = getLogColors(entry.level)
                                Surface(
                                    color = if (bgAlpha > 0f) lineColor.copy(alpha = bgAlpha) else Color.Transparent,
                                    shape = RoundedCornerShape(4.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 1.dp)
                                ) {
                                    Text(
                                        text = entry.raw,
                                        color = lineColor,
                                        fontFamily = FontFamily.Monospace,
                                        fontSize = 11.sp,
                                        lineHeight = 15.sp,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                this@Column.AnimatedVisibility(
                    visible = statusMessage != null,
                    enter = fadeIn(),
                    exit = fadeOut(),
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 10.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = cs.studioSurfaceHigh,
                        border = BorderStroke(0.5.dp, cs.primary.copy(alpha = 0.6f))
                    ) {
                        Text(
                            text = statusMessage.orEmpty(),
                            color = cs.primary,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                        )
                    }
                }
            }

            StudioHairlineDivider()

            // Portrait Footer Action Bar
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(cs.studioSurfaceLow)
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "Includes device specs & recent app events",
                    color = cs.onSurfaceVariant,
                    fontSize = 11.sp
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = {
                            coroutineScope.launch(Dispatchers.IO) {
                                val cleared = LogcatHelper.clearLogcat()
                                withContext(Dispatchers.Main) {
                                    if (cleared) {
                                        refreshLogs()
                                        statusMessage = "Logcat buffer cleared"
                                    } else {
                                        statusMessage = "Failed to clear logcat"
                                    }
                                }
                            }
                        },
                        border = BorderStroke(0.5.dp, StudioTheme.AccentRed.copy(alpha = 0.5f)),
                        shape = CircleShape,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(38.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteSweep,
                            contentDescription = null,
                            tint = StudioTheme.AccentRed,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = "Clear",
                            color = StudioTheme.AccentRed,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    OutlinedButton(
                        onClick = {
                            LogcatHelper.copyLogcatToClipboard(context, maxLines = 2500)
                            statusMessage = "Copied logs to clipboard"
                        },
                        border = BorderStroke(0.5.dp, cs.outlineVariant),
                        shape = CircleShape,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(38.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ContentCopy,
                            contentDescription = null,
                            tint = cs.onSurface,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = "Copy",
                            color = cs.onSurface,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    Button(
                        onClick = {
                            LogcatHelper.shareLogcat(context, maxLines = 2500)
                        },
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = cs.primary,
                            contentColor = cs.onPrimary
                        ),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        modifier = Modifier
                            .weight(1.2f)
                            .height(38.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Share,
                            contentDescription = null,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = "Share",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

private fun getLogColors(level: Char): Pair<Color, Float> {
    return when (level) {
        'E', 'F' -> Color(0xFFFF5252) to 0.12f
        'W' -> Color(0xFFFFB74D) to 0.08f
        'D' -> Color(0xFF64B5F6) to 0.04f
        'V' -> Color(0xFF90A4AE) to 0.0f
        else -> Color(0xFFE0E0E0) to 0.0f
    }
}
