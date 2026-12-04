package com.mt3d.camera.ui

import android.app.Activity
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.view.PreviewView
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.ScreenRotation
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.mt3d.camera.model.DisplayMode
import com.mt3d.camera.model.FoodDrinkItem
import com.mt3d.camera.model.InteractionAction
import com.mt3d.camera.model.MainUiState
import com.mt3d.camera.model.SpecimenCategory
import com.mt3d.camera.viewmodel.StudioViewModel
import kotlin.math.roundToInt

@Composable
fun MT3DCameraRoot(viewModel: StudioViewModel) {
    val uiState by viewModel.uiState.collectAsState()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF090D16))
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
    ) {
        when (uiState.currentScreen) {
            "import_2d" -> ImportAnd2DTo3DScreen(
                uiState = uiState,
                onBackHome = { viewModel.navigateTo("studio") },
                onImportUri = { viewModel.importFromUri(it) },
                onImportUrl = { viewModel.importFromUrl(it) },
                onRebuildOnline = { viewModel.rebuildSpecimenOnline() }
            )
            "diagnostics" -> DiagnosticsAndModesScreen(
                uiState = uiState,
                onBackHome = { viewModel.navigateTo("studio") },
                onScaleChange = { viewModel.updateScale(it) },
                onRoughnessChange = { viewModel.updateRoughness(it) },
                onIpdChange = { viewModel.updateIpd(it) }
            )
            else -> MainInteractiveViewportScreen(
                uiState = uiState,
                viewModel = viewModel
            )
        }
    }
}

@Composable
private fun MainInteractiveViewportScreen(
    uiState: MainUiState,
    viewModel: StudioViewModel
) {
    val context = LocalContext.current
    val activity = context as? Activity

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        // Top bar: Home + Modes + Auto-Rotate + 2D->3D + Online Rebuild + Settings
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedButton(
                onClick = { viewModel.navigateTo("studio") },
                modifier = Modifier.height(36.dp)
            ) {
                Icon(Icons.Default.Home, contentDescription = "الرئيسية", modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("الرئيسية", fontSize = 11.sp, maxLines = 1)
            }

            DisplayMode.entries.forEach { mode ->
                FilterChip(
                    selected = uiState.displayMode == mode,
                    onClick = { viewModel.setDisplayMode(mode) },
                    label = { Text(mode.label, fontWeight = FontWeight.Bold, fontSize = 12.sp) }
                )
            }

            OutlinedButton(
                onClick = { viewModel.cycleOrientation(activity) },
                modifier = Modifier.height(36.dp)
            ) {
                Icon(Icons.Default.ScreenRotation, contentDescription = "استدارة", modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text(uiState.orientationMode.label, fontSize = 11.sp, maxLines = 1)
            }

            OutlinedButton(
                onClick = { viewModel.navigateTo("import_2d") },
                modifier = Modifier.height(36.dp)
            ) {
                Icon(Icons.Default.Image, contentDescription = "2D->3D", modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("2D→3D", fontSize = 11.sp, maxLines = 1)
            }

            OutlinedButton(
                onClick = { viewModel.rebuildSpecimenOnline() },
                modifier = Modifier.height(36.dp)
            ) {
                Icon(Icons.Default.CloudSync, contentDescription = "اتصال مباشر", modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text(if (uiState.isRebuildingOnline) "جارٍ..." else "تحديث 3D", fontSize = 11.sp, maxLines = 1)
            }

            OutlinedButton(
                onClick = { viewModel.navigateTo("diagnostics") },
                modifier = Modifier.height(36.dp)
            ) {
                Icon(Icons.Default.Tune, contentDescription = "ضبط", modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("ضبط", fontSize = 11.sp, maxLines = 1)
            }
        }

        val bannerText = uiState.errorBanner ?: uiState.statusBanner
        if (bannerText != null) {
            val isErr = uiState.errorBanner != null
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .background(if (isErr) Color(0xFF4C1D24) else Color(0xFF13263A))
                    .clickable { viewModel.clearBanners() }
                    .padding(horizontal = 10.dp, vertical = 6.dp)
            ) {
                Text(
                    text = bannerText,
                    color = if (isErr) Color(0xFFFFB4BC) else Color(0xFF9BE7FF),
                    fontSize = 11.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        // Viewport
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .padding(vertical = 6.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(if (uiState.displayMode == DisplayMode.MODE_3D) Color(0xFF101827) else Color(0xFF070B12))
                .border(1.dp, Color(0xFF23304A), RoundedCornerShape(14.dp))
                .pointerInput(uiState.displayMode) {
                    detectDragGestures { change, dragAmount ->
                        change.consume()
                        viewModel.applyGestureOrDragForce(dragAmount.x, dragAmount.y)
                    }
                }
        ) {
            if (uiState.displayMode == DisplayMode.MODE_AR || uiState.displayMode == DisplayMode.MODE_4D) {
                AndroidView(
                    factory = { ctx ->
                        PreviewView(ctx).apply { scaleType = PreviewView.ScaleType.FILL_CENTER }
                    },
                    modifier = Modifier.fillMaxSize()
                )
            }

            if (uiState.displayMode == DisplayMode.MODE_VR) {
                Row(modifier = Modifier.fillMaxSize()) {
                    EyeViewport(Modifier.weight(1f).fillMaxSize(), "L-Eye", uiState)
                    Box(Modifier.width(2.dp).fillMaxSize().background(Color(0xFF4F8CFF)))
                    EyeViewport(Modifier.weight(1f).fillMaxSize(), "R-Eye", uiState)
                }
            } else {
                EyeViewport(Modifier.fillMaxSize(), uiState.displayMode.label, uiState)
            }

            // Active food/drink emoji approaching subject during Feed or Drink
            if (uiState.activeAction == InteractionAction.FEED || uiState.activeAction == InteractionAction.DRINK) {
                Box(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .offset {
                            IntOffset(
                                x = ((uiState.physics.posX * 110f) + uiState.physics.propOffsetX).roundToInt(),
                                y = ((uiState.physics.posY * 110f) + uiState.physics.propOffsetY - 68f).roundToInt()
                            )
                        }
                        .clip(CircleShape)
                        .background(Color(0xCC1E293B))
                        .padding(8.dp)
                ) {
                    Text(text = uiState.selectedConsumable.emoji, fontSize = 24.sp)
                }
            }

            Column(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(10.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color(0xAA0C1322))
                    .padding(horizontal = 8.dp, vertical = 5.dp)
            ) {
                Text(
                    text = "${uiState.selectedSpecimen.name} • ${uiState.displayMode.label} • ${uiState.orientationMode.label}",
                    color = Color.White,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Text(text = uiState.actionStatusText, color = Color(0xFFA5C4F9), fontSize = 10.sp)
                Text(text = uiState.lastAudioEvent, color = Color(0xFF86EFAC), fontSize = 10.sp)
            }
        }

        // Food & Drink Emojis Bar + Specimen Categories + PBR Colors
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            FoodDrinkItem.entries.forEach { item ->
                FilterChip(
                    selected = uiState.selectedConsumable == item &&
                        (uiState.activeAction == InteractionAction.FEED || uiState.activeAction == InteractionAction.DRINK),
                    onClick = { viewModel.consumeItem(item) },
                    label = { Text("${item.emoji} ${item.label}", fontSize = 11.sp) }
                )
            }

            SpecimenCategory.entries.forEach { cat ->
                FilterChip(
                    selected = uiState.selectedCategory == cat,
                    onClick = { viewModel.selectCategory(cat) },
                    label = { Text(cat.label, fontSize = 11.sp) }
                )
            }

            listOf(Color(0xFFE64A33), Color(0xFF1F8A70), Color(0xFF3B82F6), Color(0xFFF59E0B), Color(0xFFA855F7)).forEach { swatch ->
                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .clip(CircleShape)
                        .background(swatch)
                        .border(2.dp, Color.White, CircleShape)
                        .clickable { viewModel.updateTintColor(swatch) }
                )
            }
        }

        Spacer(Modifier.height(4.dp))

        // Action Buttons (Feed, Drink, Shake, Tickle, Listen) with emojis
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            listOf(
                InteractionAction.FEED,
                InteractionAction.DRINK,
                InteractionAction.SHAKE,
                InteractionAction.TICKLE,
                InteractionAction.LISTEN
            ).forEach { act ->
                OutlinedButton(
                    onClick = { viewModel.triggerAction(act) },
                    modifier = Modifier.height(36.dp)
                ) {
                    Text("${act.emoji} ${act.label}", fontSize = 12.sp)
                }
            }
        }

        Spacer(Modifier.height(6.dp))

        // Composite Photo & Video Capture
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Button(
                onClick = { viewModel.capturePhotoNow() },
                modifier = Modifier.weight(1f).height(42.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2563EB))
            ) {
                Icon(Icons.Default.CameraAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("تصوير مدمج", fontSize = 12.sp)
            }

            Button(
                onClick = { viewModel.toggleCompositeVideoRecording() },
                modifier = Modifier.weight(1f).height(42.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (uiState.isRecording) Color(0xFFDC2626) else Color(0xFF0F766E)
                )
            ) {
                Icon(Icons.Default.Videocam, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(
                    text = if (uiState.isRecording) "إيقاف (${uiState.recordingSeconds}ث)" else "تسجيل فيديو",
                    fontSize = 12.sp
                )
            }
        }
    }
}

@Composable
private fun EyeViewport(
    modifier: Modifier,
    eyeLabel: String,
    uiState: MainUiState
) {
    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        val offsetX = (uiState.physics.posX * 110f).roundToInt()
        val offsetY = (uiState.physics.posY * 110f).roundToInt()

        Box(
            modifier = Modifier
                .offset { IntOffset(offsetX, offsetY) }
                .graphicsLayer {
                    rotationX = uiState.physics.rotX
                    rotationY = uiState.physics.rotY
                    rotationZ = uiState.physics.rotZ
                    scaleX = uiState.physics.scaleFactor * (1f + uiState.physics.mouthOpenProgress * 0.08f)
                    scaleY = uiState.physics.scaleFactor * (1f - uiState.physics.mouthOpenProgress * 0.05f)
                }
                .size(112.dp)
                .clip(RoundedCornerShape(26.dp))
                .background(uiState.material.tintColor)
                .border(2.dp, Color.White.copy(alpha = 0.65f), RoundedCornerShape(26.dp)),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = uiState.selectedSpecimen.name.take(12),
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp
                )
                Text(
                    text = "$eyeLabel • ${uiState.activeAction.emoji} ${uiState.activeAction.label}",
                    color = Color.White.copy(alpha = 0.9f),
                    fontSize = 10.sp
                )
            }
        }
    }
}

@Composable
private fun ImportAnd2DTo3DScreen(
    uiState: MainUiState,
    onBackHome: () -> Unit,
    onImportUri: (Uri) -> Unit,
    onImportUrl: (String) -> Unit,
    onRebuildOnline: () -> Unit
) {
    var urlInput by remember { mutableStateOf("") }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) onImportUri(uri)
    }

    Column(
        modifier = Modifier.fillMaxSize().padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("فصل الخلفية وتحويل 2D → 3D والإنترنت", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 15.sp)
            OutlinedButton(onClick = onBackHome) {
                Icon(Icons.Default.Home, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("الرئيسية")
            }
        }

        Button(onClick = { picker.launch("image/*") }, modifier = Modifier.fillMaxWidth()) {
            Text("اختيار صورة من الهاتف (PNG / JPEG / WEBP)")
        }

        OutlinedTextField(
            value = urlInput,
            onValueChange = { urlInput = it },
            label = { Text("رابط صورة أو نموذج من الإنترنت (HTTP / HTTPS)") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        Button(onClick = { onImportUrl(urlInput) }, modifier = Modifier.fillMaxWidth()) {
            Text("جلب من الرابط + عزل الخلفية + تحويل 3D")
        }

        OutlinedButton(onClick = onRebuildOnline, modifier = Modifier.fillMaxWidth()) {
            Text(if (uiState.isRebuildingOnline) "جارٍ الاتصال بالإنترنت..." else "إعادة بناء / مزامنة المجسم مباشرة عبر الإنترنت")
        }

        uiState.lastImportResult?.let { res ->
            Card(
                colors = CardDefaults.cardColors(containerColor = Color(0xFF131C2E)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("المصدر: ${res.sourceLabel}", color = Color.White, fontSize = 12.sp)
                    Text("الصيغة: ${res.detectedFormat} | الأبعاد: ${res.widthPx}×${res.heightPx}", color = Color(0xFFA5C4F9), fontSize = 12.sp)
                    Text("عزل الخلفية: ${if (res.backgroundRemoved) "نعم" else "لا"} | شبكة 3D: ${res.meshVertexCount} رأس", color = Color(0xFF86EFAC), fontSize = 12.sp)
                    Text(res.message, color = if (res.isError) Color(0xFFFFB4BC) else Color.White, fontSize = 12.sp)
                }
            }
        }
    }
}

@Composable
private fun DiagnosticsAndModesScreen(
    uiState: MainUiState,
    onBackHome: () -> Unit,
    onScaleChange: (Float) -> Unit,
    onRoughnessChange: (Float) -> Unit,
    onIpdChange: (Float) -> Unit
) {
    Column(
        modifier = Modifier.fillMaxSize().padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("معايرة PBR و VR IPD والفيزياء", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp)
            OutlinedButton(onClick = onBackHome) {
                Icon(Icons.Default.Home, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("الرئيسية")
            }
        }

        Text("المقياس: ${String.format("%.2f", uiState.physics.scaleFactor)}x", color = Color.White)
        Slider(value = uiState.physics.scaleFactor, onValueChange = onScaleChange, valueRange = 0.4f..2.2f)

        Text("خشونة الخامة (Roughness): ${String.format("%.2f", uiState.material.roughness)}", color = Color.White)
        Slider(value = uiState.material.roughness, onValueChange = onRoughnessChange, valueRange = 0.05f..1.0f)

        Text("تباعد عدستي VR (IPD): ${String.format("%.3f", uiState.physics.ipdMeters)}m", color = Color.White)
        Slider(value = uiState.physics.ipdMeters, onValueChange = onIpdChange, valueRange = 0.052f..0.076f)
    }
}

