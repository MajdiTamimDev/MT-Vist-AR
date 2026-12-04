package com.mt3d.camera

import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.charset.StandardCharsets
import kotlin.math.max
import kotlin.math.min

/** Converts the geometry subset of Wavefront OBJ (v + polygon f) into a standards-based GLB 2.0.
 * Materials, UV textures and animation are intentionally not fabricated; positions and triangulated faces are preserved.
 */
object ObjToGlbConverter {
    data class Result(val file: File, val vertexCount: Int, val triangleCount: Int)

    fun convert(source: File, destination: File): Result {
        require(source.isFile && source.length() in 1..(100L * 1024 * 1024)) { "ملف OBJ غير موجود أو يتجاوز 100 MB" }
        val positions = ArrayList<Float>()
        val indices = ArrayList<Int>()
        source.bufferedReader().useLines { lines ->
            lines.forEachIndexed { lineNo, raw ->
                val line = raw.substringBefore('#').trim()
                if (line.startsWith("v ")) {
                    val p = line.split(Regex("\\s+")).drop(1)
                    require(p.size >= 3) { "إحداثيات رأس غير مكتملة عند السطر ${lineNo + 1}" }
                    val xyz = p.take(3).map { it.toFloatOrNull() ?: error("إحداثي غير رقمي في السطر ${lineNo + 1}") }
                    require(xyz.all { it.isFinite() }) { "إحداثي غير صالح" }
                    positions.addAll(xyz)
                    require(positions.size / 3 <= 1_000_000) { "عدد الرؤوس أكبر من الحد الآمن" }
                } else if (line.startsWith("f ")) {
                    val refs = line.split(Regex("\\s+")).drop(1).map { token ->
                        val rawIndex = token.substringBefore('/').toIntOrNull() ?: error("فهرس وجه غير صالح عند السطر ${lineNo + 1}")
                        val count = positions.size / 3
                        val resolved = if (rawIndex > 0) rawIndex - 1 else count + rawIndex
                        require(resolved in 0 until count) { "فهرس وجه خارج حدود الرؤوس عند السطر ${lineNo + 1}" }
                        resolved
                    }
                    require(refs.size >= 3) { "وجه لا يحتوي ثلاثة رؤوس" }
                    for (i in 1 until refs.lastIndex) {
                        indices += refs[0]; indices += refs[i]; indices += refs[i + 1]
                    }
                    require(indices.size / 3 <= 2_000_000) { "عدد المثلثات أكبر من الحد الآمن" }
                }
            }
        }
        val vertexCount = positions.size / 3
        require(vertexCount >= 3 && indices.isNotEmpty()) { "OBJ لا يحتوي هندسة مثلثية قابلة للتحويل" }
        val minV = FloatArray(3) { Float.POSITIVE_INFINITY }
        val maxV = FloatArray(3) { Float.NEGATIVE_INFINITY }
        for (i in 0 until vertexCount) for (axis in 0..2) {
            val v = positions[i * 3 + axis]
            minV[axis] = min(minV[axis], v); maxV[axis] = max(maxV[axis], v)
        }
        val binary = ByteBuffer.allocate(positions.size * 4 + indices.size * 4).order(ByteOrder.LITTLE_ENDIAN)
        positions.forEach(binary::putFloat)
        val indexOffset = positions.size * 4
        indices.forEach(binary::putInt)
        val rawBin = binary.array()
        val binPadded = rawBin.copyOf((rawBin.size + 3) and -4)
        val json = """
            {"asset":{"version":"2.0","generator":"MT-Vist AR OBJ converter"},
            "scene":0,"scenes":[{"nodes":[0]}],"nodes":[{"mesh":0}],
            "meshes":[{"primitives":[{"attributes":{"POSITION":0},"indices":1,"mode":4}]}],
            "buffers":[{"byteLength":${rawBin.size}}],
            "bufferViews":[{"buffer":0,"byteOffset":0,"byteLength":$indexOffset,"target":34962},{"buffer":0,"byteOffset":$indexOffset,"byteLength":${indices.size * 4},"target":34963}],
            "accessors":[{"bufferView":0,"componentType":5126,"count":$vertexCount,"type":"VEC3","min":[${minV.joinToString(",")}],"max":[${maxV.joinToString(",")}]},{"bufferView":1,"componentType":5125,"count":${indices.size},"type":"SCALAR"}]}
        """.trimIndent().toByteArray(StandardCharsets.UTF_8)
        val jsonPadded = ByteArray((json.size + 3) and -4) { index -> if (index < json.size) json[index] else 0x20.toByte() }
        val totalLength = 12 + 8 + jsonPadded.size + 8 + binPadded.size
        val out = ByteBuffer.allocate(totalLength).order(ByteOrder.LITTLE_ENDIAN)
        out.put("glTF".toByteArray(StandardCharsets.US_ASCII)); out.putInt(2); out.putInt(totalLength)
        out.putInt(jsonPadded.size); out.putInt(0x4E4F534A); out.put(jsonPadded)
        out.putInt(binPadded.size); out.putInt(0x004E4942); out.put(binPadded)
        destination.parentFile?.mkdirs()
        val temp = File(destination.parentFile, destination.name + ".tmp")
        temp.writeBytes(out.array())
        check(temp.renameTo(destination)) { "تعذر تثبيت ملف GLB الناتج" }
        return Result(destination, vertexCount, indices.size / 3)
    }
}
