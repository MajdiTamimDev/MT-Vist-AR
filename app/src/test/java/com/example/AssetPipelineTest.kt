package com.example

import com.example.assets.ModelAssetInspector
import com.example.assets.ObjToGlbConverter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.io.path.createTempDirectory

class AssetPipelineTest {

    @Test
    fun convertsObjWithUvsNormalsAndNegativeIndicesToGlbV2() {
        val dir = createTempDirectory(prefix = "mtvist-obj-").toFile()
        try {
            val obj = File(dir, "quad_uv.obj")
            obj.writeText(
                """
                v 0 0 0
                v 1 0 0
                v 1 1 0
                v 0 1 0
                vt 0 0
                vt 1 0
                vt 1 1
                vt 0 1
                vn 0 0 1
                f -4/-4/1 -3/-3/1 -2/-2/1 -1/-1/1
                """.trimIndent()
            )
            val glb = File(dir, "quad_uv.glb")
            val result = ObjToGlbConverter.convert(obj, glb)
            assertEquals(4, result.vertexCount)
            assertEquals(2, result.triangleCount)
            assertTrue(result.hasUvs)
            assertTrue(result.hasNormals)

            val header = ByteBuffer.wrap(glb.readBytes()).order(ByteOrder.LITTLE_ENDIAN)
            assertEquals(0x46546C67, header.int)
            assertEquals(2, header.int)
            assertEquals(glb.length().toInt(), header.int)

            val insp = ModelAssetInspector.inspect(glb)
            assertTrue(insp.valid)
            assertEquals("glb", insp.kind)
        } finally {
            dir.deleteRecursively()
        }
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsOutOfBoundsFaceIndices() {
        val dir = createTempDirectory(prefix = "mtvist-bad-").toFile()
        try {
            val obj = File(dir, "bad.obj")
            obj.writeText("v 0 0 0\nv 1 0 0\nv 0 1 0\nf 1 2 99\n")
            ObjToGlbConverter.convert(obj, File(dir, "bad.glb"))
        } finally {
            dir.deleteRecursively()
        }
    }

    @Test
    fun inspectorValidatesFormatsAndRejectsMalformedGlb() {
        val dir = createTempDirectory(prefix = "mtvist-insp-").toFile()
        try {
            val empty = File(dir, "empty.glb").apply { writeBytes(ByteArray(0)) }
            assertFalse(ModelAssetInspector.inspect(empty).valid)

            val badGlb = File(dir, "bad_len.glb").apply {
                writeBytes(byteArrayOf(0x67, 0x6C, 0x54, 0x46, 2, 0, 0, 0, 99, 0, 0, 0))
            }
            assertFalse(ModelAssetInspector.inspect(badGlb).valid)

            val goodObj = File(dir, "tri.obj").apply {
                writeText("v 0 0 0\nv 1 0 0\nv 0 1 0\nf 1 2 3\n")
            }
            val objInsp = ModelAssetInspector.inspect(goodObj)
            assertTrue(objInsp.valid)
            assertEquals(3, objInsp.vertexCount)

            val badGltf = File(dir, "no_asset.gltf").apply { writeText("{\"scene\":0}") }
            assertFalse(ModelAssetInspector.inspect(badGltf).valid)
        } finally {
            dir.deleteRecursively()
        }
    }
}
