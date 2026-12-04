package com.mt3d.camera

import org.junit.Assert.assertTrue
import org.junit.Test

class NewtonInteractionEngineTest {
    @Test fun impulseChangesVelocityAndPosition() {
        val engine = NewtonInteractionEngine(mass = 2f)
        engine.applyNewtonImpulse(2f, 0f, 0f)
        val state = engine.step(0.02f)
        assertTrue(state.vx > 0f)
        assertTrue(state.x > 0f)
    }

    @Test fun actionPreservesFiniteState() {
        val engine = NewtonInteractionEngine()
        listOf("Feed", "Drink", "Shake", "Tickle", "Listen").forEach {
            engine.action(it)
            val state = engine.step(0.016f)
            assertTrue(state.x.isFinite() && state.y.isFinite() && state.z.isFinite())
        }
    }
}
