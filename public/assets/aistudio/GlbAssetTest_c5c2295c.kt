package com.mt3d.camera

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder

class GlbAssetTest {
    @Test fun bundledPandaIsAValidGlbV2Container() {
        val bytes = File("src/main/assets/models/mt_panda.glb").readBytes()
        assertTrue(bytes.size >= 20)
        val header = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN)
        assertEquals(0x46546C67, header.int)
        assertEquals(2, header.int)
        assertEquals(bytes.size, header.int)
    }
}
