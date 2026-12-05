package com.example

import com.example.audio.SoundEngine
import com.example.data.CatalogRepository
import com.example.engine4d.TemporalSceneTimeline
import com.example.engine4d.TimelineState
import com.example.localization.AppStrings
import com.example.model.AppLanguage
import com.example.model.CategoryId
import com.example.model.EntityAction
import com.example.model.InteractiveItemGroup
import com.example.model.ViewMode
import com.example.physics.ActionReactionPhysicsEngine
import com.example.physics.PhysicsBodyState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.nio.ByteBuffer
import java.nio.ByteOrder

class MtVistEnginesTest {

    @Test
    fun catalogAndLocalizationAreCompleteWithoutUiEmojis() {
        assertEquals(12, CatalogRepository.interactiveItems.size)
        assertTrue(CatalogRepository.interactiveItems.any { it.group == InteractiveItemGroup.FOOD && it.id == "apple" })
        assertTrue(CatalogRepository.interactiveItems.any { it.group == InteractiveItemGroup.DRINK && it.id == "water" })
        assertTrue(CatalogRepository.interactiveItems.any { it.group == InteractiveItemGroup.ITEMS && it.id == "compass" })

        for (cat in CategoryId.entries) {
            assertTrue("Missing entity for $cat", CatalogRepository.defaultEntities.any { it.category == cat })
        }
        for (entity in CatalogRepository.defaultEntities) {
            assertEquals("photoreal", entity.source)
            assertFalse("Missing photoAssetPath for ${entity.id}", entity.photoAssetPath.isNullOrBlank())
        }
        for (item in CatalogRepository.interactiveItems) {
            assertFalse("Missing photoAssetPath for ${item.id}", item.photoAssetPath.isNullOrBlank())
        }

        for (lang in AppLanguage.entries) {
            val strings = AppStrings.get(lang)
            assertEquals("MT-Vist AR", strings.appName)
            assertEquals("Explore • Interact • Learn", strings.slogan)
            assertTrue(strings.studioTitle.isNotBlank())
            assertTrue(strings.diagnosticsTitle.isNotBlank())
        }
    }

    @Test
    fun soundEngineGeneratesValid48kHzPcm16MonoWavs() {
        val eatWav = SoundEngine.synthesizeEntityActionWav("panda", 1.15f, EntityAction.EAT)
        val drinkWav = SoundEngine.synthesizeEntityActionWav("panda", 1.15f, EntityAction.DRINK)
        val trexWav = SoundEngine.synthesizeEntityActionWav("trex", 2.4f, EntityAction.LISTEN)

        assertTrue(eatWav.size > 44)
        assertEquals("RIFF", String(eatWav.copyOfRange(0, 4), Charsets.US_ASCII))
        assertEquals("WAVE", String(eatWav.copyOfRange(8, 12), Charsets.US_ASCII))

        val header = ByteBuffer.wrap(eatWav, 0, 44).order(ByteOrder.LITTLE_ENDIAN)
        header.position(22)
        val channels = header.short.toInt()
        val sampleRate = header.int
        header.position(34)
        val bitsPerSample = header.short.toInt()

        assertEquals(1, channels)
        assertEquals(48000, sampleRate)
        assertEquals(16, bitsPerSample)
        assertFalse(eatWav.contentEquals(drinkWav))
        assertFalse(trexWav.contentEquals(eatWav))
    }

    @Test
    fun actionReactionPhysicsRespondsByMassAndBounds() {
        val engine = ActionReactionPhysicsEngine()
        val light = engine.step(
            current = PhysicsBodyState(mass = 0.8f),
            mode = ViewMode.MODE_4D,
            action = EntityAction.SHAKE,
            externalForceX = 3.0f,
            externalForceY = 2.0f,
            dtSeconds = 0.03f
        )
        val heavy = engine.step(
            current = PhysicsBodyState(mass = 3.0f),
            mode = ViewMode.MODE_3D,
            action = EntityAction.SHAKE,
            externalForceX = 3.0f,
            externalForceY = 2.0f,
            dtSeconds = 0.03f
        )
        assertTrue(light.velX > heavy.velX)
        assertTrue(light.posX in -0.72f..0.72f)
    }

    @Test
    fun timeline4DTriggersKeyframesAndScrubsCleanly() {
        val timeline = TemporalSceneTimeline(durationSec = 10f)
        var firedCount = 0
        var state = TimelineState(durationSec = 10f, currentSec = 0f, isPlaying = true, speedMultiplier = 1f)
        repeat(80) {
            state = timeline.step(state, 0.1f) { firedCount++ }
        }
        assertTrue(firedCount >= 3)
        val scrubbed = timeline.scrubTo(state, 4.5f)
        assertEquals(4.5f, scrubbed.currentSec, 0.001f)
    }
}
