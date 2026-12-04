package com.example.engine4d

import com.example.model.EntityAction

data class TimelineKeyframe(
    val timeSec: Float,
    val label: String,
    val action: EntityAction
)

data class TimelineState(
    val durationSec: Float = 10f,
    val currentSec: Float = 0f,
    val isPlaying: Boolean = true,
    val speedMultiplier: Float = 1.0f,
    val activeCueLabel: String? = null
)

/**
 * Controls 4D temporal simulation (motion + lighting phase + action cue sync).
 */
class TemporalSceneTimeline(
    val durationSec: Float = 10f
) {
    val keyframes = listOf(
        TimelineKeyframe(0.5f, "Spawn Impulse", EntityAction.BASE),
        TimelineKeyframe(3.0f, "Kinetic Surge", EntityAction.SHAKE),
        TimelineKeyframe(5.5f, "Harmonic Pulse", EntityAction.LISTEN),
        TimelineKeyframe(8.0f, "Cheerful Orbit", EntityAction.TICKLE)
    )

    private var triggeredInCycle = HashSet<Float>()

    fun step(
        state: TimelineState,
        dtSec: Float,
        onCueTriggered: (TimelineKeyframe) -> Unit = {}
    ): TimelineState {
        if (!state.isPlaying) return state
        val delta = dtSec.coerceIn(0f, 0.25f) * state.speedMultiplier
        val prev = state.currentSec
        var next = prev + delta
        var wrapped = false
        if (next >= durationSec) {
            next %= durationSec
            wrapped = true
        }
        if (wrapped) {
            triggeredInCycle.clear()
        }

        var cueLabel = state.activeCueLabel
        for (kf in keyframes) {
            val crossed = if (!wrapped) {
                kf.timeSec > prev && kf.timeSec <= next
            } else {
                kf.timeSec > prev || kf.timeSec <= next
            }
            if (crossed && triggeredInCycle.add(kf.timeSec)) {
                cueLabel = kf.label
                onCueTriggered(kf)
            }
        }
        return state.copy(currentSec = next, activeCueLabel = cueLabel)
    }

    fun scrubTo(state: TimelineState, targetSec: Float): TimelineState {
        triggeredInCycle.clear()
        return state.copy(currentSec = targetSec.coerceIn(0f, durationSec), activeCueLabel = null)
    }
}
