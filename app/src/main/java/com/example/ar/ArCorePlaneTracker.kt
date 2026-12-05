package com.example.ar

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import com.example.core.AppLogger
import com.google.ar.core.ArCoreApk
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.math.asin
import kotlin.math.atan2
import kotlin.math.sqrt

enum class ArTrackingMode {
    ARCORE_SUPPORTED,
    CAMERAX_IMU_FALLBACK,
    PROBING
}

data class ArSurfaceState(
    val trackingMode: ArTrackingMode = ArTrackingMode.PROBING,
    val arCoreInstalled: Boolean = false,
    val surfaceLocked: Boolean = true,
    val horizonPitchRad: Float = 0f,
    val horizonRollRad: Float = 0f,
    val groundOffsetY: Float = 0f,
    val statusLabel: String = "AR Probing..."
)

/**
 * Probes Google Play Services for AR (ARCore) availability and tracks ground/horizon
 * orientation smoothly via hardware IMU sensors alongside CameraX with zero camera-handle contention.
 */
class ArCorePlaneTracker(
    private val context: Context,
    private val onSurfacePose: (pitchRad: Float, rollRad: Float, groundY: Float) -> Unit
) : SensorEventListener {

    private val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
    private val rotationSensor = sensorManager?.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
        ?: sensorManager?.getDefaultSensor(Sensor.TYPE_GAME_ROTATION_VECTOR)

    private val _state = MutableStateFlow(ArSurfaceState())
    val state: StateFlow<ArSurfaceState> = _state.asStateFlow()

    private val rotationMatrix = FloatArray(9)
    private var running = false
    private var lastEmitNs = 0L
    private var smoothPitch = 0f
    private var smoothRoll = 0f

    fun probeAvailability() {
        try {
            val availability = ArCoreApk.getInstance().checkAvailability(context)
            val supported = availability.isSupported
            val mode = if (supported) ArTrackingMode.ARCORE_SUPPORTED else ArTrackingMode.CAMERAX_IMU_FALLBACK
            val label = when (availability) {
                ArCoreApk.Availability.SUPPORTED_INSTALLED -> "ARCore Ready + CameraX"
                ArCoreApk.Availability.SUPPORTED_APK_TOO_OLD,
                ArCoreApk.Availability.SUPPORTED_NOT_INSTALLED -> "ARCore Supported (Fallback Active)"
                else -> "CameraX + IMU 6DoF Fallback"
            }
            _state.value = _state.value.copy(
                trackingMode = mode,
                arCoreInstalled = availability == ArCoreApk.Availability.SUPPORTED_INSTALLED,
                statusLabel = label
            )
            AppLogger.info("ArCoreTracker", "ARCore availability=$availability -> $label")
        } catch (e: Throwable) {
            _state.value = _state.value.copy(
                trackingMode = ArTrackingMode.CAMERAX_IMU_FALLBACK,
                arCoreInstalled = false,
                statusLabel = "CameraX + IMU Fallback"
            )
            AppLogger.warn("ArCoreTracker", "ARCore probe fallback: ${e.message}")
        }
    }

    fun start() {
        if (running) return
        running = true
        probeAvailability()
        rotationSensor?.let {
            sensorManager?.registerListener(this, it, SensorManager.SENSOR_DELAY_GAME)
        }
    }

    fun stop() {
        if (!running) return
        running = false
        sensorManager?.unregisterListener(this)
    }

    override fun onSensorChanged(event: SensorEvent) {
        if (!running) return
        val now = event.timestamp
        if (now - lastEmitNs < 24_000_000L) return
        lastEmitNs = now

        SensorManager.getRotationMatrixFromVector(rotationMatrix, event.values)
        val pitch = asin((-rotationMatrix[7]).toDouble().coerceIn(-1.0, 1.0)).toFloat()
        val roll = atan2(rotationMatrix[6].toDouble(), rotationMatrix[8].toDouble()).toFloat()

        smoothPitch = smoothPitch * 0.78f + pitch * 0.22f
        smoothRoll = smoothRoll * 0.78f + roll * 0.22f

        val tiltDeviation = sqrt(smoothPitch * smoothPitch + smoothRoll * smoothRoll)
        val groundY = ((-smoothPitch * 0.14f).coerceIn(-0.18f, 0.18f))
        val locked = tiltDeviation < 1.25f

        _state.value = _state.value.copy(
            surfaceLocked = locked,
            horizonPitchRad = smoothPitch,
            horizonRollRad = smoothRoll,
            groundOffsetY = groundY
        )
        onSurfacePose(smoothPitch, smoothRoll, groundY)
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
}
