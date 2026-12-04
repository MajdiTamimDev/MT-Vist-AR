package com.example.assets

import android.graphics.Bitmap
import java.io.File
import java.io.FileOutputStream
import java.util.Locale
import kotlin.math.max

/**
 * Exports a bitmap into a textured height-field OBJ + MTL + PNG and optional GLB 2.0 asset.
 */
object ReliefMeshExporter {
    data class Result(
        val obj: File,
        val material: File,
        val texture: File,
        val glb: File?,
        val vertices: Int,
        val faces: Int
    )

    fun export(
        source: Bitmap,
        outputDirectory: File,
        baseName: String = "mt_vist_relief",
        alsoBuildGlb: Boolean = true
    ): Result {
        require(source.width >= 2 && source.height >= 2) { "Image too small for 3D relief generation" }
        require(!source.isRecycled) { "Bitmap is already recycled" }
        outputDirectory.mkdirs()

        val safe = baseName.replace(Regex("[^A-Za-z0-9_-]"), "_").ifBlank { "mt_vist_relief" }
        val width = source.width.coerceAtMost(128)
        val height = (source.height.toLong() * width / source.width).toInt().coerceIn(2, 128)
        val meshBitmap = Bitmap.createScaledBitmap(source, width, height, true)
        val texture = File(outputDirectory, "$safe.png")
        FileOutputStream(texture).use { out ->
            check(meshBitmap.compress(Bitmap.CompressFormat.PNG, 100, out)) { "Failed to write relief texture" }
        }

        val colors = IntArray(width * height)
        meshBitmap.getPixels(colors, 0, width, 0, 0, width, height)
        if (meshBitmap !== source) meshBitmap.recycle()

        val depth = FloatArray(colors.size) { index ->
            val c = colors[index]
            val alpha = ((c ushr 24) and 255) / 255f
            val luma = (((c shr 16 and 255) * 0.2126f) + ((c shr 8 and 255) * 0.7152f) + ((c and 255) * 0.0722f)) / 255f
            if (alpha < 0.1f) -0.02f else (luma - 0.5f) * 0.18f
        }

        val obj = File(outputDirectory, "$safe.obj")
        val mtl = File(outputDirectory, "$safe.mtl")
        val maxDimension = max(width, height).toFloat()

        mtl.bufferedWriter().use { w ->
            w.appendLine("newmtl image_surface")
            w.appendLine("Ka 1.0 1.0 1.0")
            w.appendLine("Kd 1.0 1.0 1.0")
            w.appendLine("Ks 0.05 0.05 0.05")
            w.appendLine("d 1.0")
            w.appendLine("illum 2")
            w.appendLine("map_Kd ${texture.name}")
        }

        obj.bufferedWriter().use { w ->
            w.appendLine("mtllib ${mtl.name}")
            w.appendLine("o MT_Vist_AR_Image_Relief")
            w.appendLine("usemtl image_surface")
            for (y in 0 until height) {
                for (x in 0 until width) {
                    val px = (x.toFloat() / (width - 1) - 0.5f) * (width / maxDimension)
                    val py = (0.5f - y.toFloat() / (height - 1)) * (height / maxDimension)
                    w.appendLine(String.format(Locale.US, "v %.6f %.6f %.6f", px, py, depth[y * width + x]))
                }
            }
            for (y in 0 until height) {
                for (x in 0 until width) {
                    w.appendLine(
                        String.format(
                            Locale.US,
                            "vt %.6f %.6f",
                            x.toFloat() / (width - 1),
                            1f - y.toFloat() / (height - 1)
                        )
                    )
                }
            }
            for (y in 0 until height - 1) {
                for (x in 0 until width - 1) {
                    val a = y * width + x + 1
                    val b = a + 1
                    val c = a + width
                    val d = c + 1
                    w.appendLine("f $a/$a $c/$c $b/$b")
                    w.appendLine("f $b/$b $c/$c $d/$d")
                }
            }
        }

        val glbFile = if (alsoBuildGlb) {
            val outGlb = File(outputDirectory, "$safe.glb")
            ObjToGlbConverter.convert(obj, outGlb).file
        } else null

        return Result(
            obj = obj,
            material = mtl,
            texture = texture,
            glb = glbFile,
            vertices = width * height,
            faces = (width - 1) * (height - 1) * 2
        )
    }
}
