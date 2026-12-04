package com.mt3d.camera.physics

import com.mt3d.camera.model.DisplayMode
import com.mt3d.camera.model.InteractionAction
import com.mt3d.camera.model.PhysicsState
import kotlin.math.abs
import kotlin.math.sin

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
        current: PhysicsState,
        mode: DisplayMode,
        action: InteractionAction,
        externalForceX: Float,
        externalForceY: Float,
        cameraMotionDeltaX: Float,
        cameraMotionDeltaY: Float,
        dtSeconds: Float
    ): PhysicsState {
        val dt = dtSeconds.coerceIn(0.004f, 0.05f)
        elapsed += dt

        filteredMotionX = emaAlpha * cameraMotionDeltaX + (1f - emaAlpha) * filteredMotionX
        filteredMotionY = emaAlpha * cameraMotionDeltaY + (1f - emaAlpha) * filteredMotionY

        // Newton's 3rd Law: opposite reaction to user/camera motion + external impulse
        val actionForceX = externalForceX + (-filteredMotionX * 18.0f)
        val actionForceY = externalForceY + (-filteredMotionY * 18.0f)

        val actionBiasY = when (action) {
            InteractionAction.FEED -> sin(elapsed * 8.0f) * 1.4f + 0.6f
            InteractionAction.DRINK -> sin(elapsed * 6.0f) * 1.1f - 0.4f
            InteractionAction.SHAKE -> sin(elapsed * 24.0f) * 3.8f
            InteractionAction.TICKLE -> sin(elapsed * 18.0f) * 2.2f
            InteractionAction.LISTEN -> sin(elapsed * 5.0f) * 0.5f
            InteractionAction.IDLE -> 0f
        }

        val mass = current.scaleFactor.coerceAtLeast(0.25f)
        val accelX = (-stiffnessKp * current.posX - dampingKd * current.velX + actionForceX) / mass
        val accelY = (-stiffnessKp * current.posY - dampingKd * current.velY + actionForceY + actionBiasY) / mass

        val nextVelX = (current.velX + accelX * dt).coerceIn(-4.8f, 4.8f)
        val nextVelY = (current.velY + accelY * dt).coerceIn(-4.8f, 4.8f)

        val nextPosX = (current.posX + nextVelX * dt).coerceIn(-maxOffset, maxOffset)
        val nextPosY = (current.posY + nextVelY * dt).coerceIn(-maxOffset, maxOffset)

        val modeBoost = if (mode == DisplayMode.MODE_4D) 1.35f else 1.0f
        val nextRotY = ((current.rotY + (nextVelX * 42f * modeBoost + 22f) * dt) % 360f)
        val nextRotX = when (action) {
            InteractionAction.DRINK -> (-28f + sin(elapsed * 7f) * 12f).coerceIn(-45f, 45f)
            InteractionAction.FEED -> (-10f + sin(elapsed * 9f) * 14f).coerceIn(-45f, 45f)
            else -> (-14f - nextVelY * 24f * modeBoost).coerceIn(-45f, 45f)
        }
        val nextRotZ = (-nextVelX * 28f * modeBoost).coerceIn(-35f, 35f)

        val mouthProgress = when (action) {
            InteractionAction.FEED, InteractionAction.DRINK -> ((sin(elapsed * 10f) + 1f) * 0.5f)
            else -> 0f
        }
        val propOffsetX = when (action) {
            InteractionAction.FEED, InteractionAction.DRINK -> (sin(elapsed * 6f) * 24f)
            else -> 0f
        }
        val propOffsetY = when (action) {
            InteractionAction.FEED, InteractionAction.DRINK -> (-18f + sin(elapsed * 8f) * 14f)
            else -> 0f
        }

        val reactionMag = (abs(accelX) + abs(accelY)) * mass

        return current.copy(
            posX = nextPosX,
            posY = nextPosY,
            velX = nextVelX,
            velY = nextVelY,
            rotX = nextRotX,
            rotY = nextRotY,
            rotZ = nextRotZ,
            mouthOpenProgress = mouthProgress,
            propOffsetX = propOffsetX,
            propOffsetY = propOffsetY,
            reactionMagnitude = reactionMag
        )
    }
}

