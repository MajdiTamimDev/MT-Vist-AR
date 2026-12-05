package com.example.core

import android.content.Context
import android.content.pm.PackageManager
import android.hardware.Sensor
import android.hardware.SensorManager
import com.google.ar.core.ArCoreApk
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class EngineStatus {
    UNINITIALIZED,
    INITIALIZED,
    RUNNING,
    STOPPED,
    ERROR
}

interface Engine {
    val engineId: String
    val displayName: String
    val status: StateFlow<EngineStatus>
    suspend fun initialize()
    fun start()
    fun stop()
    fun release()
}

enum class LogLevel { INFO, WARN, ERROR }

data class LogEntry(
    val timestampMs: Long,
    val level: LogLevel,
    val tag: String,
    val message: String
) {
    fun formattedTime(): String = SimpleDateFormat("HH:mm:ss", Locale.US).format(Date(timestampMs))
}

object AppLogger {
    private const val MAX_LOGS = 120
    private val _logs = MutableStateFlow<List<LogEntry>>(emptyList())
    val logs: StateFlow<List<LogEntry>> = _logs.asStateFlow()

    fun info(tag: String, message: String) = append(LogLevel.INFO, tag, message)
    fun warn(tag: String, message: String) = append(LogLevel.WARN, tag, message)
    fun error(tag: String, message: String) = append(LogLevel.ERROR, tag, message)

    private fun append(level: LogLevel, tag: String, message: String) {
        val entry = LogEntry(System.currentTimeMillis(), level, tag, message)
        _logs.value = (listOf(entry) + _logs.value).take(MAX_LOGS)
    }

    fun clear() {
        _logs.value = emptyList()
    }
}

data class ErrorRecord(
    val code: String,
    val message: String,
    val recoverable: Boolean,
    val timestampMs: Long = System.currentTimeMillis()
)

object ErrorManager {
    private val _lastError = MutableStateFlow<ErrorRecord?>(null)
    val lastError: StateFlow<ErrorRecord?> = _lastError.asStateFlow()

    fun report(code: String, message: String, recoverable: Boolean = true) {
        _lastError.value = ErrorRecord(code, message, recoverable)
        AppLogger.error(code, message)
    }

    fun clear() {
        _lastError.value = null
    }
}

data class DeviceCapabilities(
    val hasCamera: Boolean,
    val hasArCoreFeature: Boolean,
    val hasRotationVector: Boolean,
    val hasLinearAcceleration: Boolean,
    val hasGyroscope: Boolean,
    val hasAccelerometer: Boolean,
    val arModeStatus: String
)

data class EngineHealthItem(
    val engineId: String,
    val name: String,
    val status: EngineStatus,
    val detail: String
)

object CoreRuntime {
    fun probeDeviceCapabilities(context: Context): DeviceCapabilities {
        val pm = context.packageManager
        val hasCamera = pm.hasSystemFeature(PackageManager.FEATURE_CAMERA_ANY)
        val arAvailability = runCatching {
            ArCoreApk.getInstance().checkAvailability(context)
        }.getOrNull()
        val hasArCoreFeature = pm.hasSystemFeature("android.hardware.camera.ar") ||
            (arAvailability?.isSupported == true)

        val sm = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
        val hasRot = sm?.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR) != null ||
            sm?.getDefaultSensor(Sensor.TYPE_GAME_ROTATION_VECTOR) != null
        val hasLin = sm?.getDefaultSensor(Sensor.TYPE_LINEAR_ACCELERATION) != null
        val hasGyro = sm?.getDefaultSensor(Sensor.TYPE_GYROSCOPE) != null
        val hasAccel = sm?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER) != null

        val arStatus = when {
            arAvailability == ArCoreApk.Availability.SUPPORTED_INSTALLED && hasCamera ->
                "ARCore Ready + CameraX Projection"
            hasArCoreFeature && hasCamera ->
                "ARCore Supported + CameraX IMU Overlay Ready"
            hasCamera ->
                "CameraX + IMU 6DoF AR Projection Ready"
            else ->
                "3D / VR Viewport Mode (No Camera Detected)"
        }
        return DeviceCapabilities(
            hasCamera = hasCamera,
            hasArCoreFeature = hasArCoreFeature,
            hasRotationVector = hasRot,
            hasLinearAcceleration = hasLin,
            hasGyroscope = hasGyro,
            hasAccelerometer = hasAccel,
            arModeStatus = arStatus
        )
    }
}
