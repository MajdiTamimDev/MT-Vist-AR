package com.mt3d.camera

import android.graphics.Bitmap
import java.io.File
import java.io.FileOutputStream
import java.util.Locale
import kotlin.math.max

/** Converts a still image into a textured, shallow height-field OBJ mesh. */
object ReliefMeshExporter {
    data class Result(val obj: File, val material: File, val texture: File, val vertices: Int, val faces: Int)

    fun export(source: Bitmap, outputDirectory: File, baseName: String = "mt_vist_relief"): Result {
        require(source.width >= 2 && source.height >= 2) { "الصورة صغيرة جداً لإنشاء شبكة ثلاثية الأبعاد" }
        require(!source.isRecycled) { "الصورة لم تعد متاحة" }
        outputDirectory.mkdirs()
        val safe = baseName.replace(Regex("[^A-Za-z0-9_-]"), "_").ifBlank { "mt_vist_relief" }
        val width = source.width.coerceAtMost(160)
        val height = (source.height.toLong() * width / source.width).toInt().coerceIn(2, 160)
        val meshBitmap = Bitmap.createScaledBitmap(source, width, height, true)
        val texture = File(outputDirectory, "$safe.png")
        FileOutputStream(texture).use { out -> check(meshBitmap.compress(Bitmap.CompressFormat.PNG, 100, out)) { "تعذر حفظ خامة الصورة" } }
        if (meshBitmap !== source) meshBitmap.recycle()

        val obj = File(outputDirectory, "$safe.obj")
        val mtl = File(outputDirectory, "$safe.mtl")
        val maxDimension = max(width, height).toFloat()
        val colors = IntArray(width * height)
        source.let { scaled ->
            val b = Bitmap.createScaledBitmap(scaled, width, height, true)
            b.getPixels(colors, 0, width, 0, 0, width, height)
            if (b !== scaled) b.recycle()
        }
        val depth = FloatArray(colors.size) { index ->
            val c = colors[index]
            val luminance = (((c shr 16 and 255) * 0.2126f) + ((c shr 8 and 255) * 0.7152f) + ((c and 255) * 0.0722f)) / 255f
            // Center relief around the image plane; darker pixels recede, brighter pixels rise.
            (luminance - 0.5f) * 0.16f
        }
        mtl.bufferedWriter().use { w ->
            w.appendLine("newmtl image_surface")
            w.appendLine("Ka 1.0 1.0 1.0")
            w.appendLine("Kd 1.0 1.0 1.0")
            w.appendLine("Ks 0.0 0.0 0.0")
            w.appendLine("d 1.0")
            w.appendLine("illum 1")
            w.appendLine("map_Kd $safe.png")
        }
        obj.bufferedWriter().use { w ->
            w.appendLine("mtllib ${mtl.name}")
            w.appendLine("o MT_Vist_AR_Image_Relief")
            w.appendLine("usemtl image_surface")
            for (y in 0 until height) for (x in 0 until width) {
                val px = (x.toFloat() / (width - 1) - 0.5f) * (width / maxDimension)
                val py = (0.5f - y.toFloat() / (height - 1)) * (height / maxDimension)
                w.appendLine(String.format(Locale.US, "v %.6f %.6f %.6f", px, py, depth[y * width + x]))
            }
            for (y in 0 until height) for (x in 0 until width) {
                w.appendLine(String.format(Locale.US, "vt %.6f %.6f", x.toFloat() / (width - 1), 1f - y.toFloat() / (height - 1)))
            }
            for (y in 0 until height - 1) for (x in 0 until width - 1) {
                val a = y * width + x + 1; val b = a + 1; val c = a + width; val d = c + 1
                w.appendLine("f $a/$a $c/$c $b/$b")
                w.appendLine("f $b/$b $c/$c $d/$d")
            }
        }
        return Result(obj, mtl, texture, width * height, (width - 1) * (height - 1) * 2)
    }
}
