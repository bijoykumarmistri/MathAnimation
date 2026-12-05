package com.bkm.mathanimation.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.bkm.mathanimation.data.SavedProjectMeta
import com.bkm.mathanimation.data.SceneTemplate
import com.bkm.mathanimation.data.SceneTemplates
import com.bkm.mathanimation.data.TemplateCategory
import com.bkm.mathanimation.ui.components.StudioHairlineDivider
import com.bkm.mathanimation.ui.components.StudioIconButton
import com.bkm.mathanimation.ui.components.StudioSegmentedToggle
import com.bkm.mathanimation.ui.theme.StudioTheme
import com.bkm.mathanimation.ui.theme.studioSurface
import com.bkm.mathanimation.ui.theme.studioSurfaceHigh
import com.bkm.mathanimation.ui.theme.studioSurfaceLow
import java.util.Locale
import kotlin.math.roundToInt

private enum class StudioHubTab(val label: String) {
    TEMPLATES("Templates"),
    MY_PROJECTS("My Projects")
}

@Composable
fun ProjectsAndTemplatesDialog(
    currentTitle: String,
    currentHasAudio: Boolean,
    savedProjects: List<SavedProjectMeta>,
    onLoadTemplate: (SceneTemplate) -> Unit,
    onCreateBlankProject: (String) -> Unit,
    onRenameCurrentProject: (String) -> Unit = {},
    onSaveCurrentProject: () -> Unit,
    onOpenProject: (String) -> Unit,
    onExportProjectJson: (projectId: String, suggestedTitle: String) -> Unit,
    onImportJsonClick: () -> Unit,
    onDeleteProject: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var activeTab by remember { mutableStateOf(StudioHubTab.TEMPLATES) }
    var selectedCategory by remember { mutableStateOf<TemplateCategory?>(null) }
    var pendingDeleteMeta by remember { mutableStateOf<SavedProjectMeta?>(null) }
    var showCreateBlankDialog by remember { mutableStateOf(false) }
    var showRenameDialog by remember { mutableStateOf(false) }

    val filteredTemplates = remember(selectedCategory) {
        if (selectedCategory == null) SceneTemplates.all
        else SceneTemplates.all.filter { it.category == selectedCategory }
    }

    val cs = MaterialTheme.colorScheme

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            dismissOnBackPress = true,
            dismissOnClickOutside = true
        )
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = cs.studioSurface,
            border = BorderStroke(0.5.dp, cs.outlineVariant),
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .fillMaxHeight(0.86f)
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Portrait 2-Row Header
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(cs.studioSurfaceLow)
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Projects & Templates",
                            color = cs.onSurface,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        StudioIconButton(
                            icon = Icons.Rounded.Close,
                            contentDescription = "Close",
                            onClick = onDismiss,
                            tint = cs.onSurfaceVariant,
                            size = 34.dp,
                            iconSize = 18.dp
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        StudioSegmentedToggle(
                            options = StudioHubTab.entries.map { it to it.label },
                            selected = activeTab,
                            onSelect = { activeTab = it },
                            height = 34.dp,
                            modifier = Modifier.weight(1f)
                        )

                        OutlinedButton(
                            onClick = { showCreateBlankDialog = true },
                            border = BorderStroke(0.5.dp, cs.outlineVariant),
                            shape = CircleShape,
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                            modifier = Modifier.height(34.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = null,
                                tint = cs.onSurface,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(Modifier.width(3.dp))
                            Text("Blank", color = cs.onSurface, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                        }

                        FilledTonalButton(
                            onClick = onImportJsonClick,
                            colors = ButtonDefaults.filledTonalButtonColors(
                                containerColor = cs.primaryContainer,
                                contentColor = cs.onPrimaryContainer
                            ),
                            shape = CircleShape,
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                            modifier = Modifier.height(34.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.FileDownload,
                                contentDescription = null,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(Modifier.width(3.dp))
                            Text("JSON", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }

                StudioHairlineDivider()

                // Body
                when (activeTab) {
                    StudioHubTab.TEMPLATES -> {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(7.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                CategoryFilterChip(
                                    label = "All",
                                    selected = selectedCategory == null,
                                    onClick = { selectedCategory = null }
                                )
                                TemplateCategory.entries.forEach { cat ->
                                    CategoryFilterChip(
                                        label = cat.label,
                                        selected = selectedCategory == cat,
                                        onClick = { selectedCategory = cat }
                                    )
                                }
                            }

                            LazyVerticalGrid(
                                columns = GridCells.Fixed(2),
                                modifier = Modifier.fillMaxSize(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                                contentPadding = PaddingValues(bottom = 8.dp)
                            ) {
                                items(filteredTemplates, key = { it.id }) { template ->
                                    TemplateCard(
                                        template = template,
                                        onOpen = { onLoadTemplate(template) }
                                    )
                                }
                            }
                        }
                    }

                    StudioHubTab.MY_PROJECTS -> {
                        val anyHasAudio = currentHasAudio || savedProjects.any { it.audioCount > 0 }
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Button(
                                    onClick = onSaveCurrentProject,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = cs.primary,
                                        contentColor = cs.onPrimary
                                    ),
                                    shape = CircleShape,
                                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(40.dp)
                                ) {
                                    Icon(Icons.Rounded.Save, null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = "Save \"$currentTitle\"",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }

                                StudioIconButton(
                                    icon = Icons.Rounded.Edit,
                                    contentDescription = "Rename Current Project",
                                    onClick = { showRenameDialog = true },
                                    tint = cs.primary,
                                    size = 40.dp,
                                    iconSize = 18.dp
                                )
                            }

                            if (anyHasAudio) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(StudioTheme.AccentTeal.copy(alpha = 0.14f))
                                        .padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Info,
                                        contentDescription = null,
                                        tint = StudioTheme.AccentTeal,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Text(
                                        text = "JSON backup saves all animations & equations (audio files stay on this device).",
                                        color = cs.onSurface,
                                        fontSize = 11.sp,
                                        lineHeight = 14.sp
                                    )
                                }
                            }

                            if (savedProjects.isEmpty()) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .weight(1f),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "No saved projects yet. Tap Save above or import a JSON backup.",
                                        color = cs.onSurfaceVariant,
                                        fontSize = 12.sp
                                    )
                                }
                            } else {
                                LazyColumn(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(10.dp),
                                    contentPadding = PaddingValues(bottom = 8.dp)
                                ) {
                                    items(savedProjects, key = { it.id }) { meta ->
                                        SavedProjectRow(
                                            meta = meta,
                                            onOpen = { onOpenProject(meta.id) },
                                            onExportJson = { onExportProjectJson(meta.id, meta.title) },
                                            onDelete = { pendingDeleteMeta = meta }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    pendingDeleteMeta?.let { target ->
        AlertDialog(
            onDismissRequest = { pendingDeleteMeta = null },
            shape = RoundedCornerShape(24.dp),
            containerColor = cs.studioSurface,
            titleContentColor = cs.onSurface,
            textContentColor = cs.onSurfaceVariant,
            title = { Text("Delete Project?", fontWeight = FontWeight.Bold, fontSize = 16.sp) },
            text = {
                Text(
                    text = "Remove \"${target.title}\" from saved projects? This cannot be undone.",
                    fontSize = 13.sp
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteProject(target.id)
                        pendingDeleteMeta = null
                    },
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = cs.error,
                        contentColor = cs.onError
                    )
                ) {
                    Text("Delete", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteMeta = null }) {
                    Text("Cancel", color = cs.onSurfaceVariant, fontSize = 12.sp)
                }
            }
        )
    }

    if (showCreateBlankDialog) {
        ProjectNamePromptDialog(
            dialogTitle = "New Blank Project",
            confirmLabel = "Create",
            initialName = "Untitled Math Scene",
            onConfirm = { name ->
                showCreateBlankDialog = false
                onCreateBlankProject(name)
            },
            onDismiss = { showCreateBlankDialog = false }
        )
    }

    if (showRenameDialog) {
        ProjectNamePromptDialog(
            dialogTitle = "Rename Project",
            confirmLabel = "Rename",
            initialName = currentTitle,
            onConfirm = { name ->
                showRenameDialog = false
                onRenameCurrentProject(name)
            },
            onDismiss = { showRenameDialog = false }
        )
    }
}

@Composable
private fun ProjectNamePromptDialog(
    dialogTitle: String,
    confirmLabel: String,
    initialName: String,
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val focusRequester = remember { FocusRequester() }
    var nameValue by remember(initialName) {
        mutableStateOf(
            TextFieldValue(
                text = initialName,
                selection = TextRange(0, initialName.length)
            )
        )
    }

    LaunchedEffect(Unit) {
        kotlinx.coroutines.delay(60L)
        runCatching { focusRequester.requestFocus() }
    }

    fun submit() {
        val cleaned = nameValue.text.trim().ifBlank { "Untitled Math Scene" }
        onConfirm(cleaned)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(24.dp),
        containerColor = cs.studioSurface,
        titleContentColor = cs.onSurface,
        textContentColor = cs.onSurfaceVariant,
        title = { Text(dialogTitle, fontWeight = FontWeight.Bold, fontSize = 16.sp) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Enter a name for your math animation project:",
                    fontSize = 12.5.sp,
                    color = cs.onSurfaceVariant
                )
                OutlinedTextField(
                    value = nameValue,
                    onValueChange = { nameValue = it },
                    singleLine = true,
                    placeholder = { Text("Untitled Math Scene", fontSize = 13.sp) },
                    trailingIcon = {
                        if (nameValue.text.isNotEmpty()) {
                            IconButton(onClick = { nameValue = TextFieldValue("") }) {
                                Icon(
                                    imageVector = Icons.Rounded.Clear,
                                    contentDescription = "Clear name",
                                    tint = cs.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    },
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { submit() }),
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = cs.primary,
                        unfocusedBorderColor = cs.outlineVariant,
                        focusedTextColor = cs.onSurface,
                        unfocusedTextColor = cs.onSurface,
                        cursorColor = cs.primary
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(focusRequester)
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { submit() },
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = cs.primary,
                    contentColor = cs.onPrimary
                )
            ) {
                Text(confirmLabel, fontWeight = FontWeight.Bold, fontSize = 12.sp)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = cs.onSurfaceVariant, fontSize = 12.sp)
            }
        }
    )
}

@Composable
private fun CategoryFilterChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = if (selected) cs.primaryContainer else cs.studioSurfaceHigh,
        border = BorderStroke(0.5.dp, if (selected) cs.primary else cs.outlineVariant)
    ) {
        Text(
            text = label,
            color = if (selected) cs.onPrimaryContainer else cs.onSurface,
            fontSize = 11.5.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            modifier = Modifier.padding(horizontal = 13.dp, vertical = 6.dp)
        )
    }
}

@Composable
private fun TemplateCard(
    template: SceneTemplate,
    onOpen: () -> Unit
) {
    val accent = Color(template.accentColorHex)
    val cs = MaterialTheme.colorScheme

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = cs.studioSurfaceLow,
        border = BorderStroke(0.5.dp, cs.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp)
                    .background(accent)
            )

            Column(
                modifier = Modifier.padding(11.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        val badgeAccent = if (template.is3D) StudioTheme.AccentRed else cs.primary
                        Surface(
                            shape = CircleShape,
                            color = badgeAccent.copy(alpha = 0.16f),
                            border = BorderStroke(0.5.dp, badgeAccent.copy(alpha = 0.65f))
                        ) {
                            Text(
                                text = if (template.is3D) "3D" else "2D",
                                color = badgeAccent,
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                        Text(
                            text = template.category.label,
                            color = cs.onSurfaceVariant,
                            fontSize = 10.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Text(
                        text = "${template.durationSec.roundToInt()}s",
                        color = cs.onSurfaceVariant,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 10.sp
                    )
                }

                Text(
                    text = template.title,
                    color = cs.onSurface,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Text(
                    text = template.subtitle,
                    color = cs.onSurfaceVariant,
                    fontSize = 11.sp,
                    maxLines = 2,
                    minLines = 2,
                    lineHeight = 14.sp,
                    overflow = TextOverflow.Ellipsis
                )

                Button(
                    onClick = onOpen,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = accent.copy(alpha = 0.18f),
                        contentColor = accent
                    ),
                    border = BorderStroke(0.5.dp, accent.copy(alpha = 0.6f)),
                    shape = CircleShape,
                    contentPadding = PaddingValues(vertical = 4.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(34.dp)
                ) {
                    Icon(Icons.Rounded.PlayArrow, null, modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Open", fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun SavedProjectRow(
    meta: SavedProjectMeta,
    onOpen: () -> Unit,
    onExportJson: () -> Unit,
    onDelete: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val badgeAccent = if (meta.is3DMode) StudioTheme.AccentRed else cs.primary
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = cs.studioSurfaceLow,
        border = BorderStroke(0.5.dp, cs.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onOpen)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = badgeAccent.copy(alpha = 0.16f),
                    border = BorderStroke(0.5.dp, badgeAccent.copy(alpha = 0.65f))
                ) {
                    Text(
                        text = if (meta.is3DMode) "3D" else "2D",
                        color = badgeAccent,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = meta.title,
                        color = cs.onSurface,
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    val audioTag = if (meta.audioCount > 0) " • ${meta.audioCount} audio" else ""
                    Text(
                        text = "${meta.clipCount} items • ${String.format(Locale.US, "%.1fs", meta.durationSec)}$audioTag",
                        color = cs.onSurfaceVariant,
                        fontSize = 11.sp
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FilledTonalButton(
                    onClick = onOpen,
                    shape = CircleShape,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(34.dp)
                ) {
                    Icon(Icons.Rounded.FolderOpen, null, modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(5.dp))
                    Text("Open", fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold)
                }

                OutlinedButton(
                    onClick = onExportJson,
                    border = BorderStroke(0.5.dp, cs.primary.copy(alpha = 0.6f)),
                    shape = CircleShape,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(34.dp)
                ) {
                    Icon(Icons.Rounded.FileUpload, null, tint = cs.primary, modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(5.dp))
                    Text("Export JSON", color = cs.primary, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold)
                }

                StudioIconButton(
                    icon = Icons.Rounded.DeleteOutline,
                    contentDescription = "Delete Project",
                    onClick = onDelete,
                    tint = StudioTheme.AccentRed,
                    size = 34.dp,
                    iconSize = 17.dp
                )
            }
        }
    }
}
