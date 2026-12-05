package com.example

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.util.Base64
import androidx.test.core.app.ApplicationProvider
import com.example.ai.AiVisionEngine
import com.example.ar.ArCorePlaneTracker
import com.example.assets.ReliefMeshExporter
import com.example.image.ImageAdjustments
import com.example.image.ImageEditSession
import com.example.image.ImageEditorEngine
import com.example.media.ImageCutoutEngine
import com.example.model.OverlayConfig
import com.example.model.ViewMode
import com.example.projects.ProjectManager
import com.example.projects.ProjectSerializer
import com.example.projects.SceneProject
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.ByteArrayOutputStream
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ExampleRobolectricTest {

    @Test
    fun `read string from context`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("MT-Vist AR", appName)
    }

    @Test
    fun `project serializer and manager round trip scene state`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val manager = ProjectManager(context)
        val original = SceneProject(
            id = "proj_01",
            name = "Mars Showcase",
            entityId = "rover",
            viewMode = ViewMode.MODE_3D_PLUS,
            modelScale = 1.25f,
            tintHex = "#38BDF8",
            roughness = 0.25f,
            metallic = 0.80f,
            overlayConfig = OverlayConfig(holographicRing = true, neonGrid = false),
            timelineSec = 3.5f
        )

        val json = ProjectSerializer.toJson(original)
        val parsed = ProjectSerializer.fromJson(json)
        assertNotNull(parsed)
        assertEquals(original.id, parsed.id)
        assertEquals(original.entityId, parsed.entityId)
        assertEquals(original.viewMode, parsed.viewMode)
        assertEquals(original.metallic, parsed.metallic, 0.001f)
        assertFalse(parsed.overlayConfig.neonGrid)

        manager.saveProject(original)
        val listed = manager.listProjects()
        assertTrue(listed.any { it.id == "proj_01" })
        manager.writeAutoSave(original)
        assertEquals("Mars Showcase", manager.readAutoSave()?.name)
        assertTrue(manager.deleteProject("proj_01"))
    }

    @Test
    fun `image editor session and ai vision produce valid bitmaps`() = runBlocking {
        val bmp = Bitmap.createBitmap(24, 16, Bitmap.Config.ARGB_8888).apply {
            eraseColor(Color.rgb(60, 120, 180))
        }
        val session = ImageEditSession(bmp)
        session.applyChange(ImageAdjustments(brightness = 20f, contrast = 1.2f, rotationDeg = 90))
        assertTrue(session.canUndo())
        assertEquals(0f, session.undo().brightness, 0.01f)
        assertTrue(session.canRedo())
        assertEquals(90, session.redo().rotationDeg)

        val edited = ImageEditorEngine.renderEditedBitmap(bmp, session.currentAdjustments)
        assertEquals(16, edited.width)
        assertEquals(24, edited.height)

        val depth = AiVisionEngine.estimateDepthBitmap(bmp)
        assertEquals(24, depth.width)
        val enhanced = AiVisionEngine.autoEnhanceBitmap(bmp)
        assertEquals(24, enhanced.width)
        val analysis = AiVisionEngine.analyzeImageComplexity(bmp)
        assertTrue(analysis.meanLuminance in 0f..1f)
    }

    @Test
    fun `magic background eraser strips border and preserves foreground`() = runBlocking {
        val w = 48
        val h = 48
        val src = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        for (y in 0 until h) {
            for (x in 0 until w) {
                val isCenter = x in 14..34 && y in 14..34
                src.setPixel(
                    x,
                    y,
                    if (isCenter) Color.rgb(34, 197, 94) else Color.rgb(245, 245, 245)
                )
            }
        }
        val pngBytes = ByteArrayOutputStream().also {
            src.compress(Bitmap.CompressFormat.PNG, 100, it)
        }.toByteArray()
        src.recycle()

        val result = ImageCutoutEngine.segmentAndPreparePhotoBytes(
            rawBytes = pngBytes,
            strongCutout = true
        ) {}

        assertTrue(result.dataUri.startsWith("data:image/png;base64,"))
        val decodedBytes = Base64.decode(result.dataUri.substringAfter("base64,"), Base64.DEFAULT)
        val outBmp = BitmapFactory.decodeByteArray(decodedBytes, 0, decodedBytes.size)
        assertNotNull(outBmp)
        assertEquals(0, Color.alpha(outBmp.getPixel(1, 1)))
        assertTrue(Color.alpha(outBmp.getPixel(outBmp.width / 2, outBmp.height / 2)) > 200)
        outBmp.recycle()
    }

    @Test
    fun `double sided relief mesh exporter generates volumetric front back shells and glb`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val outDir = File(context.cacheDir, "relief_test_out").apply {
            deleteRecursively()
            mkdirs()
        }
        val bmp = Bitmap.createBitmap(20, 20, Bitmap.Config.ARGB_8888).apply {
            eraseColor(Color.rgb(56, 189, 248))
        }
        val res = ReliefMeshExporter.export(bmp, outDir, "unit_relief", alsoBuildGlb = true)
        bmp.recycle()

        assertEquals(20 * 20 * 2, res.vertices)
        assertTrue(res.faces > 0)
        assertTrue(res.obj.exists())
        assertTrue(res.glb?.exists() == true)
        outDir.deleteRecursively()
    }

    @Test
    fun `arcore plane tracker probes availability safely`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val tracker = ArCorePlaneTracker(context) { _, _, _ -> }
        tracker.probeAvailability()
        assertTrue(tracker.state.value.statusLabel.isNotBlank())
        tracker.stop()
    }
}
