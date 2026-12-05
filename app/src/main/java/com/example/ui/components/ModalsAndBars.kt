package com.example.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Cameraswitch
import androidx.compose.material.icons.filled.CenterFocusStrong
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CollectionsBookmark
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.FiberManualRecord
import androidx.compose.material.icons.filled.FlashOff
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material.icons.filled.ViewInAr
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material.icons.filled.Widgets
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.LocalMinimumInteractiveComponentSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import com.example.data.CatalogRepository
import com.example.engine4d.TimelineState
import com.example.localization.LocalizedStrings
import com.example.model.AppLanguage
import com.example.model.CameraControlsState
import com.example.model.CatalogEntity
import com.example.model.EntityAction
import com.example.model.InteractiveItem
import com.example.model.InteractiveItemGroup
import com.example.model.MainTab
import com.example.model.MaterialStyleConfig
import com.example.model.OverlayConfig
import com.example.model.ProcessModalState
import com.example.model.SuccessModalState
import com.example.model.ViewMode
import com.example.model.VrConfig
import com.example.ui.theme.AmberGlow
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
import com.example.ui.theme.TextSecondary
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
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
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
            Spacer(modifier = Modifier.width(8.dp))
        }

        Column(modifier = Modifier.weight(1f)) {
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

        trailingContent()
    }
}

enum class DockSlot {
    MODES,
    INTERACT,
    CAPTURE,
    LIBRARY
}

private data class CompactDockItem(
    val slot: DockSlot,
    val label: String,
    val icon: ImageVector,
    val accent: Color,
    val badge: String? = null
)

@Composable
fun MtBottomDock(
    currentTab: MainTab,
    viewMode: ViewMode,
    isRecording: Boolean,
    recordingSeconds: Int,
    showModesSheet: Boolean,
    showInteractSheet: Boolean,
    showCaptureSheet: Boolean,
    strings: LocalizedStrings,
    onOpenModes: () -> Unit,
    onOpenInteract: () -> Unit,
    onCaptureAction: () -> Unit,
    onOpenLibrary: () -> Unit
) {
    val isLibraryActive = currentTab == MainTab.LIBRARY ||
        currentTab == MainTab.GALLERY ||
        currentTab == MainTab.FAVORITES ||
        currentTab == MainTab.GAMES

    val items = listOf(
        CompactDockItem(
            slot = DockSlot.MODES,
            label = strings.modesTab,
            icon = Icons.Default.ViewInAr,
            accent = CyanNeon,
            badge = viewMode.label
        ),
        CompactDockItem(
            slot = DockSlot.INTERACT,
            label = strings.interactTab,
            icon = Icons.Default.TouchApp,
            accent = GoldAccent
        ),
        CompactDockItem(
            slot = DockSlot.CAPTURE,
            label = if (isRecording) "${strings.stopRecord} ${recordingSeconds}s" else strings.captureTab,
            icon = if (isRecording) Icons.Default.Stop else Icons.Default.PhotoCamera,
            accent = if (isRecording) CoralDanger else EmeraldNeon
        ),
        CompactDockItem(
            slot = DockSlot.LIBRARY,
            label = strings.libraryTab,
            icon = Icons.Default.CollectionsBookmark,
            accent = PurpleNeon
        )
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
                .padding(horizontal = 8.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            items.forEach { item ->
                val selected = when (item.slot) {
                    DockSlot.MODES -> showModesSheet || (currentTab == MainTab.VIEW_3D && !showInteractSheet && !showCaptureSheet)
                    DockSlot.INTERACT -> showInteractSheet
                    DockSlot.CAPTURE -> showCaptureSheet || isRecording
                    DockSlot.LIBRARY -> isLibraryActive
                }
                val clickAction = when (item.slot) {
                    DockSlot.MODES -> onOpenModes
                    DockSlot.INTERACT -> onOpenInteract
                    DockSlot.CAPTURE -> onCaptureAction
                    DockSlot.LIBRARY -> onOpenLibrary
                }
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 52.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(
                            if (selected) item.accent.copy(alpha = 0.22f)
                            else Color.Transparent
                        )
                        .border(
                            width = if (selected) 1.2.dp else 0.dp,
                            color = if (selected) item.accent else Color.Transparent,
                            shape = RoundedCornerShape(14.dp)
                        )
                        .clickable(onClick = clickAction)
                        .padding(horizontal = 4.dp, vertical = 6.dp)
                        .testTag("dock_${item.slot.name.lowercase()}")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = item.icon,
                            contentDescription = item.label,
                            tint = if (selected) item.accent else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                        if (item.badge != null) {
                            Surface(
                                color = item.accent.copy(alpha = 0.2f),
                                shape = RoundedCornerShape(6.dp),
                                border = BorderStroke(0.8.dp, item.accent.copy(alpha = 0.7f))
                            ) {
                                Text(
                                    text = item.badge,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = item.accent,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = item.label,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (selected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ModesBottomSheet(
    viewMode: ViewMode,
    overlayConfig: OverlayConfig,
    materialStyle: MaterialStyleConfig,
    vrConfig: VrConfig,
    timelineState: TimelineState,
    cameraControls: CameraControlsState,
    cameraZoom: Float,
    strings: LocalizedStrings,
    onSelectMode: (ViewMode) -> Unit,
    onUpdateOverlays: (OverlayConfig) -> Unit,
    onMaterialStyleChange: (MaterialStyleConfig) -> Unit,
    onVrConfigChange: (VrConfig) -> Unit,
    onVrRecenter: () -> Unit,
    onToggleTimelinePlay: () -> Unit,
    onScrubTimeline: (Float) -> Unit,
    onCycleTimelineSpeed: () -> Unit,
    onToggleCameraLens: () -> Unit,
    onToggleFlash: () -> Unit,
    onCameraZoomChange: (Float) -> Unit,
    onResetView: () -> Unit,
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
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(strings.modesTab, style = MaterialTheme.typography.titleMedium, color = CyanNeon, fontWeight = FontWeight.Bold)
                OutlinedButton(
                    onClick = {
                        onResetView()
                        onDismiss()
                    },
                    border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.7f)),
                    modifier = Modifier.testTag("sheet_reset_view_btn")
                ) {
                    Icon(Icons.Default.Refresh, contentDescription = strings.reset, tint = GoldAccent, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(strings.reset, style = MaterialTheme.typography.labelSmall, color = GoldAccent)
                }
            }

            // 5 fixed mode pills in a single non-scrolling row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                ViewMode.entries.forEach { mode ->
                    val selected = viewMode == mode
                    Surface(
                        color = if (selected) GoldAccent else CardSurface,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, if (selected) GoldAccent else CyanNeon.copy(alpha = 0.45f)),
                        modifier = Modifier
                            .weight(1f)
                            .clickable { onSelectMode(mode) }
                            .testTag("mode_pill_${mode.jsName}")
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(vertical = 10.dp)) {
                            Text(
                                text = mode.label,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (selected) DeepSpaceBg else TextPrimary,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            // Context controls based on active mode
            if (viewMode == ViewMode.AR || viewMode == ViewMode.MODE_4D) {
                Surface(
                    color = CardSurface,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, EmeraldNeon.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedButton(
                                onClick = onToggleCameraLens,
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Default.Cameraswitch, contentDescription = null, tint = CyanNeon, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(strings.switchCameraLabel, style = MaterialTheme.typography.labelSmall, color = TextPrimary)
                            }
                            OutlinedButton(
                                onClick = onToggleFlash,
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    if (cameraControls.flashEnabled) Icons.Default.FlashOn else Icons.Default.FlashOff,
                                    contentDescription = null,
                                    tint = if (cameraControls.flashEnabled) GoldAccent else TextSecondary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(strings.flashLabel, style = MaterialTheme.typography.labelSmall, color = TextPrimary)
                            }
                        }
                        SheetSliderRow(strings.zoomLabel, cameraZoom, 0f..1f, onCameraZoomChange)
                    }
                }
            }

            if (viewMode == ViewMode.MODE_4D) {
                Surface(
                    color = CardSurface,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, EmeraldNeon.copy(alpha = 0.6f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        IconButton(onClick = onToggleTimelinePlay, modifier = Modifier.size(40.dp)) {
                            Icon(
                                if (timelineState.isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                contentDescription = if (timelineState.isPlaying) strings.timelinePause else strings.timelinePlay,
                                tint = EmeraldNeon
                            )
                        }
                        CompositionLocalProvider(LocalMinimumInteractiveComponentSize provides 24.dp) {
                            Slider(
                                value = timelineState.currentSec,
                                onValueChange = onScrubTimeline,
                                valueRange = 0f..timelineState.durationSec,
                                colors = SliderDefaults.colors(thumbColor = GoldAccent, activeTrackColor = EmeraldNeon),
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Surface(
                            color = ElectricBlue,
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.clickable(onClick = onCycleTimelineSpeed)
                        ) {
                            Text(
                                "${timelineState.speedMultiplier}x",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            }

            if (viewMode == ViewMode.VR) {
                Surface(
                    color = CardSurface,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, PurpleNeon.copy(alpha = 0.6f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Button(onClick = onVrRecenter, colors = ButtonDefaults.buttonColors(containerColor = PurpleNeon)) {
                                Icon(Icons.Default.CenterFocusStrong, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(strings.vrRecenter, style = MaterialTheme.typography.labelSmall)
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(strings.barrelLabel, style = MaterialTheme.typography.labelSmall, color = TextPrimary)
                                Spacer(modifier = Modifier.width(6.dp))
                                Switch(
                                    checked = vrConfig.barrelDistortion,
                                    onCheckedChange = { onVrConfigChange(vrConfig.copy(barrelDistortion = it)) }
                                )
                            }
                        }
                        SheetSliderRow(
                            "${strings.ipdLabel} ${(vrConfig.ipdMeters * 1000).toInt()}mm",
                            vrConfig.ipdMeters,
                            0.052f..0.076f
                        ) { onVrConfigChange(vrConfig.copy(ipdMeters = it)) }
                    }
                }
            }

            if (viewMode == ViewMode.MODE_3D_PLUS || viewMode == ViewMode.MODE_3D) {
                Surface(
                    color = CardSurface,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(strings.pbrControls, style = MaterialTheme.typography.labelLarge, color = GoldAccent, fontWeight = FontWeight.Bold)
                        SheetSliderRow(strings.scaleLabel, materialStyle.scale, 0.5f..1.8f) {
                            onMaterialStyleChange(materialStyle.copy(scale = it))
                        }
                        SheetSliderRow(strings.roughnessLabel, materialStyle.roughness, 0.05f..1.0f) {
                            onMaterialStyleChange(materialStyle.copy(roughness = it))
                        }
                        SheetSliderRow(strings.metallicLabel, materialStyle.metallic, 0f..1.0f) {
                            onMaterialStyleChange(materialStyle.copy(metallic = it))
                        }
                    }
                }
            }

            Text(strings.overlaysEffects, style = MaterialTheme.typography.labelLarge, color = CyanNeon, fontWeight = FontWeight.Bold)
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                maxItemsInEachRow = 2
            ) {
                CompactOverlayToggle(strings.holographicRing, overlayConfig.holographicRing, Modifier.weight(1f)) {
                    onUpdateOverlays(overlayConfig.copy(holographicRing = it))
                }
                CompactOverlayToggle(strings.neonGrid, overlayConfig.neonGrid, Modifier.weight(1f)) {
                    onUpdateOverlays(overlayConfig.copy(neonGrid = it))
                }
                CompactOverlayToggle(strings.starfield, overlayConfig.starfield, Modifier.weight(1f)) {
                    onUpdateOverlays(overlayConfig.copy(starfield = it))
                }
                CompactOverlayToggle(strings.floorShadow, overlayConfig.floorShadow, Modifier.weight(1f)) {
                    onUpdateOverlays(overlayConfig.copy(floorShadow = it))
                }
                CompactOverlayToggle(strings.rimGlow, overlayConfig.rimGlow, Modifier.weight(1f)) {
                    onUpdateOverlays(overlayConfig.copy(rimGlow = it))
                }
                CompactOverlayToggle(strings.strongCutout, overlayConfig.strongCutout, Modifier.weight(1f)) {
                    onUpdateOverlays(overlayConfig.copy(strongCutout = it))
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
        }
    }
}

@Composable
private fun CompactOverlayToggle(
    label: String,
    checked: Boolean,
    modifier: Modifier = Modifier,
    onCheckedChange: (Boolean) -> Unit
) {
    Surface(
        color = if (checked) ElectricBlue.copy(alpha = 0.25f) else CardSurface,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, if (checked) CyanNeon else Color.White.copy(alpha = 0.14f)),
        modifier = modifier.clickable { onCheckedChange(!checked) }
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Icon(
                imageVector = Icons.Default.CheckCircle,
                contentDescription = null,
                tint = if (checked) CyanNeon else TextSecondary.copy(alpha = 0.4f),
                modifier = Modifier.size(16.dp)
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun InteractAndImportBottomSheet(
    entities: List<CatalogEntity>,
    selectedEntity: CatalogEntity,
    selectedItem: InteractiveItem,
    selectedItemGroup: InteractiveItemGroup,
    favoriteIds: Set<String>,
    language: AppLanguage,
    strings: LocalizedStrings,
    onSelectEntity: (CatalogEntity) -> Unit,
    onToggleFavorite: (String) -> Unit,
    onSelectItemGroup: (InteractiveItemGroup) -> Unit,
    onSelectInteractiveItem: (InteractiveItem) -> Unit,
    onTriggerAction: (EntityAction) -> Unit,
    onPickPhoto: () -> Unit,
    onPick3dModel: () -> Unit,
    onLoadUrl: (String) -> Unit,
    onRebuildOnline: () -> Unit,
    onOpenPhotoStudio: () -> Unit,
    onDismiss: () -> Unit
) {
    var activeTab by remember { mutableIntStateOf(0) }
    var urlText by remember { mutableStateOf("") }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = CardSurfaceElevated,
        contentColor = TextPrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // 2-tab switcher inside sheet
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SheetTabPill(
                    label = strings.tabInteractionItems,
                    selected = activeTab == 0,
                    accent = GoldAccent,
                    modifier = Modifier.weight(1f).testTag("interact_sheet_tab_actions")
                ) { activeTab = 0 }
                SheetTabPill(
                    label = strings.tabImport2d3d,
                    selected = activeTab == 1,
                    accent = CyanNeon,
                    modifier = Modifier.weight(1f).testTag("interact_sheet_tab_import")
                ) { activeTab = 1 }
            }

            if (activeTab == 0) {
                // Active Entity Header + Favorite toggle
                Surface(
                    color = CardSurface,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, CyanNeon.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            PhotoAssetThumb(
                                photoAssetPath = selectedEntity.photoAssetPath,
                                fallbackIconKey = selectedEntity.iconKey,
                                contentDescription = selectedEntity.localizedName(language),
                                size = 40.dp,
                                borderColor = CyanNeon
                            )
                            Column {
                                Text(
                                    text = selectedEntity.localizedName(language),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = TextPrimary,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "${strings.massLabel}: ${selectedEntity.mass}kg",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = CyanNeon
                                )
                            }
                        }
                        val isFav = favoriteIds.contains(selectedEntity.id)
                        IconButton(
                            onClick = { onToggleFavorite(selectedEntity.id) },
                            modifier = Modifier.testTag("sheet_favorite_toggle")
                        ) {
                            Icon(
                                if (isFav) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                                contentDescription = strings.favorites,
                                tint = if (isFav) CoralDanger else TextSecondary
                            )
                        }
                    }
                }

                // Item group filter pills (3 equal fixed buttons)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(
                        InteractiveItemGroup.FOOD to strings.foodGroup,
                        InteractiveItemGroup.DRINK to strings.drinkGroup,
                        InteractiveItemGroup.ITEMS to strings.itemsGroup
                    ).forEach { (grp, title) ->
                        val sel = selectedItemGroup == grp
                        Surface(
                            color = if (sel) ElectricBlue else CardSurface,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, if (sel) CyanNeon else Color.White.copy(alpha = 0.14f)),
                            modifier = Modifier.weight(1f).clickable { onSelectItemGroup(grp) }
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(vertical = 8.dp)) {
                                Text(
                                    title,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (sel) Color.White else TextSecondary,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }

                // Wrapped grid of pictured Food/Drink/Items (no horizontal scroll!)
                val groupItems = CatalogRepository.interactiveItems.filter { it.group == selectedItemGroup }
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    groupItems.forEach { item ->
                        val active = item.id == selectedItem.id
                        Surface(
                            color = if (active) GoldAccent.copy(alpha = 0.22f) else CardSurface,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, if (active) GoldAccent else CyanNeon.copy(alpha = 0.3f)),
                            modifier = Modifier
                                .clickable { onSelectInteractiveItem(item) }
                                .testTag("item_chip_${item.id}")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                            ) {
                                PhotoAssetThumb(
                                    photoAssetPath = item.photoAssetPath,
                                    fallbackIconKey = item.iconKey,
                                    contentDescription = item.localizedName(language),
                                    size = 26.dp,
                                    borderColor = if (active) GoldAccent else CyanNeon
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(item.localizedName(language), style = MaterialTheme.typography.labelMedium, color = TextPrimary)
                            }
                        }
                    }
                }

                // 5 Action buttons (Feed, Drink, Shake, Tickle, Listen)
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ActionPill(Icons.Default.Restaurant, strings.feed, EmeraldNeon, "action_feed") { onTriggerAction(EntityAction.EAT) }
                    ActionPill(Icons.Default.WaterDrop, strings.drink, CyanNeon, "action_drink") { onTriggerAction(EntityAction.DRINK) }
                    ActionPill(Icons.Default.Bolt, strings.shake, AmberGlow, "action_shake") { onTriggerAction(EntityAction.SHAKE) }
                    ActionPill(Icons.Default.AutoAwesome, strings.tickle, PurpleNeon, "action_tickle") { onTriggerAction(EntityAction.TICKLE) }
                    ActionPill(Icons.AutoMirrored.Filled.VolumeUp, strings.listen, ElectricBlue, "action_listen") { onTriggerAction(EntityAction.LISTEN) }
                }

                // Quick entity wrap grid
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    entities.forEach { ent ->
                        val active = ent.id == selectedEntity.id
                        Surface(
                            color = if (active) ElectricBlue else CardSurface,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, if (active) GoldAccent else Color.White.copy(alpha = 0.14f)),
                            modifier = Modifier.clickable { onSelectEntity(ent) }
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                            ) {
                                PhotoAssetThumb(
                                    photoAssetPath = ent.photoAssetPath,
                                    fallbackIconKey = ent.iconKey,
                                    contentDescription = ent.localizedName(language),
                                    size = 22.dp,
                                    borderColor = if (active) GoldAccent else CyanNeon
                                )
                                Spacer(modifier = Modifier.width(5.dp))
                                Text(
                                    text = ent.localizedName(language),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextPrimary,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            } else {
                // Tab 2: Import, 2D -> 3D, Rebuild, Photo Studio
                Text(strings.importTitle, style = MaterialTheme.typography.titleSmall, color = CyanNeon, fontWeight = FontWeight.Bold)

                Button(
                    onClick = onPickPhoto,
                    colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue),
                    modifier = Modifier.fillMaxWidth().testTag("pick_photo_2d3d_button")
                ) {
                    Icon(Icons.Default.PhotoLibrary, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(strings.pickImage2d)
                }

                Button(
                    onClick = onPick3dModel,
                    colors = ButtonDefaults.buttonColors(containerColor = PurpleNeon),
                    modifier = Modifier.fillMaxWidth().testTag("pick_model_3d_button")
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
                    modifier = Modifier.fillMaxWidth().testTag("import_url_input")
                )

                Button(
                    onClick = { onLoadUrl(urlText) },
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldNeon),
                    modifier = Modifier.fillMaxWidth().testTag("import_url_submit_button")
                ) {
                    Text(strings.urlAction, color = DeepSpaceBg, fontWeight = FontWeight.Bold)
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            onRebuildOnline()
                            onDismiss()
                        },
                        border = BorderStroke(1.dp, CyanNeon),
                        modifier = Modifier.weight(1f).testTag("sheet_rebuild_btn")
                    ) {
                        Icon(Icons.Default.Sync, contentDescription = null, tint = CyanNeon, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(strings.rebuild3dOnline, style = MaterialTheme.typography.labelSmall, color = TextPrimary)
                    }
                    OutlinedButton(
                        onClick = {
                            onDismiss()
                            onOpenPhotoStudio()
                        },
                        border = BorderStroke(1.dp, GoldAccent),
                        modifier = Modifier.weight(1f).testTag("sheet_open_studio_btn")
                    ) {
                        Icon(Icons.Default.AutoFixHigh, contentDescription = null, tint = GoldAccent, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(strings.photoStudio, style = MaterialTheme.typography.labelSmall, color = GoldAccent)
                    }
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CaptureActionBottomSheet(
    isRecording: Boolean,
    recordingSeconds: Int,
    strings: LocalizedStrings,
    onCapturePhoto: () -> Unit,
    onToggleRecord: () -> Unit,
    onSaveProject: () -> Unit,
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
            Text(strings.captureTab, style = MaterialTheme.typography.titleMedium, color = EmeraldNeon, fontWeight = FontWeight.Bold)

            Button(
                onClick = {
                    onDismiss()
                    onCapturePhoto()
                },
                colors = ButtonDefaults.buttonColors(containerColor = EmeraldNeon),
                modifier = Modifier.fillMaxWidth().testTag("capture_composite_photo_btn")
            ) {
                Icon(Icons.Default.CameraAlt, contentDescription = null, tint = DeepSpaceBg)
                Spacer(modifier = Modifier.width(8.dp))
                Text(strings.capturePhotoLabel, color = DeepSpaceBg, fontWeight = FontWeight.Bold)
            }

            Button(
                onClick = {
                    onDismiss()
                    onToggleRecord()
                },
                colors = ButtonDefaults.buttonColors(containerColor = if (isRecording) CoralDanger else ElectricBlue),
                modifier = Modifier.fillMaxWidth().testTag("capture_record_video_btn")
            ) {
                Icon(if (isRecording) Icons.Default.Stop else Icons.Default.FiberManualRecord, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text(if (isRecording) "${strings.stopRecord} (${recordingSeconds}s)" else strings.record)
            }

            OutlinedButton(
                onClick = {
                    onDismiss()
                    onSaveProject()
                },
                border = BorderStroke(1.dp, GoldAccent),
                modifier = Modifier.fillMaxWidth().testTag("capture_save_project_btn")
            ) {
                Icon(Icons.Default.BookmarkAdd, contentDescription = null, tint = GoldAccent)
                Spacer(modifier = Modifier.width(8.dp))
                Text(strings.saveCurrentProject, color = GoldAccent)
            }
            Spacer(modifier = Modifier.height(6.dp))
        }
    }
}

@Composable
private fun SheetTabPill(
    label: String,
    selected: Boolean,
    accent: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        color = if (selected) accent else CardSurface,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, if (selected) accent else Color.White.copy(alpha = 0.16f)),
        modifier = modifier.clickable(onClick = onClick)
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(vertical = 10.dp, horizontal = 8.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = if (selected) DeepSpaceBg else TextPrimary,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun ActionPill(
    icon: ImageVector,
    label: String,
    accent: Color,
    tag: String,
    onClick: () -> Unit
) {
    Surface(
        color = accent.copy(alpha = 0.24f),
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, accent),
        modifier = Modifier.clickable(onClick = onClick).testTag(tag)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)
        ) {
            Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text(label, style = MaterialTheme.typography.labelLarge, color = TextPrimary, fontWeight = FontWeight.Bold)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SheetSliderRow(
    label: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit
) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = TextPrimary, modifier = Modifier.width(104.dp))
        CompositionLocalProvider(LocalMinimumInteractiveComponentSize provides 22.dp) {
            Slider(
                value = value,
                onValueChange = onValueChange,
                valueRange = range,
                colors = SliderDefaults.colors(thumbColor = GoldAccent, activeTrackColor = CyanNeon),
                modifier = Modifier.weight(1f).height(26.dp)
            )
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
