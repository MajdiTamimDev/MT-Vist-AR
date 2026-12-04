package com.mt3d.camera

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class ModelAssetInspectorTest {
    @Test fun bundledPandaPassesStructuralInspection() {
        val asset = File("src/main/assets/models/mt_panda.glb")
        val result = ModelAssetInspector.inspect(asset)
        assertTrue(result.valid)
        assertTrue(result.summary.contains("GLB 2.0"))
    }

    @Test fun emptyFileIsRejected() {
        val temp = File.createTempFile("mtvist-empty", ".glb")
        try {
            assertFalse(ModelAssetInspector.inspect(temp).valid)
        } finally {
            temp.delete()
        }
    }
    @Test fun validObjIsAcceptedForImportButNotClaimedAsRendered() {
        val temp = File.createTempFile("mtvist-valid", ".obj")
        try {
            temp.writeText("v 0 0 0\nv 1 0 0\nv 0 1 0\nf 1 2 3\n")
            val result = ModelAssetInspector.inspect(temp)
            assertTrue(result.valid)
            assertTrue(result.summary.contains("تحويله إلى GLB"))
        } finally { temp.delete() }
    }

    @Test fun malformedGlbDeclaredLengthIsRejected() {
        val temp = File.createTempFile("mtvist-bad-length", ".glb")
        try {
            temp.writeBytes(byteArrayOf(0x67,0x6c,0x54,0x46, 2,0,0,0, 20,0,0,0))
            val result = ModelAssetInspector.inspect(temp)
            assertFalse(result.valid)
        } finally { temp.delete() }
    }

    @Test fun gltfWithoutAssetMetadataIsRejected() {
        val temp = File.createTempFile("mtvist-no-asset", ".gltf")
        try {
            temp.writeText("{\"scene\":0}")
            assertFalse(ModelAssetInspector.inspect(temp).valid)
        } finally { temp.delete() }
    }

    @Test fun invalidObjIsRejected() {
        val temp = File.createTempFile("mtvist-invalid", ".obj")
        try {
            temp.writeText("this is not geometry\n")
            assertFalse(ModelAssetInspector.inspect(temp).valid)
        } finally { temp.delete() }
    }

}
