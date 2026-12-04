package com.example.physics

import com.example.model.EntityAction
import com.example.model.ViewMode
import kotlin.math.abs
import kotlin.math.sin

data class PhysicsBodyState(
    val posX: Float = 0f,
    val posY: Float = 0f,
    val velX: Float = 0f,
    val velY: Float = 0f,
    val rotX: Float = 0f,
    val rotY: Float = 0f,
    val rotZ: Float = 0f,
    val mass: Float = 1.0f,
    val reactionMagnitude: Float = 0f
)

/**
 * Deterministic spring-damper Newton 3rd-law action-reaction physics integrator.
 */
class ActionReactionPhysicsEngine(
    private val stiffnessKp: Float = 26.0f,
    private val dampingKd: Float = 5.8f,
    private val maxOffset: Float = 0.72f
) {
    private var filteredMotionX = 0f
    private var filteredMotionY = 0f
    private val emaAlpha = 0.28f
    private var elapsed = 0f

    fun step(
        current: PhysicsBodyState,
        mode: ViewMode,
        action: EntityAction,
        externalForceX: Float,
        externalForceY: Float,
        cameraMotionDeltaX: Float = 0f,
        cameraMotionDeltaY: Float = 0f,
        dtSeconds: Float
    ): PhysicsBodyState {
        val dt = dtSeconds.coerceIn(0.004f, 0.05f)
        elapsed += dt

        filteredMotionX = emaAlpha * cameraMotionDeltaX + (1f - emaAlpha) * filteredMotionX
        filteredMotionY = emaAlpha * cameraMotionDeltaY + (1f - emaAlpha) * filteredMotionY

        val actionForceX = externalForceX + (-filteredMotionX * 18.0f)
        val actionForceY = externalForceY + (-filteredMotionY * 18.0f)

        val actionBiasY = when (action) {
            EntityAction.EAT -> sin(elapsed * 8.0f) * 1.4f + 0.6f
            EntityAction.DRINK -> sin(elapsed * 6.0f) * 1.1f - 0.4f
            EntityAction.SHAKE -> sin(elapsed * 24.0f) * 3.8f
            EntityAction.TICKLE -> sin(elapsed * 18.0f) * 2.2f
            EntityAction.LISTEN -> sin(elapsed * 5.0f) * 0.5f
            EntityAction.BASE -> 0f
        }

        val effectiveMass = current.mass.coerceAtLeast(0.25f)
        val accelX = (-stiffnessKp * current.posX - dampingKd * current.velX + actionForceX) / effectiveMass
        val accelY = (-stiffnessKp * current.posY - dampingKd * current.velY + actionForceY + actionBiasY) / effectiveMass

        val nextVelX = (current.velX + accelX * dt).coerceIn(-4.8f, 4.8f)
        val nextVelY = (current.velY + accelY * dt).coerceIn(-4.8f, 4.8f)

        val nextPosX = (current.posX + nextVelX * dt).coerceIn(-maxOffset, maxOffset)
        val nextPosY = (current.posY + nextVelY * dt).coerceIn(-maxOffset, maxOffset)

        val modeBoost = if (mode == ViewMode.MODE_4D) 1.35f else 1.0f
        val nextRotY = ((current.rotY + (nextVelX * 42f * modeBoost + 22f) * dt) % 360f)
        val nextRotX = when (action) {
            EntityAction.DRINK -> (-28f + sin(elapsed * 7f) * 12f).coerceIn(-45f, 45f)
            EntityAction.EAT -> (-10f + sin(elapsed * 9f) * 14f).coerceIn(-45f, 45f)
            else -> (-14f - nextVelY * 24f * modeBoost).coerceIn(-45f, 45f)
        }
        val nextRotZ = (-nextVelX * 28f * modeBoost).coerceIn(-35f, 35f)

        return current.copy(
            posX = nextPosX,
            posY = nextPosY,
            velX = nextVelX,
            velY = nextVelY,
            rotX = nextRotX,
            rotY = nextRotY,
            rotZ = nextRotZ,
            reactionMagnitude = (abs(accelX) + abs(accelY)) * effectiveMass
        )
    }
}
