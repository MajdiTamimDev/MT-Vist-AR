package com.example.viewmodel

import android.app.Application
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.net.Uri
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.provider.OpenableColumns
import android.util.Base64
import android.webkit.WebView
import androidx.camera.view.PreviewView
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.AiVisionEngine
import com.example.ar.ArSurfaceState
import com.example.assets.AssetInspection
import com.example.assets.ModelAssetInspector
import com.example.assets.ObjToGlbConverter
import com.example.assets.ReliefMeshExporter
import com.example.audio.SoundEngine
import com.example.core.AppLogger
import com.example.core.CoreRuntime
import com.example.core.DeviceCapabilities
import com.example.core.ErrorManager
import com.example.data.CatalogRepository
import com.example.data.SettingsRepository
import com.example.engine4d.TemporalSceneTimeline
import com.example.engine4d.TimelineState
import com.example.image.ImageAdjustments
import com.example.image.ImageEditSession
import com.example.image.ImageEditorEngine
import com.example.localization.AppStrings
import com.example.media.GalleryStorage
import com.example.media.ImageCutoutEngine
import com.example.media.ViewportVideoRecorder
import com.example.model.AppLanguage
import com.example.model.AppSettings
import com.example.model.CameraControlsState
import com.example.model.CatalogEntity
import com.example.model.CategoryId
import com.example.model.EntityAction
import com.example.model.EntityEmotion
import com.example.model.GalleryMediaItem
import com.example.model.InteractiveItem
import com.example.model.InteractiveItemGroup
import com.example.model.MainTab
import com.example.model.MaterialStyleConfig
import com.example.model.OrientationPref
import com.example.model.OverlayConfig
import com.example.model.ProcessModalState
import com.example.model.RenderQuality
import com.example.model.SuccessModalState
import com.example.model.ViewMode
import com.example.model.VrConfig
import com.example.projects.ProjectManager
import com.example.projects.SceneProject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.concurrent.TimeUnit
import kotlin.coroutines.resume

class MtVistViewModel(application: Application) : AndroidViewModel(application) {
    private val appContext = application.applicationContext
    private val settingsRepo = SettingsRepository(appContext)
    private val projectManager = ProjectManager(appContext)
    private val timelineController = TemporalSceneTimeline()
    val soundEngine = SoundEngine(appContext)
    private val videoRecorder = ViewportVideoRecorder()
    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(45, TimeUnit.SECONDS)
        .build()

    val settings: StateFlow<AppSettings> = settingsRepo.settingsFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = AppSettings()
    )

    private val _capabilities = MutableStateFlow(CoreRuntime.probeDeviceCapabilities(appContext))
    val capabilities: StateFlow<DeviceCapabilities> = _capabilities.asStateFlow()

    private val _arSurfaceState = MutableStateFlow(ArSurfaceState())
    val arSurfaceState: StateFlow<ArSurfaceState> = _arSurfaceState.asStateFlow()

    private val _showSplash = MutableStateFlow(true)
    val showSplash: StateFlow<Boolean> = _showSplash.asStateFlow()

    private val _splashProgress = MutableStateFlow(0f)
    val splashProgress: StateFlow<Float> = _splashProgress.asStateFlow()

    private val _currentTab = MutableStateFlow(MainTab.HOME)
    val currentTab: StateFlow<MainTab> = _currentTab.asStateFlow()

    private val _selectedCategory = MutableStateFlow<CategoryId?>(null)
    val selectedCategory: StateFlow<CategoryId?> = _selectedCategory.asStateFlow()

    private val _entities = MutableStateFlow(CatalogRepository.defaultEntities)
    val entities: StateFlow<List<CatalogEntity>> = _entities.asStateFlow()

    private val _selectedEntity = MutableStateFlow(CatalogRepository.defaultEntities.first())
    val selectedEntity: StateFlow<CatalogEntity> = _selectedEntity.asStateFlow()

    private val _selectedItemGroup = MutableStateFlow(InteractiveItemGroup.FOOD)
    val selectedItemGroup: StateFlow<InteractiveItemGroup> = _selectedItemGroup.asStateFlow()

    private val _selectedItem = MutableStateFlow(CatalogRepository.interactiveItems.first())
    val selectedItem: StateFlow<InteractiveItem> = _selectedItem.asStateFlow()

    private val _viewMode = MutableStateFlow(ViewMode.MODE_3D)
    val viewMode: StateFlow<ViewMode> = _viewMode.asStateFlow()

    private val _emotionState = MutableStateFlow(EntityEmotion.CURIOUS)
    val emotionState: StateFlow<EntityEmotion> = _emotionState.asStateFlow()

    private val _overlayConfig = MutableStateFlow(OverlayConfig())
    val overlayConfig: StateFlow<OverlayConfig> = _overlayConfig.asStateFlow()

    private val _materialStyle = MutableStateFlow(MaterialStyleConfig())
    val materialStyle: StateFlow<MaterialStyleConfig> = _materialStyle.asStateFlow()

    private val _vrConfig = MutableStateFlow(VrConfig())
    val vrConfig: StateFlow<VrConfig> = _vrConfig.asStateFlow()

    private val _cameraControls = MutableStateFlow(CameraControlsState())
    val cameraControls: StateFlow<CameraControlsState> = _cameraControls.asStateFlow()

    private val _timelineState = MutableStateFlow(TimelineState())
    val timelineState: StateFlow<TimelineState> = _timelineState.asStateFlow()

    private val _cameraZoom = MutableStateFlow(0f)
    val cameraZoom: StateFlow<Float> = _cameraZoom.asStateFlow()

    private val _isRecording = MutableStateFlow(false)
    val isRecording: StateFlow<Boolean> = _isRecording.asStateFlow()

    private val _recordingSeconds = MutableStateFlow(0)
    val recordingSeconds: StateFlow<Int> = _recordingSeconds.asStateFlow()

    private val _activeReactionBadge = MutableStateFlow<String?>(null)
    val activeReactionBadge: StateFlow<String?> = _activeReactionBadge.asStateFlow()

    private val _processModal = MutableStateFlow(ProcessModalState())
    val processModal: StateFlow<ProcessModalState> = _processModal.asStateFlow()

    private val _successModal = MutableStateFlow(SuccessModalState())
    val successModal: StateFlow<SuccessModalState> = _successModal.asStateFlow()

    private val _galleryItems = MutableStateFlow<List<GalleryMediaItem>>(emptyList())
    val galleryItems: StateFlow<List<GalleryMediaItem>> = _galleryItems.asStateFlow()

    private val _projects = MutableStateFlow<List<SceneProject>>(emptyList())
    val projects: StateFlow<List<SceneProject>> = _projects.asStateFlow()

    private val _lastInspection = MutableStateFlow<AssetInspection?>(null)
    val lastInspection: StateFlow<AssetInspection?> = _lastInspection.asStateFlow()

    private var editSession: ImageEditSession? = null
    private val _studioAdjustments = MutableStateFlow(ImageAdjustments())
    val studioAdjustments: StateFlow<ImageAdjustments> = _studioAdjustments.asStateFlow()

    private val _studioPreviewBitmap = MutableStateFlow<Bitmap?>(null)
    val studioPreviewBitmap: StateFlow<Bitmap?> = _studioPreviewBitmap.asStateFlow()

    private val _studioDepthBitmap = MutableStateFlow<Bitmap?>(null)
    val studioDepthBitmap: StateFlow<Bitmap?> = _studioDepthBitmap.asStateFlow()

    private val _studioCanUndoRedo = MutableStateFlow(Pair(false, false))
    val studioCanUndoRedo: StateFlow<Pair<Boolean, Boolean>> = _studioCanUndoRedo.asStateFlow()

    private val _showOverlaysSheet = MutableStateFlow(false)
    val showOverlaysSheet: StateFlow<Boolean> = _showOverlaysSheet.asStateFlow()

    private val _showImportSheet = MutableStateFlow(false)
    val showImportSheet: StateFlow<Boolean> = _showImportSheet.asStateFlow()

    private val _focusMode = MutableStateFlow(false)
    val focusMode: StateFlow<Boolean> = _focusMode.asStateFlow()

    private val _showModesSheet = MutableStateFlow(false)
    val showModesSheet: StateFlow<Boolean> = _showModesSheet.asStateFlow()

    private val _showInteractSheet = MutableStateFlow(false)
    val showInteractSheet: StateFlow<Boolean> = _showInteractSheet.asStateFlow()

    private val _showCaptureSheet = MutableStateFlow(false)
    val showCaptureSheet: StateFlow<Boolean> = _showCaptureSheet.asStateFlow()

    private val _librarySubTab = MutableStateFlow(0)
    val librarySubTab: StateFlow<Int> = _librarySubTab.asStateFlow()

    private val _lastPhotoRawBytes = MutableStateFlow<ByteArray?>(null)

    private var webView: WebView? = null
    private var previewView: PreviewView? = null
    private var importJob: Job? = null
    private var recordingJob: Job? = null
    private var timelineJob: Job? = null
    private var emotionResetJob: Job? = null
    private var lastRetryAction: (() -> Unit)? = null
    private var latestVrPose = Triple(0f, 0f, 0f)

    init {
        AppLogger.info("CoreRuntime", "Probed capabilities: ${_capabilities.value.arModeStatus}")
        viewModelScope.launch {
            launch { soundEngine.ensureAllEntitySoundsPreloaded() }
            launch { _projects.value = projectManager.listProjects() }
            launch {
                settingsRepo.settingsFlow.collect { s ->
                    if (_vrConfig.value.ipdMeters != s.ipdMeters) {
                        _vrConfig.value = _vrConfig.value.copy(ipdMeters = s.ipdMeters)
                    }
                }
            }
            restoreAutoSaveIfPresent()
            for (step in 1..20) {
                _splashProgress.value = step / 20f
                delay(65L)
            }
            _showSplash.value = false
        }
        refreshGallery()
        startTimelineTicker()
    }

    private fun startTimelineTicker() {
        timelineJob?.cancel()
        timelineJob = viewModelScope.launch {
            while (isActive) {
                if (_currentTab.value == MainTab.VIEW_3D && _viewMode.value == ViewMode.MODE_4D && _timelineState.value.isPlaying) {
                    val next = timelineController.step(_timelineState.value, 0.05f) { kf ->
                        soundEngine.playEntitySound(_selectedEntity.value.id, kf.action, settings.value.soundEnabled)
                    }
                    _timelineState.value = next
                    webView?.post {
                        webView?.evaluateJavascript(
                            "window.mtSyncTimeline && window.mtSyncTimeline(${next.currentSec}, ${next.isPlaying}, ${next.speedMultiplier});",
                            null
                        )
                    }
                }
                delay(50L)
            }
        }
    }

    private fun restoreAutoSaveIfPresent() {
        val saved = projectManager.readAutoSave() ?: return
        val match = _entities.value.firstOrNull { it.id == saved.entityId }
        if (match != null) {
            _selectedEntity.value = match
            _viewMode.value = saved.viewMode
            _materialStyle.value = MaterialStyleConfig(
                scale = saved.modelScale,
                roughness = saved.roughness,
                metallic = saved.metallic,
                tintHex = saved.tintHex
            )
            _overlayConfig.value = saved.overlayConfig
            AppLogger.info("AutoSave", "Restored autosaved session (${saved.entityId} / ${saved.viewMode.label})")
        }
    }

    private fun persistAutoSave() {
        val cur = SceneProject(
            id = "autosave",
            name = "AutoSave",
            entityId = _selectedEntity.value.id,
            viewMode = _viewMode.value,
            modelScale = _materialStyle.value.scale,
            tintHex = _materialStyle.value.tintHex,
            roughness = _materialStyle.value.roughness,
            metallic = _materialStyle.value.metallic,
            overlayConfig = _overlayConfig.value,
            timelineSec = _timelineState.value.currentSec
        )
        projectManager.writeAutoSave(cur)
    }

    fun attachViewportRefs(wv: WebView?, pv: PreviewView?) {
        webView = wv
        previewView = pv
    }

    fun syncViewport(widthPx: Int? = null, heightPx: Int? = null) {
        val wv = webView ?: return
        val js = if (widthPx != null && heightPx != null) {
            "window.mtSyncViewport && window.mtSyncViewport($widthPx, $heightPx);"
        } else {
            "window.mtSyncViewport && window.mtSyncViewport();"
        }
        wv.post { wv.evaluateJavascript(js, null) }
    }

    fun onArSurfaceStateChanged(surfaceState: ArSurfaceState) {
        _arSurfaceState.value = surfaceState
        if (_viewMode.value == ViewMode.AR || _viewMode.value == ViewMode.MODE_4D) {
            webView?.post {
                webView?.evaluateJavascript(
                    "window.mtSetArSurfacePose && window.mtSetArSurfacePose(${surfaceState.horizonPitchRad}, ${surfaceState.horizonRollRad}, ${surfaceState.groundOffsetY});",
                    null
                )
            }
        }
    }

    fun navigateToTab(tab: MainTab) {
        when (tab) {
            MainTab.HOME -> {
                _selectedCategory.value = null
                _currentTab.value = MainTab.HOME
            }
            MainTab.VIEW_3D -> {
                setViewMode(ViewMode.MODE_3D)
                _currentTab.value = MainTab.VIEW_3D
            }
            MainTab.VR -> {
                setViewMode(ViewMode.VR)
                _currentTab.value = MainTab.VIEW_3D
            }
            MainTab.VIEW_4D -> {
                setViewMode(ViewMode.MODE_4D)
                _currentTab.value = MainTab.VIEW_3D
            }
            MainTab.CAMERA -> {
                setViewMode(ViewMode.AR)
                _currentTab.value = MainTab.VIEW_3D
            }
            MainTab.RECORD -> {
                setViewMode(ViewMode.AR)
                _currentTab.value = MainTab.VIEW_3D
                toggleRecording(withAudio = false)
            }
            MainTab.GALLERY -> {
                refreshGallery()
                _librarySubTab.value = 1
                _currentTab.value = MainTab.LIBRARY
            }
            MainTab.LIBRARY -> {
                refreshGallery()
                _projects.value = projectManager.listProjects()
                _currentTab.value = MainTab.LIBRARY
            }
            MainTab.FAVORITES -> {
                refreshGallery()
                _projects.value = projectManager.listProjects()
                _librarySubTab.value = 2
                _currentTab.value = MainTab.LIBRARY
            }
            MainTab.DIAGNOSTICS -> {
                _capabilities.value = CoreRuntime.probeDeviceCapabilities(appContext)
                _currentTab.value = MainTab.DIAGNOSTICS
            }
            else -> _currentTab.value = tab
        }
    }

    fun openUnifiedLibrary(subTab: Int = 0) {
        _librarySubTab.value = subTab.coerceIn(0, 2)
        refreshGallery()
        _projects.value = projectManager.listProjects()
        _currentTab.value = MainTab.LIBRARY
    }

    fun setLibrarySubTab(subTab: Int) {
        _librarySubTab.value = subTab.coerceIn(0, 2)
    }

    fun toggleFocusMode() {
        _focusMode.value = !_focusMode.value
    }

    fun setModesSheetVisible(visible: Boolean) {
        _showModesSheet.value = visible
        if (visible) {
            _showInteractSheet.value = false
            _showCaptureSheet.value = false
        }
    }

    fun setInteractSheetVisible(visible: Boolean) {
        _showInteractSheet.value = visible
        if (visible) {
            _showModesSheet.value = false
            _showCaptureSheet.value = false
        }
    }

    fun setCaptureSheetVisible(visible: Boolean) {
        _showCaptureSheet.value = visible
        if (visible) {
            _showModesSheet.value = false
            _showInteractSheet.value = false
        }
    }

    fun openCategory(category: CategoryId) {
        _selectedCategory.value = category
        val firstMatch = _entities.value.firstOrNull { it.category == category }
        if (firstMatch != null) {
            selectEntity(firstMatch, openViewport = true)
        }
    }

    fun selectEntity(entity: CatalogEntity, openViewport: Boolean = true) {
        _selectedEntity.value = entity
        setEmotion(EntityEmotion.CURIOUS, autoResetMs = 0L)
        if (openViewport) {
            _currentTab.value = MainTab.VIEW_3D
        }
        pushEntityToWebView(entity)
        soundEngine.playEntitySound(entity.id, EntityAction.BASE, settings.value.soundEnabled)
        persistAutoSave()
    }

    fun setViewMode(mode: ViewMode) {
        _viewMode.value = mode
        webView?.post {
            webView?.evaluateJavascript("window.mtSetViewMode('${mode.jsName}');", null)
        }
        if (mode == ViewMode.VR) {
            pushVrPoseToWebView()
        }
        persistAutoSave()
    }

    fun updateMaterialStyle(updated: MaterialStyleConfig) {
        _materialStyle.value = updated
        val json = JSONObject().apply {
            put("scale", updated.scale.toDouble())
            put("roughness", updated.roughness.toDouble())
            put("metallic", updated.metallic.toDouble())
            put("tintHex", updated.tintHex)
        }.toString()
        webView?.post {
            webView?.evaluateJavascript("window.mtApplyMaterialStyle && window.mtApplyMaterialStyle(${JSONObject.quote(json)});", null)
        }
        persistAutoSave()
    }

    fun updateVrConfig(updated: VrConfig) {
        _vrConfig.value = updated
        viewModelScope.launch { settingsRepo.setIpdMeters(updated.ipdMeters) }
        pushVrPoseToWebView()
    }

    fun onVrHeadPoseChanged(yawRad: Float, pitchRad: Float, rollRad: Float) {
        latestVrPose = Triple(yawRad, pitchRad, rollRad)
        if (_viewMode.value == ViewMode.VR && _vrConfig.value.headTrackingEnabled) {
            pushVrPoseToWebView()
        }
    }

    private fun pushVrPoseToWebView() {
        val cfg = _vrConfig.value
        val (y, p, r) = if (cfg.headTrackingEnabled) latestVrPose else Triple(0f, 0f, 0f)
        webView?.post {
            webView?.evaluateJavascript(
                "window.mtApplyVrHeadPose && window.mtApplyVrHeadPose($y, $p, $r, ${cfg.ipdMeters}, ${cfg.barrelDistortion});",
                null
            )
        }
    }

    fun toggleCameraLens() {
        _cameraControls.value = _cameraControls.value.copy(useFrontCamera = !_cameraControls.value.useFrontCamera)
    }

    fun toggleFlash() {
        _cameraControls.value = _cameraControls.value.copy(flashEnabled = !_cameraControls.value.flashEnabled)
    }

    fun setCameraExposure(index: Int) {
        _cameraControls.value = _cameraControls.value.copy(exposureIndex = index.coerceIn(-4, 4))
    }

    fun toggleTimelinePlay() {
        val next = _timelineState.value.copy(isPlaying = !_timelineState.value.isPlaying)
        _timelineState.value = next
        webView?.post {
            webView?.evaluateJavascript(
                "window.mtSyncTimeline && window.mtSyncTimeline(${next.currentSec}, ${next.isPlaying}, ${next.speedMultiplier});",
                null
            )
        }
    }

    fun scrubTimeline(targetSec: Float) {
        val next = timelineController.scrubTo(_timelineState.value, targetSec)
        _timelineState.value = next
        webView?.post {
            webView?.evaluateJavascript(
                "window.mtSyncTimeline && window.mtSyncTimeline(${next.currentSec}, ${next.isPlaying}, ${next.speedMultiplier});",
                null
            )
        }
    }

    fun cycleTimelineSpeed() {
        val cur = _timelineState.value.speedMultiplier
        val nextSpeed = when {
            cur < 0.8f -> 1.0f
            cur < 1.5f -> 2.0f
            else -> 0.5f
        }
        val next = _timelineState.value.copy(speedMultiplier = nextSpeed)
        _timelineState.value = next
        webView?.post {
            webView?.evaluateJavascript(
                "window.mtSyncTimeline && window.mtSyncTimeline(${next.currentSec}, ${next.isPlaying}, ${next.speedMultiplier});",
                null
            )
        }
    }

    fun setOrientation(pref: OrientationPref) {
        viewModelScope.launch { settingsRepo.setOrientation(pref) }
    }

    fun setLanguage(lang: AppLanguage) {
        viewModelScope.launch { settingsRepo.setLanguage(lang) }
    }

    fun setSoundEnabled(enabled: Boolean) {
        viewModelScope.launch { settingsRepo.setSoundEnabled(enabled) }
    }

    fun setVibrationEnabled(enabled: Boolean) {
        viewModelScope.launch { settingsRepo.setVibrationEnabled(enabled) }
    }

    fun setDarkTheme(dark: Boolean) {
        viewModelScope.launch { settingsRepo.setDarkTheme(dark) }
    }

    fun setQuality(quality: RenderQuality) {
        viewModelScope.launch {
            settingsRepo.setQuality(quality)
            webView?.post {
                webView?.evaluateJavascript("window.mtSetQuality(${quality.pixelRatio});", null)
            }
        }
    }

    fun setIpdMeters(ipdMeters: Float) {
        val clamped = ipdMeters.coerceIn(0.052f, 0.076f)
        _vrConfig.value = _vrConfig.value.copy(ipdMeters = clamped)
        viewModelScope.launch { settingsRepo.setIpdMeters(clamped) }
        if (_viewMode.value == ViewMode.VR) {
            pushVrPoseToWebView()
        }
    }

    fun toggleFavorite(entityId: String) {
        viewModelScope.launch { settingsRepo.toggleFavorite(entityId) }
    }

    fun resetSettingsToDefault() {
        viewModelScope.launch {
            settingsRepo.resetToDefaults()
            _vrConfig.value = VrConfig()
            webView?.post { webView?.evaluateJavascript("window.mtSetQuality(2.0);", null) }
        }
    }

    fun setCameraZoom(zoom: Float) {
        _cameraZoom.value = zoom.coerceIn(0f, 1f)
    }

    fun zoomViewport(delta: Float) {
        webView?.post { webView?.evaluateJavascript("window.mtZoom($delta);", null) }
    }

    fun resetViewport() {
        setEmotion(EntityEmotion.CURIOUS, 0L)
        webView?.post { webView?.evaluateJavascript("window.mtResetView();", null) }
        vibrateLight()
    }

    fun selectItemGroup(group: InteractiveItemGroup) {
        _selectedItemGroup.value = group
        val first = CatalogRepository.interactiveItems.firstOrNull { it.group == group }
        if (first != null) _selectedItem.value = first
    }

    fun selectInteractiveItem(item: InteractiveItem) {
        _selectedItem.value = item
        _selectedItemGroup.value = item.group
    }

    private fun setEmotion(emotion: EntityEmotion, autoResetMs: Long = 2600L) {
        _emotionState.value = emotion
        emotionResetJob?.cancel()
        if (autoResetMs > 0L && emotion != EntityEmotion.CURIOUS) {
            emotionResetJob = viewModelScope.launch {
                delay(autoResetMs)
                _emotionState.value = EntityEmotion.CURIOUS
            }
        }
    }

    fun onEntityTappedTickle() {
        val entity = _selectedEntity.value
        val strings = AppStrings.get(settings.value.language)
        soundEngine.playEntitySound(entity.id, EntityAction.TICKLE, settings.value.soundEnabled)
        vibrateLight()
        setEmotion(EntityEmotion.HAPPY)
        _activeReactionBadge.value = strings.tickle
        viewModelScope.launch {
            delay(1800L)
            if (_activeReactionBadge.value == strings.tickle) {
                _activeReactionBadge.value = null
            }
        }
    }

    fun triggerAction(action: EntityAction) {
        val entity = _selectedEntity.value
        val item = _selectedItem.value
        val strings = AppStrings.get(settings.value.language)
        soundEngine.playEntitySound(entity.id, action, settings.value.soundEnabled)
        vibrateLight()

        when (action) {
            EntityAction.EAT, EntityAction.DRINK -> {
                viewModelScope.launch {
                    delay(820L)
                    setEmotion(EntityEmotion.GRATEFUL, 2800L)
                }
            }
            EntityAction.TICKLE -> setEmotion(EntityEmotion.HAPPY, 2600L)
            EntityAction.SHAKE -> setEmotion(EntityEmotion.DIZZY_SAD, 2400L)
            EntityAction.LISTEN -> setEmotion(EntityEmotion.EXCITED, 2000L)
            EntityAction.BASE -> setEmotion(EntityEmotion.CURIOUS, 0L)
        }

        val label = when (action) {
            EntityAction.EAT -> "${item.localizedName(settings.value.language)} - ${strings.feed}"
            EntityAction.DRINK -> "${item.localizedName(settings.value.language)} - ${strings.drink}"
            EntityAction.SHAKE -> strings.shake
            EntityAction.TICKLE -> strings.tickle
            EntityAction.LISTEN -> strings.listen
            EntityAction.BASE -> entity.localizedName(settings.value.language)
        }
        _activeReactionBadge.value = label
        viewModelScope.launch {
            delay(1800L)
            if (_activeReactionBadge.value == label) {
                _activeReactionBadge.value = null
            }
        }

        val safeLabel = JSONObject.quote(item.localizedName(AppLanguage.EN))
        val safeColor = JSONObject.quote(item.colorHex)
        val safeId = JSONObject.quote(item.id)
        _showInteractSheet.value = false
        webView?.post {
            webView?.evaluateJavascript(
                "window.mtTriggerAction('${action.suffix}', $safeId, $safeLabel, $safeColor);",
                null
            )
        }
    }

    fun onSensorAcceleration(ax: Float, ay: Float, az: Float, magnitude: Float) {
        if (_currentTab.value != MainTab.VIEW_3D) return
        webView?.post {
            webView?.evaluateJavascript("window.mtApplySensorImpulse($ax, $ay, $az);", null)
        }
        if (magnitude > 10.2f) {
            val pan = (ax / 12f).coerceIn(-1f, 1f)
            setEmotion(EntityEmotion.DIZZY_SAD, 2400L)
            webView?.post {
                webView?.evaluateJavascript("window.mtTriggerEmotion && window.mtTriggerEmotion('dizzy_sad');", null)
            }
            soundEngine.playEntitySound(
                _selectedEntity.value.id,
                EntityAction.SHAKE,
                settings.value.soundEnabled,
                stereoPan = pan
            )
            vibrateLight()
        }
    }

    fun setOverlaysSheetVisible(visible: Boolean) {
        _showOverlaysSheet.value = visible
    }

    fun setImportSheetVisible(visible: Boolean) {
        _showImportSheet.value = visible
    }

    fun updateOverlayConfig(updated: OverlayConfig) {
        _overlayConfig.value = updated
        val json = JSONObject().apply {
            put("holographicRing", updated.holographicRing)
            put("neonGrid", updated.neonGrid)
            put("starfield", updated.starfield)
            put("floorShadow", updated.floorShadow)
            put("rimGlow", updated.rimGlow)
            put("strongCutout", updated.strongCutout)
        }.toString()
        webView?.post {
            webView?.evaluateJavascript("window.mtSetOverlays(${JSONObject.quote(json)});", null)
        }
        persistAutoSave()
    }

    fun pushCurrentStateToWebView() {
        pushEntityToWebView(_selectedEntity.value)
        updateOverlayConfig(_overlayConfig.value)
        updateMaterialStyle(_materialStyle.value)
        webView?.post {
            webView?.evaluateJavascript("window.mtSetViewMode('${_viewMode.value.jsName}');", null)
            webView?.evaluateJavascript("window.mtSetQuality(${settings.value.quality.pixelRatio});", null)
        }
        if (_viewMode.value == ViewMode.VR) {
            pushVrPoseToWebView()
        }
    }

    private fun resolveCachedGlbUri(entityId: String): String? {
        val localFile = File(appContext.filesDir, "models/$entityId.glb")
        if (localFile.isFile && localFile.length() > 16L) {
            return "file://${localFile.absolutePath}"
        }
        return runCatching {
            appContext.assets.list("models")?.contains("$entityId.glb") == true
        }.getOrDefault(false).let { existsInAssets ->
            if (existsInAssets) "file:///android_asset/models/$entityId.glb" else null
        }
    }

    private fun pushEntityToWebView(entity: CatalogEntity) {
        val json = entityToJson(entity)
        webView?.post {
            webView?.evaluateJavascript("window.mtLoadEntity(${JSONObject.quote(json)});", null)
        }
    }

    private fun entityToJson(entity: CatalogEntity): String {
        val ext = entity.remoteUrl?.substringAfterLast('.', "")?.lowercase() ?: "glb"
        val cachedGlb = resolveCachedGlbUri(entity.id)
        return JSONObject().apply {
            put("id", entity.id)
            put("modelType", entity.modelType)
            put("source", entity.source)
            put("mass", entity.mass.toDouble())
            put("primaryColor", entity.primaryColorHex)
            put("accentColor", entity.accentColorHex)
            put("photoAssetPath", entity.photoAssetPath ?: JSONObject.NULL)
            put("remoteUrl", entity.remoteUrl ?: JSONObject.NULL)
            put("localDataUri", entity.localDataUri ?: JSONObject.NULL)
            put("localGlbAssetPath", cachedGlb ?: JSONObject.NULL)
            put("fileExt", ext)
        }.toString()
    }

    fun loadPhotoIntoStudio(uri: Uri) {
        viewModelScope.launch {
            try {
                val bmp = withContext(Dispatchers.IO) {
                    appContext.contentResolver.openInputStream(uri)?.use { stream ->
                        val opts = BitmapFactory.Options().apply { inPreferredConfig = Bitmap.Config.ARGB_8888 }
                        BitmapFactory.decodeStream(stream, null, opts)
                    }
                } ?: return@launch

                val maxDim = 1024
                val scaled = if (maxOf(bmp.width, bmp.height) > maxDim) {
                    val s = maxDim.toFloat() / maxOf(bmp.width, bmp.height)
                    Bitmap.createScaledBitmap(bmp, (bmp.width * s).toInt(), (bmp.height * s).toInt(), true).also {
                        if (it !== bmp) bmp.recycle()
                    }
                } else bmp

                editSession = ImageEditSession(scaled)
                _studioAdjustments.value = ImageAdjustments()
                _studioDepthBitmap.value = null
                refreshStudioPreview()
                _currentTab.value = MainTab.PHOTO_STUDIO
                AppLogger.info("PhotoStudio", "Loaded photo ${scaled.width}x${scaled.height} into editor")
            } catch (e: Exception) {
                ErrorManager.report("STUDIO_LOAD", e.localizedMessage ?: "Failed to load image")
            }
        }
    }

    fun updateStudioAdjustments(next: ImageAdjustments) {
        val session = editSession ?: return
        session.applyChange(next)
        _studioAdjustments.value = next
        _studioCanUndoRedo.value = Pair(session.canUndo(), session.canRedo())
        viewModelScope.launch { refreshStudioPreview() }
    }

    fun undoStudioEdit() {
        val session = editSession ?: return
        _studioAdjustments.value = session.undo()
        _studioCanUndoRedo.value = Pair(session.canUndo(), session.canRedo())
        viewModelScope.launch { refreshStudioPreview() }
    }

    fun redoStudioEdit() {
        val session = editSession ?: return
        _studioAdjustments.value = session.redo()
        _studioCanUndoRedo.value = Pair(session.canUndo(), session.canRedo())
        viewModelScope.launch { refreshStudioPreview() }
    }

    fun applyAiAutoEnhanceInStudio() {
        val current = _studioPreviewBitmap.value ?: return
        viewModelScope.launch {
            val enhanced = AiVisionEngine.autoEnhanceBitmap(current)
            editSession = ImageEditSession(enhanced)
            _studioAdjustments.value = ImageAdjustments()
            _studioCanUndoRedo.value = Pair(false, false)
            _studioPreviewBitmap.value = enhanced
            AppLogger.info("AiVision", "Applied histogram percentile auto-enhancement")
        }
    }

    fun generateAiDepthMapInStudio() {
        val current = _studioPreviewBitmap.value ?: return
        viewModelScope.launch {
            _studioDepthBitmap.value = AiVisionEngine.estimateDepthBitmap(current)
            AppLogger.info("AiVision", "Generated Sobel depth estimation preview")
        }
    }

    fun saveStudioPhotoToGallery() {
        val bmp = _studioPreviewBitmap.value ?: return
        val strings = AppStrings.get(settings.value.language)
        viewModelScope.launch {
            val res = GalleryStorage.savePhotoToGallery(appContext, bmp)
            if (res.isSuccess) {
                refreshGallery()
                _successModal.value = SuccessModalState(true, strings.successTitle, strings.savedToGallery)
            } else {
                ErrorManager.report("GALLERY_SAVE", res.exceptionOrNull()?.localizedMessage ?: "Save failed")
            }
        }
    }

    fun exportStudioPhotoToReliefGlb() {
        val bmp = _studioPreviewBitmap.value ?: return
        val strings = AppStrings.get(settings.value.language)
        viewModelScope.launch {
            _processModal.value = ProcessModalState(true, 0.25f, strings.exportGlbRelief, strings.loadingProcessing)
            try {
                val outDir = File(appContext.filesDir, "relief_exports/${System.currentTimeMillis()}")
                val exported = withContext(Dispatchers.Default) {
                    ReliefMeshExporter.export(bmp, outDir, "studio_relief", alsoBuildGlb = true)
                }
                val glb = exported.glb ?: exported.obj
                val inspection = ModelAssetInspector.inspect(glb)
                _lastInspection.value = inspection
                val rawOut = ByteArrayOutputStream()
                bmp.compress(Bitmap.CompressFormat.PNG, 95, rawOut)
                processImportedBytes(rawOut.toByteArray(), "studio_relief.png", isImage = true, remoteUrl = null)
                AppLogger.info("ReliefExporter", "Exported double-sided OBJ (${exported.vertices} verts) + GLB (${glb.length()} bytes)")
            } catch (e: Exception) {
                _processModal.value = ProcessModalState(
                    visible = true,
                    progress = 0f,
                    title = strings.exportGlbRelief,
                    message = strings.loadingProcessing,
                    errorMessage = e.localizedMessage ?: "Relief export error",
                    canRetry = false
                )
            }
        }
    }

    private suspend fun refreshStudioPreview() {
        val session = editSession ?: return
        val rendered = ImageEditorEngine.renderEditedBitmap(session.original, session.currentAdjustments)
        _studioPreviewBitmap.value = rendered
    }

    fun saveCurrentSceneAsProject(name: String) {
        val strings = AppStrings.get(settings.value.language)
        val project = SceneProject(
            name = name.ifBlank { "${_selectedEntity.value.localizedName(settings.value.language)} ${_viewMode.value.label}" },
            entityId = _selectedEntity.value.id,
            viewMode = _viewMode.value,
            modelScale = _materialStyle.value.scale,
            tintHex = _materialStyle.value.tintHex,
            roughness = _materialStyle.value.roughness,
            metallic = _materialStyle.value.metallic,
            overlayConfig = _overlayConfig.value,
            timelineSec = _timelineState.value.currentSec
        )
        projectManager.saveProject(project)
        _projects.value = projectManager.listProjects()
        _successModal.value = SuccessModalState(true, strings.successTitle, project.name)
        AppLogger.info("Projects", "Saved project ${project.name}")
    }

    fun loadProject(project: SceneProject) {
        val entity = _entities.value.firstOrNull { it.id == project.entityId } ?: _entities.value.first()
        _selectedEntity.value = entity
        _viewMode.value = project.viewMode
        _materialStyle.value = MaterialStyleConfig(
            scale = project.modelScale,
            roughness = project.roughness,
            metallic = project.metallic,
            tintHex = project.tintHex
        )
        _overlayConfig.value = project.overlayConfig
        _currentTab.value = MainTab.VIEW_3D
        pushCurrentStateToWebView()
    }

    fun deleteProject(projectId: String) {
        projectManager.deleteProject(projectId)
        _projects.value = projectManager.listProjects()
    }

    fun rebuildOnlineModel() {
        val current = _selectedEntity.value
        val strings = AppStrings.get(settings.value.language)
        if (current.source == "photo-ar" && _lastPhotoRawBytes.value != null) {
            importJob?.cancel()
            importJob = viewModelScope.launch {
                try {
                    _processModal.value = ProcessModalState(
                        visible = true,
                        progress = 0.1f,
                        title = strings.rebuild3dOnline,
                        message = strings.loadingProcessing
                    )
                    val cutout = ImageCutoutEngine.segmentAndPreparePhotoBytes(
                        rawBytes = _lastPhotoRawBytes.value!!,
                        strongCutout = true
                    ) { p ->
                        _processModal.value = _processModal.value.copy(progress = p)
                    }
                    val updated = current.copy(localDataUri = cutout.dataUri)
                    _selectedEntity.value = updated
                    updateEntityInList(updated)
                    val json = entityToJson(updated)
                    webView?.post {
                        webView?.evaluateJavascript(
                            "window.mtRebuildOnlineModel(${JSONObject.quote(json)});",
                            null
                        )
                    }
                    _processModal.value = ProcessModalState()
                    _successModal.value = SuccessModalState(
                        visible = true,
                        title = strings.successTitle,
                        message = strings.rebuildDoneMsg
                    )
                } catch (e: Exception) {
                    _processModal.value = ProcessModalState(
                        visible = true,
                        progress = 0f,
                        title = strings.rebuild3dOnline,
                        message = strings.loadingProcessing,
                        errorMessage = e.localizedMessage ?: "Rebuild failed",
                        canRetry = true
                    )
                    lastRetryAction = { rebuildOnlineModel() }
                }
            }
        } else {
            val json = entityToJson(current)
            webView?.post {
                webView?.evaluateJavascript(
                    "window.mtRebuildOnlineModel(${JSONObject.quote(json)});",
                    null
                )
            }
            _successModal.value = SuccessModalState(
                visible = true,
                title = strings.successTitle,
                message = strings.rebuildDoneMsg
            )
        }
    }

    fun pickValidatedLocalFile(uri: Uri, isImage: Boolean) {
        val strings = AppStrings.get(settings.value.language)
        _showImportSheet.value = false
        importJob?.cancel()
        importJob = viewModelScope.launch {
            _processModal.value = ProcessModalState(
                visible = true,
                progress = 0.08f,
                title = strings.import2d3d,
                message = strings.loadingProcessing
            )
            try {
                val fileName = resolveFileName(uri) ?: if (isImage) "photo.png" else "model.glb"
                val bytes = withContext(Dispatchers.IO) {
                    appContext.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                        ?: throw IllegalStateException("Cannot read selected file")
                }
                if (bytes.isEmpty()) throw IllegalStateException("Selected file is empty")
                processImportedBytes(bytes, fileName, isImage, remoteUrl = null)
            } catch (ce: CancellationException) {
                _processModal.value = ProcessModalState()
            } catch (e: Exception) {
                lastRetryAction = { pickValidatedLocalFile(uri, isImage) }
                ErrorManager.report("IMPORT_FAIL", e.localizedMessage ?: "Import failed")
                _processModal.value = ProcessModalState(
                    visible = true,
                    progress = 0f,
                    title = strings.import2d3d,
                    message = strings.loadingProcessing,
                    errorMessage = e.localizedMessage ?: "Import failed",
                    canRetry = true
                )
            }
        }
    }

    fun importFromUrl(rawUrl: String) {
        val strings = AppStrings.get(settings.value.language)
        val trimmed = rawUrl.trim()
        if (!trimmed.startsWith("https://", ignoreCase = true) &&
            !trimmed.startsWith("http://", ignoreCase = true)
        ) {
            _processModal.value = ProcessModalState(
                visible = true,
                progress = 0f,
                title = strings.loadFromUrl,
                message = strings.invalidUrlMsg,
                errorMessage = strings.invalidUrlMsg,
                canRetry = false
            )
            return
        }
        _showImportSheet.value = false
        importJob?.cancel()
        importJob = viewModelScope.launch {
            _processModal.value = ProcessModalState(
                visible = true,
                progress = 0.05f,
                title = strings.loadFromUrl,
                message = strings.loadingProcessing
            )
            try {
                val (bytes, contentType) = withContext(Dispatchers.IO) {
                    val req = Request.Builder().url(trimmed).build()
                    httpClient.newCall(req).execute().use { resp ->
                        if (!resp.isSuccessful) {
                            throw IllegalStateException("HTTP ${resp.code}: ${resp.message}")
                        }
                        val cType = resp.header("Content-Type").orEmpty()
                        val body = resp.body ?: throw IllegalStateException("Empty HTTP body")
                        val total = body.contentLength()
                        val out = ByteArrayOutputStream()
                        val buf = ByteArray(8192)
                        var downloaded = 0L
                        body.byteStream().use { stream ->
                            while (isActive) {
                                val read = stream.read(buf)
                                if (read == -1) break
                                out.write(buf, 0, read)
                                downloaded += read
                                if (total > 0) {
                                    _processModal.value = _processModal.value.copy(
                                        progress = (0.05f + 0.55f * (downloaded.toFloat() / total)).coerceIn(0.05f, 0.6f)
                                    )
                                }
                            }
                        }
                        Pair(out.toByteArray(), cType)
                    }
                }
                val fileName = trimmed.substringBefore('?').substringAfterLast('/', "model.glb")
                val isImg = contentType.startsWith("image/", ignoreCase = true) ||
                    fileName.endsWith(".png", true) ||
                    fileName.endsWith(".jpg", true) ||
                    fileName.endsWith(".jpeg", true) ||
                    fileName.endsWith(".webp", true)
                processImportedBytes(bytes, fileName, isImg, remoteUrl = trimmed)
            } catch (ce: CancellationException) {
                _processModal.value = ProcessModalState()
            } catch (e: Exception) {
                lastRetryAction = { importFromUrl(trimmed) }
                ErrorManager.report("URL_IMPORT_FAIL", e.localizedMessage ?: "Download failed")
                _processModal.value = ProcessModalState(
                    visible = true,
                    progress = 0f,
                    title = strings.loadFromUrl,
                    message = strings.loadingProcessing,
                    errorMessage = e.localizedMessage ?: "Download failed",
                    canRetry = true
                )
            }
        }
    }

    private suspend fun processImportedBytes(
        bytes: ByteArray,
        fileName: String,
        isImage: Boolean,
        remoteUrl: String?
    ) {
        val strings = AppStrings.get(settings.value.language)
        val id = "custom_${System.currentTimeMillis()}"
        if (isImage) {
            _lastPhotoRawBytes.value = bytes
            val cutout = ImageCutoutEngine.segmentAndPreparePhotoBytes(
                rawBytes = bytes,
                strongCutout = _overlayConfig.value.strongCutout
            ) { p ->
                _processModal.value = _processModal.value.copy(progress = 0.2f + p * 0.75f)
            }
            val customEntity = CatalogEntity(
                id = id,
                category = CategoryId.MORE,
                iconKey = "custom_photo",
                nameAr = "مجسم صورة 3D",
                nameEn = fileName.substringBeforeLast('.').take(18),
                nameFr = fileName.substringBeforeLast('.').take(18),
                factAr = "مجسم نحتي ثلاثي الأبعاد مُنشأ تلقائياً بممحاة الخلفية السحرية.",
                factEn = "Volumetric double-sided 3D relief sculpted via Magic Background Eraser.",
                factFr = "Relief 3D volumétrique sculpté par gomme magique.",
                mass = 1.1f,
                modelType = "photo_relief",
                primaryColorHex = "#38BDF8",
                accentColorHex = "#2563EB",
                source = "photo-ar",
                remoteUrl = remoteUrl,
                localDataUri = cutout.dataUri,
                inspectionSummary = "2D->3D Magic Cutout ${cutout.width}x${cutout.height}"
            )
            soundEngine.ensureCustomEntitySounds(customEntity.id, customEntity.mass)
            _entities.value = listOf(customEntity) + _entities.value
            selectEntity(customEntity, openViewport = true)
        } else {
            val ext = fileName.substringAfterLast('.', "glb").lowercase()
            if (ext !in listOf("glb", "gltf", "obj", "fbx")) {
                throw IllegalArgumentException("Unsupported 3D format: .$ext")
            }

            val tempFile = File(appContext.cacheDir, "inspect_${System.currentTimeMillis()}.$ext")
            var effectiveBytes = bytes
            var effectiveExt = ext
            val inspection: AssetInspection = withContext(Dispatchers.IO) {
                tempFile.writeBytes(bytes)
                val insp = ModelAssetInspector.inspect(tempFile)
                if (!insp.valid) {
                    tempFile.delete()
                    throw IllegalArgumentException(insp.summary)
                }
                if (ext == "obj") {
                    val outGlb = File(appContext.cacheDir, "converted_${System.currentTimeMillis()}.glb")
                    val conv = ObjToGlbConverter.convert(tempFile, outGlb)
                    effectiveBytes = conv.file.readBytes()
                    effectiveExt = "glb"
                    conv.file.delete()
                }
                tempFile.delete()
                insp
            }
            _lastInspection.value = inspection
            AppLogger.info("AssetInspector", inspection.summary)

            _processModal.value = _processModal.value.copy(progress = 0.78f)
            val mime = when (effectiveExt) {
                "gltf" -> "model/gltf+json"
                "obj" -> "text/plain"
                else -> "application/octet-stream"
            }
            val dataUri = "data:$mime;base64,${Base64.encodeToString(effectiveBytes, Base64.NO_WRAP)}"
            val customEntity = CatalogEntity(
                id = id,
                category = CategoryId.MORE,
                iconKey = "custom_model",
                nameAr = fileName.substringBeforeLast('.').take(18),
                nameEn = fileName.substringBeforeLast('.').take(18),
                nameFr = fileName.substringBeforeLast('.').take(18),
                factAr = "نموذج ثلاثي الأبعاد مستورد بصيغة ${ext.uppercase()} مع فحص البنية وفيزياء نيوتن.",
                factEn = "Imported ${ext.uppercase()} 3D model validated and running in Newton physics.",
                factFr = "Modèle 3D ${ext.uppercase()} validé avec physique Newton en temps réel.",
                mass = 1.35f,
                modelType = "imported",
                primaryColorHex = "#38BDF8",
                accentColorHex = "#9333EA",
                source = if (remoteUrl != null) "online-glb" else "local-model",
                remoteUrl = remoteUrl ?: "local.$effectiveExt",
                localDataUri = dataUri,
                inspectionSummary = inspection.summary
            )
            soundEngine.ensureCustomEntitySounds(customEntity.id, customEntity.mass)
            _entities.value = listOf(customEntity) + _entities.value
            selectEntity(customEntity, openViewport = true)
        }
        _processModal.value = ProcessModalState()
        _successModal.value = SuccessModalState(
            visible = true,
            title = strings.successTitle,
            message = strings.rebuildDoneMsg
        )
    }

    fun cancelProcessModal() {
        importJob?.cancel()
        _processModal.value = ProcessModalState()
    }

    fun retryProcessModal() {
        lastRetryAction?.invoke()
    }

    fun dismissSuccessModal() {
        _successModal.value = SuccessModalState()
    }

    fun capturePhoto() {
        val strings = AppStrings.get(settings.value.language)
        viewModelScope.launch {
            try {
                val bmp = captureCompositeBitmap()
                    ?: throw IllegalStateException("Viewport not ready for capture")
                val res = GalleryStorage.savePhotoToGallery(appContext, bmp)
                bmp.recycle()
                if (res.isSuccess) {
                    refreshGallery()
                    vibrateLight()
                    _successModal.value = SuccessModalState(
                        visible = true,
                        title = strings.successTitle,
                        message = strings.savedToGallery
                    )
                } else {
                    throw res.exceptionOrNull() ?: IllegalStateException("Save failed")
                }
            } catch (e: Exception) {
                ErrorManager.report("CAPTURE_ERR", e.localizedMessage ?: "Capture error")
                _processModal.value = ProcessModalState(
                    visible = true,
                    progress = 0f,
                    title = strings.camera,
                    message = e.localizedMessage ?: "Capture error",
                    errorMessage = e.localizedMessage ?: "Capture error",
                    canRetry = false
                )
            }
        }
    }

    fun toggleRecording(withAudio: Boolean = false) {
        if (_isRecording.value) {
            stopVideoRecording()
        } else {
            startVideoRecording(withAudio = withAudio)
        }
    }

    private fun startVideoRecording(withAudio: Boolean) {
        val wv = webView ?: return
        val w = wv.width.coerceAtLeast(320)
        val h = wv.height.coerceAtLeast(320)
        val tempFile = File(appContext.cacheDir, "mt_rec_${System.currentTimeMillis()}.mp4")
        if (!videoRecorder.start(tempFile, w, h, withAudio = withAudio)) return

        _isRecording.value = true
        _recordingSeconds.value = 0
        recordingJob?.cancel()
        recordingJob = viewModelScope.launch {
            var tick = 0
            while (isActive && _isRecording.value) {
                val frame = captureCompositeBitmap()
                if (frame != null) {
                    withContext(Dispatchers.Default) {
                        videoRecorder.pushFrame(frame)
                    }
                    frame.recycle()
                }
                tick++
                if (tick % 16 == 0) {
                    _recordingSeconds.value = tick / 16
                }
                delay(55L)
            }
        }
    }

    fun stopVideoRecording() {
        val strings = AppStrings.get(settings.value.language)
        _isRecording.value = false
        recordingJob?.cancel()
        viewModelScope.launch {
            try {
                val recordedFile = withContext(Dispatchers.Default) { videoRecorder.stop() }
                if (recordedFile != null) {
                    val res = GalleryStorage.saveVideoToGallery(appContext, recordedFile)
                    recordedFile.delete()
                    if (res.isSuccess) {
                        refreshGallery()
                        vibrateLight()
                        _successModal.value = SuccessModalState(
                            visible = true,
                            title = strings.successTitle,
                            message = strings.savedToGallery
                        )
                    } else {
                        throw res.exceptionOrNull() ?: IllegalStateException("Video save failed")
                    }
                }
            } catch (e: Exception) {
                _processModal.value = ProcessModalState(
                    visible = true,
                    progress = 0f,
                    title = strings.record,
                    message = e.localizedMessage ?: "Video save error",
                    errorMessage = e.localizedMessage ?: "Video save error",
                    canRetry = false
                )
            }
        }
    }

    private suspend fun captureCompositeBitmap(): Bitmap? {
        val wv = webView ?: return null
        val w = wv.width
        val h = wv.height
        if (w <= 0 || h <= 0) return null

        val dataUrl = suspendCancellableCoroutine<String?> { cont ->
            wv.post {
                wv.evaluateJavascript("window.mtSnapshot && window.mtSnapshot();") { result ->
                    if (cont.isActive) cont.resume(result)
                }
            }
        }

        val webBitmap = decodeDataUrlBitmap(dataUrl) ?: withContext(Dispatchers.Main) {
            Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888).also { bmp ->
                val c = Canvas(bmp)
                wv.draw(c)
            }
        }

        val pv = previewView
        val showCamera = _viewMode.value == ViewMode.AR || _viewMode.value == ViewMode.MODE_4D
        val camBmp = if (showCamera && pv != null) {
            withContext(Dispatchers.Main) { pv.bitmap }
        } else null

        val composite = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(composite)
        if (camBmp != null) {
            canvas.drawBitmap(
                camBmp,
                android.graphics.Rect(0, 0, camBmp.width, camBmp.height),
                android.graphics.Rect(0, 0, w, h),
                null
            )
            camBmp.recycle()
        } else {
            canvas.drawColor(0xFF070B14.toInt())
        }
        canvas.drawBitmap(
            webBitmap,
            android.graphics.Rect(0, 0, webBitmap.width, webBitmap.height),
            android.graphics.Rect(0, 0, w, h),
            null
        )
        webBitmap.recycle()
        return composite
    }

    private fun decodeDataUrlBitmap(rawJsResult: String?): Bitmap? {
        if (rawJsResult.isNullOrBlank() || rawJsResult == "null") return null
        return try {
            val cleaned = rawJsResult.trim().trim('"')
            val base64Part = cleaned.substringAfter("base64,", "")
            if (base64Part.isEmpty()) return null
            val bytes = Base64.decode(base64Part, Base64.DEFAULT)
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
        } catch (_: Exception) {
            null
        }
    }

    fun refreshGallery() {
        viewModelScope.launch {
            _galleryItems.value = GalleryStorage.loadGalleryMedia(appContext)
        }
    }

    private fun updateEntityInList(updated: CatalogEntity) {
        _entities.value = _entities.value.map { if (it.id == updated.id) updated else it }
    }

    private fun resolveFileName(uri: Uri): String? {
        return try {
            appContext.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (idx >= 0 && cursor.moveToFirst()) cursor.getString(idx) else null
            }
        } catch (_: Exception) {
            uri.lastPathSegment
        }
    }

    private fun vibrateLight() {
        if (!settings.value.vibrationEnabled) return
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val vm = appContext.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager
                vm.defaultVibrator.vibrate(
                    VibrationEffect.createOneShot(32L, VibrationEffect.DEFAULT_AMPLITUDE)
                )
            } else {
                @Suppress("DEPRECATION")
                val v = appContext.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    v.vibrate(VibrationEffect.createOneShot(32L, VibrationEffect.DEFAULT_AMPLITUDE))
                } else {
                    @Suppress("DEPRECATION")
                    v.vibrate(32L)
                }
            }
        } catch (_: Exception) {
        }
    }

    override fun onCleared() {
        super.onCleared()
        soundEngine.release()
        timelineJob?.cancel()
        recordingJob?.cancel()
        emotionResetJob?.cancel()
        videoRecorder.stop()
    }
}
