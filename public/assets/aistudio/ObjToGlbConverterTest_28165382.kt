package com.mt3d.camera

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder

class ObjToGlbConverterTest {
    @Test fun convertsQuadAndNegativeIndicesToGlbV2() {
        val dir = createTempDir(prefix = "mtvist-obj-")
        try {
            val obj = File(dir, "quad.obj")
            obj.writeText("v 0 0 0\nv 1 0 0\nv 1 1 0\nv 0 1 0\nf -4 -3 -2 -1\n")
            val glb = File(dir, "quad.glb")
            val result = ObjToGlbConverter.convert(obj, glb)
            assertEquals(4, result.vertexCount)
            assertEquals(2, result.triangleCount)
            val header = ByteBuffer.wrap(glb.readBytes()).order(ByteOrder.LITTLE_ENDIAN)
            assertEquals(0x46546C67, header.int)
            assertEquals(2, header.int)
            assertEquals(glb.length().toInt(), header.int)
            assertTrue(ModelAssetInspector.inspect(glb).valid)
        } finally { dir.deleteRecursively() }
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsFaceIndicesOutsideVertexArray() {
        val dir = createTempDir(prefix = "mtvist-obj-bad-")
        try {
            val obj = File(dir, "bad.obj")
            obj.writeText("v 0 0 0\nv 1 0 0\nv 0 1 0\nf 1 2 99\n")
            ObjToGlbConverter.convert(obj, File(dir, "bad.glb"))
        } finally { dir.deleteRecursively() }
    }
}
