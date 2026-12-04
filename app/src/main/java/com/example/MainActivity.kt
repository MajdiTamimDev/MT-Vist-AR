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
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.localization.AppStrings
import com.example.model.MainTab
import com.example.model.OrientationPref
import com.example.sensors.NewtonSensorBridge
import com.example.ui.components.ArOverlaysBottomSheet
import com.example.ui.components.ImportModelBottomSheet
import com.example.ui.components.LoadingProcessingModal
import com.example.ui.components.MtBottomDock
import com.example.ui.components.SuccessResultModal
import com.example.ui.screens.FavoritesScreen
import com.example.ui.screens.GalleryScreen
import com.example.ui.screens.GamesScreen
import com.example.ui.screens.HelpScreen
import com.example.ui.screens.HomeHubScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SplashScreen
import com.example.ui.screens.ViewportScreen
import com.example.ui.theme.DeepSpaceBg
import com.example.ui.theme.MtVistArTheme
import com.example.viewmodel.MtVistViewModel

class MainActivity : ComponentActivity() {
    private val viewModel: MtVistViewModel by viewModels()
    private lateinit var sensorBridge: NewtonSensorBridge

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT)
        )

        sensorBridge = NewtonSensorBridge(this) { ax, ay, az, mag ->
            viewModel.onSensorAcceleration(ax, ay, az, mag)
        }

        setContent {
            val settings by viewModel.settings.collectAsStateWithLifecycle()
            val showSplash by viewModel.showSplash.collectAsStateWithLifecycle()
            val splashProgress by viewModel.splashProgress.collectAsStateWithLifecycle()
            val currentTab by viewModel.currentTab.collectAsStateWithLifecycle()
            val entities by viewModel.entities.collectAsStateWithLifecycle()
            val selectedEntity by viewModel.selectedEntity.collectAsStateWithLifecycle()
            val selectedItem by viewModel.selectedItem.collectAsStateWithLifecycle()
            val selectedItemGroup by viewModel.selectedItemGroup.collectAsStateWithLifecycle()
            val viewMode by viewModel.viewMode.collectAsStateWithLifecycle()
            val overlayConfig by viewModel.overlayConfig.collectAsStateWithLifecycle()
            val cameraZoom by viewModel.cameraZoom.collectAsStateWithLifecycle()
            val isRecording by viewModel.isRecording.collectAsStateWithLifecycle()
            val recordingSeconds by viewModel.recordingSeconds.collectAsStateWithLifecycle()
            val activeReactionBadge by viewModel.activeReactionBadge.collectAsStateWithLifecycle()
            val processModal by viewModel.processModal.collectAsStateWithLifecycle()
            val successModal by viewModel.successModal.collectAsStateWithLifecycle()
            val galleryItems by viewModel.galleryItems.collectAsStateWithLifecycle()
            val showOverlaysSheet by viewModel.showOverlaysSheet.collectAsStateWithLifecycle()
            val showImportSheet by viewModel.showImportSheet.collectAsStateWithLifecycle()

            LaunchedEffect(settings.orientation) {
                requestedOrientation = when (settings.orientation) {
                    OrientationPref.AUTO -> ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
                    OrientationPref.LANDSCAPE -> ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
                    OrientationPref.PORTRAIT -> ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
                }
            }

            // Google Play compliant zero-permission Photo Picker & SAF model picker
            val photoPickerLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.PickVisualMedia(),
                onResult = { uri ->
                    if (uri != null) {
                        viewModel.pickValidatedLocalFile(uri, isImage = true)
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
                MtVistArTheme(isArabic = settings.language.isRtl) {
                    if (showSplash) {
                        SplashScreen(progress = splashProgress, strings = strings)
                    } else {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(DeepSpaceBg)
                        ) {
                            Box(modifier = Modifier.weight(1f)) {
                                when (currentTab) {
                                    MainTab.HOME -> HomeHubScreen(
                                        strings = strings,
                                        onOpenCategory = { cat -> viewModel.openCategory(cat) },
                                        onOpenImport = { viewModel.setImportSheetVisible(true) }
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
                                        onToggleFavorite = { viewModel.toggleFavorite(it) },
                                        onZoomViewport = { viewModel.zoomViewport(it) },
                                        onCameraZoomChange = { viewModel.setCameraZoom(it) },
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

                                    MainTab.HELP -> HelpScreen(
                                        strings = strings,
                                        onBackHome = { viewModel.navigateToTab(MainTab.HOME) }
                                    )

                                    MainTab.SETTINGS -> SettingsScreen(
                                        settings = settings,
                                        strings = strings,
                                        onBackHome = { viewModel.navigateToTab(MainTab.HOME) },
                                        onSetOrientation = { viewModel.setOrientation(it) },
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
        viewModel.syncViewport()
    }

    override fun onPause() {
        super.onPause()
        sensorBridge.stop()
    }
}
