package com.bkm.mathanimation.ui

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.PlayCircleOutline
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.bkm.mathanimation.engine.ParameterEngine
import com.bkm.mathanimation.export.ExportFps
import com.bkm.mathanimation.export.ExportResolution
import com.bkm.mathanimation.model.MathProject
import com.bkm.mathanimation.ui.components.StudioCard
import com.bkm.mathanimation.ui.components.StudioHairlineDivider
import com.bkm.mathanimation.ui.components.StudioSegmentedToggle
import com.bkm.mathanimation.ui.theme.MathAnimationTheme
import com.bkm.mathanimation.ui.theme.StudioTheme
import com.bkm.mathanimation.ui.theme.studioSurface
import com.bkm.mathanimation.ui.theme.studioSurfaceHigh
import com.bkm.mathanimation.ui.theme.studioSurfaceLow
import java.util.Locale
import kotlin.math.roundToInt

sealed interface ExportUiState {
    data object Idle : ExportUiState
    data class Exporting(val progress: Float) : ExportUiState
    data class Success(val uri: Uri) : ExportUiState
    data class Error(val message: String) : ExportUiState
}

@Composable
fun ExportMp4Dialog(
    project: MathProject,
    exportState: ExportUiState,
    defaultResolution: ExportResolution = ExportResolution.FHD_1080P,
    defaultFps: ExportFps = ExportFps.FPS_30,
    onStartExport: (ExportResolution, ExportFps, Boolean) -> Unit,
    onCancelExport: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var selectedRes by remember(defaultResolution) { mutableStateOf(defaultResolution) }
    var selectedFps by remember(defaultFps) { mutableStateOf(defaultFps) }
    var selected3D by remember(project.is3DMode) { mutableStateOf(project.is3DMode) }

    Dialog(
        onDismissRequest = {
            if (exportState !is ExportUiState.Exporting) onDismiss()
        },
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            dismissOnBackPress = exportState !is ExportUiState.Exporting,
            dismissOnClickOutside = exportState !is ExportUiState.Exporting
        )
    ) {
        ExportMp4DialogCard(
            project = project,
            exportState = exportState,
            selectedRes = selectedRes,
            selectedFps = selectedFps,
            selected3D = selected3D,
            onSelectRes = { selectedRes = it },
            onSelectFps = { selectedFps = it },
            onSelect3D = { selected3D = it },
            onStartExport = { onStartExport(selectedRes, selectedFps, selected3D) },
            onCancelExport = onCancelExport,
            onDismiss = onDismiss,
            onShare = { uri -> shareVideo(context, uri) },
            onOpenGallery = { uri -> openInGallery(context, uri) },
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .widthIn(max = 420.dp)
                .padding(vertical = 8.dp)
        )
    }
}

@Composable
private fun ExportMp4DialogCard(
    project: MathProject,
    exportState: ExportUiState,
    selectedRes: ExportResolution,
    selectedFps: ExportFps,
    selected3D: Boolean,
    onSelectRes: (ExportResolution) -> Unit,
    onSelectFps: (ExportFps) -> Unit,
    onSelect3D: (Boolean) -> Unit,
    onStartExport: () -> Unit,
    onCancelExport: () -> Unit,
    onDismiss: () -> Unit,
    onShare: (Uri) -> Unit,
    onOpenGallery: (Uri) -> Unit,
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = cs.studioSurface,
        border = BorderStroke(0.5.dp, cs.outlineVariant),
        modifier = modifier
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Header
            Surface(
                color = cs.studioSurfaceLow,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = when (exportState) {
                            is ExportUiState.Exporting -> "Rendering Video..."
                            is ExportUiState.Success -> "Video Saved"
                            is ExportUiState.Error -> "Export Failed"
                            ExportUiState.Idle -> "Export Video (MP4)"
                        },
                        color = cs.onSurface,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold
                    )
                    if (exportState is ExportUiState.Idle) {
                        Text(
                            text = "${project.title} • ${String.format(Locale.US, "%.1fs", project.durationSec)}",
                            color = cs.onSurfaceVariant,
                            fontSize = 12.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            StudioHairlineDivider()

            Column(
                modifier = Modifier
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                when (exportState) {
                    ExportUiState.Idle -> {
                        StudioCard(
                            modifier = Modifier.fillMaxWidth(),
                            containerColor = cs.studioSurfaceLow,
                            contentPadding = PaddingValues(14.dp)
                        ) {
                            Text(
                                text = "Video Quality",
                                color = cs.onSurface,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            StudioSegmentedToggle(
                                options = ExportResolution.entries.map { res ->
                                    res to "${res.label} (${res.width}×${res.height})"
                                },
                                selected = selectedRes,
                                onSelect = onSelectRes,
                                height = 36.dp,
                                containerColor = cs.studioSurfaceHigh,
                                modifier = Modifier.fillMaxWidth()
                            )

                            Spacer(Modifier.height(4.dp))

                            Text(
                                text = "Smoothness (FPS)",
                                color = cs.onSurface,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            StudioSegmentedToggle(
                                options = ExportFps.entries.map { it to it.label },
                                selected = selectedFps,
                                onSelect = onSelectFps,
                                height = 34.dp,
                                containerColor = cs.studioSurfaceHigh,
                                modifier = Modifier.fillMaxWidth()
                            )

                            Spacer(Modifier.height(4.dp))

                            Text(
                                text = "Camera View",
                                color = cs.onSurface,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            StudioSegmentedToggle(
                                options = listOf(
                                    false to "2D Flat",
                                    true to "3D View"
                                ),
                                selected = selected3D,
                                onSelect = onSelect3D,
                                height = 34.dp,
                                containerColor = cs.studioSurfaceHigh,
                                modifier = Modifier.fillMaxWidth()
                            )

                            Text(
                                text = if (selected3D) {
                                    "Exports using your 3D perspective camera & orbit keyframes"
                                } else {
                                    "Exports as a flat 2D orthographic scene"
                                },
                                color = cs.onSurfaceVariant,
                                fontSize = 11.sp
                            )
                        }
                    }

                    is ExportUiState.Exporting -> {
                        StudioCard(
                            modifier = Modifier.fillMaxWidth(),
                            containerColor = cs.studioSurfaceLow
                        ) {
                            LinearProgressIndicator(
                                progress = { exportState.progress },
                                color = cs.primary,
                                trackColor = cs.studioSurfaceHigh,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(8.dp)
                            )
                            Text(
                                text = "${(exportState.progress * 100).roundToInt()}%  •  ${selectedRes.label} ${selectedFps.label}",
                                color = cs.onSurface,
                                fontFamily = FontFamily.Monospace,
                                fontSize = 12.sp
                            )
                        }
                    }

                    is ExportUiState.Success -> {
                        StudioCard(
                            modifier = Modifier.fillMaxWidth(),
                            containerColor = cs.studioSurfaceLow
                        ) {
                            Text(
                                text = "Saved to Movies/MathMotion/",
                                color = StudioTheme.AccentGreen,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 13.sp
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(
                                    onClick = { onShare(exportState.uri) },
                                    border = BorderStroke(0.5.dp, cs.outlineVariant),
                                    shape = CircleShape,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Rounded.Share, null, tint = cs.onSurface, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Share", color = cs.onSurface, fontSize = 12.sp)
                                }
                                Button(
                                    onClick = { onOpenGallery(exportState.uri) },
                                    shape = CircleShape,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = cs.primary,
                                        contentColor = cs.onPrimary
                                    ),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Rounded.PlayCircleOutline, null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Gallery", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                }
                            }
                        }
                    }

                    is ExportUiState.Error -> {
                        StudioCard(
                            modifier = Modifier.fillMaxWidth(),
                            containerColor = cs.studioSurfaceLow
                        ) {
                            Text(exportState.message, color = cs.error, fontSize = 13.sp)
                        }
                    }
                }
            }

            StudioHairlineDivider()

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                when (exportState) {
                    ExportUiState.Idle -> {
                        TextButton(onClick = onDismiss) {
                            Text("Close", color = cs.onSurfaceVariant)
                        }
                        Spacer(Modifier.width(8.dp))
                        Button(
                            onClick = onStartExport,
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = cs.primary,
                                contentColor = cs.onPrimary
                            )
                        ) {
                            Text("Start Export", fontWeight = FontWeight.Bold)
                        }
                    }
                    is ExportUiState.Exporting -> {
                        TextButton(onClick = onCancelExport) {
                            Text("Cancel", color = cs.error, fontWeight = FontWeight.Bold)
                        }
                    }
                    else -> {
                        Button(
                            onClick = onDismiss,
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = cs.primary,
                                contentColor = cs.onPrimary
                            )
                        ) {
                            Text("Done", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AddParameterDialog(
    existingNames: Set<String>,
    onCreate: (name: String, defaultValue: Float, min: Float, max: Float) -> Unit,
    onDismiss: () -> Unit
) {
    var name by remember { mutableStateOf("a") }
    var defaultText by remember { mutableStateOf("1.0") }
    var minText by remember { mutableStateOf("-5.0") }
    var maxText by remember { mutableStateOf("5.0") }

    val cleanName = name.trim()
    val nameValid = ParameterEngine.isValidParameterName(cleanName) && (cleanName !in existingNames)
    val minVal = minText.toFloatOrNull() ?: -5f
    val maxVal = maxText.toFloatOrNull() ?: 5f
    val defVal = defaultText.toFloatOrNull() ?: 1f
    val boundsValid = maxVal > minVal

    val cs = MaterialTheme.colorScheme
    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = cs.primary,
        unfocusedBorderColor = cs.outlineVariant,
        focusedContainerColor = cs.studioSurfaceLow,
        unfocusedContainerColor = cs.studioSurfaceLow,
        focusedTextColor = cs.onSurface,
        unfocusedTextColor = cs.onSurface,
        focusedLabelColor = cs.primary,
        unfocusedLabelColor = cs.onSurfaceVariant,
        cursorColor = cs.primary
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(24.dp),
        containerColor = cs.studioSurface,
        titleContentColor = cs.onSurface,
        textContentColor = cs.onSurfaceVariant,
        title = { Text("New Slider (a, k, θ)", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Symbol Name (e.g. a, k — not x or t)") },
                    singleLine = true,
                    isError = !nameValid,
                    shape = RoundedCornerShape(12.dp),
                    colors = fieldColors
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = defaultText,
                        onValueChange = { defaultText = it },
                        label = { Text("Start") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f),
                        colors = fieldColors
                    )
                    OutlinedTextField(
                        value = minText,
                        onValueChange = { minText = it },
                        label = { Text("Min") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f),
                        colors = fieldColors
                    )
                    OutlinedTextField(
                        value = maxText,
                        onValueChange = { maxText = it },
                        label = { Text("Max") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f),
                        colors = fieldColors
                    )
                }
            }
        },
        confirmButton = {
            Button(
                enabled = nameValid && boundsValid,
                onClick = {
                    onCreate(cleanName, defVal, minVal, maxVal)
                    onDismiss()
                },
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = cs.primary,
                    contentColor = cs.onPrimary
                )
            ) {
                Text("Add Slider", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = cs.onSurfaceVariant)
            }
        }
    )
}

private fun shareVideo(context: Context, uri: Uri) {
    runCatching {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "video/mp4"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "Share Math Animation"))
    }.onFailure {
        Toast.makeText(context, "No app available to share video", Toast.LENGTH_SHORT).show()
    }
}

private fun openInGallery(context: Context, uri: Uri) {
    runCatching {
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "video/mp4")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(intent)
    }.onFailure {
        Toast.makeText(context, "No video player found to open MP4", Toast.LENGTH_SHORT).show()
    }
}

@Preview(widthDp = 400, heightDp = 520)
@Composable
private fun ExportMp4DialogPreview() {
    MathAnimationTheme {
        ExportMp4DialogCard(
            project = MathProject(id = "preview", title = "3D Ripple Wave", durationSec = 8f, is3DMode = true),
            exportState = ExportUiState.Idle,
            selectedRes = ExportResolution.FHD_1080P,
            selectedFps = ExportFps.FPS_30,
            selected3D = true,
            onSelectRes = {},
            onSelectFps = {},
            onSelect3D = {},
            onStartExport = {},
            onCancelExport = {},
            onDismiss = {},
            onShare = {},
            onOpenGallery = {},
            modifier = Modifier.fillMaxWidth()
        )
    }
}
