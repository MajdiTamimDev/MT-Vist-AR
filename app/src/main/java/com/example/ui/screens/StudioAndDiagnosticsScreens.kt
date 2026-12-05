package com.example.ui.screens

import android.graphics.Bitmap
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Redo
import androidx.compose.material.icons.automirrored.filled.RotateRight
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Flip
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.ViewInAr
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.assets.AssetInspection
import com.example.core.DeviceCapabilities
import com.example.core.LogEntry
import com.example.image.ImageAdjustments
import com.example.localization.LocalizedStrings
import com.example.model.AppLanguage
import com.example.model.CatalogEntity
import com.example.projects.SceneProject
import com.example.ui.components.EntityIconMapper
import com.example.ui.components.NeonTopBanner
import com.example.ui.theme.AmberGlow
import com.example.ui.theme.CoralDanger
import com.example.ui.theme.CyanNeon
import com.example.ui.theme.DeepSpaceBg
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.EmeraldNeon
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.PurpleNeon

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PhotoStudioScreen(
    previewBitmap: Bitmap?,
    depthBitmap: Bitmap?,
    adjustments: ImageAdjustments,
    canUndoRedo: Pair<Boolean, Boolean>,
    strings: LocalizedStrings,
    onBackHome: () -> Unit,
    onPickPhoto: () -> Unit,
    onAdjustmentsChange: (ImageAdjustments) -> Unit,
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    onAiEnhance: () -> Unit,
    onAiDepthMap: () -> Unit,
    onSaveToGallery: () -> Unit,
    onExportGlbRelief: () -> Unit
) {
    BackHandler { onBackHome() }
    var showDepthOverlay by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        NeonTopBanner(
            title = strings.studioTitle,
            showHomeButton = true,
            onHomeClick = onBackHome,
            trailingContent = {
                Row {
                    IconButton(onClick = onUndo, enabled = canUndoRedo.first) {
                        Icon(
                            Icons.AutoMirrored.Filled.Undo,
                            contentDescription = strings.undo,
                            tint = if (canUndoRedo.first) CyanNeon else Color.Gray
                        )
                    }
                    IconButton(onClick = onRedo, enabled = canUndoRedo.second) {
                        Icon(
                            Icons.AutoMirrored.Filled.Redo,
                            contentDescription = strings.redo,
                            tint = if (canUndoRedo.second) CyanNeon else Color.Gray
                        )
                    }
                }
            }
        )

        Surface(
            color = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(18.dp),
            border = BorderStroke(1.2.dp, CyanNeon.copy(alpha = 0.5f)),
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        ) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                val activeBmp = if (showDepthOverlay && depthBitmap != null) depthBitmap else previewBitmap
                if (activeBmp != null) {
                    Image(
                        bitmap = activeBmp.asImageBitmap(),
                        contentDescription = strings.studioTitle,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxSize().padding(8.dp)
                    )
                } else {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Icon(Icons.Default.AddPhotoAlternate, contentDescription = null, tint = CyanNeon, modifier = Modifier.size(56.dp))
                        Button(
                            onClick = onPickPhoto,
                            colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue),
                            modifier = Modifier.testTag("studio_pick_photo_btn")
                        ) {
                            Text(strings.pickPhotoToEdit)
                        }
                    }
                }
            }
        }

        if (previewBitmap != null) {
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                OutlinedButton(onClick = onPickPhoto) {
                    Icon(Icons.Default.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(strings.pickPhotoToEdit)
                }
                OutlinedButton(
                    onClick = { onAdjustmentsChange(adjustments.copy(rotationDeg = (adjustments.rotationDeg + 90) % 360)) }
                ) {
                    Icon(Icons.AutoMirrored.Filled.RotateRight, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(strings.rotate90)
                }
                OutlinedButton(
                    onClick = { onAdjustmentsChange(adjustments.copy(flipHorizontal = !adjustments.flipHorizontal)) }
                ) {
                    Icon(Icons.Default.Flip, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(strings.flipH)
                }
                Button(
                    onClick = onAiEnhance,
                    colors = ButtonDefaults.buttonColors(containerColor = PurpleNeon)
                ) {
                    Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(strings.aiEnhance)
                }
                Button(
                    onClick = {
                        onAiDepthMap()
                        showDepthOverlay = !showDepthOverlay
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = if (showDepthOverlay) GoldAccent else ElectricBlue)
                ) {
                    Icon(Icons.Default.Layers, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(strings.aiDepthMap, color = if (showDepthOverlay) DeepSpaceBg else Color.White)
                }
            }

            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, CyanNeon.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                    StudioSliderRow(strings.brightness, adjustments.brightness, -80f..80f) {
                        onAdjustmentsChange(adjustments.copy(brightness = it))
                    }
                    StudioSliderRow(strings.contrast, adjustments.contrast, 0.5f..1.8f) {
                        onAdjustmentsChange(adjustments.copy(contrast = it))
                    }
                    StudioSliderRow(strings.saturation, adjustments.saturation, 0f..2f) {
                        onAdjustmentsChange(adjustments.copy(saturation = it))
                    }
                    StudioSliderRow(strings.sharpen, adjustments.sharpen, 0f..1f) {
                        onAdjustmentsChange(adjustments.copy(sharpen = it))
                    }
                    StudioSliderRow(strings.vignette, adjustments.vignette, 0f..0.75f) {
                        onAdjustmentsChange(adjustments.copy(vignette = it))
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                Button(
                    onClick = onSaveToGallery,
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldNeon),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Default.Save, contentDescription = null, tint = DeepSpaceBg)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(strings.saveEdited, color = DeepSpaceBg, fontWeight = FontWeight.Bold)
                }
                Button(
                    onClick = onExportGlbRelief,
                    colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Default.ViewInAr, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(strings.exportGlbRelief)
                }
            }
        }
    }
}

@Composable
private fun StudioSliderRow(
    label: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit
) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
        Text(label, style = MaterialTheme.typography.labelSmall, modifier = Modifier.width(88.dp))
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = range,
            colors = SliderDefaults.colors(thumbColor = GoldAccent, activeTrackColor = CyanNeon),
            modifier = Modifier.weight(1f).height(28.dp)
        )
    }
}

@Composable
fun ProjectsLibraryScreen(
    projects: List<SceneProject>,
    entities: List<CatalogEntity>,
    lastInspection: AssetInspection?,
    language: AppLanguage,
    strings: LocalizedStrings,
    onBackHome: () -> Unit,
    onSaveCurrentProject: (String) -> Unit,
    onLoadProject: (SceneProject) -> Unit,
    onDeleteProject: (String) -> Unit,
    onOpenEntity: (CatalogEntity) -> Unit
) {
    BackHandler { onBackHome() }
    var searchQuery by remember { mutableStateOf("") }
    var projectNameInput by remember { mutableStateOf("") }

    val filteredEntities = remember(entities, searchQuery) {
        if (searchQuery.isBlank()) entities
        else entities.filter {
            it.localizedName(language).contains(searchQuery, ignoreCase = true) ||
                it.category.name.contains(searchQuery, ignoreCase = true)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        NeonTopBanner(title = strings.projectsTitle, showHomeButton = true, onHomeClick = onBackHome)

        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = projectNameInput,
                onValueChange = { projectNameInput = it },
                placeholder = { Text(strings.saveCurrentProject) },
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
            Button(
                onClick = {
                    onSaveCurrentProject(projectNameInput)
                    projectNameInput = ""
                },
                colors = ButtonDefaults.buttonColors(containerColor = EmeraldNeon),
                modifier = Modifier.testTag("save_project_btn")
            ) {
                Icon(Icons.Default.BookmarkAdd, contentDescription = strings.saveCurrentProject, tint = DeepSpaceBg)
            }
        }

        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            placeholder = { Text(strings.searchPlaceholder) },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = CyanNeon) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        if (lastInspection != null) {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, if (lastInspection.valid) EmeraldNeon else CoralDanger),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text(
                        text = "${lastInspection.kind.uppercase()} Inspection",
                        style = MaterialTheme.typography.labelLarge,
                        color = if (lastInspection.valid) EmeraldNeon else CoralDanger
                    )
                    Text(lastInspection.summary, style = MaterialTheme.typography.bodySmall)
                }
            }
        }

        LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(projects, key = { it.id }) { proj ->
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.55f)),
                    modifier = Modifier.fillMaxWidth().clickable { onLoadProject(proj) }
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(proj.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Text(
                                "${proj.entityId} • ${proj.viewMode.label} • Scale ${String.format("%.2f", proj.modelScale)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = CyanNeon
                            )
                        }
                        IconButton(onClick = { onDeleteProject(proj.id) }) {
                            Icon(Icons.Default.Delete, contentDescription = "Delete", tint = CoralDanger)
                        }
                    }
                }
            }

            items(filteredEntities, key = { it.id }) { ent ->
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, CyanNeon.copy(alpha = 0.3f)),
                    modifier = Modifier.fillMaxWidth().clickable { onOpenEntity(ent) }
                ) {
                    Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = EntityIconMapper.iconForKey(ent.iconKey),
                            contentDescription = ent.localizedName(language),
                            tint = CyanNeon,
                            modifier = Modifier.size(28.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(ent.localizedName(language), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Text(ent.inspectionSummary ?: ent.localizedFact(language), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun DiagnosticsScreen(
    capabilities: DeviceCapabilities,
    logs: List<LogEntry>,
    strings: LocalizedStrings,
    onBackHome: () -> Unit,
    onClearLogs: () -> Unit
) {
    BackHandler { onBackHome() }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        NeonTopBanner(
            title = strings.diagnosticsTitle,
            showHomeButton = true,
            onHomeClick = onBackHome,
            trailingContent = {
                OutlinedButton(onClick = onClearLogs) { Text("Clear", color = CyanNeon) }
            }
        )

        Surface(
            color = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, CyanNeon.copy(alpha = 0.45f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(capabilities.arModeStatus, style = MaterialTheme.typography.titleSmall, color = GoldAccent, fontWeight = FontWeight.Bold)
                CapabilityRow("CameraX Hardware", capabilities.hasCamera)
                CapabilityRow("ARCore Hardware Feature", capabilities.hasArCoreFeature)
                CapabilityRow("VR Rotation Vector (3DoF)", capabilities.hasRotationVector)
                CapabilityRow("Linear Acceleration (Newton)", capabilities.hasLinearAcceleration)
                CapabilityRow("Gyroscope", capabilities.hasGyroscope)
            }
        }

        LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            items(logs) { log ->
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp))
                ) {
                    Row(modifier = Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text("[${log.formattedTime()}]", style = MaterialTheme.typography.labelSmall, color = CyanNeon)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("${log.tag}: ${log.message}", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
    }
}

@Composable
private fun CapabilityRow(label: String, supported: Boolean) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = if (supported) Icons.Default.CheckCircle else Icons.Default.Warning,
                contentDescription = null,
                tint = if (supported) EmeraldNeon else AmberGlow,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = if (supported) "Ready" else "Fallback",
                style = MaterialTheme.typography.labelMedium,
                color = if (supported) EmeraldNeon else AmberGlow
            )
        }
    }
}
