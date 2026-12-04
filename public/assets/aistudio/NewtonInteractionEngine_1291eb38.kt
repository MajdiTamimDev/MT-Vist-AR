package com.mt3d.camera

import kotlin.math.abs
import kotlin.math.max
import kotlin.math.sqrt

/** Small deterministic rigid-body response used by touch and action controls. */
data class MotionState(
    var x: Float = 0f, var y: Float = 0f, var z: Float = 0f,
    var vx: Float = 0f, var vy: Float = 0f, var vz: Float = 0f,
    var rx: Float = 0f, var ry: Float = 0f, var rz: Float = 0f,
    var avx: Float = 0f, var avy: Float = 0f, var avz: Float = 0f
)

class NewtonInteractionEngine(private val mass: Float = 1.4f, private val damping: Float = 0.88f) {
    val state = MotionState()

    @Synchronized fun applyNewtonImpulse(ix: Float, iy: Float, iz: Float, torqueX: Float = 0f, torqueY: Float = 0f, torqueZ: Float = 0f, intensity: Float = 1f) {
        require(listOf(ix, iy, iz, torqueX, torqueY, torqueZ, intensity).all { it.isFinite() }) {
            "Impulse values must be finite"
        }
        val inverseMass = 1f / max(0.1f, mass)
        state.vx += ix * inverseMass * intensity
        state.vy += iy * inverseMass * intensity
        state.vz += iz * inverseMass * intensity
        state.avx += torqueX * inverseMass * intensity
        state.avy += torqueY * inverseMass * intensity
        state.avz += torqueZ * inverseMass * intensity
    }

    @Synchronized fun step(dtSeconds: Float): MotionState {
        val dt = dtSeconds.coerceIn(0f, 0.05f)
        state.x += state.vx * dt; state.y += state.vy * dt; state.z += state.vz * dt
        state.rx += state.avx * dt; state.ry += state.avy * dt; state.rz += state.avz * dt
        val drag = damping.coerceIn(0f, 1f)
        state.vx *= drag; state.vy *= drag; state.vz *= drag
        state.avx *= drag; state.avy *= drag; state.avz *= drag
        if (sqrt(state.vx*state.vx + state.vy*state.vy + state.vz*state.vz) < 0.002f) { state.vx=0f; state.vy=0f; state.vz=0f }
        if (abs(state.avx)+abs(state.avy)+abs(state.avz) < 0.002f) { state.avx=0f; state.avy=0f; state.avz=0f }
        return state.copy()
    }

    fun action(name: String) = when (name) {
        "Feed" -> applyNewtonImpulse(0.10f, 0.20f, 0.05f, -0.18f, 0.08f, 0f, 1.2f)
        "Drink" -> applyNewtonImpulse(0.06f, 0.16f, 0.02f, -0.12f, 0.04f, 0f, 1.0f)
        "Shake" -> applyNewtonImpulse(0.8f, 0.15f, 0f, 0.25f, 0.65f, 0.12f, 1.6f)
        "Tickle" -> applyNewtonImpulse(0.12f, 0.08f, 0f, 0.75f, 0.28f, 0.2f, 1.3f)
        "Listen" -> applyNewtonImpulse(0f, 0.04f, 0f, 0.08f, 0.04f, 0f, 0.45f)
        else -> Unit
    }
}
