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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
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
import com.bkm.mathanimation.ui.theme.AccentPrimary
import com.bkm.mathanimation.ui.theme.AccentPrimaryOnDark
import com.bkm.mathanimation.ui.theme.CardSurface
import com.bkm.mathanimation.ui.theme.CardSurfaceActive
import com.bkm.mathanimation.ui.theme.PanelSurface
import com.bkm.mathanimation.ui.theme.StudioSurface
import com.bkm.mathanimation.ui.theme.StudioTheme
import com.bkm.mathanimation.ui.theme.SubtleDivider
import com.bkm.mathanimation.ui.theme.TextPrimary
import com.bkm.mathanimation.ui.theme.TextSecondary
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
    onCreateBlankProject: () -> Unit,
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

    val filteredTemplates = remember(selectedCategory) {
        if (selectedCategory == null) SceneTemplates.all
        else SceneTemplates.all.filter { it.category == selectedCategory }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            dismissOnBackPress = true,
            dismissOnClickOutside = true
        )
    ) {
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = PanelSurface,
            border = BorderStroke(0.5.dp, SubtleDivider),
            modifier = Modifier
                .fillMaxWidth(0.88f)
                .fillMaxHeight(0.88f)
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Top Header Row
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(StudioSurface)
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Projects & Templates",
                        color = TextPrimary,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    StudioSegmentedToggle(
                        options = StudioHubTab.entries.map { it to it.label },
                        selected = activeTab,
                        onSelect = { activeTab = it },
                        height = 30.dp,
                        modifier = Modifier.width(196.dp)
                    )

                    Spacer(Modifier.weight(1f))

                    OutlinedButton(
                        onClick = onCreateBlankProject,
                        border = BorderStroke(0.5.dp, SubtleDivider),
                        shape = RoundedCornerShape(50),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                        modifier = Modifier.height(30.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = null,
                            tint = TextPrimary,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text("Blank", color = TextPrimary, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                    }

                    Button(
                        onClick = onImportJsonClick,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = AccentPrimary.copy(alpha = 0.16f),
                            contentColor = AccentPrimary
                        ),
                        border = BorderStroke(0.5.dp, AccentPrimary.copy(alpha = 0.65f)),
                        shape = RoundedCornerShape(50),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                        modifier = Modifier.height(30.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.FileDownload,
                            contentDescription = null,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text("Import JSON", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }

                    StudioIconButton(
                        icon = Icons.Rounded.Close,
                        contentDescription = "Close",
                        onClick = onDismiss,
                        tint = TextSecondary,
                        size = 30.dp,
                        iconSize = 16.dp
                    )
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
                                columns = GridCells.Fixed(3),
                                modifier = Modifier.fillMaxSize(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                                contentPadding = PaddingValues(bottom = 6.dp)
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
                                        containerColor = AccentPrimary,
                                        contentColor = AccentPrimaryOnDark
                                    ),
                                    shape = RoundedCornerShape(50),
                                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                                    modifier = Modifier.height(34.dp)
                                ) {
                                    Icon(Icons.Rounded.Save, null, modifier = Modifier.size(15.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = "Save \"$currentTitle\"",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }

                                if (anyHasAudio) {
                                    Row(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(StudioTheme.AccentTeal.copy(alpha = 0.14f))
                                            .padding(horizontal = 10.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Info,
                                            contentDescription = null,
                                            tint = StudioTheme.AccentTeal,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Text(
                                            text = "Note: JSON backup saves all animations & equations (audio files stay on this device).",
                                            color = TextPrimary,
                                            fontSize = 10.sp,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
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
                                        color = TextSecondary,
                                        fontSize = 12.sp
                                    )
                                }
                            } else {
                                LazyColumn(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                    contentPadding = PaddingValues(bottom = 6.dp)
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
            shape = RoundedCornerShape(18.dp),
            containerColor = PanelSurface,
            titleContentColor = TextPrimary,
            textContentColor = TextSecondary,
            title = { Text("Delete Project?", fontWeight = FontWeight.Bold, fontSize = 15.sp) },
            text = {
                Text(
                    text = "Remove \"${target.title}\" from saved projects? This cannot be undone.",
                    fontSize = 12.sp
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteProject(target.id)
                        pendingDeleteMeta = null
                    },
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = StudioTheme.AccentRed,
                        contentColor = Color.White
                    )
                ) {
                    Text("Delete", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteMeta = null }) {
                    Text("Cancel", color = TextSecondary, fontSize = 12.sp)
                }
            }
        )
    }
}

@Composable
private fun CategoryFilterChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(999.dp),
        color = if (selected) AccentPrimary.copy(alpha = 0.2f) else CardSurfaceActive,
        border = BorderStroke(0.5.dp, if (selected) AccentPrimary else SubtleDivider)
    ) {
        Text(
            text = label,
            color = if (selected) AccentPrimary else TextPrimary,
            fontSize = 11.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
        )
    }
}

@Composable
private fun TemplateCard(
    template: SceneTemplate,
    onOpen: () -> Unit
) {
    val accent = Color(template.accentColorHex)

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = CardSurface,
        border = BorderStroke(0.5.dp, SubtleDivider),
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
                    Row(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
                        val badgeAccent = if (template.is3D) StudioTheme.AccentRed else AccentPrimary
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = badgeAccent.copy(alpha = 0.16f),
                            border = BorderStroke(0.5.dp, badgeAccent.copy(alpha = 0.65f))
                        ) {
                            Text(
                                text = if (template.is3D) "3D" else "2D",
                                color = badgeAccent,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                            )
                        }
                        Text(
                            text = template.category.label,
                            color = TextSecondary,
                            fontSize = 10.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Text(
                        text = "${template.durationSec.roundToInt()}s",
                        color = TextSecondary,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 10.sp
                    )
                }

                Text(
                    text = template.title,
                    color = TextPrimary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Text(
                    text = template.subtitle,
                    color = TextSecondary,
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Spacer(Modifier.height(2.dp))

                Button(
                    onClick = onOpen,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = accent.copy(alpha = 0.18f),
                        contentColor = accent
                    ),
                    border = BorderStroke(0.5.dp, accent.copy(alpha = 0.6f)),
                    shape = RoundedCornerShape(50),
                    contentPadding = PaddingValues(vertical = 5.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(30.dp)
                ) {
                    Icon(Icons.Rounded.PlayArrow, null, modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Open Template", fontSize = 11.sp, fontWeight = FontWeight.Bold)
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
    val badgeAccent = if (meta.is3DMode) StudioTheme.AccentRed else AccentPrimary
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = CardSurface,
        border = BorderStroke(0.5.dp, SubtleDivider),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onOpen)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(999.dp),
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
                    color = TextPrimary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                val audioTag = if (meta.audioCount > 0) " • ${meta.audioCount} audio" else ""
                Text(
                    text = "${meta.clipCount} items • ${String.format(Locale.US, "%.1fs", meta.durationSec)}$audioTag",
                    color = TextSecondary,
                    fontSize = 11.sp
                )
            }

            OutlinedButton(
                onClick = onOpen,
                border = BorderStroke(0.5.dp, SubtleDivider),
                shape = RoundedCornerShape(50),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                modifier = Modifier.height(28.dp)
            ) {
                Icon(Icons.Rounded.FolderOpen, null, tint = TextPrimary, modifier = Modifier.size(13.dp))
                Spacer(Modifier.width(4.dp))
                Text("Open", color = TextPrimary, fontSize = 11.sp, fontWeight = FontWeight.Medium)
            }

            OutlinedButton(
                onClick = onExportJson,
                border = BorderStroke(0.5.dp, AccentPrimary.copy(alpha = 0.6f)),
                shape = RoundedCornerShape(50),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                modifier = Modifier.height(28.dp)
            ) {
                Icon(Icons.Rounded.FileUpload, null, tint = AccentPrimary, modifier = Modifier.size(13.dp))
                Spacer(Modifier.width(4.dp))
                Text("Export JSON", color = AccentPrimary, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
            }

            StudioIconButton(
                icon = Icons.Rounded.DeleteOutline,
                contentDescription = "Delete Project",
                onClick = onDelete,
                tint = StudioTheme.AccentRed,
                size = 28.dp,
                iconSize = 16.dp
            )
        }
    }
}
