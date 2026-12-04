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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.FiberManualRecord
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.ScreenRotation
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.Visibility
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
import com.example.localization.LocalizedStrings
import com.example.model.AppLanguage
import com.example.model.CatalogEntity
import com.example.model.EntityAction
import com.example.model.InteractiveItem
import com.example.model.InteractiveItemGroup
import com.example.model.OrientationPref
import com.example.model.ViewMode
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
    onToggleFavorite: (String) -> Unit,
    onZoomViewport: (Float) -> Unit,
    onCameraZoomChange: (Float) -> Unit,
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

    var boundCamera by remember { mutableStateOf<Camera?>(null) }
    var previewViewRef by remember { mutableStateOf<PreviewView?>(null) }
    var webViewRef by remember { mutableStateOf<WebView?>(null) }

    LaunchedEffect(cameraZoom, boundCamera) {
        boundCamera?.cameraControl?.setLinearZoom(cameraZoom)
    }

    DisposableEffect(Unit) {
        onDispose {
            onAttachRefs(null, null)
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(DeepSpaceBg)
    ) {
        // Layer 1: CameraX background when AR or 4D active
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
                                val preview = Preview.Builder().build().also {
                                    it.surfaceProvider = this.surfaceProvider
                                }
                                provider.unbindAll()
                                boundCamera = provider.bindToLifecycle(
                                    lifecycleOwner,
                                    CameraSelector.DEFAULT_BACK_CAMERA,
                                    preview
                                )
                                boundCamera?.cameraControl?.setLinearZoom(cameraZoom)
                            } catch (_: Exception) {
                            }
                        }, ContextCompat.getMainExecutor(ctx))
                    }
                },
                modifier = Modifier.fillMaxSize()
            )
        }

        // Layer 2: Transparent Three.js WebView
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
                            @JavascriptInterface
                            fun onModelReady(id: String) = Unit

                            @JavascriptInterface
                            fun onModelError(msg: String) = Unit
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

        // Camera permission banner if denied in AR/4D
        if (useCamera && !hasCameraPermission) {
            Surface(
                color = CardSurfaceElevated.copy(alpha = 0.94f),
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, AmberGlow),
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(24.dp)
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = strings.cameraPermissionRequired,
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextPrimary
                    )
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

        // Layer 3: Top Responsive Control Bar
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
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(DeepSpaceBg.copy(alpha = 0.45f))
                        .testTag("viewport_home_button")
                ) {
                    Icon(Icons.Default.Home, contentDescription = strings.home, tint = CyanNeon)
                }

                ViewMode.entries.forEach { mode ->
                    val selected = viewMode == mode
                    Surface(
                        color = if (selected) GoldAccent else DeepSpaceBg.copy(alpha = 0.45f),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, if (selected) GoldAccent else CyanNeon.copy(alpha = 0.5f)),
                        modifier = Modifier
                            .clickable { onSelectMode(mode) }
                            .testTag("mode_pill_${mode.jsName}")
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

                // Quick orientation toggle
                val orientLabel = when (orientationPref) {
                    OrientationPref.AUTO -> strings.auto
                    OrientationPref.LANDSCAPE -> strings.landscape
                    OrientationPref.PORTRAIT -> strings.portrait
                }
                Surface(
                    color = DeepSpaceBg.copy(alpha = 0.5f),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, CyanNeon.copy(alpha = 0.6f)),
                    modifier = Modifier
                        .clickable(onClick = onCycleOrientation)
                        .testTag("quick_orientation_button")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                    ) {
                        Icon(Icons.Default.ScreenRotation, contentDescription = null, tint = CyanNeon, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(orientLabel, style = MaterialTheme.typography.labelSmall, color = TextPrimary)
                    }
                }

                // Import 2D->3D
                IconButton(
                    onClick = onOpenImport,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(ElectricBlue.copy(alpha = 0.55f))
                        .testTag("viewport_import_button")
                ) {
                    Icon(Icons.Default.AddPhotoAlternate, contentDescription = strings.import2d3d, tint = GoldAccent)
                }

                // Rebuild 3D Online
                IconButton(
                    onClick = onRebuildOnline,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(PurpleNeon.copy(alpha = 0.55f))
                        .testTag("viewport_rebuild_button")
                ) {
                    Icon(Icons.Default.Sync, contentDescription = strings.rebuild3dOnline, tint = TextPrimary)
                }

                // Settings
                IconButton(
                    onClick = onOpenSettings,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(DeepSpaceBg.copy(alpha = 0.45f))
                        .testTag("viewport_settings_button")
                ) {
                    Icon(Icons.Default.Settings, contentDescription = strings.settings, tint = TextPrimary)
                }
            }

            // Entity status badge + Entity quick selector
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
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
                        Text(selectedEntity.emoji, style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = selectedEntity.localizedName(language),
                            style = MaterialTheme.typography.labelLarge,
                            color = TextPrimary,
                            maxLines = 1
                        )
                        Text(
                            text = "${strings.massLabel}: ${selectedEntity.mass}kg",
                            style = MaterialTheme.typography.labelSmall,
                            color = CyanNeon
                        )
                        Text(
                            text = "${selectedItem.emoji} ${selectedItem.localizedName(language)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = GoldAccent
                        )
                        if (activeReactionBadge != null) {
                            Text(
                                text = activeReactionBadge,
                                style = MaterialTheme.typography.labelSmall,
                                color = EmeraldNeon,
                                fontWeight = FontWeight.Bold
                            )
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
                        Text(
                            text = "${ent.emoji} ${ent.localizedName(language)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                        )
                    }
                }
            }
        }

        // Layer 4: Floating Right-Side Scene Controls
        Column(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(end = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            SideControlButton(Icons.Default.Add, "Zoom In", CyanNeon, "zoom_in_btn") {
                onZoomViewport(-0.6f)
            }
            SideControlButton(Icons.Default.Remove, "Zoom Out", CyanNeon, "zoom_out_btn") {
                onZoomViewport(0.6f)
            }
            SideControlButton(
                Icons.Default.Visibility,
                strings.modeVr,
                if (viewMode == ViewMode.VR) GoldAccent else PurpleNeon,
                "side_vr_toggle"
            ) {
                onSelectMode(if (viewMode == ViewMode.VR) ViewMode.MODE_3D else ViewMode.VR)
            }
            SideControlButton(Icons.Default.Refresh, strings.reset, GoldAccent, "side_reset_btn") {
                onResetView()
            }
            SideControlButton(Icons.Default.AutoAwesome, strings.overlaysEffects, CyanNeon, "side_overlays_btn") {
                onOpenOverlays()
            }
            val isFav = favoriteIds.contains(selectedEntity.id)
            SideControlButton(
                if (isFav) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                strings.favorites,
                if (isFav) CoralDanger else TextPrimary,
                "side_fav_btn"
            ) {
                onToggleFavorite(selectedEntity.id)
            }
            SideControlButton(Icons.Default.CameraAlt, strings.camera, EmeraldNeon, "side_capture_btn") {
                onCapturePhoto()
            }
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
                    Text(
                        text = "${recordingSeconds}s",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }
        }

        // Layer 5: Bottom Interactive Food / Drink / Items + Action Physics + Camera Zoom
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            // Camera zoom slider wrapped cleanly in SliderTheme / LocalMinimumInteractiveComponentSize to prevent Landscape clipping
            if (useCamera && hasCameraPermission) {
                Surface(
                    color = CardSurface.copy(alpha = 0.85f),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, CyanNeon.copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = strings.zoomLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = CyanNeon
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        CompositionLocalProvider(LocalMinimumInteractiveComponentSize provides 24.dp) {
                            Slider(
                                value = cameraZoom,
                                onValueChange = onCameraZoomChange,
                                colors = SliderDefaults.colors(
                                    thumbColor = GoldAccent,
                                    activeTrackColor = CyanNeon,
                                    inactiveTrackColor = CardSurfaceElevated
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(28.dp)
                            )
                        }
                    }
                }
            }

            // Food / Drink / Items group selector + items strip
            Surface(
                color = CardSurface.copy(alpha = 0.90f),
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, CyanNeon.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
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
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { onSelectItemGroup(grp) }
                            ) {
                                Text(
                                    text = title,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (sel) TextPrimary else TextSecondary,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(vertical = 5.dp, horizontal = 8.dp)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        CatalogRepository.interactiveItems
                            .filter { it.group == selectedItemGroup }
                            .forEach { item ->
                                val active = item.id == selectedItem.id
                                Surface(
                                    color = if (active) GoldAccent.copy(alpha = 0.22f) else CardSurfaceElevated,
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(
                                        1.dp,
                                        if (active) GoldAccent else CyanNeon.copy(alpha = 0.25f)
                                    ),
                                    modifier = Modifier
                                        .clickable { onSelectInteractiveItem(item) }
                                        .testTag("item_chip_${item.id}")
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                    ) {
                                        Text(item.emoji, style = MaterialTheme.typography.titleMedium)
                                        Spacer(modifier = Modifier.width(5.dp))
                                        Text(
                                            text = item.localizedName(language),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = TextPrimary
                                        )
                                    }
                                }
                            }
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    // Action buttons: Feed, Drink, Shake, Tickle, Listen
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        ActionButtonChip("🍎 ${strings.feed}", EmeraldNeon, "action_feed") {
                            onTriggerAction(EntityAction.EAT)
                        }
                        ActionButtonChip("💧 ${strings.drink}", CyanNeon, "action_drink") {
                            onTriggerAction(EntityAction.DRINK)
                        }
                        ActionButtonChip("⚡ ${strings.shake}", AmberGlow, "action_shake") {
                            onTriggerAction(EntityAction.SHAKE)
                        }
                        ActionButtonChip("✨ ${strings.tickle}", PurpleNeon, "action_tickle") {
                            onTriggerAction(EntityAction.TICKLE)
                        }
                        ActionButtonChip("🔊 ${strings.listen}", ElectricBlue, "action_listen") {
                            onTriggerAction(EntityAction.LISTEN)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SideControlButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    description: String,
    tint: Color,
    tag: String,
    onClick: () -> Unit
) {
    Surface(
        color = CardSurface.copy(alpha = 0.85f),
        shape = CircleShape,
        border = BorderStroke(1.dp, tint.copy(alpha = 0.65f)),
        modifier = Modifier
            .size(48.dp)
            .testTag(tag)
    ) {
        IconButton(onClick = onClick) {
            Icon(icon, contentDescription = description, tint = tint, modifier = Modifier.size(22.dp))
        }
    }
}

@Composable
private fun ActionButtonChip(
    label: String,
    accent: Color,
    tag: String,
    onClick: () -> Unit
) {
    Surface(
        color = accent.copy(alpha = 0.24f),
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, accent),
        modifier = Modifier
            .clickable(onClick = onClick)
            .testTag(tag)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = TextPrimary,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
        )
    }
}
