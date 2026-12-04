package com.example.sensors

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import kotlin.math.PI

/**
 * 3DoF VR head-orientation tracker powered by TYPE_ROTATION_VECTOR (or GAME_ROTATION_VECTOR).
 * Hardware 6DoF positional tracking is outside software-only phone sensors and is explicitly noted in compatibility docs.
 */
class VrHeadTracker(
    context: Context,
    private val onPoseChanged: (yawRad: Float, pitchRad: Float, rollRad: Float) -> Unit
) : SensorEventListener {

    private val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
    private val rotationSensor: Sensor? =
        sensorManager.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
            ?: sensorManager.getDefaultSensor(Sensor.TYPE_GAME_ROTATION_VECTOR)

    private val rotMatrix = FloatArray(9)
    private val orientation = FloatArray(3)

    private var baseYaw = 0f
    private var basePitch = 0f
    private var lastYaw = 0f
    private var lastPitch = 0f
    private var lastRoll = 0f
    private var active = false
    private var lastEmitMs = 0L

    val isHardwareSupported: Boolean get() = rotationSensor != null

    fun start() {
        val sensor = rotationSensor ?: return
        if (!active) {
            active = true
            sensorManager.registerListener(this, sensor, SensorManager.SENSOR_DELAY_GAME)
        }
    }

    fun stop() {
        if (active) {
            active = false
            sensorManager.unregisterListener(this)
        }
    }

    fun recenter() {
        baseYaw = lastYaw
        basePitch = lastPitch
        onPoseChanged(0f, 0f, 0f)
    }

    override fun onSensorChanged(event: SensorEvent) {
        val now = System.currentTimeMillis()
        if (now - lastEmitMs < 24L) return
        lastEmitMs = now

        SensorManager.getRotationMatrixFromVector(rotMatrix, event.values)
        SensorManager.getOrientation(rotMatrix, orientation)
        lastYaw = orientation[0]
        lastPitch = orientation[1]
        lastRoll = orientation[2]

        var dyaw = lastYaw - baseYaw
        while (dyaw > PI.toFloat()) dyaw -= (2f * PI.toFloat())
        while (dyaw < -PI.toFloat()) dyaw += (2f * PI.toFloat())
        val dpitch = (lastPitch - basePitch).coerceIn(-1.2f, 1.2f)
        val droll = lastRoll.coerceIn(-0.8f, 0.8f)

        onPoseChanged(dyaw, dpitch, droll)
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
}
