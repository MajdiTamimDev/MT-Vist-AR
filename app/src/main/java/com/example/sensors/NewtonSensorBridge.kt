package com.example.sensors

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import kotlin.math.sqrt

class NewtonSensorBridge(
    context: Context,
    private val onLinearImpulse: (ax: Float, ay: Float, az: Float, magnitude: Float) -> Unit
) : SensorEventListener {
    private val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
    private val linearSensor: Sensor? = sensorManager.getDefaultSensor(Sensor.TYPE_LINEAR_ACCELERATION)
    private val accelSensor: Sensor? = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)

    private val gravity = FloatArray(3)
    private var lastEmitMs = 0L

    fun start() {
        val target = linearSensor ?: accelSensor ?: return
        sensorManager.registerListener(this, target, SensorManager.SENSOR_DELAY_GAME)
    }

    fun stop() {
        sensorManager.unregisterListener(this)
    }

    override fun onSensorChanged(event: SensorEvent) {
        val now = System.currentTimeMillis()
        if (now - lastEmitMs < 55L) return

        val ax: Float
        val ay: Float
        val az: Float
        if (event.sensor.type == Sensor.TYPE_LINEAR_ACCELERATION) {
            ax = event.values[0]
            ay = event.values[1]
            az = event.values[2]
        } else {
            val alpha = 0.8f
            gravity[0] = alpha * gravity[0] + (1 - alpha) * event.values[0]
            gravity[1] = alpha * gravity[1] + (1 - alpha) * event.values[1]
            gravity[2] = alpha * gravity[2] + (1 - alpha) * event.values[2]
            ax = event.values[0] - gravity[0]
            ay = event.values[1] - gravity[1]
            az = event.values[2] - gravity[2]
        }

        val mag = sqrt(ax * ax + ay * ay + az * az)
        if (mag > 0.65f) {
            lastEmitMs = now
            onLinearImpulse(ax, ay, az, mag)
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
}
