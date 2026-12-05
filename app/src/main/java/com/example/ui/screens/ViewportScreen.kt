package com.example.ui.screens

import android.Manifest
import android.annotation.SuppressLint
import android.content.pm.PackageManager
import android.graphics.Color as AndroidColor
import android.view.View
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
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FiberManualRecord
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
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
import com.example.ar.ArSurfaceState
import com.example.localization.LocalizedStrings
import com.example.model.AppLanguage
import com.example.model.CameraControlsState
import com.example.model.CatalogEntity
import com.example.model.EntityEmotion
import com.example.model.ViewMode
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
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TopBarHorizontalGradient

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun ViewportScreen(
    selectedEntity: CatalogEntity,
    viewMode: ViewMode,
    emotionState: EntityEmotion,
    arSurfaceState: ArSurfaceState,
    language: AppLanguage,
    cameraZoom: Float,
    cameraControls: CameraControlsState,
    isRecording: Boolean,
    recordingSeconds: Int,
    activeReactionBadge: String?,
    focusMode: Boolean,
    strings: LocalizedStrings,
    onBackHome: () -> Unit,
    onOpenModes: () -> Unit,
    onOpenSettings: () -> Unit,
    onToggleFocusMode: () -> Unit,
    onEntityTappedTickle: () -> Unit,
    onAttachRefs: (WebView?, PreviewView?) -> Unit,
    onWebReady: () -> Unit,
    onSyncViewport: (Int, Int) -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler {
        if (focusMode) onToggleFocusMode() else onBackHome()
    }

    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val useCamera = viewMode == ViewMode.AR || viewMode == ViewMode.MODE_4D
    val currentTickleCallback by rememberUpdatedState(onEntityTappedTickle)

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
        // Layer 1: Live CameraX Feed for AR / 4D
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

        // Layer 2: Hardware-Accelerated Transparent Three.js WebView (Drag Orbit + Pinch Zoom + Tap-to-Tickle)
        AndroidView(
            factory = { ctx ->
                WebView(ctx).apply {
                    layoutParams = ViewGroup.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT
                    )
                    setLayerType(View.LAYER_TYPE_HARDWARE, null)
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
                            @JavascriptInterface fun onEntityTappedTickle() {
                                post { currentTickleCallback() }
                            }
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

        // Layer 3: Compact 3-Element Top Bar (Home | Status + Emotion + ARCore Pill | Unified Settings)
        AnimatedVisibility(
            visible = !focusMode,
            enter = fadeIn() + slideInVertically { -it },
            exit = fadeOut() + slideOutVertically { -it },
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 12.dp, vertical = 8.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(TopBarHorizontalGradient)
                    .border(1.2.dp, CyanNeon.copy(alpha = 0.8f), RoundedCornerShape(16.dp))
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Element 1: Home button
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

                // Element 2: Status / Emotion / Active Mode Indicator Pill
                Surface(
                    color = DeepSpaceBg.copy(alpha = 0.58f),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, CyanNeon.copy(alpha = 0.55f)),
                    modifier = Modifier
                        .weight(1f)
                        .clickable(onClick = onOpenModes)
                        .testTag("viewport_status_pill")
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
                            size = 28.dp,
                            borderColor = CyanNeon
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = selectedEntity.localizedName(language),
                                style = MaterialTheme.typography.labelLarge,
                                color = TextPrimary,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            val sub = when {
                                isRecording -> "REC ${recordingSeconds}s"
                                activeReactionBadge != null -> activeReactionBadge
                                emotionState != EntityEmotion.CURIOUS -> strings.emotionTitle(emotionState)
                                useCamera -> arSurfaceState.statusLabel
                                else -> strings.emotionTitle(emotionState)
                            }
                            Text(
                                text = sub,
                                style = MaterialTheme.typography.labelSmall,
                                color = when {
                                    isRecording -> CoralDanger
                                    emotionState == EntityEmotion.DIZZY_SAD -> AmberGlow
                                    emotionState == EntityEmotion.GRATEFUL -> EmeraldNeon
                                    emotionState == EntityEmotion.HAPPY -> GoldAccent
                                    activeReactionBadge != null -> EmeraldNeon
                                    else -> CyanNeon
                                },
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Surface(
                            color = GoldAccent,
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(
                                text = viewMode.label,
                                style = MaterialTheme.typography.labelSmall,
                                color = DeepSpaceBg,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                }

                // Element 3: Unified Settings button
                IconButton(
                    onClick = onOpenSettings,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(DeepSpaceBg.copy(alpha = 0.45f))
                        .testTag("viewport_settings_button")
                ) {
                    Icon(Icons.Default.Settings, contentDescription = strings.settings, tint = GoldAccent)
                }
            }
        }

        // Layer 4: Live Recording Indicator Pill when Top Bar is hidden in Focus Mode
        if (focusMode && isRecording) {
            Surface(
                color = CoralDanger.copy(alpha = 0.9f),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .statusBarsPadding()
                    .padding(12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                ) {
                    Icon(Icons.Default.FiberManualRecord, contentDescription = null, tint = Color.White, modifier = Modifier.size(12.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("${recordingSeconds}s", style = MaterialTheme.typography.labelSmall, color = Color.White, fontWeight = FontWeight.Bold)
                }
            }
        }

        // Layer 5: Single Small Corner Focus Mode Toggle (hides/shows Top & Bottom bars cleanly)
        Surface(
            color = CardSurface.copy(alpha = if (focusMode) 0.58f else 0.84f),
            shape = CircleShape,
            border = BorderStroke(1.dp, CyanNeon.copy(alpha = 0.65f)),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .then(if (focusMode) Modifier.navigationBarsPadding() else Modifier)
                .padding(end = 12.dp, bottom = 12.dp)
                .size(48.dp)
                .testTag("focus_mode_toggle")
        ) {
            IconButton(onClick = onToggleFocusMode) {
                Icon(
                    imageVector = if (focusMode) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                    contentDescription = if (focusMode) strings.focusShowControls else strings.focusHideControls,
                    tint = if (focusMode) GoldAccent else CyanNeon,
                    modifier = Modifier.size(22.dp)
                )
            }
        }
    }
}
