package com.example.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Collections
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FiberManualRecord
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.MonitorHeart
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.ViewInAr
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.Widgets
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.localization.LocalizedStrings
import com.example.model.MainTab
import com.example.model.OverlayConfig
import com.example.model.ProcessModalState
import com.example.model.SuccessModalState
import com.example.ui.theme.CardSurface
import com.example.ui.theme.CardSurfaceElevated
import com.example.ui.theme.CoralDanger
import com.example.ui.theme.CyanNeon
import com.example.ui.theme.DeepSpaceBg
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.EmeraldNeon
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.PurpleNeon
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TopBarHorizontalGradient
import kotlin.math.roundToInt

@Composable
fun NeonTopBanner(
    title: String,
    subtitle: String? = null,
    showHomeButton: Boolean = false,
    onHomeClick: () -> Unit = {},
    trailingContent: @Composable () -> Unit = {}
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(TopBarHorizontalGradient)
            .border(1.2.dp, CyanNeon.copy(alpha = 0.75f), RoundedCornerShape(16.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f)
        ) {
            if (showHomeButton) {
                IconButton(
                    onClick = onHomeClick,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(DeepSpaceBg.copy(alpha = 0.45f))
                        .testTag("home_back_button")
                ) {
                    Icon(Icons.Default.Home, contentDescription = "Home", tint = CyanNeon)
                }
                Spacer(modifier = Modifier.width(10.dp))
            }
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = GoldAccent,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
        trailingContent()
    }
}

private data class DockItem(
    val tab: MainTab,
    val label: String,
    val icon: ImageVector,
    val accent: Color
)

@Composable
fun MtBottomDock(
    currentTab: MainTab,
    isRecording: Boolean,
    strings: LocalizedStrings,
    onSelectTab: (MainTab) -> Unit
) {
    val items = listOf(
        DockItem(MainTab.HOME, strings.home, Icons.Default.Home, CyanNeon),
        DockItem(MainTab.GALLERY, strings.gallery, Icons.Default.Collections, ElectricBlue),
        DockItem(MainTab.PHOTO_STUDIO, strings.photoStudio, Icons.Default.AutoFixHigh, CyanNeon),
        DockItem(MainTab.CAMERA, strings.camera, Icons.Default.CameraAlt, EmeraldNeon),
        DockItem(
            MainTab.RECORD,
            if (isRecording) strings.stopRecord else strings.record,
            if (isRecording) Icons.Default.Stop else Icons.Default.FiberManualRecord,
            CoralDanger
        ),
        DockItem(MainTab.VIEW_3D, strings.mode3d, Icons.Default.Widgets, CyanNeon),
        DockItem(MainTab.VR, strings.modeVr, Icons.Default.Visibility, PurpleNeon),
        DockItem(MainTab.VIEW_4D, strings.mode4d, Icons.Default.ViewInAr, GoldAccent),
        DockItem(MainTab.LIBRARY, strings.library, Icons.Default.FolderOpen, EmeraldNeon),
        DockItem(MainTab.GAMES, strings.games, Icons.Default.SportsEsports, EmeraldNeon),
        DockItem(MainTab.FAVORITES, strings.favorites, Icons.Default.Favorite, CoralDanger),
        DockItem(MainTab.DIAGNOSTICS, strings.diagnostics, Icons.Default.MonitorHeart, CyanNeon),
        DockItem(MainTab.HELP, strings.help, Icons.AutoMirrored.Filled.HelpOutline, CyanNeon),
        DockItem(MainTab.SETTINGS, strings.settings, Icons.Default.Settings, GoldAccent)
    )

    Surface(
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
        shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 8.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            items.forEach { item ->
                val selected = currentTab == item.tab
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .background(
                            if (selected) item.accent.copy(alpha = 0.22f)
                            else Color.Transparent
                        )
                        .border(
                            width = if (selected) 1.dp else 0.dp,
                            color = if (selected) item.accent else Color.Transparent,
                            shape = RoundedCornerShape(14.dp)
                        )
                        .clickable { onSelectTab(item.tab) }
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                        .testTag("dock_${item.tab.name.lowercase()}")
                ) {
                    Icon(
                        imageVector = item.icon,
                        contentDescription = item.label,
                        tint = if (selected) item.accent else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = item.label,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (selected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
fun LoadingProcessingModal(
    state: ProcessModalState,
    strings: LocalizedStrings,
    onCancel: () -> Unit,
    onRetry: () -> Unit
) {
    if (!state.visible) return
    val animatedProgress by animateFloatAsState(
        targetValue = state.progress.coerceIn(0f, 1f),
        label = "process_progress"
    )
    val percent = (animatedProgress * 100f).roundToInt()

    Dialog(onDismissRequest = onCancel) {
        Surface(
            color = CardSurfaceElevated,
            shape = RoundedCornerShape(22.dp),
            border = BorderStroke(1.5.dp, CyanNeon.copy(alpha = 0.7f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(22.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                if (state.errorMessage == null) {
                    Box(contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(
                            progress = { animatedProgress },
                            color = CyanNeon,
                            trackColor = DeepSpaceBg,
                            strokeWidth = 6.dp,
                            modifier = Modifier.size(76.dp)
                        )
                        Text(
                            text = "$percent%",
                            style = MaterialTheme.typography.titleMedium,
                            color = GoldAccent,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                    Text(
                        text = state.title.ifBlank { strings.loadingProcessing },
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = state.message,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    LinearProgressIndicator(
                        progress = { animatedProgress },
                        color = ElectricBlue,
                        trackColor = DeepSpaceBg,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(4.dp))
                    )
                } else {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = null,
                        tint = CoralDanger,
                        modifier = Modifier.size(48.dp)
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = state.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = CoralDanger
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = state.errorMessage,
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextPrimary
                    )
                }

                Spacer(modifier = Modifier.height(18.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OutlinedButton(
                        onClick = onCancel,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("modal_cancel_button")
                    ) {
                        Text(strings.cancel, color = TextPrimary)
                    }
                    if (state.errorMessage != null && state.canRetry) {
                        Button(
                            onClick = onRetry,
                            colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("modal_retry_button")
                        ) {
                            Text(strings.retry)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SuccessResultModal(
    state: SuccessModalState,
    strings: LocalizedStrings,
    onDismiss: () -> Unit
) {
    if (!state.visible) return
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            color = CardSurfaceElevated,
            shape = RoundedCornerShape(22.dp),
            border = BorderStroke(1.5.dp, EmeraldNeon),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(22.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(
                    imageVector = Icons.Default.CheckCircle,
                    contentDescription = strings.successTitle,
                    tint = EmeraldNeon,
                    modifier = Modifier.size(58.dp)
                )
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = state.title.ifBlank { strings.successTitle },
                    style = MaterialTheme.typography.headlineSmall,
                    color = TextPrimary
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = state.message,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(18.dp))
                Button(
                    onClick = onDismiss,
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldNeon),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("success_ok_button")
                ) {
                    Text(strings.ok, color = DeepSpaceBg, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ArOverlaysBottomSheet(
    config: OverlayConfig,
    strings: LocalizedStrings,
    onUpdate: (OverlayConfig) -> Unit,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = CardSurfaceElevated,
        contentColor = TextPrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 12.dp)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = CyanNeon)
                Spacer(modifier = Modifier.width(8.dp))
                Text(strings.overlaysEffects, style = MaterialTheme.typography.titleMedium)
            }
            OverlaySwitchRow(strings.holographicRing, config.holographicRing) {
                onUpdate(config.copy(holographicRing = it))
            }
            OverlaySwitchRow(strings.neonGrid, config.neonGrid) {
                onUpdate(config.copy(neonGrid = it))
            }
            OverlaySwitchRow(strings.starfield, config.starfield) {
                onUpdate(config.copy(starfield = it))
            }
            OverlaySwitchRow(strings.floorShadow, config.floorShadow) {
                onUpdate(config.copy(floorShadow = it))
            }
            OverlaySwitchRow(strings.rimGlow, config.rimGlow) {
                onUpdate(config.copy(rimGlow = it))
            }
            OverlaySwitchRow(strings.strongCutout, config.strongCutout) {
                onUpdate(config.copy(strongCutout = it))
            }
            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}

@Composable
private fun OverlaySwitchRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(CardSurface)
            .padding(horizontal = 14.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodyLarge, color = TextPrimary)
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(checkedThumbColor = DeepSpaceBg, checkedTrackColor = CyanNeon)
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ImportModelBottomSheet(
    strings: LocalizedStrings,
    onPickPhoto: () -> Unit,
    onPick3dModel: () -> Unit,
    onLoadUrl: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var urlText by remember { mutableStateOf("") }
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = CardSurfaceElevated,
        contentColor = TextPrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 12.dp)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(strings.importTitle, style = MaterialTheme.typography.titleMedium, color = CyanNeon)

            Button(
                onClick = onPickPhoto,
                colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("pick_photo_2d3d_button")
            ) {
                Icon(Icons.Default.PhotoLibrary, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text(strings.pickImage2d)
            }

            Button(
                onClick = onPick3dModel,
                colors = ButtonDefaults.buttonColors(containerColor = PurpleNeon),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("pick_model_3d_button")
            ) {
                Icon(Icons.Default.Widgets, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text(strings.pickModel3d)
            }

            OutlinedTextField(
                value = urlText,
                onValueChange = { urlText = it },
                label = { Text(strings.loadFromUrl) },
                placeholder = { Text(strings.enterUrlHint) },
                leadingIcon = { Icon(Icons.Default.Link, contentDescription = null, tint = CyanNeon) },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("import_url_input")
            )

            Button(
                onClick = { onLoadUrl(urlText) },
                colors = ButtonDefaults.buttonColors(containerColor = EmeraldNeon),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("import_url_submit_button")
            ) {
                Text(strings.urlAction, color = DeepSpaceBg, fontWeight = FontWeight.Bold)
            }
            Spacer(modifier = Modifier.height(10.dp))
        }
    }
}
