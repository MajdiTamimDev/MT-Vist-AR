package com.example

import android.content.pm.ActivityInfo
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
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.AppLogger
import com.example.localization.AppStrings
import com.example.model.MainTab
import com.example.model.OrientationPref
import com.example.sensors.NewtonSensorBridge
import com.example.sensors.VrHeadTracker
import com.example.ui.components.ArOverlaysBottomSheet
import com.example.ui.components.ImportModelBottomSheet
import com.example.ui.components.LoadingProcessingModal
import com.example.ui.components.MtBottomDock
import com.example.ui.components.SuccessResultModal
import com.example.ui.screens.DiagnosticsScreen
import com.example.ui.screens.FavoritesScreen
import com.example.ui.screens.GalleryScreen
import com.example.ui.screens.GamesScreen
import com.example.ui.screens.HelpScreen
import com.example.ui.screens.HomeHubScreen
import com.example.ui.screens.PhotoStudioScreen
import com.example.ui.screens.ProjectsLibraryScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SplashScreen
import com.example.ui.screens.ViewportScreen
import com.example.ui.theme.MtVistArTheme
import com.example.viewmodel.MtVistViewModel

class MainActivity : ComponentActivity() {
    private val viewModel: MtVistViewModel by viewModels()
    private lateinit var sensorBridge: NewtonSensorBridge
    private lateinit var vrHeadTracker: VrHeadTracker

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

        setContent {
            val settings by viewModel.settings.collectAsStateWithLifecycle()
            val capabilities by viewModel.capabilities.collectAsStateWithLifecycle()
            val showSplash by viewModel.showSplash.collectAsStateWithLifecycle()
            val splashProgress by viewModel.splashProgress.collectAsStateWithLifecycle()
            val currentTab by viewModel.currentTab.collectAsStateWithLifecycle()
            val entities by viewModel.entities.collectAsStateWithLifecycle()
            val selectedEntity by viewModel.selectedEntity.collectAsStateWithLifecycle()
            val selectedItem by viewModel.selectedItem.collectAsStateWithLifecycle()
            val selectedItemGroup by viewModel.selectedItemGroup.collectAsStateWithLifecycle()
            val viewMode by viewModel.viewMode.collectAsStateWithLifecycle()
            val overlayConfig by viewModel.overlayConfig.collectAsStateWithLifecycle()
            val materialStyle by viewModel.materialStyle.collectAsStateWithLifecycle()
            val vrConfig by viewModel.vrConfig.collectAsStateWithLifecycle()
            val cameraControls by viewModel.cameraControls.collectAsStateWithLifecycle()
            val timelineState by viewModel.timelineState.collectAsStateWithLifecycle()
            val cameraZoom by viewModel.cameraZoom.collectAsStateWithLifecycle()
            val isRecording by viewModel.isRecording.collectAsStateWithLifecycle()
            val recordingSeconds by viewModel.recordingSeconds.collectAsStateWithLifecycle()
            val activeReactionBadge by viewModel.activeReactionBadge.collectAsStateWithLifecycle()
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

            val strings = AppStrings.get(settings.language)
            val layoutDir = if (settings.language.isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr

            CompositionLocalProvider(LocalLayoutDirection provides layoutDir) {
                MtVistArTheme(darkTheme = settings.darkTheme, isArabic = settings.language.isRtl) {
                    if (showSplash) {
                        SplashScreen(progress = splashProgress, strings = strings)
                    } else {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(MaterialTheme.colorScheme.background)
                        ) {
                            Box(modifier = Modifier.weight(1f)) {
                                when (currentTab) {
                                    MainTab.HOME -> HomeHubScreen(
                                        strings = strings,
                                        onOpenCategory = { cat -> viewModel.openCategory(cat) },
                                        onOpenImport = { viewModel.setImportSheetVisible(true) },
                                        onOpenStudio = { viewModel.navigateToTab(MainTab.PHOTO_STUDIO) },
                                        onOpenLibrary = { viewModel.navigateToTab(MainTab.LIBRARY) }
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
                                        entities = entities,
                                        selectedEntity = selectedEntity,
                                        selectedItem = selectedItem,
                                        selectedItemGroup = selectedItemGroup,
                                        viewMode = viewMode,
                                        language = settings.language,
                                        orientationPref = settings.orientation,
                                        favoriteIds = settings.favoriteIds,
                                        cameraZoom = cameraZoom,
                                        cameraControls = cameraControls,
                                        materialStyle = materialStyle,
                                        vrConfig = vrConfig,
                                        timelineState = timelineState,
                                        isRecording = isRecording,
                                        recordingSeconds = recordingSeconds,
                                        activeReactionBadge = activeReactionBadge,
                                        strings = strings,
                                        onBackHome = { viewModel.navigateToTab(MainTab.HOME) },
                                        onSelectEntity = { viewModel.selectEntity(it, openViewport = false) },
                                        onSelectMode = { viewModel.setViewMode(it) },
                                        onCycleOrientation = { viewModel.cycleQuickOrientation() },
                                        onOpenImport = { viewModel.setImportSheetVisible(true) },
                                        onRebuildOnline = { viewModel.rebuildOnlineModel() },
                                        onOpenSettings = { viewModel.navigateToTab(MainTab.SETTINGS) },
                                        onOpenOverlays = { viewModel.setOverlaysSheetVisible(true) },
                                        onSaveProjectQuick = { viewModel.saveCurrentSceneAsProject("") },
                                        onToggleFavorite = { viewModel.toggleFavorite(it) },
                                        onZoomViewport = { viewModel.zoomViewport(it) },
                                        onCameraZoomChange = { viewModel.setCameraZoom(it) },
                                        onToggleCameraLens = { viewModel.toggleCameraLens() },
                                        onToggleFlash = { viewModel.toggleFlash() },
                                        onMaterialStyleChange = { viewModel.updateMaterialStyle(it) },
                                        onVrConfigChange = { viewModel.updateVrConfig(it) },
                                        onVrRecenter = { vrHeadTracker.recenter() },
                                        onToggleTimelinePlay = { viewModel.toggleTimelinePlay() },
                                        onScrubTimeline = { viewModel.scrubTimeline(it) },
                                        onCycleTimelineSpeed = { viewModel.cycleTimelineSpeed() },
                                        onResetView = { viewModel.resetViewport() },
                                        onCapturePhoto = { viewModel.capturePhoto() },
                                        onToggleRecord = { viewModel.toggleRecording() },
                                        onSelectItemGroup = { viewModel.selectItemGroup(it) },
                                        onSelectInteractiveItem = { viewModel.selectInteractiveItem(it) },
                                        onTriggerAction = { viewModel.triggerAction(it) },
                                        onAttachRefs = { wv, pv -> viewModel.attachViewportRefs(wv, pv) },
                                        onWebReady = { viewModel.pushCurrentStateToWebView() },
                                        onSyncViewport = { w, h -> viewModel.syncViewport(w, h) }
                                    )

                                    MainTab.GALLERY -> GalleryScreen(
                                        items = galleryItems,
                                        strings = strings,
                                        onBackHome = { viewModel.navigateToTab(MainTab.HOME) }
                                    )

                                    MainTab.LIBRARY -> ProjectsLibraryScreen(
                                        projects = projects,
                                        entities = entities,
                                        lastInspection = lastInspection,
                                        language = settings.language,
                                        strings = strings,
                                        onBackHome = { viewModel.navigateToTab(MainTab.HOME) },
                                        onSaveCurrentProject = { viewModel.saveCurrentSceneAsProject(it) },
                                        onLoadProject = { viewModel.loadProject(it) },
                                        onDeleteProject = { viewModel.deleteProject(it) },
                                        onOpenEntity = { viewModel.selectEntity(it, openViewport = true) }
                                    )

                                    MainTab.FAVORITES -> FavoritesScreen(
                                        entities = entities,
                                        favoriteIds = settings.favoriteIds,
                                        language = settings.language,
                                        strings = strings,
                                        onBackHome = { viewModel.navigateToTab(MainTab.HOME) },
                                        onOpenEntity = { viewModel.selectEntity(it, openViewport = true) }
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

                                    MainTab.HELP -> HelpScreen(
                                        strings = strings,
                                        onBackHome = { viewModel.navigateToTab(MainTab.HOME) }
                                    )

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
                                        onResetDefaults = { viewModel.resetSettingsToDefault() }
                                    )
                                }
                            }

                            MtBottomDock(
                                currentTab = currentTab,
                                isRecording = isRecording,
                                strings = strings,
                                onSelectTab = { viewModel.navigateToTab(it) }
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
        viewModel.syncViewport()
    }

    override fun onPause() {
        super.onPause()
        sensorBridge.stop()
        vrHeadTracker.stop()
    }
}
