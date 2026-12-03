package com.bkm.mathanimation.ui

import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.SystemUpdateAlt
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.VideoSettings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.bkm.mathanimation.data.AppSettings
import com.bkm.mathanimation.data.AppUpdateChecker
import com.bkm.mathanimation.data.GitHubReleaseInfo
import com.bkm.mathanimation.data.UpdateCheckState
import com.bkm.mathanimation.ui.components.AppLogo
import com.bkm.mathanimation.ui.components.StudioCard
import com.bkm.mathanimation.ui.components.StudioHairlineDivider
import com.bkm.mathanimation.ui.components.StudioIconButton
import com.bkm.mathanimation.ui.components.StudioSegmentedToggle
import com.bkm.mathanimation.ui.theme.AccentGold
import com.bkm.mathanimation.ui.theme.AccentPrimary
import com.bkm.mathanimation.ui.theme.AccentPrimaryOnDark
import com.bkm.mathanimation.ui.theme.CanvasBackdrop
import com.bkm.mathanimation.ui.theme.CardSurface
import com.bkm.mathanimation.ui.theme.CardSurfaceActive
import com.bkm.mathanimation.ui.theme.MathAnimationTheme
import com.bkm.mathanimation.ui.theme.PanelSurface
import com.bkm.mathanimation.ui.theme.StudioSurface
import com.bkm.mathanimation.ui.theme.StudioTheme
import com.bkm.mathanimation.ui.theme.SubtleDivider
import com.bkm.mathanimation.ui.theme.TextPrimary
import com.bkm.mathanimation.ui.theme.TextSecondary
import kotlinx.coroutines.delay

private enum class SettingsTab(val label: String) {
    PREFERENCES("Preferences"),
    ABOUT("About")
}

private const val DEVELOPER_NAME = "Bijoy Kumar Mistri"
private const val DEVELOPER_UPI_ID = "bijoymistri367@okaxis"
private const val UPI_PAY_URI =
    "upi://pay?pa=bijoymistri367@okaxis&pn=Bijoy%20Kumar%20Mistri&tn=Support%20Math%20Animation%20Studio&cu=INR"

@Composable
fun SettingsDialog(
    settings: AppSettings,
    updateCheckState: UpdateCheckState = UpdateCheckState.Idle,
    onSetDefaultSnapEnabled: (Boolean) -> Unit,
    onSetHapticFeedbackEnabled: (Boolean) -> Unit,
    onSetAutoSaveOnExit: (Boolean) -> Unit,
    onSetCanvasBackgroundHex: (Long) -> Unit,
    onSetDefaultExportResolution: (String) -> Unit,
    onSetDefaultExportFps: (Int) -> Unit,
    onSetPreview3DDetailCap: (Int) -> Unit,
    onClearLatexCache: () -> Unit,
    onResetToDefaults: () -> Unit,
    onCheckForUpdates: () -> Unit = {},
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
        SettingsDialogContent(
            settings = settings,
            updateCheckState = updateCheckState,
            onSetDefaultSnapEnabled = onSetDefaultSnapEnabled,
            onSetHapticFeedbackEnabled = onSetHapticFeedbackEnabled,
            onSetAutoSaveOnExit = onSetAutoSaveOnExit,
            onSetCanvasBackgroundHex = onSetCanvasBackgroundHex,
            onSetDefaultExportResolution = onSetDefaultExportResolution,
            onSetDefaultExportFps = onSetDefaultExportFps,
            onSetPreview3DDetailCap = onSetPreview3DDetailCap,
            onClearLatexCache = onClearLatexCache,
            onResetToDefaults = onResetToDefaults,
            onCheckForUpdates = onCheckForUpdates,
            onDismiss = onDismiss
        )
    }
}

@Composable
private fun SettingsDialogContent(
    settings: AppSettings,
    updateCheckState: UpdateCheckState = UpdateCheckState.Idle,
    onSetDefaultSnapEnabled: (Boolean) -> Unit,
    onSetHapticFeedbackEnabled: (Boolean) -> Unit,
    onSetAutoSaveOnExit: (Boolean) -> Unit,
    onSetCanvasBackgroundHex: (Long) -> Unit,
    onSetDefaultExportResolution: (String) -> Unit,
    onSetDefaultExportFps: (Int) -> Unit,
    onSetPreview3DDetailCap: (Int) -> Unit,
    onClearLatexCache: () -> Unit,
    onResetToDefaults: () -> Unit,
    onCheckForUpdates: () -> Unit = {},
    onDismiss: () -> Unit,
    initialTab: SettingsTab = SettingsTab.PREFERENCES
) {
    var activeTab by remember { mutableStateOf(initialTab) }
    var inlineStatusMessage by remember { mutableStateOf<String?>(null) }
    var statusToken by remember { mutableIntStateOf(0) }

    LaunchedEffect(statusToken) {
        if (statusToken > 0 && inlineStatusMessage != null) {
            delay(1600L)
            inlineStatusMessage = null
        }
    }

    val showInlineStatus: (String) -> Unit = { message ->
        inlineStatusMessage = message
        statusToken++
    }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = PanelSurface,
        border = BorderStroke(0.5.dp, SubtleDivider),
        modifier = Modifier
            .fillMaxWidth(0.82f)
            .fillMaxHeight(0.86f)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Header Row: "Settings" left, Segmented Toggle center, Close right
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(StudioSurface)
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier.weight(1f),
                    contentAlignment = Alignment.CenterStart
                ) {
                    Text(
                        text = "Settings",
                        color = TextPrimary,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                }

                StudioSegmentedToggle(
                    options = SettingsTab.entries.map { it to it.label },
                    selected = activeTab,
                    onSelect = { activeTab = it },
                    height = 30.dp,
                    modifier = Modifier.width(216.dp)
                )

                Row(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AnimatedVisibility(
                        visible = inlineStatusMessage != null,
                        enter = fadeIn(),
                        exit = fadeOut()
                    ) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = CardSurfaceActive,
                            border = BorderStroke(0.5.dp, AccentGold.copy(alpha = 0.7f))
                        ) {
                            Text(
                                text = inlineStatusMessage.orEmpty(),
                                color = AccentGold,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }

                    StudioIconButton(
                        icon = Icons.Rounded.Close,
                        contentDescription = "Close Settings",
                        onClick = onDismiss,
                        size = 30.dp,
                        iconSize = 16.dp
                    )
                }
            }

            StudioHairlineDivider()

            when (activeTab) {
                SettingsTab.PREFERENCES -> {
                    PreferencesTabContent(
                        settings = settings,
                        onSetDefaultSnapEnabled = onSetDefaultSnapEnabled,
                        onSetHapticFeedbackEnabled = onSetHapticFeedbackEnabled,
                        onSetAutoSaveOnExit = onSetAutoSaveOnExit,
                        onSetCanvasBackgroundHex = onSetCanvasBackgroundHex,
                        onSetDefaultExportResolution = onSetDefaultExportResolution,
                        onSetDefaultExportFps = onSetDefaultExportFps,
                        onSetPreview3DDetailCap = onSetPreview3DDetailCap,
                        onClearLatexCache = {
                            onClearLatexCache()
                            showInlineStatus("Cache cleared")
                        },
                        onResetToDefaults = {
                            onResetToDefaults()
                            showInlineStatus("Defaults restored")
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                    )
                }

                SettingsTab.ABOUT -> {
                    AboutTabContent(
                        updateCheckState = updateCheckState,
                        onCheckForUpdates = onCheckForUpdates,
                        onShowStatus = showInlineStatus,
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun PreferencesTabContent(
    settings: AppSettings,
    onSetDefaultSnapEnabled: (Boolean) -> Unit,
    onSetHapticFeedbackEnabled: (Boolean) -> Unit,
    onSetAutoSaveOnExit: (Boolean) -> Unit,
    onSetCanvasBackgroundHex: (Long) -> Unit,
    onSetDefaultExportResolution: (String) -> Unit,
    onSetDefaultExportFps: (Int) -> Unit,
    onSetPreview3DDetailCap: (Int) -> Unit,
    onClearLatexCache: () -> Unit,
    onResetToDefaults: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .verticalScroll(rememberScrollState())
            .padding(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.Top
        ) {
            // Left Column: Editor Card
            StudioCard(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(14.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Tune,
                        contentDescription = null,
                        tint = AccentPrimary,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "Editor",
                        color = TextPrimary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                StudioHairlineDivider()

                SettingsSwitchRow(
                    label = "Timeline Snap by Default",
                    subtitle = "Magnetically align clips & handles",
                    checked = settings.defaultSnapEnabled,
                    onCheckedChange = onSetDefaultSnapEnabled
                )

                SettingsSwitchRow(
                    label = "Haptic Feedback",
                    subtitle = "Subtle pulse on snap & trim ticks",
                    checked = settings.hapticFeedbackEnabled,
                    onCheckedChange = onSetHapticFeedbackEnabled
                )

                SettingsSwitchRow(
                    label = "Auto-Save Projects",
                    subtitle = "Save active scene when leaving app",
                    checked = settings.autoSaveOnExit,
                    onCheckedChange = onSetAutoSaveOnExit
                )

                StudioHairlineDivider()

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Canvas Backdrop",
                        color = TextPrimary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        AppSettings.BACKDROP_OPTIONS.forEach { option ->
                            val isSelected = settings.canvasBackgroundHex == option.hex
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (isSelected) CardSurfaceActive else CanvasBackdrop)
                                    .border(
                                        width = if (isSelected) 1.dp else 0.5.dp,
                                        color = if (isSelected) AccentPrimary else SubtleDivider,
                                        shape = RoundedCornerShape(10.dp)
                                    )
                                    .clickable { onSetCanvasBackgroundHex(option.hex) }
                                    .padding(vertical = 8.dp, horizontal = 6.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(26.dp)
                                        .clip(CircleShape)
                                        .background(Color(option.hex))
                                        .border(
                                            width = if (isSelected) 2.dp else 1.dp,
                                            color = if (isSelected) AccentPrimary else Color(0xFF4B4E62),
                                            shape = CircleShape
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (isSelected) {
                                        Icon(
                                            imageVector = Icons.Rounded.Check,
                                            contentDescription = "Selected",
                                            tint = AccentPrimary,
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = option.label,
                                    color = if (isSelected) TextPrimary else TextSecondary,
                                    fontSize = 10.sp,
                                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }

            // Right Column: Export & Performance Card
            StudioCard(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(14.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.VideoSettings,
                        contentDescription = null,
                        tint = AccentPrimary,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "Export & Performance",
                        color = TextPrimary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                StudioHairlineDivider()

                Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Text(
                        text = "Default Resolution",
                        color = TextSecondary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium
                    )
                    StudioSegmentedToggle(
                        options = remember { listOf("720p" to "720p", "1080p" to "1080p") },
                        selected = settings.defaultExportResolution,
                        onSelect = onSetDefaultExportResolution,
                        height = 30.dp,
                        containerColor = CanvasBackdrop,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Text(
                        text = "Default Frame Rate",
                        color = TextSecondary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium
                    )
                    StudioSegmentedToggle(
                        options = remember { listOf(30 to "30 fps", 60 to "60 fps") },
                        selected = settings.defaultExportFps,
                        onSelect = onSetDefaultExportFps,
                        height = 30.dp,
                        containerColor = CanvasBackdrop,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Text(
                        text = "3D Preview Detail",
                        color = TextSecondary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium
                    )
                    StudioSegmentedToggle(
                        options = remember { listOf(16 to "Fast", 24 to "Balanced", 32 to "Sharp") },
                        selected = settings.preview3DDetailCap,
                        onSelect = onSetPreview3DDetailCap,
                        height = 30.dp,
                        containerColor = CanvasBackdrop,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text(
                        text = "Caps live 3D mesh grid during scrubbing; MP4 export renders full detail.",
                        color = TextSecondary,
                        fontSize = 10.sp,
                        lineHeight = 13.sp
                    )
                }

                StudioHairlineDivider()

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onClearLatexCache,
                        border = BorderStroke(0.5.dp, SubtleDivider),
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(34.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteSweep,
                            contentDescription = null,
                            tint = TextPrimary,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(Modifier.width(5.dp))
                        Text(
                            text = "Clear LaTeX Cache",
                            color = TextPrimary,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    OutlinedButton(
                        onClick = onResetToDefaults,
                        border = BorderStroke(0.5.dp, SubtleDivider),
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(34.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.RestartAlt,
                            contentDescription = null,
                            tint = StudioTheme.AccentRed,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(Modifier.width(5.dp))
                        Text(
                            text = "Reset Defaults",
                            color = StudioTheme.AccentRed,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsSwitchRow(
    label: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(end = 8.dp),
            verticalArrangement = Arrangement.spacedBy(1.dp)
        ) {
            Text(
                text = label,
                color = TextPrimary,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                color = TextSecondary,
                fontSize = 10.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = AccentPrimaryOnDark,
                checkedTrackColor = AccentPrimary,
                uncheckedThumbColor = TextSecondary,
                uncheckedTrackColor = CardSurfaceActive,
                uncheckedBorderColor = SubtleDivider
            )
        )
    }
}

@Composable
private fun AboutTabContent(
    updateCheckState: UpdateCheckState,
    onCheckForUpdates: () -> Unit,
    onShowStatus: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val versionName = remember(context) {
        AppUpdateChecker.readInstalledVersionName(context)
    }
    var copiedJustNow by remember { mutableStateOf(false) }

    LaunchedEffect(copiedJustNow) {
        if (copiedJustNow) {
            delay(1800L)
            copiedJustNow = false
        }
    }

    Column(
        modifier = modifier
            .verticalScroll(rememberScrollState())
            .padding(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.Top
        ) {
            // Left Column: App, Developer & GitHub Repository
            StudioCard(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(14.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    AppLogo(size = 46.dp)

                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "Math Animation Studio",
                            color = TextPrimary,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = CardSurfaceActive,
                            border = BorderStroke(0.5.dp, SubtleDivider)
                        ) {
                            Text(
                                text = "Version $versionName",
                                color = AccentPrimary,
                                fontFamily = FontFamily.Monospace,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                    }
                }

                Text(
                    text = "A native 2D & 3D no-code mathematical animation studio built for students, teachers, and creators.",
                    color = TextSecondary,
                    fontSize = 11.5.sp,
                    lineHeight = 16.sp
                )

                StudioHairlineDivider()

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = CardSurfaceActive,
                        border = BorderStroke(0.5.dp, SubtleDivider),
                        modifier = Modifier.size(32.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Person,
                                contentDescription = null,
                                tint = AccentPrimary,
                                modifier = Modifier.size(17.dp)
                            )
                        }
                    }
                    Column {
                        Text(
                            text = DEVELOPER_NAME,
                            color = TextPrimary,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Creator & Lead Developer",
                            color = TextSecondary,
                            fontSize = 10.5.sp
                        )
                    }
                }

                StudioHairlineDivider()

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Code,
                            contentDescription = null,
                            tint = AccentPrimary,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = "GitHub Repository",
                            color = TextPrimary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = CardSurfaceActive,
                        border = BorderStroke(0.5.dp, SubtleDivider),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable {
                                openExternalUrl(context, AppUpdateChecker.GITHUB_REPO_URL)
                            }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "github.com/bijoykumarmistri/MathAnimation",
                                color = AccentPrimary,
                                fontFamily = FontFamily.Monospace,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                                contentDescription = "Open GitHub",
                                tint = AccentPrimary,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                copyTextToClipboard(
                                    context = context,
                                    label = "GitHub Repository",
                                    value = AppUpdateChecker.GITHUB_REPO_URL
                                )
                                onShowStatus("GitHub link copied")
                            },
                            border = BorderStroke(0.5.dp, SubtleDivider),
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(34.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ContentCopy,
                                contentDescription = null,
                                tint = TextPrimary,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(Modifier.width(5.dp))
                            Text(
                                text = "Copy Link",
                                color = TextPrimary,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1
                            )
                        }

                        Button(
                            onClick = { openExternalUrl(context, AppUpdateChecker.GITHUB_REPO_URL) },
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = CardSurfaceActive,
                                contentColor = TextPrimary
                            ),
                            border = BorderStroke(0.5.dp, AccentPrimary.copy(alpha = 0.5f)),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(34.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                                contentDescription = null,
                                tint = AccentPrimary,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(Modifier.width(5.dp))
                            Text(
                                text = "Open GitHub",
                                color = AccentPrimary,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            // Right Column: App Updates + Support Development
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // App Updates Card
                StudioCard(
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(9.dp),
                                color = AccentPrimary.copy(alpha = 0.14f),
                                border = BorderStroke(0.5.dp, AccentPrimary.copy(alpha = 0.45f)),
                                modifier = Modifier.size(28.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Rounded.SystemUpdateAlt,
                                        contentDescription = null,
                                        tint = AccentPrimary,
                                        modifier = Modifier.size(15.dp)
                                    )
                                }
                            }
                            Text(
                                text = "Updates",
                                color = TextPrimary,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        Surface(
                            shape = RoundedCornerShape(50),
                            color = CardSurfaceActive,
                            border = BorderStroke(0.5.dp, SubtleDivider)
                        ) {
                            Text(
                                text = "Current v$versionName",
                                color = TextSecondary,
                                fontFamily = FontFamily.Monospace,
                                fontSize = 10.sp,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                    }

                    when (updateCheckState) {
                        UpdateCheckState.Idle -> {
                            Text(
                                text = "Check GitHub Releases to download newer APK builds when published.",
                                color = TextSecondary,
                                fontSize = 11.sp,
                                lineHeight = 15.sp
                            )
                        }

                        UpdateCheckState.Checking -> {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = "Checking GitHub Releases...",
                                    color = AccentPrimary,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Medium
                                )
                                LinearProgressIndicator(
                                    color = AccentPrimary,
                                    trackColor = CardSurfaceActive,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(3.dp)
                                        .clip(RoundedCornerShape(2.dp))
                                )
                            }
                        }

                        is UpdateCheckState.UpdateAvailable -> {
                            val release = updateCheckState.release
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = AccentGold.copy(alpha = 0.10f),
                                border = BorderStroke(0.6.dp, AccentGold.copy(alpha = 0.55f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "New build: v${release.versionName}",
                                            color = AccentGold,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                        release.apkSizeBytes?.let { bytes ->
                                            Text(
                                                text = AppUpdateChecker.formatCompactSize(bytes),
                                                color = TextSecondary,
                                                fontFamily = FontFamily.Monospace,
                                                fontSize = 10.sp
                                            )
                                        }
                                    }

                                    if (release.releaseNotes.isNotBlank()) {
                                        Text(
                                            text = release.releaseNotes,
                                            color = TextSecondary,
                                            fontSize = 10.5.sp,
                                            lineHeight = 14.sp,
                                            maxLines = 3,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }

                                    Button(
                                        onClick = {
                                            openExternalUrl(
                                                context,
                                                release.apkDownloadUrl ?: release.htmlUrl
                                            )
                                        },
                                        shape = RoundedCornerShape(9.dp),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = AccentGold,
                                            contentColor = AccentPrimaryOnDark
                                        ),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(32.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Download,
                                            contentDescription = null,
                                            modifier = Modifier.size(15.dp)
                                        )
                                        Spacer(Modifier.width(6.dp))
                                        Text(
                                            text = if (release.apkDownloadUrl != null) {
                                                "Download APK"
                                            } else {
                                                "Open Release"
                                            },
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }

                        is UpdateCheckState.UpToDate -> {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = null,
                                    tint = StudioTheme.AccentGreen,
                                    modifier = Modifier.size(15.dp)
                                )
                                Text(
                                    text = "Up to date (v${updateCheckState.currentVersion})",
                                    color = StudioTheme.AccentGreen,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }

                        is UpdateCheckState.NoReleasesYet -> {
                            Text(
                                text = "No GitHub releases published yet. Check the Releases page once the first APK is uploaded.",
                                color = TextSecondary,
                                fontSize = 11.sp,
                                lineHeight = 15.sp
                            )
                        }

                        is UpdateCheckState.Error -> {
                            Text(
                                text = updateCheckState.message,
                                color = StudioTheme.AccentRed,
                                fontSize = 11.sp,
                                lineHeight = 15.sp
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = onCheckForUpdates,
                            enabled = updateCheckState !is UpdateCheckState.Checking,
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = AccentPrimary,
                                contentColor = AccentPrimaryOnDark
                            ),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(34.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = null,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(Modifier.width(5.dp))
                            Text(
                                text = "Check Updates",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
                            )
                        }

                        OutlinedButton(
                            onClick = { openExternalUrl(context, AppUpdateChecker.GITHUB_RELEASES_URL) },
                            border = BorderStroke(0.5.dp, SubtleDivider),
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(34.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                                contentDescription = null,
                                tint = TextPrimary,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(Modifier.width(5.dp))
                            Text(
                                text = "Releases",
                                color = TextPrimary,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1
                            )
                        }
                    }
                }

                // Support Development Card
                StudioCard(
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(14.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(9.dp),
                            color = StudioTheme.AccentRed.copy(alpha = 0.14f),
                            border = BorderStroke(0.5.dp, StudioTheme.AccentRed.copy(alpha = 0.45f)),
                            modifier = Modifier.size(28.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.Favorite,
                                    contentDescription = null,
                                    tint = StudioTheme.AccentRed,
                                    modifier = Modifier.size(15.dp)
                                )
                            }
                        }
                        Text(
                            text = "Support Development",
                            color = TextPrimary,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Text(
                        text = "If this app helps your math or physics lessons, you can support ongoing development via UPI.",
                        color = TextSecondary,
                        fontSize = 11.sp,
                        lineHeight = 15.sp
                    )

                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = CardSurfaceActive,
                        border = BorderStroke(0.5.dp, SubtleDivider),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = DEVELOPER_UPI_ID,
                                color = TextPrimary,
                                fontFamily = FontFamily.Monospace,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            if (copiedJustNow) {
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = "Copied!",
                                    color = StudioTheme.AccentGreen,
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                copyUpiIdToClipboard(context)
                                copiedJustNow = true
                            },
                            border = BorderStroke(0.5.dp, SubtleDivider),
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(34.dp)
                        ) {
                            Icon(
                                imageVector = if (copiedJustNow) Icons.Rounded.Check else Icons.Rounded.ContentCopy,
                                contentDescription = null,
                                tint = if (copiedJustNow) StudioTheme.AccentGreen else TextPrimary,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(Modifier.width(5.dp))
                            Text(
                                text = if (copiedJustNow) "Copied!" else "Copy UPI ID",
                                color = if (copiedJustNow) StudioTheme.AccentGreen else TextPrimary,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1
                            )
                        }

                        Button(
                            onClick = {
                                launchUpiDonation(
                                    context = context,
                                    onFallbackCopied = { copiedJustNow = true }
                                )
                            },
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = AccentPrimary,
                                contentColor = AccentPrimaryOnDark
                            ),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(34.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AccountBalanceWallet,
                                contentDescription = null,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(Modifier.width(5.dp))
                            Text(
                                text = "Donate via UPI",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun copyTextToClipboard(context: Context, label: String, value: String) {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
    clipboard?.setPrimaryClip(ClipData.newPlainText(label, value))
}

private fun copyUpiIdToClipboard(context: Context) {
    copyTextToClipboard(context, "UPI ID", DEVELOPER_UPI_ID)
}

private fun openExternalUrl(context: Context, url: String) {
    try {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
        context.startActivity(intent)
    } catch (_: Throwable) {
        copyTextToClipboard(context, "URL", url)
        Toast.makeText(
            context,
            "No browser app found — link copied to clipboard",
            Toast.LENGTH_SHORT
        ).show()
    }
}

private fun launchUpiDonation(
    context: Context,
    onFallbackCopied: () -> Unit
) {
    val upiIntent = Intent(Intent.ACTION_VIEW, Uri.parse(UPI_PAY_URI))
    val hasUpiApp = try {
        val handlers = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            context.packageManager.queryIntentActivities(
                upiIntent,
                PackageManager.ResolveInfoFlags.of(0L)
            )
        } else {
            @Suppress("DEPRECATION")
            context.packageManager.queryIntentActivities(upiIntent, 0)
        }
        handlers.isNotEmpty()
    } catch (_: Throwable) {
        true
    }

    if (!hasUpiApp) {
        copyUpiIdToClipboard(context)
        onFallbackCopied()
        Toast.makeText(
            context,
            "No UPI app found — UPI ID copied to clipboard",
            Toast.LENGTH_SHORT
        ).show()
        return
    }

    try {
        context.startActivity(Intent.createChooser(upiIntent, "Choose UPI App"))
    } catch (_: ActivityNotFoundException) {
        copyUpiIdToClipboard(context)
        onFallbackCopied()
        Toast.makeText(
            context,
            "No UPI app found — UPI ID copied to clipboard",
            Toast.LENGTH_SHORT
        ).show()
    }
}

@Preview(widthDp = 820, heightDp = 420)
@Composable
private fun SettingsDialogPreview() {
    MathAnimationTheme {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(CardSurface),
            contentAlignment = Alignment.Center
        ) {
            SettingsDialogContent(
                settings = AppSettings(),
                onSetDefaultSnapEnabled = {},
                onSetHapticFeedbackEnabled = {},
                onSetAutoSaveOnExit = {},
                onSetCanvasBackgroundHex = {},
                onSetDefaultExportResolution = {},
                onSetDefaultExportFps = {},
                onSetPreview3DDetailCap = {},
                onClearLatexCache = {},
                onResetToDefaults = {},
                onDismiss = {},
                initialTab = SettingsTab.PREFERENCES
            )
        }
    }
}

@Preview(widthDp = 820, heightDp = 420)
@Composable
private fun SettingsAboutDialogPreview() {
    MathAnimationTheme {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(CardSurface),
            contentAlignment = Alignment.Center
        ) {
            SettingsDialogContent(
                settings = AppSettings(),
                updateCheckState = UpdateCheckState.UpdateAvailable(
                    release = GitHubReleaseInfo(
                        tagName = "v1.1.0",
                        versionName = "1.1.0",
                        releaseTitle = "v1.1.0",
                        releaseNotes = "Smaller R8 release APK, custom studio app icon, and smoother 3D timeline scrubbing.",
                        htmlUrl = AppUpdateChecker.GITHUB_RELEASES_URL,
                        apkDownloadUrl = "${AppUpdateChecker.GITHUB_RELEASES_URL}/download/v1.1.0/MathAnimation-v1.1.0.apk",
                        apkFileName = "MathAnimation-v1.1.0.apk",
                        apkSizeBytes = 3_950_000L
                    ),
                    currentVersion = "1.0"
                ),
                onSetDefaultSnapEnabled = {},
                onSetHapticFeedbackEnabled = {},
                onSetAutoSaveOnExit = {},
                onSetCanvasBackgroundHex = {},
                onSetDefaultExportResolution = {},
                onSetDefaultExportFps = {},
                onSetPreview3DDetailCap = {},
                onClearLatexCache = {},
                onResetToDefaults = {},
                onCheckForUpdates = {},
                onDismiss = {},
                initialTab = SettingsTab.ABOUT
            )
        }
    }
}
