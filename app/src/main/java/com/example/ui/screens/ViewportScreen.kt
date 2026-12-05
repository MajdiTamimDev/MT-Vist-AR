package com.example.ui.screens

import android.Manifest
import android.annotation.SuppressLint
import android.content.pm.PackageManager
import android.graphics.Color as AndroidColor
import android.view.ViewGroup
import android.webkit.JavascriptInterface
import android.webkit.WebChromeClient
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Cameraswitch
import androidx.compose.material.icons.filled.CenterFocusStrong
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.FiberManualRecord
import androidx.compose.material.icons.filled.FlashOff
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LocalDrink
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.ScreenRotation
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalMinimumInteractiveComponentSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.data.CatalogRepository
import com.example.engine4d.TimelineState
import com.example.localization.LocalizedStrings
import com.example.model.AppLanguage
import com.example.model.CameraControlsState
import com.example.model.CatalogEntity
import com.example.model.EntityAction
import com.example.model.InteractiveItem
import com.example.model.InteractiveItemGroup
import com.example.model.MaterialStyleConfig
import com.example.model.OrientationPref
import com.example.model.ViewMode
import com.example.model.VrConfig
import com.example.ui.components.EntityIconMapper
import com.example.ui.components.PhotoAssetThumb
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

@OptIn(ExperimentalMaterial3Api::class)
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun ViewportScreen(
    entities: List<CatalogEntity>,
    selectedEntity: CatalogEntity,
    selectedItem: InteractiveItem,
    selectedItemGroup: InteractiveItemGroup,
    viewMode: ViewMode,
    language: AppLanguage,
    orientationPref: OrientationPref,
    favoriteIds: Set<String>,
    cameraZoom: Float,
    cameraControls: CameraControlsState,
    materialStyle: MaterialStyleConfig,
    vrConfig: VrConfig,
    timelineState: TimelineState,
    isRecording: Boolean,
    recordingSeconds: Int,
    activeReactionBadge: String?,
    strings: LocalizedStrings,
    onBackHome: () -> Unit,
    onSelectEntity: (CatalogEntity) -> Unit,
    onSelectMode: (ViewMode) -> Unit,
    onCycleOrientation: () -> Unit,
    onOpenImport: () -> Unit,
    onRebuildOnline: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenOverlays: () -> Unit,
    onSaveProjectQuick: () -> Unit,
    onToggleFavorite: (String) -> Unit,
    onZoomViewport: (Float) -> Unit,
    onCameraZoomChange: (Float) -> Unit,
    onToggleCameraLens: () -> Unit,
    onToggleFlash: () -> Unit,
    onMaterialStyleChange: (MaterialStyleConfig) -> Unit,
    onVrConfigChange: (VrConfig) -> Unit,
    onVrRecenter: () -> Unit,
    onToggleTimelinePlay: () -> Unit,
    onScrubTimeline: (Float) -> Unit,
    onCycleTimelineSpeed: () -> Unit,
    onResetView: () -> Unit,
    onCapturePhoto: () -> Unit,
    onToggleRecord: () -> Unit,
    onSelectItemGroup: (InteractiveItemGroup) -> Unit,
    onSelectInteractiveItem: (InteractiveItem) -> Unit,
    onTriggerAction: (EntityAction) -> Unit,
    onAttachRefs: (WebView?, PreviewView?) -> Unit,
    onWebReady: () -> Unit,
    onSyncViewport: (Int, Int) -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onBackHome() }

    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val useCamera = viewMode == ViewMode.AR || viewMode == ViewMode.MODE_4D
    var showMaterialPanel by remember { mutableStateOf(false) }

    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
        onResult = { granted -> hasCameraPermission = granted }
    )

    LaunchedEffect(useCamera) {
        if (useCamera && !hasCameraPermission) {
            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    var cameraProviderRef by remember { mutableStateOf<ProcessCameraProvider?>(null) }
    var boundCamera by remember { mutableStateOf<Camera?>(null) }
    var previewViewRef by remember { mutableStateOf<PreviewView?>(null) }
    var webViewRef by remember { mutableStateOf<WebView?>(null) }

    fun rebindCamera(provider: ProcessCameraProvider, pv: PreviewView) {
        try {
            val selector = if (cameraControls.useFrontCamera) {
                CameraSelector.DEFAULT_FRONT_CAMERA
            } else {
                CameraSelector.DEFAULT_BACK_CAMERA
            }
            val preview = Preview.Builder().build().also { it.surfaceProvider = pv.surfaceProvider }
            provider.unbindAll()
            boundCamera = provider.bindToLifecycle(lifecycleOwner, selector, preview)
            boundCamera?.cameraControl?.setLinearZoom(cameraZoom)
            boundCamera?.cameraControl?.enableTorch(cameraControls.flashEnabled && !cameraControls.useFrontCamera)
        } catch (_: Exception) {
        }
    }

    LaunchedEffect(cameraControls.useFrontCamera) {
        val provider = cameraProviderRef
        val pv = previewViewRef
        if (provider != null && pv != null && useCamera && hasCameraPermission) {
            rebindCamera(provider, pv)
        }
    }

    LaunchedEffect(cameraZoom, cameraControls.flashEnabled, boundCamera) {
        boundCamera?.cameraControl?.setLinearZoom(cameraZoom)
        boundCamera?.cameraControl?.enableTorch(cameraControls.flashEnabled && !cameraControls.useFrontCamera)
    }

    DisposableEffect(Unit) {
        onDispose { onAttachRefs(null, null) }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(DeepSpaceBg)
    ) {
        if (useCamera && hasCameraPermission) {
            AndroidView(
                factory = { ctx ->
                    PreviewView(ctx).apply {
                        layoutParams = ViewGroup.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.MATCH_PARENT
                        )
                        scaleType = PreviewView.ScaleType.FILL_CENTER
                        implementationMode = PreviewView.ImplementationMode.COMPATIBLE
                        previewViewRef = this
                        onAttachRefs(webViewRef, this)

                        val providerFuture = ProcessCameraProvider.getInstance(ctx)
                        providerFuture.addListener({
                            try {
                                val provider = providerFuture.get()
                                cameraProviderRef = provider
                                rebindCamera(provider, this)
                            } catch (_: Exception) {
                            }
                        }, ContextCompat.getMainExecutor(ctx))
                    }
                },
                modifier = Modifier.fillMaxSize()
            )
        }

        AndroidView(
            factory = { ctx ->
                WebView(ctx).apply {
                    layoutParams = ViewGroup.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT
                    )
                    setBackgroundColor(AndroidColor.TRANSPARENT)
                    settings.apply {
                        javaScriptEnabled = true
                        domStorageEnabled = true
                        allowFileAccess = true
                        @Suppress("DEPRECATION")
                        allowFileAccessFromFileURLs = true
                        @Suppress("DEPRECATION")
                        allowUniversalAccessFromFileURLs = true
                        mediaPlaybackRequiresUserGesture = false
                        cacheMode = WebSettings.LOAD_DEFAULT
                    }
                    addJavascriptInterface(
                        object {
                            @JavascriptInterface fun onModelReady(id: String) = Unit
                            @JavascriptInterface fun onModelError(msg: String) = Unit
                        },
                        "MtBridge"
                    )
                    webChromeClient = WebChromeClient()
                    webViewClient = object : WebViewClient() {
                        override fun onPageFinished(view: WebView?, url: String?) {
                            super.onPageFinished(view, url)
                            onWebReady()
                        }
                    }
                    loadUrl("file:///android_asset/mt_vist_viewport.html")
                    webViewRef = this
                    onAttachRefs(this, previewViewRef)
                }
            },
            modifier = Modifier
                .fillMaxSize()
                .onSizeChanged { size ->
                    if (size.width > 0 && size.height > 0) {
                        onSyncViewport(size.width, size.height)
                    }
                }
        )

        if (useCamera && !hasCameraPermission) {
            Surface(
                color = CardSurfaceElevated.copy(alpha = 0.94f),
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, AmberGlow),
                modifier = Modifier.align(Alignment.Center).padding(24.dp)
            ) {
                Column(modifier = Modifier.padding(18.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(strings.cameraPermissionRequired, style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                    Spacer(modifier = Modifier.height(10.dp))
                    Button(
                        onClick = { cameraPermissionLauncher.launch(Manifest.permission.CAMERA) },
                        colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue)
                    ) {
                        Text(strings.grantCameraPermission)
                    }
                }
            }
        }

        // Layer 3: Top Control Bar + Entity Quick Selector
        Column(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 10.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(TopBarHorizontalGradient)
                    .border(1.2.dp, CyanNeon.copy(alpha = 0.8f), RoundedCornerShape(16.dp))
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                IconButton(
                    onClick = onBackHome,
                    modifier = Modifier.size(48.dp).clip(CircleShape).background(DeepSpaceBg.copy(alpha = 0.45f)).testTag("viewport_home_button")
                ) {
                    Icon(Icons.Default.Home, contentDescription = strings.home, tint = CyanNeon)
                }

                ViewMode.entries.forEach { mode ->
                    val selected = viewMode == mode
                    Surface(
                        color = if (selected) GoldAccent else DeepSpaceBg.copy(alpha = 0.45f),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, if (selected) GoldAccent else CyanNeon.copy(alpha = 0.5f)),
                        modifier = Modifier.clickable { onSelectMode(mode) }.testTag("mode_pill_${mode.jsName}")
                    ) {
                        Text(
                            text = mode.label,
                            style = MaterialTheme.typography.labelLarge,
                            color = if (selected) DeepSpaceBg else TextPrimary,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        )
                    }
                }

                val orientLabel = when (orientationPref) {
                    OrientationPref.AUTO -> strings.auto
                    OrientationPref.LANDSCAPE -> strings.landscape
                    OrientationPref.PORTRAIT -> strings.portrait
                }
                Surface(
                    color = DeepSpaceBg.copy(alpha = 0.5f),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, CyanNeon.copy(alpha = 0.6f)),
                    modifier = Modifier.clickable(onClick = onCycleOrientation).testTag("quick_orientation_button")
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)) {
                        Icon(Icons.Default.ScreenRotation, contentDescription = null, tint = CyanNeon, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(orientLabel, style = MaterialTheme.typography.labelSmall, color = TextPrimary)
                    }
                }

                IconButton(
                    onClick = onOpenImport,
                    modifier = Modifier.size(48.dp).clip(CircleShape).background(ElectricBlue.copy(alpha = 0.55f)).testTag("viewport_import_button")
                ) {
                    Icon(Icons.Default.AddPhotoAlternate, contentDescription = strings.import2d3d, tint = GoldAccent)
                }
                IconButton(
                    onClick = onRebuildOnline,
                    modifier = Modifier.size(48.dp).clip(CircleShape).background(PurpleNeon.copy(alpha = 0.55f)).testTag("viewport_rebuild_button")
                ) {
                    Icon(Icons.Default.Sync, contentDescription = strings.rebuild3dOnline, tint = TextPrimary)
                }
                IconButton(
                    onClick = { showMaterialPanel = !showMaterialPanel },
                    modifier = Modifier.size(48.dp).clip(CircleShape).background(if (showMaterialPanel) GoldAccent.copy(alpha = 0.85f) else DeepSpaceBg.copy(alpha = 0.45f))
                ) {
                    Icon(Icons.Default.Tune, contentDescription = strings.pbrControls, tint = if (showMaterialPanel) DeepSpaceBg else CyanNeon)
                }
                IconButton(
                    onClick = onSaveProjectQuick,
                    modifier = Modifier.size(48.dp).clip(CircleShape).background(DeepSpaceBg.copy(alpha = 0.45f))
                ) {
                    Icon(Icons.Default.BookmarkAdd, contentDescription = strings.saveCurrentProject, tint = EmeraldNeon)
                }
                IconButton(
                    onClick = onOpenSettings,
                    modifier = Modifier.size(48.dp).clip(CircleShape).background(DeepSpaceBg.copy(alpha = 0.45f)).testTag("viewport_settings_button")
                ) {
                    Icon(Icons.Default.Settings, contentDescription = strings.settings, tint = TextPrimary)
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    color = CardSurface.copy(alpha = 0.88f),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, CyanNeon.copy(alpha = 0.5f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        PhotoAssetThumb(
                            photoAssetPath = selectedEntity.photoAssetPath,
                            fallbackIconKey = selectedEntity.iconKey,
                            contentDescription = selectedEntity.localizedName(language),
                            size = 24.dp,
                            borderColor = CyanNeon
                        )
                        Text(selectedEntity.localizedName(language), style = MaterialTheme.typography.labelLarge, color = TextPrimary, maxLines = 1)
                        Text("${strings.massLabel}: ${selectedEntity.mass}kg", style = MaterialTheme.typography.labelSmall, color = CyanNeon)
                        PhotoAssetThumb(
                            photoAssetPath = selectedItem.photoAssetPath,
                            fallbackIconKey = selectedItem.iconKey,
                            contentDescription = selectedItem.localizedName(language),
                            size = 20.dp,
                            borderColor = GoldAccent
                        )
                        Text(selectedItem.localizedName(language), style = MaterialTheme.typography.labelSmall, color = GoldAccent)
                        if (activeReactionBadge != null) {
                            Text(activeReactionBadge, style = MaterialTheme.typography.labelSmall, color = EmeraldNeon, fontWeight = FontWeight.Bold)
                        }
                    }
                }

                entities.forEach { ent ->
                    val active = ent.id == selectedEntity.id
                    Surface(
                        color = if (active) ElectricBlue else CardSurface.copy(alpha = 0.78f),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, if (active) CyanNeon else Color.White.copy(alpha = 0.16f)),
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
                                size = 24.dp,
                                borderColor = if (active) GoldAccent else CyanNeon
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = ent.localizedName(language),
                                style = MaterialTheme.typography.labelSmall,
                                color = TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            if (showMaterialPanel) {
                PbrStyleControlCard(materialStyle, strings, onMaterialStyleChange)
            }
            if (viewMode == ViewMode.VR) {
                VrOpticsControlCard(vrConfig, strings, onVrConfigChange, onVrRecenter)
            }
            if (viewMode == ViewMode.MODE_4D) {
                Timeline4DControlCard(timelineState, strings, onToggleTimelinePlay, onScrubTimeline, onCycleTimelineSpeed)
            }
        }

        // Layer 4: Floating Right-Side Scene Controls
        Column(
            modifier = Modifier.align(Alignment.CenterEnd).padding(end = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            SideControlButton(Icons.Default.Add, "Zoom In", CyanNeon, "zoom_in_btn") { onZoomViewport(-0.6f) }
            SideControlButton(Icons.Default.Remove, "Zoom Out", CyanNeon, "zoom_out_btn") { onZoomViewport(0.6f) }
            SideControlButton(
                Icons.Default.Visibility,
                strings.modeVr,
                if (viewMode == ViewMode.VR) GoldAccent else PurpleNeon,
                "side_vr_toggle"
            ) {
                onSelectMode(if (viewMode == ViewMode.VR) ViewMode.MODE_3D else ViewMode.VR)
            }
            SideControlButton(Icons.Default.Refresh, strings.reset, GoldAccent, "side_reset_btn") { onResetView() }
            SideControlButton(Icons.Default.AutoAwesome, strings.overlaysEffects, CyanNeon, "side_overlays_btn") { onOpenOverlays() }
            val isFav = favoriteIds.contains(selectedEntity.id)
            SideControlButton(
                if (isFav) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                strings.favorites,
                if (isFav) CoralDanger else TextPrimary,
                "side_fav_btn"
            ) {
                onToggleFavorite(selectedEntity.id)
            }
            SideControlButton(Icons.Default.CameraAlt, strings.camera, EmeraldNeon, "side_capture_btn") { onCapturePhoto() }
            SideControlButton(
                if (isRecording) Icons.Default.Stop else Icons.Default.FiberManualRecord,
                if (isRecording) strings.stopRecord else strings.record,
                CoralDanger,
                "side_record_btn"
            ) {
                onToggleRecord()
            }
            if (isRecording) {
                Surface(color = CoralDanger, shape = RoundedCornerShape(8.dp)) {
                    Text("${recordingSeconds}s", style = MaterialTheme.typography.labelSmall, color = Color.White, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp))
                }
            }
        }

        // Layer 5: Bottom Camera Bar + Interactive Prop & Physics Dock
        Column(
            modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(horizontal = 10.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (useCamera && hasCameraPermission) {
                Surface(
                    color = CardSurface.copy(alpha = 0.88f),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, CyanNeon.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 10.dp, vertical = 2.dp)) {
                        IconButton(onClick = onToggleCameraLens, modifier = Modifier.size(36.dp)) {
                            Icon(Icons.Default.Cameraswitch, contentDescription = strings.switchCameraLabel, tint = CyanNeon, modifier = Modifier.size(20.dp))
                        }
                        IconButton(onClick = onToggleFlash, modifier = Modifier.size(36.dp)) {
                            Icon(
                                if (cameraControls.flashEnabled) Icons.Default.FlashOn else Icons.Default.FlashOff,
                                contentDescription = strings.flashLabel,
                                tint = if (cameraControls.flashEnabled) GoldAccent else TextSecondary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Text(strings.zoomLabel, style = MaterialTheme.typography.labelSmall, color = CyanNeon)
                        Spacer(modifier = Modifier.width(6.dp))
                        CompositionLocalProvider(LocalMinimumInteractiveComponentSize provides 24.dp) {
                            Slider(
                                value = cameraZoom,
                                onValueChange = onCameraZoomChange,
                                colors = SliderDefaults.colors(thumbColor = GoldAccent, activeTrackColor = CyanNeon, inactiveTrackColor = CardSurfaceElevated),
                                modifier = Modifier.weight(1f).height(28.dp)
                            )
                        }
                    }
                }
            }

            Surface(
                color = CardSurface.copy(alpha = 0.90f),
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, CyanNeon.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(8.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        val groups = listOf(
                            InteractiveItemGroup.FOOD to strings.foodGroup,
                            InteractiveItemGroup.DRINK to strings.drinkGroup,
                            InteractiveItemGroup.ITEMS to strings.itemsGroup
                        )
                        groups.forEach { (grp, title) ->
                            val sel = selectedItemGroup == grp
                            Surface(
                                color = if (sel) ElectricBlue else CardSurfaceElevated,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.weight(1f).clickable { onSelectItemGroup(grp) }
                            ) {
                                Text(title, style = MaterialTheme.typography.labelSmall, color = if (sel) TextPrimary else TextSecondary, fontWeight = FontWeight.Bold, modifier = Modifier.padding(vertical = 5.dp, horizontal = 8.dp))
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        CatalogRepository.interactiveItems
                            .filter { it.group == selectedItemGroup }
                            .forEach { item ->
                                val active = item.id == selectedItem.id
                                Surface(
                                    color = if (active) GoldAccent.copy(alpha = 0.22f) else CardSurfaceElevated,
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.dp, if (active) GoldAccent else CyanNeon.copy(alpha = 0.25f)),
                                    modifier = Modifier.clickable { onSelectInteractiveItem(item) }.testTag("item_chip_${item.id}")
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)) {
                                        PhotoAssetThumb(
                                            photoAssetPath = item.photoAssetPath,
                                            fallbackIconKey = item.iconKey,
                                            contentDescription = item.localizedName(language),
                                            size = 24.dp,
                                            borderColor = if (active) GoldAccent else CyanNeon
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(item.localizedName(language), style = MaterialTheme.typography.labelSmall, color = TextPrimary)
                                    }
                                }
                            }
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        ActionButtonChip(Icons.Default.Restaurant, strings.feed, EmeraldNeon, "action_feed") { onTriggerAction(EntityAction.EAT) }
                        ActionButtonChip(Icons.Default.WaterDrop, strings.drink, CyanNeon, "action_drink") { onTriggerAction(EntityAction.DRINK) }
                        ActionButtonChip(Icons.Default.Bolt, strings.shake, AmberGlow, "action_shake") { onTriggerAction(EntityAction.SHAKE) }
                        ActionButtonChip(Icons.Default.AutoAwesome, strings.tickle, PurpleNeon, "action_tickle") { onTriggerAction(EntityAction.TICKLE) }
                        ActionButtonChip(Icons.AutoMirrored.Filled.VolumeUp, strings.listen, ElectricBlue, "action_listen") { onTriggerAction(EntityAction.LISTEN) }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PbrStyleControlCard(
    style: MaterialStyleConfig,
    strings: LocalizedStrings,
    onChange: (MaterialStyleConfig) -> Unit
) {
    Surface(
        color = CardSurface.copy(alpha = 0.92f),
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.6f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)) {
            Text(strings.pbrControls, style = MaterialTheme.typography.labelLarge, color = GoldAccent, fontWeight = FontWeight.Bold)
            CompactSliderRow(strings.scaleLabel, style.scale, 0.5f..1.8f) { onChange(style.copy(scale = it)) }
            CompactSliderRow(strings.roughnessLabel, style.roughness, 0.05f..1.0f) { onChange(style.copy(roughness = it)) }
            CompactSliderRow(strings.metallicLabel, style.metallic, 0f..1.0f) { onChange(style.copy(metallic = it)) }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun VrOpticsControlCard(
    cfg: VrConfig,
    strings: LocalizedStrings,
    onChange: (VrConfig) -> Unit,
    onRecenter: () -> Unit
) {
    Surface(
        color = CardSurface.copy(alpha = 0.90f),
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, PurpleNeon.copy(alpha = 0.7f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                Button(onClick = onRecenter, colors = ButtonDefaults.buttonColors(containerColor = PurpleNeon), modifier = Modifier.height(34.dp)) {
                    Icon(Icons.Default.CenterFocusStrong, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(strings.vrRecenter, style = MaterialTheme.typography.labelSmall)
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(strings.barrelLabel, style = MaterialTheme.typography.labelSmall, color = TextPrimary)
                    Spacer(modifier = Modifier.width(6.dp))
                    Switch(checked = cfg.barrelDistortion, onCheckedChange = { onChange(cfg.copy(barrelDistortion = it)) })
                }
            }
            CompactSliderRow("${strings.ipdLabel} ${(cfg.ipdMeters * 1000).toInt()}mm", cfg.ipdMeters, 0.052f..0.076f) {
                onChange(cfg.copy(ipdMeters = it))
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun Timeline4DControlCard(
    timeline: TimelineState,
    strings: LocalizedStrings,
    onTogglePlay: () -> Unit,
    onScrub: (Float) -> Unit,
    onCycleSpeed: () -> Unit
) {
    Surface(
        color = CardSurface.copy(alpha = 0.90f),
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, EmeraldNeon.copy(alpha = 0.65f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)) {
            IconButton(onClick = onTogglePlay, modifier = Modifier.size(36.dp)) {
                Icon(
                    if (timeline.isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                    contentDescription = if (timeline.isPlaying) strings.timelinePause else strings.timelinePlay,
                    tint = EmeraldNeon
                )
            }
            CompositionLocalProvider(LocalMinimumInteractiveComponentSize provides 24.dp) {
                Slider(
                    value = timeline.currentSec,
                    onValueChange = onScrub,
                    valueRange = 0f..timeline.durationSec,
                    colors = SliderDefaults.colors(thumbColor = GoldAccent, activeTrackColor = EmeraldNeon),
                    modifier = Modifier.weight(1f).height(26.dp)
                )
            }
            Surface(
                color = ElectricBlue,
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier.clickable(onClick = onCycleSpeed).padding(horizontal = 2.dp)
            ) {
                Text("${timeline.speedMultiplier}x", style = MaterialTheme.typography.labelSmall, color = Color.White, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CompactSliderRow(
    label: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = TextPrimary, modifier = Modifier.width(104.dp))
        CompositionLocalProvider(LocalMinimumInteractiveComponentSize provides 22.dp) {
            Slider(
                value = value,
                onValueChange = onValueChange,
                valueRange = range,
                colors = SliderDefaults.colors(thumbColor = GoldAccent, activeTrackColor = CyanNeon),
                modifier = Modifier.weight(1f).height(24.dp)
            )
        }
    }
}

@Composable
private fun SideControlButton(
    icon: ImageVector,
    description: String,
    tint: Color,
    tag: String,
    onClick: () -> Unit
) {
    Surface(
        color = CardSurface.copy(alpha = 0.85f),
        shape = CircleShape,
        border = BorderStroke(1.dp, tint.copy(alpha = 0.65f)),
        modifier = Modifier.size(48.dp).testTag(tag)
    ) {
        IconButton(onClick = onClick) {
            Icon(icon, contentDescription = description, tint = tint, modifier = Modifier.size(22.dp))
        }
    }
}

@Composable
private fun ActionButtonChip(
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
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
        ) {
            Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text(label, style = MaterialTheme.typography.labelLarge, color = TextPrimary, fontWeight = FontWeight.Bold)
        }
    }
}
