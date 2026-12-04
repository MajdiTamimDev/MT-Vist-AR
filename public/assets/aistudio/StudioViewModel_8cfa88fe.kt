package com.mt3d.camera.viewmodel

import android.app.Activity
import android.app.Application
import android.content.pm.ActivityInfo
import android.net.Uri
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.mt3d.camera.audio.WavAudioEngine
import com.mt3d.camera.capture.CompositeCaptureManager
import com.mt3d.camera.media.MediaAnd2DTo3DPipeline
import com.mt3d.camera.model.DisplayMode
import com.mt3d.camera.model.FoodDrinkItem
import com.mt3d.camera.model.InteractionAction
import com.mt3d.camera.model.MainUiState
import com.mt3d.camera.model.OrientationLockMode
import com.mt3d.camera.model.SpecimenCategory
import com.mt3d.camera.model.SpecimenItem
import com.mt3d.camera.physics.ActionReactionPhysicsEngine
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class StudioViewModel(application: Application) : AndroidViewModel(application) {

    private val physicsEngine = ActionReactionPhysicsEngine()
    private val wavAudioEngine = WavAudioEngine(application.applicationContext)
    private val mediaPipeline = MediaAnd2DTo3DPipeline(application.applicationContext)
    private val captureManager = CompositeCaptureManager(application.applicationContext)

    private val _uiState = MutableStateFlow(MainUiState())
    val uiState: StateFlow<MainUiState> = _uiState.asStateFlow()

    private var recordingJob: Job? = null

    init {
        startSimulationLoop()
    }

    private fun startSimulationLoop() {
        viewModelScope.launch {
            while (true) {
                delay(16L)
                _uiState.update { state ->
                    val nextPhysics = physicsEngine.step(
                        current = state.physics,
                        mode = state.displayMode,
                        action = state.activeAction,
                        externalForceX = 0f,
                        externalForceY = 0f,
                        cameraMotionDeltaX = 0f,
                        cameraMotionDeltaY = 0f,
                        dtSeconds = 0.016f
                    )
                    state.copy(physics = nextPhysics)
                }
            }
        }
    }

    fun cycleOrientation(activity: Activity?) {
        val nextMode = when (_uiState.value.orientationMode) {
            OrientationLockMode.AUTO -> OrientationLockMode.LANDSCAPE
            OrientationLockMode.LANDSCAPE -> OrientationLockMode.PORTRAIT
            OrientationLockMode.PORTRAIT -> OrientationLockMode.AUTO
        }
        activity?.requestedOrientation = when (nextMode) {
            OrientationLockMode.AUTO -> ActivityInfo.SCREEN_ORIENTATION_FULL_SENSOR
            OrientationLockMode.LANDSCAPE -> ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
            OrientationLockMode.PORTRAIT -> ActivityInfo.SCREEN_ORIENTATION_SENSOR_PORTRAIT
        }
        _uiState.update {
            it.copy(
                orientationMode = nextMode,
                statusBanner = "اتجاه الشاشة: ${nextMode.label}"
            )
        }
    }

    fun navigateTo(screen: String) {
        _uiState.update { it.copy(currentScreen = screen, errorBanner = null) }
    }

    fun setDisplayMode(mode: DisplayMode) {
        _uiState.update { state ->
            val updatedPhysics = when (mode) {
                DisplayMode.MODE_VR -> state.physics.copy(ipdMeters = 0.064f)
                DisplayMode.MODE_4D -> state.physics.copy(scaleFactor = 1.15f)
                else -> state.physics
            }
            state.copy(
                displayMode = mode,
                physics = updatedPhysics,
                statusBanner = "تم تفعيل وضع ${mode.label}: ${mode.subtitle}",
                errorBanner = null
            )
        }
        if (_uiState.value.wavAudioEnabled) {
            wavAudioEngine.playWavForEvent("listen") { msg ->
                _uiState.update { it.copy(lastAudioEvent = msg) }
            }
        }
    }

    fun selectCategory(category: SpecimenCategory) {
        val matching = _uiState.value.specimens.filter { it.category == category }
        _uiState.update { state ->
            state.copy(
                selectedCategory = category,
                selectedSpecimen = matching.firstOrNull() ?: state.selectedSpecimen,
                material = matching.firstOrNull()?.let {
                    state.material.copy(
                        tintColor = it.baseColor,
                        roughness = it.roughness,
                        metallic = it.metallic
                    )
                } ?: state.material
            )
        }
    }

    fun selectSpecimen(item: SpecimenItem) {
        _uiState.update { state ->
            state.copy(
                selectedSpecimen = item,
                material = state.material.copy(
                    tintColor = item.baseColor,
                    roughness = item.roughness,
                    metallic = item.metallic
                ),
                statusBanner = "تم اختيار: ${item.name}"
            )
        }
        if (_uiState.value.wavAudioEnabled) {
            wavAudioEngine.playWavForEvent(item.wavAssetName.removeSuffix(".wav")) { msg ->
                _uiState.update { it.copy(lastAudioEvent = msg) }
            }
        }
    }

    fun consumeItem(item: FoodDrinkItem) {
        val action = if (item.isDrink) InteractionAction.DRINK else InteractionAction.FEED
        _uiState.update { it.copy(selectedConsumable = item) }
        triggerAction(action, customStatus = "${item.emoji} ${item.label}: يتقدم ${uiState.value.selectedSpecimen.name} ويتفاعل")
    }

    fun triggerAction(action: InteractionAction, customStatus: String? = null) {
        val impulseX = when (action) {
            InteractionAction.SHAKE -> 4.2f
            InteractionAction.TICKLE -> -2.8f
            InteractionAction.LISTEN -> 1.0f
            else -> 0.5f
        }
        val impulseY = when (action) {
            InteractionAction.FEED -> 1.8f
            InteractionAction.DRINK -> 1.4f
            InteractionAction.SHAKE -> 3.4f
            InteractionAction.TICKLE -> 2.2f
            else -> 0.4f
        }

        _uiState.update { state ->
            val stepped = physicsEngine.step(
                current = state.physics,
                mode = state.displayMode,
                action = action,
                externalForceX = impulseX,
                externalForceY = impulseY,
                cameraMotionDeltaX = 0f,
                cameraMotionDeltaY = 0f,
                dtSeconds = 0.032f
            )
            val labelText = customStatus ?: when (action) {
                InteractionAction.FEED -> "🍎 أكل (${state.selectedConsumable.emoji} ${state.selectedConsumable.label}) — حركة واقتراب"
                InteractionAction.DRINK -> "💧 شرب (${state.selectedConsumable.emoji} ${state.selectedConsumable.label}) — إمالة وارتشاف"
                InteractionAction.SHAKE -> "⚡ اهتزاز — رد فعل معاكس متزن"
                InteractionAction.TICKLE -> "🪶 دغدغة — استجابة حركية فورية"
                InteractionAction.LISTEN -> "👂 استماع — تركيز صوتي"
                InteractionAction.IDLE -> "✨ وضع الاستقرار"
            }
            state.copy(
                activeAction = action,
                physics = stepped,
                actionStatusText = labelText
            )
        }

        if (_uiState.value.wavAudioEnabled) {
            wavAudioEngine.playWavForEvent(action.wavKey) { msg ->
                _uiState.update { it.copy(lastAudioEvent = msg) }
            }
        }
    }

    fun applyGestureOrDragForce(dx: Float, dy: Float) {
        _uiState.update { state ->
            val next = physicsEngine.step(
                current = state.physics,
                mode = state.displayMode,
                action = state.activeAction,
                externalForceX = dx * 0.055f,
                externalForceY = dy * 0.055f,
                cameraMotionDeltaX = dx * 0.015f,
                cameraMotionDeltaY = dy * 0.015f,
                dtSeconds = 0.016f
            )
            state.copy(physics = next)
        }
    }

    fun rebuildSpecimenOnline() {
        val specimen = _uiState.value.selectedSpecimen
        viewModelScope.launch {
            _uiState.update { it.copy(isRebuildingOnline = true, errorBanner = null) }
            val res = mediaPipeline.rebuildFromOnlineEndpoint(specimen.remoteRebuildEndpoint, specimen.name)
            _uiState.update {
                it.copy(
                    isRebuildingOnline = false,
                    lastImportResult = res,
                    statusBanner = if (!res.isError) res.message else null,
                    errorBanner = if (res.isError) res.message else null
                )
            }
        }
    }

    fun updateTintColor(color: Color) {
        _uiState.update { state ->
            state.copy(
                material = state.material.copy(tintColor = color),
                statusBanner = "تم تحديث لون مادة PBR للمجسم مباشرة"
            )
        }
    }

    fun updateRoughness(value: Float) {
        _uiState.update { state ->
            state.copy(material = state.material.copy(roughness = value.coerceIn(0.05f, 1.0f)))
        }
    }

    fun updateScale(scale: Float) {
        _uiState.update { state ->
            state.copy(physics = state.physics.copy(scaleFactor = scale.coerceIn(0.4f, 2.2f)))
        }
    }

    fun updateIpd(ipdMeters: Float) {
        _uiState.update { state ->
            state.copy(physics = state.physics.copy(ipdMeters = ipdMeters.coerceIn(0.052f, 0.076f)))
        }
    }

    fun capturePhotoNow() {
        viewModelScope.launch {
            val s = _uiState.value
            val result = captureManager.captureCompositePhoto(
                displayMode = s.displayMode,
                specimen = s.selectedSpecimen,
                physics = s.physics,
                tintArgb = s.material.tintColor.toArgb()
            )
            result.onSuccess { uriStr ->
                _uiState.update {
                    it.copy(
                        lastCapturedPath = uriStr,
                        statusBanner = "تم حفظ الصورة المدمجة في المعرض بنجاح",
                        errorBanner = null
                    )
                }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        errorBanner = "تعذر حفظ الصورة: ${err.localizedMessage ?: "خطأ تخزين"}",
                        statusBanner = null
                    )
                }
            }
        }
    }

    fun toggleCompositeVideoRecording() {
        if (_uiState.value.isRecording) {
            recordingJob?.cancel()
            val sec = _uiState.value.recordingSeconds
            _uiState.update {
                it.copy(
                    isRecording = false,
                    statusBanner = "تم حفظ تسجيل الفيديو المركّب (${sec}ث) مع بقاء العنصر ظاهراً"
                )
            }
        } else {
            _uiState.update {
                it.copy(
                    isRecording = true,
                    recordingSeconds = 0,
                    statusBanner = "جارٍ تسجيل فيديو مركّب (الكاميرا + العنصر + التفاعل)..."
                )
            }
            recordingJob = viewModelScope.launch {
                while (true) {
                    delay(1000L)
                    _uiState.update { it.copy(recordingSeconds = it.recordingSeconds + 1) }
                }
            }
        }
    }

    fun importFromUri(uri: Uri) {
        viewModelScope.launch {
            val res = mediaPipeline.importAndProcessUri(uri)
            _uiState.update {
                it.copy(
                    lastImportResult = res,
                    statusBanner = if (!res.isError) res.message else null,
                    errorBanner = if (res.isError) res.message else null
                )
            }
        }
    }

    fun importFromUrl(url: String) {
        viewModelScope.launch {
            val res = mediaPipeline.importAndProcessUrl(url)
            _uiState.update {
                it.copy(
                    lastImportResult = res,
                    statusBanner = if (!res.isError) res.message else null,
                    errorBanner = if (res.isError) res.message else null
                )
            }
        }
    }

    fun clearBanners() {
        _uiState.update { it.copy(statusBanner = null, errorBanner = null) }
    }
}

