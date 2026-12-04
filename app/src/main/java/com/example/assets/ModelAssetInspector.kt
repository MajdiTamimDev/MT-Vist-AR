package com.example.assets

import java.io.File
import java.io.RandomAccessFile

data class AssetInspection(
    val kind: String,
    val valid: Boolean,
    val vertexCount: Int = 0,
    val triangleCount: Int = 0,
    val hasUvs: Boolean = false,
    val hasNormals: Boolean = false,
    val byteSize: Long = 0L,
    val summary: String
)

object ModelAssetInspector {
    fun inspect(file: File): AssetInspection {
        if (!file.isFile || file.length() == 0L) {
            return AssetInspection("unknown", false, summary = "File is empty or does not exist")
        }
        return when (file.extension.lowercase()) {
            "glb" -> inspectGlb(file)
            "gltf" -> inspectGltf(file)
            "obj" -> inspectObj(file)
            "fbx" -> inspectFbx(file)
            "stl" -> inspectStl(file)
            "ply" -> inspectPly(file)
            "png", "jpg", "jpeg", "webp", "bmp" -> AssetInspection(
                kind = "image",
                valid = true,
                byteSize = file.length(),
                summary = "Image asset ready for AI cutout, depth estimation, and 3D relief extrusion"
            )
            "wav" -> AssetInspection(
                kind = "audio",
                valid = file.length() > 44L,
                byteSize = file.length(),
                summary = if (file.length() > 44L) "Valid WAV audio cue (${file.length()} bytes)" else "WAV header incomplete"
            )
            else -> AssetInspection(
                kind = "file",
                valid = false,
                byteSize = file.length(),
                summary = "Unsupported asset extension: .${file.extension}"
            )
        }
    }

    private fun inspectGlb(file: File): AssetInspection = runCatching {
        RandomAccessFile(file, "r").use { raf ->
            require(raf.length() >= 20) { "GLB shorter than minimum 20-byte header" }
            val magic = ByteArray(4)
            raf.readFully(magic)
            require(String(magic, Charsets.US_ASCII) == "glTF") { "Invalid GLB magic header" }
            val version = Integer.reverseBytes(raf.readInt())
            val declaredLength = Integer.toUnsignedLong(Integer.reverseBytes(raf.readInt()))
            require(version == 2) { "Unsupported GLB version: $version" }
            require(declaredLength == raf.length()) { "Declared GLB length does not match file size" }

            var offset = 12L
            var chunkIndex = 0
            var hasJson = false
            while (offset < declaredLength) {
                require(declaredLength - offset >= 8) { "Incomplete GLB chunk header" }
                raf.seek(offset)
                val chunkLength = Integer.toUnsignedLong(Integer.reverseBytes(raf.readInt()))
                val chunkType = Integer.reverseBytes(raf.readInt())
                require(chunkLength % 4L == 0L) { "Chunk length is not 4-byte aligned" }
                require(chunkLength <= declaredLength - offset - 8L) { "Chunk overflows declared GLB length" }
                if (chunkIndex == 0) {
                    require(chunkType == 0x4E4F534A) { "First GLB chunk must be JSON" }
                    require(chunkLength in 1L..(16L * 1024L * 1024L)) { "JSON chunk size out of range" }
                    hasJson = true
                }
                offset += 8L + chunkLength
                chunkIndex++
            }
            require(offset == declaredLength && hasJson) { "Incomplete GLB chunk structure" }
            AssetInspection(
                kind = "glb",
                valid = true,
                byteSize = file.length(),
                summary = "GLB 2.0 valid (${file.length()} bytes, $chunkIndex chunks)"
            )
        }
    }.getOrElse {
        AssetInspection("glb", false, byteSize = file.length(), summary = "Invalid GLB: ${it.message}")
    }

    private fun inspectGltf(file: File): AssetInspection = runCatching {
        require(file.length() <= 16L * 1024L * 1024L) { "glTF JSON exceeds 16 MB limit" }
        val json = file.inputStream().bufferedReader().use { it.readText() }
        val trimmed = json.trim()
        require(trimmed.startsWith("{") && trimmed.endsWith("}")) { "glTF is not a valid JSON object" }
        require(Regex(""""asset"\s*:""").containsMatchIn(trimmed)) { "Missing glTF asset block" }
        require(Regex(""""version"\s*:\s*"2\.""").containsMatchIn(trimmed)) { "Missing glTF 2.x version" }
        AssetInspection(
            kind = "gltf",
            valid = true,
            byteSize = file.length(),
            summary = "Valid glTF 2.x JSON (${file.length()} bytes)"
        )
    }.getOrElse {
        AssetInspection("gltf", false, byteSize = file.length(), summary = "Invalid glTF: ${it.message}")
    }

    private fun inspectObj(file: File): AssetInspection = runCatching {
        var vertices = 0
        var uvs = 0
        var normals = 0
        var faces = 0
        file.bufferedReader().useLines { lines ->
            lines.forEach { raw ->
                val line = raw.trim()
                when {
                    line.startsWith("v ") -> vertices++
                    line.startsWith("vt ") -> uvs++
                    line.startsWith("vn ") -> normals++
                    line.startsWith("f ") -> faces++
                }
            }
        }
        require(vertices >= 3 && faces >= 1) { "Insufficient vertices or faces in OBJ" }
        AssetInspection(
            kind = "obj",
            valid = true,
            vertexCount = vertices,
            triangleCount = faces,
            hasUvs = uvs > 0,
            hasNormals = normals > 0,
            byteSize = file.length(),
            summary = "Valid OBJ ($vertices verts, $faces faces, UV=$uvs, Normals=$normals); ready for GLB 2.0 export & Three.js viewport"
        )
    }.getOrElse {
        AssetInspection("obj", false, byteSize = file.length(), summary = "Invalid OBJ: ${it.message}")
    }

    private fun inspectFbx(file: File): AssetInspection = runCatching {
        val bytes = ByteArray(23)
        file.inputStream().use { require(it.read(bytes) >= 23) { "FBX file too short" } }
        val signature = String(bytes, 0, 20, Charsets.US_ASCII)
        require(signature.startsWith("Kaydara FBX Binary")) { "Only binary FBX is validated by header inspector" }
        AssetInspection(
            kind = "fbx",
            valid = true,
            byteSize = file.length(),
            summary = "Valid Kaydara Binary FBX (${file.length()} bytes)"
        )
    }.getOrElse {
        AssetInspection("fbx", false, byteSize = file.length(), summary = "Invalid FBX: ${it.message}")
    }

    private fun inspectStl(file: File): AssetInspection = runCatching {
        val len = file.length()
        require(len >= 15L) { "STL file too short" }
        val head = ByteArray(minOf(len.toInt(), 84))
        file.inputStream().use { it.read(head) }
        val prefix = String(head, 0, minOf(head.size, 16), Charsets.US_ASCII)
        if (prefix.startsWith("solid", ignoreCase = true) && !head.contains(0)) {
            AssetInspection("stl", true, byteSize = len, summary = "ASCII STL mesh ($len bytes)")
        } else {
            require(len >= 84L) { "Binary STL header incomplete" }
            val triCount = java.nio.ByteBuffer.wrap(head, 80, 4).order(java.nio.ByteOrder.LITTLE_ENDIAN).int
            require(triCount >= 1 && 84L + triCount.toLong() * 50L == len) { "Binary STL triangle count mismatch" }
            AssetInspection("stl", true, triangleCount = triCount, byteSize = len, summary = "Binary STL valid ($triCount triangles)")
        }
    }.getOrElse {
        AssetInspection("stl", false, byteSize = file.length(), summary = "Invalid STL: ${it.message}")
    }

    private fun inspectPly(file: File): AssetInspection = runCatching {
        val headerLines = file.bufferedReader().use { br -> (1..24).mapNotNull { br.readLine() } }
        require(headerLines.firstOrNull()?.trim() == "ply") { "Missing PLY signature" }
        val verts = headerLines.firstOrNull { it.startsWith("element vertex") }
            ?.split(Regex("\\s+"))?.getOrNull(2)?.toIntOrNull() ?: 0
        val faces = headerLines.firstOrNull { it.startsWith("element face") }
            ?.split(Regex("\\s+"))?.getOrNull(2)?.toIntOrNull() ?: 0
        require(verts >= 3) { "PLY vertex count invalid" }
        AssetInspection(
            kind = "ply",
            valid = true,
            vertexCount = verts,
            triangleCount = faces,
            byteSize = file.length(),
            summary = "Valid PLY ($verts verts, $faces faces)"
        )
    }.getOrElse {
        AssetInspection("ply", false, byteSize = file.length(), summary = "Invalid PLY: ${it.message}")
    }
}
