package com.example

import android.Manifest
import android.content.pm.ActivityInfo
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.graphics.Color as AndroidColor
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ar.ArCorePlaneTracker
import com.example.core.AppLogger
import com.example.localization.AppStrings
import com.example.model.MainTab
import com.example.model.OrientationPref
import com.example.sensors.NewtonSensorBridge
import com.example.sensors.VrHeadTracker
import com.example.ui.components.ArOverlaysBottomSheet
import com.example.ui.components.CaptureActionBottomSheet
import com.example.ui.components.ImportModelBottomSheet
import com.example.ui.components.InteractAndImportBottomSheet
import com.example.ui.components.LoadingProcessingModal
import com.example.ui.components.ModesBottomSheet
import com.example.ui.components.MtBottomDock
import com.example.ui.components.SuccessResultModal
import com.example.ui.screens.DiagnosticsScreen
import com.example.ui.screens.GamesScreen
import com.example.ui.screens.HomeHubScreen
import com.example.ui.screens.PhotoStudioScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SplashScreen
import com.example.ui.screens.UnifiedLibraryScreen
import com.example.ui.screens.ViewportScreen
import com.example.ui.theme.MtVistArTheme
import com.example.viewmodel.MtVistViewModel

class MainActivity : ComponentActivity() {
    private val viewModel: MtVistViewModel by viewModels()
    private lateinit var sensorBridge: NewtonSensorBridge
    private lateinit var vrHeadTracker: VrHeadTracker
    private lateinit var arCorePlaneTracker: ArCorePlaneTracker

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT)
        )

        sensorBridge = NewtonSensorBridge(this) { ax, ay, az, mag ->
            viewModel.onSensorAcceleration(ax, ay, az, mag)
        }
        vrHeadTracker = VrHeadTracker(this) { yaw, pitch, roll ->
            viewModel.onVrHeadPoseChanged(yaw, pitch, roll)
        }
        arCorePlaneTracker = ArCorePlaneTracker(this) { _, _, _ ->
            viewModel.onArSurfaceStateChanged(arCorePlaneTracker.state.value)
        }

        setContent {
            val settings by viewModel.settings.collectAsStateWithLifecycle()
            val capabilities by viewModel.capabilities.collectAsStateWithLifecycle()
            val arSurfaceState by viewModel.arSurfaceState.collectAsStateWithLifecycle()
            val showSplash by viewModel.showSplash.collectAsStateWithLifecycle()
            val splashProgress by viewModel.splashProgress.collectAsStateWithLifecycle()
            val currentTab by viewModel.currentTab.collectAsStateWithLifecycle()
            val librarySubTab by viewModel.librarySubTab.collectAsStateWithLifecycle()
            val entities by viewModel.entities.collectAsStateWithLifecycle()
            val selectedEntity by viewModel.selectedEntity.collectAsStateWithLifecycle()
            val selectedItem by viewModel.selectedItem.collectAsStateWithLifecycle()
            val selectedItemGroup by viewModel.selectedItemGroup.collectAsStateWithLifecycle()
            val viewMode by viewModel.viewMode.collectAsStateWithLifecycle()
            val emotionState by viewModel.emotionState.collectAsStateWithLifecycle()
            val overlayConfig by viewModel.overlayConfig.collectAsStateWithLifecycle()
            val materialStyle by viewModel.materialStyle.collectAsStateWithLifecycle()
            val vrConfig by viewModel.vrConfig.collectAsStateWithLifecycle()
            val cameraControls by viewModel.cameraControls.collectAsStateWithLifecycle()
            val timelineState by viewModel.timelineState.collectAsStateWithLifecycle()
            val cameraZoom by viewModel.cameraZoom.collectAsStateWithLifecycle()
            val isRecording by viewModel.isRecording.collectAsStateWithLifecycle()
            val recordingSeconds by viewModel.recordingSeconds.collectAsStateWithLifecycle()
            val activeReactionBadge by viewModel.activeReactionBadge.collectAsStateWithLifecycle()
            val focusMode by viewModel.focusMode.collectAsStateWithLifecycle()
            val processModal by viewModel.processModal.collectAsStateWithLifecycle()
            val successModal by viewModel.successModal.collectAsStateWithLifecycle()
            val galleryItems by viewModel.galleryItems.collectAsStateWithLifecycle()
            val projects by viewModel.projects.collectAsStateWithLifecycle()
            val lastInspection by viewModel.lastInspection.collectAsStateWithLifecycle()
            val studioPreview by viewModel.studioPreviewBitmap.collectAsStateWithLifecycle()
            val studioDepth by viewModel.studioDepthBitmap.collectAsStateWithLifecycle()
            val studioAdj by viewModel.studioAdjustments.collectAsStateWithLifecycle()
            val studioUndoRedo by viewModel.studioCanUndoRedo.collectAsStateWithLifecycle()
            val logs by AppLogger.logs.collectAsStateWithLifecycle()
            val showOverlaysSheet by viewModel.showOverlaysSheet.collectAsStateWithLifecycle()
            val showImportSheet by viewModel.showImportSheet.collectAsStateWithLifecycle()
            val showModesSheet by viewModel.showModesSheet.collectAsStateWithLifecycle()
            val showInteractSheet by viewModel.showInteractSheet.collectAsStateWithLifecycle()
            val showCaptureSheet by viewModel.showCaptureSheet.collectAsStateWithLifecycle()

            LaunchedEffect(settings.orientation) {
                requestedOrientation = when (settings.orientation) {
                    OrientationPref.AUTO -> ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
                    OrientationPref.LANDSCAPE -> ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
                    OrientationPref.PORTRAIT -> ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
                }
            }

            val photoPickerLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.PickVisualMedia(),
                onResult = { uri ->
                    if (uri != null) {
                        viewModel.pickValidatedLocalFile(uri, isImage = true)
                    }
                }
            )
            val studioPhotoPickerLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.PickVisualMedia(),
                onResult = { uri ->
                    if (uri != null) {
                        viewModel.loadPhotoIntoStudio(uri)
                    }
                }
            )
            val modelPickerLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.OpenDocument(),
                onResult = { uri ->
                    if (uri != null) {
                        viewModel.pickValidatedLocalFile(uri, isImage = false)
                    }
                }
            )
            val audioRecPermissionLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.RequestPermission(),
                onResult = { granted ->
                    viewModel.toggleRecording(withAudio = granted)
                }
            )

            fun triggerSafeVideoRecording() {
                if (isRecording) {
                    viewModel.stopVideoRecording()
                } else {
                    val hasMic = ContextCompat.checkSelfPermission(
                        this@MainActivity,
                        Manifest.permission.RECORD_AUDIO
                    ) == PackageManager.PERMISSION_GRANTED
                    if (hasMic) {
                        viewModel.toggleRecording(withAudio = true)
                    } else {
                        audioRecPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                    }
                }
            }

            val strings = AppStrings.get(settings.language)
            val layoutDir = if (settings.language.isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr
            val isViewportActive = currentTab == MainTab.VIEW_3D ||
                currentTab == MainTab.VR ||
                currentTab == MainTab.VIEW_4D ||
                currentTab == MainTab.CAMERA ||
                currentTab == MainTab.RECORD
            val hideDock = isViewportActive && focusMode

            CompositionLocalProvider(LocalLayoutDirection provides layoutDir) {
                MtVistArTheme(darkTheme = settings.darkTheme, isArabic = settings.language.isRtl) {
                    if (showSplash) {
                        SplashScreen(progress = splashProgress, strings = strings)
                    } else {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(MaterialTheme.colorScheme.background)
                                .imePadding()
                        ) {
                            Box(modifier = Modifier.weight(1f)) {
                                when (currentTab) {
                                    MainTab.HOME -> HomeHubScreen(
                                        activeEntity = selectedEntity,
                                        activeMode = viewMode,
                                        language = settings.language,
                                        strings = strings,
                                        onOpenCategory = { cat -> viewModel.openCategory(cat) },
                                        onOpenActiveViewport = { viewModel.navigateToTab(MainTab.VIEW_3D) },
                                        onOpenSettings = { viewModel.navigateToTab(MainTab.SETTINGS) }
                                    )

                                    MainTab.PHOTO_STUDIO -> PhotoStudioScreen(
                                        previewBitmap = studioPreview,
                                        depthBitmap = studioDepth,
                                        adjustments = studioAdj,
                                        canUndoRedo = studioUndoRedo,
                                        strings = strings,
                                        onBackHome = { viewModel.navigateToTab(MainTab.HOME) },
                                        onPickPhoto = {
                                            studioPhotoPickerLauncher.launch(
                                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                            )
                                        },
                                        onAdjustmentsChange = { viewModel.updateStudioAdjustments(it) },
                                        onUndo = { viewModel.undoStudioEdit() },
                                        onRedo = { viewModel.redoStudioEdit() },
                                        onAiEnhance = { viewModel.applyAiAutoEnhanceInStudio() },
                                        onAiDepthMap = { viewModel.generateAiDepthMapInStudio() },
                                        onSaveToGallery = { viewModel.saveStudioPhotoToGallery() },
                                        onExportGlbRelief = { viewModel.exportStudioPhotoToReliefGlb() }
                                    )

                                    MainTab.VIEW_3D,
                                    MainTab.VR,
                                    MainTab.VIEW_4D,
                                    MainTab.CAMERA,
                                    MainTab.RECORD -> ViewportScreen(
                                        selectedEntity = selectedEntity,
                                        viewMode = viewMode,
                                        emotionState = emotionState,
                                        arSurfaceState = arSurfaceState,
                                        language = settings.language,
                                        cameraZoom = cameraZoom,
                                        cameraControls = cameraControls,
                                        isRecording = isRecording,
                                        recordingSeconds = recordingSeconds,
                                        activeReactionBadge = activeReactionBadge,
                                        focusMode = focusMode,
                                        strings = strings,
                                        onBackHome = { viewModel.navigateToTab(MainTab.HOME) },
                                        onOpenModes = { viewModel.setModesSheetVisible(true) },
                                        onOpenSettings = { viewModel.navigateToTab(MainTab.SETTINGS) },
                                        onToggleFocusMode = { viewModel.toggleFocusMode() },
                                        onEntityTappedTickle = { viewModel.onEntityTappedTickle() },
                                        onAttachRefs = { wv, pv -> viewModel.attachViewportRefs(wv, pv) },
                                        onWebReady = { viewModel.pushCurrentStateToWebView() },
                                        onSyncViewport = { w, h -> viewModel.syncViewport(w, h) }
                                    )

                                    MainTab.LIBRARY,
                                    MainTab.GALLERY,
                                    MainTab.FAVORITES -> UnifiedLibraryScreen(
                                        initialSubTab = librarySubTab,
                                        entities = entities,
                                        galleryItems = galleryItems,
                                        favoriteIds = settings.favoriteIds,
                                        projects = projects,
                                        lastInspection = lastInspection,
                                        language = settings.language,
                                        strings = strings,
                                        onBackHome = { viewModel.navigateToTab(MainTab.HOME) },
                                        onOpenSettings = { viewModel.navigateToTab(MainTab.SETTINGS) },
                                        onOpenEntity = { viewModel.selectEntity(it, openViewport = true) },
                                        onToggleFavorite = { viewModel.toggleFavorite(it) },
                                        onSaveCurrentProject = { viewModel.saveCurrentSceneAsProject(it) },
                                        onLoadProject = { viewModel.loadProject(it) },
                                        onDeleteProject = { viewModel.deleteProject(it) },
                                        onOpenPhotoStudio = { viewModel.navigateToTab(MainTab.PHOTO_STUDIO) },
                                        onOpenGames = { viewModel.navigateToTab(MainTab.GAMES) }
                                    )

                                    MainTab.GAMES -> GamesScreen(
                                        entities = entities,
                                        language = settings.language,
                                        strings = strings,
                                        onBackHome = { viewModel.navigateToTab(MainTab.HOME) },
                                        onLaunchIn3D = { viewModel.selectEntity(it, openViewport = true) }
                                    )

                                    MainTab.DIAGNOSTICS -> DiagnosticsScreen(
                                        capabilities = capabilities,
                                        logs = logs,
                                        strings = strings,
                                        onBackHome = { viewModel.navigateToTab(MainTab.HOME) },
                                        onClearLogs = { AppLogger.clear() }
                                    )

                                    MainTab.HELP,
                                    MainTab.SETTINGS -> SettingsScreen(
                                        settings = settings,
                                        strings = strings,
                                        onBackHome = { viewModel.navigateToTab(MainTab.HOME) },
                                        onSetOrientation = { viewModel.setOrientation(it) },
                                        onSetTheme = { viewModel.setDarkTheme(it) },
                                        onSetSound = { viewModel.setSoundEnabled(it) },
                                        onSetVibration = { viewModel.setVibrationEnabled(it) },
                                        onSetLanguage = { viewModel.setLanguage(it) },
                                        onSetQuality = { viewModel.setQuality(it) },
                                        onSetIpdMeters = { viewModel.setIpdMeters(it) },
                                        onOpenDiagnostics = { viewModel.navigateToTab(MainTab.DIAGNOSTICS) },
                                        onResetDefaults = { viewModel.resetSettingsToDefault() }
                                    )
                                }
                            }

                            AnimatedVisibility(
                                visible = !hideDock,
                                enter = fadeIn() + slideInVertically { it },
                                exit = fadeOut() + slideOutVertically { it }
                            ) {
                                MtBottomDock(
                                    currentTab = currentTab,
                                    viewMode = viewMode,
                                    isRecording = isRecording,
                                    recordingSeconds = recordingSeconds,
                                    showModesSheet = showModesSheet,
                                    showInteractSheet = showInteractSheet,
                                    showCaptureSheet = showCaptureSheet,
                                    strings = strings,
                                    onOpenModes = {
                                        if (!isViewportActive) {
                                            viewModel.navigateToTab(MainTab.VIEW_3D)
                                        }
                                        viewModel.setModesSheetVisible(true)
                                    },
                                    onOpenInteract = {
                                        if (!isViewportActive) {
                                            viewModel.navigateToTab(MainTab.VIEW_3D)
                                        }
                                        viewModel.setInteractSheetVisible(true)
                                    },
                                    onCaptureAction = {
                                        if (isRecording) {
                                            viewModel.stopVideoRecording()
                                        } else {
                                            if (!isViewportActive) {
                                                viewModel.navigateToTab(MainTab.VIEW_3D)
                                            }
                                            viewModel.setCaptureSheetVisible(true)
                                        }
                                    },
                                    onOpenLibrary = {
                                        viewModel.openUnifiedLibrary(0)
                                    }
                                )
                            }
                        }

                        if (showModesSheet) {
                            ModesBottomSheet(
                                viewMode = viewMode,
                                overlayConfig = overlayConfig,
                                materialStyle = materialStyle,
                                vrConfig = vrConfig,
                                timelineState = timelineState,
                                cameraControls = cameraControls,
                                cameraZoom = cameraZoom,
                                strings = strings,
                                onSelectMode = { viewModel.setViewMode(it) },
                                onUpdateOverlays = { viewModel.updateOverlayConfig(it) },
                                onMaterialStyleChange = { viewModel.updateMaterialStyle(it) },
                                onVrConfigChange = { viewModel.updateVrConfig(it) },
                                onVrRecenter = { vrHeadTracker.recenter() },
                                onToggleTimelinePlay = { viewModel.toggleTimelinePlay() },
                                onScrubTimeline = { viewModel.scrubTimeline(it) },
                                onCycleTimelineSpeed = { viewModel.cycleTimelineSpeed() },
                                onToggleCameraLens = { viewModel.toggleCameraLens() },
                                onToggleFlash = { viewModel.toggleFlash() },
                                onCameraZoomChange = { viewModel.setCameraZoom(it) },
                                onResetView = { viewModel.resetViewport() },
                                onDismiss = { viewModel.setModesSheetVisible(false) }
                            )
                        }

                        if (showInteractSheet) {
                            InteractAndImportBottomSheet(
                                entities = entities,
                                selectedEntity = selectedEntity,
                                selectedItem = selectedItem,
                                selectedItemGroup = selectedItemGroup,
                                favoriteIds = settings.favoriteIds,
                                language = settings.language,
                                strings = strings,
                                onSelectEntity = { viewModel.selectEntity(it, openViewport = true) },
                                onToggleFavorite = { viewModel.toggleFavorite(it) },
                                onSelectItemGroup = { viewModel.selectItemGroup(it) },
                                onSelectInteractiveItem = { viewModel.selectInteractiveItem(it) },
                                onTriggerAction = { viewModel.triggerAction(it) },
                                onPickPhoto = {
                                    viewModel.setInteractSheetVisible(false)
                                    photoPickerLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                },
                                onPick3dModel = {
                                    viewModel.setInteractSheetVisible(false)
                                    modelPickerLauncher.launch(
                                        arrayOf("model/gltf-binary", "model/gltf+json", "application/octet-stream", "*/*")
                                    )
                                },
                                onLoadUrl = { url ->
                                    viewModel.setInteractSheetVisible(false)
                                    viewModel.importFromUrl(url)
                                },
                                onRebuildOnline = { viewModel.rebuildOnlineModel() },
                                onOpenPhotoStudio = { viewModel.navigateToTab(MainTab.PHOTO_STUDIO) },
                                onDismiss = { viewModel.setInteractSheetVisible(false) }
                            )
                        }

                        if (showCaptureSheet) {
                            CaptureActionBottomSheet(
                                isRecording = isRecording,
                                recordingSeconds = recordingSeconds,
                                strings = strings,
                                onCapturePhoto = { viewModel.capturePhoto() },
                                onToggleRecord = { triggerSafeVideoRecording() },
                                onSaveProject = { viewModel.saveCurrentSceneAsProject("") },
                                onDismiss = { viewModel.setCaptureSheetVisible(false) }
                            )
                        }

                        if (showOverlaysSheet) {
                            ArOverlaysBottomSheet(
                                config = overlayConfig,
                                strings = strings,
                                onUpdate = { viewModel.updateOverlayConfig(it) },
                                onDismiss = { viewModel.setOverlaysSheetVisible(false) }
                            )
                        }

                        if (showImportSheet) {
                            ImportModelBottomSheet(
                                strings = strings,
                                onPickPhoto = {
                                    photoPickerLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                },
                                onPick3dModel = {
                                    modelPickerLauncher.launch(
                                        arrayOf("model/gltf-binary", "model/gltf+json", "application/octet-stream", "*/*")
                                    )
                                },
                                onLoadUrl = { url -> viewModel.importFromUrl(url) },
                                onDismiss = { viewModel.setImportSheetVisible(false) }
                            )
                        }

                        LoadingProcessingModal(
                            state = processModal,
                            strings = strings,
                            onCancel = { viewModel.cancelProcessModal() },
                            onRetry = { viewModel.retryProcessModal() }
                        )

                        SuccessResultModal(
                            state = successModal,
                            strings = strings,
                            onDismiss = { viewModel.dismissSuccessModal() }
                        )
                    }
                }
            }
        }
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        viewModel.syncViewport()
    }

    override fun onResume() {
        super.onResume()
        sensorBridge.start()
        vrHeadTracker.start()
        arCorePlaneTracker.start()
        viewModel.onArSurfaceStateChanged(arCorePlaneTracker.state.value)
        viewModel.syncViewport()
    }

    override fun onPause() {
        super.onPause()
        sensorBridge.stop()
        vrHeadTracker.stop()
        arCorePlaneTracker.stop()
    }
}
