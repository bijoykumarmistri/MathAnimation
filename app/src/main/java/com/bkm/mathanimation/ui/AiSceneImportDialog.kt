package com.bkm.mathanimation.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.bkm.mathanimation.data.AiParseResult
import com.bkm.mathanimation.data.AiScenePromptGenerator
import com.bkm.mathanimation.data.AiSceneScriptParser
import com.bkm.mathanimation.model.MathProject
import com.bkm.mathanimation.ui.components.StudioCard
import com.bkm.mathanimation.ui.components.StudioHairlineDivider
import com.bkm.mathanimation.ui.components.StudioIconButton
import com.bkm.mathanimation.ui.components.StudioSegmentedToggle
import com.bkm.mathanimation.ui.theme.StudioTheme
import com.bkm.mathanimation.ui.theme.studioSurface
import com.bkm.mathanimation.ui.theme.studioSurfaceHigh
import com.bkm.mathanimation.ui.theme.studioSurfaceLow
import kotlinx.coroutines.delay

@Composable
fun AiSceneImportDialog(
    onDismiss: () -> Unit,
    onAddAtPlayhead: (MathProject) -> Unit,
    onReplaceScene: (MathProject) -> Unit
) {
    @Suppress("DEPRECATION")
    val clipboard = LocalClipboardManager.current
    var activeStep by remember { mutableIntStateOf(0) }
    var userIdea by remember { mutableStateOf("") }
    var copiedRecently by remember { mutableStateOf(false) }
    var pastedCode by remember { mutableStateOf("") }

    LaunchedEffect(copiedRecently) {
        if (copiedRecently) {
            delay(2400)
            copiedRecently = false
        }
    }

    val parseResult: AiParseResult? = remember(pastedCode) {
        if (pastedCode.isBlank()) null else AiSceneScriptParser.parse(pastedCode)
    }

    val cs = MaterialTheme.colorScheme
    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedTextColor = cs.onSurface,
        unfocusedTextColor = cs.onSurface,
        focusedBorderColor = cs.primary,
        unfocusedBorderColor = cs.outlineVariant,
        focusedContainerColor = cs.studioSurfaceLow,
        unfocusedContainerColor = cs.studioSurfaceLow,
        cursorColor = cs.primary
    )

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            dismissOnBackPress = true,
            dismissOnClickOutside = true
        )
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .fillMaxHeight(0.84f),
            shape = RoundedCornerShape(24.dp),
            color = cs.studioSurface,
            border = BorderStroke(0.5.dp, cs.outlineVariant),
            tonalElevation = 6.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp)
            ) {
                // Header Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            shape = CircleShape,
                            color = cs.primaryContainer,
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                tint = cs.onPrimaryContainer,
                                modifier = Modifier
                                    .padding(7.dp)
                                    .size(18.dp)
                            )
                        }
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = "AI Scene Builder",
                            color = cs.onSurface,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    StudioIconButton(
                        icon = Icons.Rounded.Close,
                        contentDescription = "Close",
                        onClick = onDismiss,
                        size = 34.dp,
                        iconSize = 18.dp
                    )
                }

                Spacer(Modifier.height(10.dp))

                StudioSegmentedToggle(
                    options = remember {
                        listOf(
                            0 to "1. Get Prompt",
                            1 to "2. Paste Code"
                        )
                    },
                    selected = activeStep,
                    onSelect = { activeStep = it },
                    height = 36.dp,
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(Modifier.height(10.dp))
                StudioHairlineDivider()
                Spacer(Modifier.height(12.dp))

                if (activeStep == 0) {
                    // STEP 1: Get Prompt for External AI
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        StudioCard(
                            modifier = Modifier.fillMaxWidth(),
                            containerColor = cs.studioSurfaceLow,
                            contentPadding = PaddingValues(14.dp)
                        ) {
                            Text(
                                text = "Describe your animation (optional) & copy the prompt into Gemini, ChatGPT, or Claude.",
                                style = MaterialTheme.typography.bodySmall,
                                color = cs.onSurfaceVariant
                            )
                            OutlinedTextField(
                                value = userIdea,
                                onValueChange = { userIdea = it },
                                placeholder = {
                                    Text(
                                        "e.g. Show a 3D spinning diamond with a morphing Euler equation...",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = cs.onSurfaceVariant.copy(alpha = 0.65f)
                                    )
                                },
                                minLines = 4,
                                maxLines = 6,
                                colors = fieldColors,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth()
                            )
                            Button(
                                onClick = {
                                    val prompt = AiScenePromptGenerator.buildPrompt(userIdea)
                                    clipboard.setText(AnnotatedString(prompt))
                                    copiedRecently = true
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(46.dp),
                                shape = CircleShape,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (copiedRecently) StudioTheme.AccentGreen else cs.primary,
                                    contentColor = if (copiedRecently) Color(0xFF06210B) else cs.onPrimary
                                )
                            ) {
                                Icon(
                                    imageVector = if (copiedRecently) Icons.Rounded.Check else Icons.Rounded.ContentCopy,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = if (copiedRecently) "✓ Copied! Paste in any AI" else "Copy Prompt for AI",
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }

                        StudioCard(
                            modifier = Modifier.fillMaxWidth(),
                            containerColor = cs.studioSurfaceHigh.copy(alpha = 0.65f),
                            contentPadding = PaddingValues(14.dp)
                        ) {
                            Text(
                                text = "How it works",
                                style = MaterialTheme.typography.labelLarge,
                                color = cs.onSurface,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "1. Copy the prompt above and paste it into any AI chat.\n2. Copy the JSON scene code the AI generates.\n3. Switch to \"2. Paste Code\" to preview and import.",
                                style = MaterialTheme.typography.bodySmall,
                                color = cs.onSurfaceVariant,
                                lineHeight = 18.sp
                            )
                            FilledTonalButton(
                                onClick = { activeStep = 1 },
                                shape = CircleShape,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Go to Step 2: Paste Code", fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                } else {
                    // STEP 2: Paste AI Scene Code
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Paste AI Scene Code",
                                color = cs.onSurface,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                FilledTonalButton(
                                    onClick = {
                                        clipboard.getText()?.text?.let { pastedCode = it }
                                    },
                                    shape = CircleShape,
                                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 4.dp),
                                    colors = ButtonDefaults.filledTonalButtonColors(
                                        containerColor = cs.primaryContainer,
                                        contentColor = cs.onPrimaryContainer
                                    )
                                ) {
                                    Icon(Icons.Rounded.ContentPaste, null, Modifier.size(16.dp))
                                    Spacer(Modifier.width(5.dp))
                                    Text("Paste", fontWeight = FontWeight.SemiBold)
                                }
                                TextButton(
                                    onClick = { pastedCode = "" },
                                    enabled = pastedCode.isNotEmpty(),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                                ) {
                                    Text(
                                        text = "Clear",
                                        color = if (pastedCode.isNotEmpty()) cs.onSurfaceVariant else cs.onSurfaceVariant.copy(alpha = 0.4f)
                                    )
                                }
                            }
                        }

                        OutlinedTextField(
                            value = pastedCode,
                            onValueChange = { pastedCode = it },
                            placeholder = {
                                Text(
                                    "Paste JSON scene code here...",
                                    color = cs.onSurfaceVariant.copy(alpha = 0.65f)
                                )
                            },
                            textStyle = TextStyle(
                                fontFamily = FontFamily.Monospace,
                                fontSize = 12.sp,
                                color = cs.onSurface
                            ),
                            colors = fieldColors,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                        )

                        // Live Validation Banner
                        when (val res = parseResult) {
                            is AiParseResult.Success -> {
                                val modeTag = if (res.project.is3DMode) " (3D)" else ""
                                val warnTag = if (res.warnings.isNotEmpty()) " • ${res.warnings.size} skipped" else ""
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = Color(0xFF1B5E20).copy(alpha = 0.35f),
                                    border = BorderStroke(0.5.dp, StudioTheme.AccentGreen.copy(alpha = 0.5f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = "✓ Ready: ${res.clipCount} clips • ${res.sliderCount} sliders • ${res.cameraKeyCount} camera moves$modeTag$warnTag",
                                        color = StudioTheme.AccentGreen,
                                        style = MaterialTheme.typography.labelMedium,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                    )
                                }
                            }

                            is AiParseResult.Error -> {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = cs.errorContainer.copy(alpha = 0.55f),
                                    border = BorderStroke(0.5.dp, cs.error.copy(alpha = 0.6f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = "⚠ ${res.friendlyMessage}",
                                        color = cs.onErrorContainer,
                                        style = MaterialTheme.typography.labelMedium,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                    )
                                }
                            }

                            null -> Unit
                        }

                        // Bottom Action Row
                        val validProject = (parseResult as? AiParseResult.Success)?.project
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = { validProject?.let(onAddAtPlayhead) },
                                enabled = validProject != null,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(44.dp),
                                shape = CircleShape,
                                border = BorderStroke(
                                    0.75.dp,
                                    if (validProject != null) cs.primary.copy(alpha = 0.7f) else cs.outlineVariant
                                ),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    contentColor = cs.primary,
                                    disabledContentColor = cs.onSurfaceVariant.copy(alpha = 0.4f)
                                )
                            ) {
                                Text("Add at Playhead", fontWeight = FontWeight.Medium, maxLines = 1)
                            }
                            Button(
                                onClick = { validProject?.let(onReplaceScene) },
                                enabled = validProject != null,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(44.dp),
                                shape = CircleShape,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = cs.primary,
                                    contentColor = cs.onPrimary,
                                    disabledContainerColor = cs.studioSurfaceHigh,
                                    disabledContentColor = cs.onSurfaceVariant.copy(alpha = 0.4f)
                                )
                            ) {
                                Text("Replace Scene", fontWeight = FontWeight.Bold, maxLines = 1)
                            }
                        }
                    }
                }
            }
        }
    }
}
