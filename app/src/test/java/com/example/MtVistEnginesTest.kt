package com.example

import com.example.audio.SoundEngine
import com.example.data.CatalogRepository
import com.example.engine4d.TemporalSceneTimeline
import com.example.engine4d.TimelineState
import com.example.localization.AppStrings
import com.example.model.AppLanguage
import com.example.model.CategoryId
import com.example.model.EntityAction
import com.example.model.EntityEmotion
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
        assertEquals(14, CatalogRepository.interactiveItems.size)
        assertTrue(CatalogRepository.interactiveItems.any { it.group == InteractiveItemGroup.FOOD && it.id == "lettuce" })
        assertTrue(CatalogRepository.interactiveItems.any { it.group == InteractiveItemGroup.FOOD && it.id == "apple" })
        assertTrue(CatalogRepository.interactiveItems.any { it.group == InteractiveItemGroup.DRINK && it.id == "water" })
        assertTrue(CatalogRepository.interactiveItems.any { it.group == InteractiveItemGroup.DRINK && it.id == "milk" })
        assertTrue(CatalogRepository.interactiveItems.any { it.group == InteractiveItemGroup.ITEMS && it.id == "compass" })

        assertTrue(CatalogRepository.defaultEntities.size >= 30)
        for (cat in CategoryId.entries) {
            assertTrue("Missing entity for $cat", CatalogRepository.defaultEntities.any { it.category == cat })
        }

        val requiredIds = listOf(
            "duck", "penguin", "eagle", "macaw",
            "panda", "lion", "tiger", "cheetah", "bear", "wolf",
            "dog", "golden_retriever", "pug", "horse", "pony", "goat", "cat", "hedgehog",
            "dolphin", "shark", "octopus", "turtle", "anglerfish",
            "trex", "triceratops", "crocodile", "snake",
            "human", "robot", "sportscar", "rover", "rocket", "earth", "saturn"
        )
        val presentIds = CatalogRepository.defaultEntities.map { it.id }.toSet()
        for (id in requiredIds) {
            assertTrue("Missing required 3D entity: $id", presentIds.contains(id))
        }

        for (entity in CatalogRepository.defaultEntities) {
            assertTrue(
                "Invalid source ${entity.source} for ${entity.id}",
                entity.source == "articulated3d" || entity.source == "photoreal"
            )
            assertTrue(entity.mass > 0f)
            assertTrue(entity.primaryColorHex.startsWith("#"))
        }

        for (lang in AppLanguage.entries) {
            val strings = AppStrings.get(lang)
            assertEquals("MT-Vist AR", strings.appName)
            assertEquals("Explore • Interact • Learn", strings.slogan)
            assertTrue(strings.studioTitle.isNotBlank())
            assertTrue(strings.diagnosticsTitle.isNotBlank())
            for (cat in CategoryId.entries) {
                assertTrue(strings.categoryTitle(cat).isNotBlank())
            }
            for (emotion in EntityEmotion.entries) {
                assertTrue(strings.emotionTitle(emotion).isNotBlank())
            }
        }
    }

    @Test
    fun soundEngineGeneratesValid48kHzPcm16MonoWavs() {
        val eatWav = SoundEngine.synthesizeEntityActionWav("panda", 1.15f, EntityAction.EAT)
        val drinkWav = SoundEngine.synthesizeEntityActionWav("panda", 1.15f, EntityAction.DRINK)
        val duckWav = SoundEngine.synthesizeEntityActionWav("duck", 0.85f, EntityAction.EAT)
        val catWav = SoundEngine.synthesizeEntityActionWav("cat", 0.78f, EntityAction.TICKLE)
        val trexWav = SoundEngine.synthesizeEntityActionWav("trex", 2.4f, EntityAction.LISTEN)

        for (wav in listOf(eatWav, drinkWav, duckWav, catWav, trexWav)) {
            assertTrue(wav.size > 44)
            assertEquals("RIFF", String(wav.copyOfRange(0, 4), Charsets.US_ASCII))
            assertEquals("WAVE", String(wav.copyOfRange(8, 12), Charsets.US_ASCII))

            val header = ByteBuffer.wrap(wav, 0, 44).order(ByteOrder.LITTLE_ENDIAN)
            header.position(22)
            val channels = header.short.toInt()
            val sampleRate = header.int
            header.position(34)
            val bitsPerSample = header.short.toInt()

            assertEquals(1, channels)
            assertEquals(48000, sampleRate)
            assertEquals(16, bitsPerSample)
        }
        assertFalse(eatWav.contentEquals(drinkWav))
        assertFalse(duckWav.contentEquals(trexWav))
        assertFalse(catWav.contentEquals(duckWav))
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
