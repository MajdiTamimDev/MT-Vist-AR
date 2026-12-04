package com.example

import com.example.audio.SoundEngine
import com.example.data.CatalogRepository
import com.example.localization.AppStrings
import com.example.model.AppLanguage
import com.example.model.CategoryId
import com.example.model.EntityAction
import com.example.model.InteractiveItemGroup
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.nio.ByteBuffer
import java.nio.ByteOrder

class MtVistEnginesTest {

    @Test
    fun catalogAndLocalizationAreComplete() {
        assertEquals(12, CatalogRepository.interactiveItems.size)
        assertTrue(CatalogRepository.interactiveItems.any { it.group == InteractiveItemGroup.FOOD && it.emoji == "🍎" })
        assertTrue(CatalogRepository.interactiveItems.any { it.group == InteractiveItemGroup.DRINK && it.emoji == "💧" })
        assertTrue(CatalogRepository.interactiveItems.any { it.group == InteractiveItemGroup.ITEMS && it.emoji == "🧭" })

        for (cat in CategoryId.entries) {
            assertTrue(
                "Missing entity for $cat",
                CatalogRepository.defaultEntities.any { it.category == cat }
            )
        }

        for (lang in AppLanguage.entries) {
            val strings = AppStrings.get(lang)
            assertEquals("MT-Vist AR", strings.appName)
            assertEquals("Explore • Interact • Learn", strings.slogan)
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

        // Distinct acoustic waveforms per action & per entity
        assertFalse(eatWav.contentEquals(drinkWav))
        assertFalse(trexWav.contentEquals(eatWav))
    }
}
