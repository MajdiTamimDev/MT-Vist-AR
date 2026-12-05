package com.example.assets

import android.graphics.Bitmap
import java.io.File
import java.io.FileOutputStream
import java.util.Locale
import kotlin.math.max
import kotlin.math.sin

/**
 * Exports a bitmap into a closed double-sided volumetric PBR relief OBJ + MTL + PNG and optional GLB 2.0 asset.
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
        val width = source.width.coerceAtMost(96)
        val height = (source.height.toLong() * width / source.width).toInt().coerceIn(2, 96)
        val meshBitmap = Bitmap.createScaledBitmap(source, width, height, true)
        val texture = File(outputDirectory, "$safe.png")
        FileOutputStream(texture).use { out ->
            check(meshBitmap.compress(Bitmap.CompressFormat.PNG, 100, out)) { "Failed to write relief texture" }
        }

        val colors = IntArray(width * height)
        meshBitmap.getPixels(colors, 0, width, 0, 0, width, height)
        if (meshBitmap !== source) meshBitmap.recycle()

        val frontDepth = FloatArray(colors.size)
        val backDepth = FloatArray(colors.size)
        for (y in 0 until height) {
            val vNorm = y.toFloat() / max(1, height - 1)
            for (x in 0 until width) {
                val uNorm = x.toFloat() / max(1, width - 1)
                val idx = y * width + x
                val c = colors[idx]
                val alpha = ((c ushr 24) and 255) / 255f
                val luma = (((c shr 16 and 255) * 0.2126f) + ((c shr 8 and 255) * 0.7152f) + ((c and 255) * 0.0722f)) / 255f
                val dome = sin(uNorm * Math.PI).toFloat() * sin(vNorm * Math.PI).toFloat() * 0.14f
                if (alpha < 0.12f) {
                    frontDepth[idx] = 0f
                    backDepth[idx] = 0f
                } else {
                    val relief = (dome + luma * 0.12f) * alpha
                    frontDepth[idx] = 0.04f + relief
                    backDepth[idx] = -(0.04f + relief * 0.75f)
                }
            }
        }

        val obj = File(outputDirectory, "$safe.obj")
        val mtl = File(outputDirectory, "$safe.mtl")
        val maxDimension = max(width, height).toFloat()
        val countPerSide = width * height

        mtl.bufferedWriter().use { w ->
            w.appendLine("newmtl image_surface")
            w.appendLine("Ka 1.0 1.0 1.0")
            w.appendLine("Kd 1.0 1.0 1.0")
            w.appendLine("Ks 0.12 0.12 0.12")
            w.appendLine("d 1.0")
            w.appendLine("illum 2")
            w.appendLine("map_Kd ${texture.name}")
        }

        var faceCount = 0
        obj.bufferedWriter().use { w ->
            w.appendLine("mtllib ${mtl.name}")
            w.appendLine("o MT_Vist_AR_DoubleSided_Relief")
            w.appendLine("usemtl image_surface")

            // Front shell vertices (indices 1..countPerSide)
            for (y in 0 until height) {
                for (x in 0 until width) {
                    val px = (x.toFloat() / (width - 1) - 0.5f) * (width / maxDimension)
                    val py = (0.5f - y.toFloat() / (height - 1)) * (height / maxDimension)
                    w.appendLine(String.format(Locale.US, "v %.6f %.6f %.6f", px, py, frontDepth[y * width + x]))
                }
            }
            // Back shell vertices (indices countPerSide+1..2*countPerSide)
            for (y in 0 until height) {
                for (x in 0 until width) {
                    val px = (x.toFloat() / (width - 1) - 0.5f) * (width / maxDimension)
                    val py = (0.5f - y.toFloat() / (height - 1)) * (height / maxDimension)
                    w.appendLine(String.format(Locale.US, "v %.6f %.6f %.6f", px, py, backDepth[y * width + x]))
                }
            }
            // UVs shared per shell
            for (side in 0..1) {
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
            }
            // Front faces
            for (y in 0 until height - 1) {
                for (x in 0 until width - 1) {
                    val a = y * width + x + 1
                    val b = a + 1
                    val c = a + width
                    val d = c + 1
                    w.appendLine("f $a/$a $c/$c $b/$b")
                    w.appendLine("f $b/$b $c/$c $d/$d")
                    faceCount += 2
                }
            }
            // Back faces (reversed winding for outward normals)
            for (y in 0 until height - 1) {
                for (x in 0 until width - 1) {
                    val a = countPerSide + y * width + x + 1
                    val b = a + 1
                    val c = a + width
                    val d = c + 1
                    w.appendLine("f $a/$a $b/$b $c/$c")
                    w.appendLine("f $b/$b $d/$d $c/$c")
                    faceCount += 2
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
            vertices = countPerSide * 2,
            faces = faceCount
        )
    }
}
