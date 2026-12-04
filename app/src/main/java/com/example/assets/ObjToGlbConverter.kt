package com.example.assets

import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.charset.StandardCharsets
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt

/**
 * Converts Wavefront OBJ (v, vt, vn, f with quads/polygons & negative indices)
 * into a standards-compliant GLB 2.0 with POSITION, NORMAL, TEXCOORD_0, INDICES, and default PBR material.
 */
object ObjToGlbConverter {
    data class Result(
        val file: File,
        val vertexCount: Int,
        val triangleCount: Int,
        val hasUvs: Boolean,
        val hasNormals: Boolean
    )

    private data class VertexKey(val v: Int, val vt: Int, val vn: Int)

    fun convert(source: File, destination: File): Result {
        require(source.isFile && source.length() in 1..(100L * 1024 * 1024)) {
            "OBJ file does not exist or exceeds 100 MB limit"
        }

        val rawPositions = ArrayList<Float>()
        val rawUvs = ArrayList<Float>()
        val rawNormals = ArrayList<Float>()

        val uniqueMap = LinkedHashMap<VertexKey, Int>()
        val finalPos = ArrayList<Float>()
        val finalUv = ArrayList<Float>()
        val finalNorm = ArrayList<Float>()
        val indices = ArrayList<Int>()

        var explicitUvsUsed = false
        var explicitNormalsUsed = false

        fun resolveIndex(rawIdx: Int, totalCount: Int, lineNo: Int, kind: String): Int {
            val resolved = if (rawIdx > 0) rawIdx - 1 else totalCount + rawIdx
            require(resolved in 0 until totalCount) {
                "$kind index out of bounds at line ${lineNo + 1}"
            }
            return resolved
        }

        source.bufferedReader().useLines { lines ->
            lines.forEachIndexed { lineNo, raw ->
                val line = raw.substringBefore('#').trim()
                when {
                    line.startsWith("v ") -> {
                        val parts = line.split(Regex("\\s+")).drop(1)
                        require(parts.size >= 3) { "Incomplete vertex coordinates at line ${lineNo + 1}" }
                        val xyz = parts.take(3).map {
                            it.toFloatOrNull() ?: throw IllegalArgumentException("Non-numeric vertex at line ${lineNo + 1}")
                        }
                        require(xyz.all { it.isFinite() }) { "Invalid vertex value at line ${lineNo + 1}" }
                        rawPositions.addAll(xyz)
                        require(rawPositions.size / 3 <= 1_000_000) { "Vertex limit exceeded" }
                    }
                    line.startsWith("vt ") -> {
                        val parts = line.split(Regex("\\s+")).drop(1)
                        if (parts.size >= 2) {
                            val u = parts[0].toFloatOrNull() ?: 0f
                            val v = 1f - (parts[1].toFloatOrNull() ?: 0f)
                            rawUvs.add(if (u.isFinite()) u else 0f)
                            rawUvs.add(if (v.isFinite()) v else 0f)
                        }
                    }
                    line.startsWith("vn ") -> {
                        val parts = line.split(Regex("\\s+")).drop(1)
                        if (parts.size >= 3) {
                            val nx = parts[0].toFloatOrNull() ?: 0f
                            val ny = parts[1].toFloatOrNull() ?: 1f
                            val nz = parts[2].toFloatOrNull() ?: 0f
                            rawNormals.add(if (nx.isFinite()) nx else 0f)
                            rawNormals.add(if (ny.isFinite()) ny else 1f)
                            rawNormals.add(if (nz.isFinite()) nz else 0f)
                        }
                    }
                    line.startsWith("f ") -> {
                        val vCount = rawPositions.size / 3
                        val vtCount = rawUvs.size / 2
                        val vnCount = rawNormals.size / 3
                        val refs = line.split(Regex("\\s+")).drop(1).map { token ->
                            val segs = token.split('/')
                            val vRaw = segs.getOrNull(0)?.toIntOrNull()
                                ?: throw IllegalArgumentException("Invalid face index at line ${lineNo + 1}")
                            val vIdx = resolveIndex(vRaw, vCount, lineNo, "Vertex")

                            val vtRaw = segs.getOrNull(1)?.toIntOrNull()
                            val vtIdx = if (vtRaw != null && vtCount > 0) {
                                explicitUvsUsed = true
                                resolveIndex(vtRaw, vtCount, lineNo, "UV")
                            } else -1

                            val vnRaw = segs.getOrNull(2)?.toIntOrNull()
                            val vnIdx = if (vnRaw != null && vnCount > 0) {
                                explicitNormalsUsed = true
                                resolveIndex(vnRaw, vnCount, lineNo, "Normal")
                            } else -1

                            val key = VertexKey(vIdx, vtIdx, vnIdx)
                            uniqueMap.getOrPut(key) {
                                val outIdx = finalPos.size / 3
                                finalPos.add(rawPositions[vIdx * 3])
                                finalPos.add(rawPositions[vIdx * 3 + 1])
                                finalPos.add(rawPositions[vIdx * 3 + 2])

                                if (vtIdx >= 0) {
                                    finalUv.add(rawUvs[vtIdx * 2])
                                    finalUv.add(rawUvs[vtIdx * 2 + 1])
                                } else {
                                    finalUv.add(rawPositions[vIdx * 3] * 0.5f + 0.5f)
                                    finalUv.add(rawPositions[vIdx * 3 + 1] * 0.5f + 0.5f)
                                }

                                if (vnIdx >= 0) {
                                    finalNorm.add(rawNormals[vnIdx * 3])
                                    finalNorm.add(rawNormals[vnIdx * 3 + 1])
                                    finalNorm.add(rawNormals[vnIdx * 3 + 2])
                                } else {
                                    finalNorm.add(0f)
                                    finalNorm.add(0f)
                                    finalNorm.add(0f)
                                }
                                outIdx
                            }
                        }
                        require(refs.size >= 3) { "Face has fewer than 3 vertices at line ${lineNo + 1}" }
                        for (i in 1 until refs.lastIndex) {
                            indices += refs[0]
                            indices += refs[i]
                            indices += refs[i + 1]
                        }
                        require(indices.size / 3 <= 2_000_000) { "Triangle limit exceeded" }
                    }
                }
            }
        }

        val vertexCount = finalPos.size / 3
        require(vertexCount >= 3 && indices.isNotEmpty()) { "OBJ contains no triangulatable geometry" }

        // Compute smooth vertex normals when explicit vn was not present
        if (!explicitNormalsUsed) {
            for (t in indices.indices step 3) {
                val i0 = indices[t]
                val i1 = indices[t + 1]
                val i2 = indices[t + 2]
                val ax = finalPos[i1 * 3] - finalPos[i0 * 3]
                val ay = finalPos[i1 * 3 + 1] - finalPos[i0 * 3 + 1]
                val az = finalPos[i1 * 3 + 2] - finalPos[i0 * 3 + 2]
                val bx = finalPos[i2 * 3] - finalPos[i0 * 3]
                val by = finalPos[i2 * 3 + 1] - finalPos[i0 * 3 + 1]
                val bz = finalPos[i2 * 3 + 2] - finalPos[i0 * 3 + 2]
                val nx = ay * bz - az * by
                val ny = az * bx - ax * bz
                val nz = ax * by - ay * bx
                for (vi in intArrayOf(i0, i1, i2)) {
                    finalNorm[vi * 3] = finalNorm[vi * 3] + nx
                    finalNorm[vi * 3 + 1] = finalNorm[vi * 3 + 1] + ny
                    finalNorm[vi * 3 + 2] = finalNorm[vi * 3 + 2] + nz
                }
            }
            for (i in 0 until vertexCount) {
                val nx = finalNorm[i * 3]
                val ny = finalNorm[i * 3 + 1]
                val nz = finalNorm[i * 3 + 2]
                val len = sqrt(nx * nx + ny * ny + nz * nz)
                if (len > 1e-6f) {
                    finalNorm[i * 3] = nx / len
                    finalNorm[i * 3 + 1] = ny / len
                    finalNorm[i * 3 + 2] = nz / len
                } else {
                    finalNorm[i * 3 + 2] = 1f
                }
            }
        }

        val minV = FloatArray(3) { Float.POSITIVE_INFINITY }
        val maxV = FloatArray(3) { Float.NEGATIVE_INFINITY }
        for (i in 0 until vertexCount) {
            for (axis in 0..2) {
                val v = finalPos[i * 3 + axis]
                minV[axis] = min(minV[axis], v)
                maxV[axis] = max(maxV[axis], v)
            }
        }

        val posBytes = finalPos.size * 4
        val normBytes = finalNorm.size * 4
        val uvBytes = finalUv.size * 4
        val idxBytes = indices.size * 4

        val normOffset = posBytes
        val uvOffset = normOffset + normBytes
        val idxOffset = uvOffset + uvBytes
        val rawBinLen = idxOffset + idxBytes

        val binary = ByteBuffer.allocate(rawBinLen).order(ByteOrder.LITTLE_ENDIAN)
        finalPos.forEach(binary::putFloat)
        finalNorm.forEach(binary::putFloat)
        finalUv.forEach(binary::putFloat)
        indices.forEach(binary::putInt)
        val rawBin = binary.array()
        val binPadded = rawBin.copyOf((rawBin.size + 3) and -4)

        val json = """
            {
              "asset":{"version":"2.0","generator":"MT-Vist AR OBJ+UV+Normal GLB Converter"},
              "scene":0,
              "scenes":[{"nodes":[0]}],
              "nodes":[{"mesh":0}],
              "materials":[{"pbrMetallicRoughness":{"baseColorFactor":[0.92,0.96,1.0,1.0],"metallicFactor":0.1,"roughnessFactor":0.55}}],
              "meshes":[{"primitives":[{"attributes":{"POSITION":0,"NORMAL":1,"TEXCOORD_0":2},"indices":3,"material":0,"mode":4}]}],
              "buffers":[{"byteLength":${rawBin.size}}],
              "bufferViews":[
                {"buffer":0,"byteOffset":0,"byteLength":$posBytes,"target":34962},
                {"buffer":0,"byteOffset":$normOffset,"byteLength":$normBytes,"target":34962},
                {"buffer":0,"byteOffset":$uvOffset,"byteLength":$uvBytes,"target":34962},
                {"buffer":0,"byteOffset":$idxOffset,"byteLength":$idxBytes,"target":34963}
              ],
              "accessors":[
                {"bufferView":0,"componentType":5126,"count":$vertexCount,"type":"VEC3","min":[${minV.joinToString(",")}],"max":[${maxV.joinToString(",")}]},
                {"bufferView":1,"componentType":5126,"count":$vertexCount,"type":"VEC3"},
                {"bufferView":2,"componentType":5126,"count":$vertexCount,"type":"VEC2"},
                {"bufferView":3,"componentType":5125,"count":${indices.size},"type":"SCALAR"}
              ]
            }
        """.trimIndent().replace("\n", "").replace(Regex("\\s+"), " ").toByteArray(StandardCharsets.UTF_8)

        val jsonPadded = ByteArray((json.size + 3) and -4) { i -> if (i < json.size) json[i] else 0x20.toByte() }
        val totalLength = 12 + 8 + jsonPadded.size + 8 + binPadded.size

        val out = ByteBuffer.allocate(totalLength).order(ByteOrder.LITTLE_ENDIAN)
        out.put("glTF".toByteArray(StandardCharsets.US_ASCII))
        out.putInt(2)
        out.putInt(totalLength)
        out.putInt(jsonPadded.size)
        out.putInt(0x4E4F534A)
        out.put(jsonPadded)
        out.putInt(binPadded.size)
        out.putInt(0x004E4942)
        out.put(binPadded)

        destination.parentFile?.mkdirs()
        val temp = File(destination.parentFile, destination.name + ".tmp")
        temp.writeBytes(out.array())
        if (destination.exists()) destination.delete()
        check(temp.renameTo(destination)) { "Failed to finalize GLB output file" }

        return Result(
            file = destination,
            vertexCount = vertexCount,
            triangleCount = indices.size / 3,
            hasUvs = explicitUvsUsed,
            hasNormals = explicitNormalsUsed
        )
    }
}
