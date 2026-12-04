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
import com.example.audio.SoundEngine
import com.example.data.CatalogRepository
import com.example.data.SettingsRepository
import com.example.localization.AppStrings
import com.example.media.GalleryStorage
import com.example.media.ImageCutoutEngine
import com.example.media.ViewportVideoRecorder
import com.example.model.AppLanguage
import com.example.model.AppSettings
import com.example.model.CatalogEntity
import com.example.model.CategoryId
import com.example.model.EntityAction
import com.example.model.GalleryMediaItem
import com.example.model.InteractiveItem
import com.example.model.InteractiveItemGroup
import com.example.model.MainTab
import com.example.model.OrientationPref
import com.example.model.OverlayConfig
import com.example.model.ProcessModalState
import com.example.model.RenderQuality
import com.example.model.SuccessModalState
import com.example.model.ViewMode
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

    private val _overlayConfig = MutableStateFlow(OverlayConfig())
    val overlayConfig: StateFlow<OverlayConfig> = _overlayConfig.asStateFlow()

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

    private val _showOverlaysSheet = MutableStateFlow(false)
    val showOverlaysSheet: StateFlow<Boolean> = _showOverlaysSheet.asStateFlow()

    private val _showImportSheet = MutableStateFlow(false)
    val showImportSheet: StateFlow<Boolean> = _showImportSheet.asStateFlow()

    private val _lastPhotoRawBytes = MutableStateFlow<ByteArray?>(null)

    private var webView: WebView? = null
    private var previewView: PreviewView? = null
    private var importJob: Job? = null
    private var recordingJob: Job? = null
    private var lastRetryAction: (() -> Unit)? = null

    init {
        viewModelScope.launch {
            launch { soundEngine.ensureAllEntitySoundsPreloaded() }
            for (step in 1..20) {
                _splashProgress.value = step / 20f
                delay(75L)
            }
            _showSplash.value = false
        }
        refreshGallery()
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
                toggleRecording()
            }
            MainTab.GALLERY -> {
                refreshGallery()
                _currentTab.value = MainTab.GALLERY
            }
            else -> _currentTab.value = tab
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
        if (openViewport) {
            _currentTab.value = MainTab.VIEW_3D
        }
        pushEntityToWebView(entity)
        soundEngine.playEntitySound(entity.id, EntityAction.BASE, settings.value.soundEnabled)
    }

    fun setViewMode(mode: ViewMode) {
        _viewMode.value = mode
        webView?.post {
            webView?.evaluateJavascript("window.mtSetViewMode('${mode.jsName}');", null)
        }
    }

    fun cycleQuickOrientation() {
        val next = when (settings.value.orientation) {
            OrientationPref.AUTO -> OrientationPref.LANDSCAPE
            OrientationPref.LANDSCAPE -> OrientationPref.PORTRAIT
            OrientationPref.PORTRAIT -> OrientationPref.AUTO
        }
        setOrientation(next)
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

    fun setQuality(quality: RenderQuality) {
        viewModelScope.launch {
            settingsRepo.setQuality(quality)
            webView?.post {
                webView?.evaluateJavascript("window.mtSetQuality(${quality.pixelRatio});", null)
            }
        }
    }

    fun toggleFavorite(entityId: String) {
        viewModelScope.launch { settingsRepo.toggleFavorite(entityId) }
    }

    fun resetSettingsToDefault() {
        viewModelScope.launch {
            settingsRepo.resetToDefaults()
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

    fun triggerAction(action: EntityAction) {
        val entity = _selectedEntity.value
        val item = _selectedItem.value
        val strings = AppStrings.get(settings.value.language)
        soundEngine.playEntitySound(entity.id, action, settings.value.soundEnabled)
        vibrateLight()

        val label = when (action) {
            EntityAction.EAT -> "${item.emoji} ${strings.feed}"
            EntityAction.DRINK -> "${item.emoji} ${strings.drink}"
            EntityAction.SHAKE -> "⚡ ${strings.shake}"
            EntityAction.TICKLE -> "✨ ${strings.tickle}"
            EntityAction.LISTEN -> "🔊 ${strings.listen}"
            EntityAction.BASE -> entity.emoji
        }
        _activeReactionBadge.value = label
        viewModelScope.launch {
            delay(1800L)
            if (_activeReactionBadge.value == label) {
                _activeReactionBadge.value = null
            }
        }

        val safeEmoji = JSONObject.quote(item.emoji)
        val safeColor = JSONObject.quote(item.colorHex)
        val safeId = JSONObject.quote(item.id)
        webView?.post {
            webView?.evaluateJavascript(
                "window.mtTriggerAction('${action.suffix}', $safeId, $safeEmoji, $safeColor);",
                null
            )
        }
    }

    fun onSensorAcceleration(ax: Float, ay: Float, az: Float, magnitude: Float) {
        if (_currentTab.value != MainTab.VIEW_3D) return
        webView?.post {
            webView?.evaluateJavascript("window.mtApplySensorImpulse($ax, $ay, $az);", null)
        }
        if (magnitude > 9.5f) {
            soundEngine.playEntitySound(
                _selectedEntity.value.id,
                EntityAction.SHAKE,
                settings.value.soundEnabled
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
    }

    fun pushCurrentStateToWebView() {
        pushEntityToWebView(_selectedEntity.value)
        updateOverlayConfig(_overlayConfig.value)
        webView?.post {
            webView?.evaluateJavascript("window.mtSetViewMode('${_viewMode.value.jsName}');", null)
            webView?.evaluateJavascript("window.mtSetQuality(${settings.value.quality.pixelRatio});", null)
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
        return JSONObject().apply {
            put("id", entity.id)
            put("modelType", entity.modelType)
            put("source", entity.source)
            put("mass", entity.mass.toDouble())
            put("primaryColor", entity.primaryColorHex)
            put("accentColor", entity.accentColorHex)
            put("remoteUrl", entity.remoteUrl ?: JSONObject.NULL)
            put("localDataUri", entity.localDataUri ?: JSONObject.NULL)
            put("fileExt", ext)
        }.toString()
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

    // Wrapped cleanly with try/catch/finally so loading modal never hangs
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
                val bytes = withContext(Dispatchers.IO) {
                    val req = Request.Builder().url(trimmed).build()
                    httpClient.newCall(req).execute().use { resp ->
                        if (!resp.isSuccessful) {
                            throw IllegalStateException("HTTP ${resp.code}: ${resp.message}")
                        }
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
                        out.toByteArray()
                    }
                }
                val fileName = trimmed.substringBefore('?').substringAfterLast('/', "model.glb")
                val isImg = fileName.endsWith(".png", true) ||
                    fileName.endsWith(".jpg", true) ||
                    fileName.endsWith(".jpeg", true) ||
                    fileName.endsWith(".webp", true)
                processImportedBytes(bytes, fileName, isImg, remoteUrl = trimmed)
            } catch (ce: CancellationException) {
                _processModal.value = ProcessModalState()
            } catch (e: Exception) {
                lastRetryAction = { importFromUrl(trimmed) }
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
                emoji = "🖼️",
                nameAr = "مجسم صورة 3D",
                nameEn = fileName.substringBeforeLast('.').take(18),
                nameFr = fileName.substringBeforeLast('.').take(18),
                factAr = "مجسم نحتي ثلاثي الأبعاد مُنشأ تلقائياً بعزل 4 عناقد حواف من صورتك.",
                factEn = "Sculpted 3D relief extruded from your cutout photo via 4-corner clustering.",
                factFr = "Relief 3D sculpté automatiquement depuis votre photo détourée.",
                mass = 1.1f,
                modelType = "photo_relief",
                primaryColorHex = "#38BDF8",
                accentColorHex = "#2563EB",
                source = "photo-ar",
                remoteUrl = remoteUrl,
                localDataUri = cutout.dataUri
            )
            soundEngine.ensureCustomEntitySounds(customEntity.id, customEntity.mass)
            _entities.value = listOf(customEntity) + _entities.value
            selectEntity(customEntity, openViewport = true)
        } else {
            val ext = fileName.substringAfterLast('.', "glb").lowercase()
            if (ext !in listOf("glb", "gltf", "obj", "fbx")) {
                throw IllegalArgumentException("Unsupported 3D format: .$ext")
            }
            _processModal.value = _processModal.value.copy(progress = 0.75f)
            val mime = when (ext) {
                "gltf" -> "model/gltf+json"
                "obj" -> "text/plain"
                else -> "application/octet-stream"
            }
            val dataUri = "data:$mime;base64,${Base64.encodeToString(bytes, Base64.NO_WRAP)}"
            val customEntity = CatalogEntity(
                id = id,
                category = CategoryId.MORE,
                emoji = "🧊",
                nameAr = fileName.substringBeforeLast('.').take(18),
                nameEn = fileName.substringBeforeLast('.').take(18),
                nameFr = fileName.substringBeforeLast('.').take(18),
                factAr = "نموذج ثلاثي الأبعاد مستورد بصيغة ${ext.uppercase()} مع دعم فيزياء نيوتن.",
                factEn = "Imported ${ext.uppercase()} 3D model running live in the Newton physics viewport.",
                factFr = "Modèle 3D ${ext.uppercase()} importé avec physique Newton en temps réel.",
                mass = 1.35f,
                modelType = "imported",
                primaryColorHex = "#38BDF8",
                accentColorHex = "#9333EA",
                source = if (remoteUrl != null) "online-glb" else "local-model",
                remoteUrl = remoteUrl ?: "local.$ext",
                localDataUri = dataUri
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

    fun toggleRecording() {
        if (_isRecording.value) {
            stopVideoRecording()
        } else {
            startVideoRecording()
        }
    }

    private fun startVideoRecording() {
        val wv = webView ?: return
        val w = wv.width.coerceAtLeast(320)
        val h = wv.height.coerceAtLeast(320)
        val tempFile = File(appContext.cacheDir, "mt_rec_${System.currentTimeMillis()}.mp4")
        if (!videoRecorder.start(tempFile, w, h)) return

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

        // Force mtSnapshot() sync + full render (including stereo VR eyes) before capture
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
        val showCamera = (_viewMode.value == ViewMode.AR || _viewMode.value == ViewMode.MODE_4D) && pv != null
        val camBmp = if (showCamera) {
            withContext(Dispatchers.Main) { pv?.bitmap }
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
        recordingJob?.cancel()
        videoRecorder.stop()
    }
}
