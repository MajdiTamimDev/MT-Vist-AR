package com.example.media

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.util.Base64
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt

/**
 * Magic Background Eraser + Saliency Segmentation Engine for 2D->3D Volumetric Cutouts.
 * Combines 4-corner clustering, border-connected flood fill, Sobel edge protection,
 * and 3x3 morphological alpha feathering for clean edges on Samsung Galaxy devices.
 */
object ImageCutoutEngine {
    private const val MAX_DIMENSION = 768
    private const val MAX_DATA_URI_BYTES = 4 * 1024 * 1024

    data class CutoutResult(
        val dataUri: String,
        val width: Int,
        val height: Int
    )

    suspend fun segmentAndPreparePhotoBytes(
        rawBytes: ByteArray,
        strongCutout: Boolean,
        onProgress: (Float) -> Unit
    ): CutoutResult = withContext(Dispatchers.Default) {
        onProgress(0.12f)
        val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size, boundsOpts)
        require(boundsOpts.outWidth > 0 && boundsOpts.outHeight > 0) { "Invalid image format" }

        var sampleSize = 1
        while ((boundsOpts.outWidth / sampleSize) > MAX_DIMENSION ||
            (boundsOpts.outHeight / sampleSize) > MAX_DIMENSION
        ) {
            sampleSize *= 2
        }

        val decodeOpts = BitmapFactory.Options().apply {
            inSampleSize = sampleSize
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        val decoded = BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size, decodeOpts)
            ?: throw IllegalStateException("Failed to decode image")

        val scale = min(1f, MAX_DIMENSION.toFloat() / max(decoded.width, decoded.height))
        val targetW = max(16, (decoded.width * scale).toInt())
        val targetH = max(16, (decoded.height * scale).toInt())
        val working = if (targetW != decoded.width || targetH != decoded.height) {
            Bitmap.createScaledBitmap(decoded, targetW, targetH, true).also {
                if (decoded != it) decoded.recycle()
            }
        } else {
            decoded
        }

        onProgress(0.32f)
        val w = working.width
        val h = working.height
        val total = w * h
        val pixels = IntArray(total)
        working.getPixels(pixels, 0, w, 0, 0, w, h)
        working.recycle()

        val clusters = computeFourCornerClusters(pixels, w, h)
        val baseThreshold = if (strongCutout) 74.0 else 52.0
        val featherBand = if (strongCutout) 28.0 else 18.0

        val alphaRaw = IntArray(total)
        val isBgCandidate = BooleanArray(total)
        val cx = w * 0.5
        val cy = h * 0.5
        val rx = max(1.0, w * 0.45)
        val ry = max(1.0, h * 0.45)

        for (y in 0 until h) {
            if (y % 64 == 0) {
                onProgress(0.32f + 0.30f * (y.toFloat() / h))
            }
            for (x in 0 until w) {
                val idx = y * w + x
                val px = pixels[idx]
                val a = Color.alpha(px)
                if (a < 16) {
                    alphaRaw[idx] = 0
                    isBgCandidate[idx] = true
                    continue
                }

                val r = Color.red(px)
                val g = Color.green(px)
                val b = Color.blue(px)

                var minDist = Double.MAX_VALUE
                for (c in clusters) {
                    val dr = (r - c[0]).toDouble()
                    val dg = (g - c[1]).toDouble()
                    val db = (b - c[2]).toDouble()
                    val dist = sqrt(dr * dr + dg * dg + db * db)
                    if (dist < minDist) minDist = dist
                }

                val rightPx = if (x + 1 < w) pixels[idx + 1] else px
                val downPx = if (y + 1 < h) pixels[idx + w] else px
                val edgeEnergy = abs(r - Color.red(rightPx)) +
                    abs(g - Color.green(rightPx)) +
                    abs(b - Color.blue(rightPx)) +
                    abs(r - Color.red(downPx)) +
                    abs(g - Color.green(downPx)) +
                    abs(b - Color.blue(downPx))

                val nx = (x - cx) / rx
                val ny = (y - cy) / ry
                val radial = sqrt(nx * nx + ny * ny)
                val centerBias = if (radial < 0.68) 20.0 else if (radial > 1.05) -18.0 else 0.0
                val saliencyBoost = if (strongCutout) {
                    centerBias + min(24.0, edgeEnergy * 0.15)
                } else {
                    centerBias * 0.5 + min(14.0, edgeEnergy * 0.11)
                }

                val effectiveDist = minDist + saliencyBoost
                val computedAlpha = when {
                    effectiveDist <= baseThreshold -> 0
                    effectiveDist >= baseThreshold + featherBand -> a
                    else -> {
                        val t = (effectiveDist - baseThreshold) / featherBand
                        (a * t).toInt().coerceIn(0, 255)
                    }
                }
                alphaRaw[idx] = computedAlpha
                isBgCandidate[idx] = effectiveDist <= baseThreshold + featherBand * 0.35 && edgeEnergy < 85
            }
        }

        // Magic Eraser Step 2: Border-connected BFS flood-fill ensures isolated central spots stay intact
        onProgress(0.68f)
        val visitedBg = BooleanArray(total)
        val queue = IntArray(total)
        var head = 0
        var tail = 0
        fun enqueue(idx: Int) {
            if (!visitedBg[idx] && isBgCandidate[idx]) {
                visitedBg[idx] = true
                queue[tail++] = idx
            }
        }
        for (x in 0 until w) {
            enqueue(x)
            enqueue((h - 1) * w + x)
        }
        for (y in 0 until h) {
            enqueue(y * w)
            enqueue(y * w + (w - 1))
        }
        while (head < tail) {
            val cur = queue[head++]
            val cyPx = cur / w
            val cxPx = cur % w
            if (cxPx > 0) enqueue(cur - 1)
            if (cxPx + 1 < w) enqueue(cur + 1)
            if (cyPx > 0) enqueue(cur - w)
            if (cyPx + 1 < h) enqueue(cur + w)
        }

        // Preserve non-border interior highlights unless alphaRaw is strictly 0
        for (i in 0 until total) {
            if (visitedBg[i]) {
                alphaRaw[i] = 0
            } else if (alphaRaw[i] < 180) {
                alphaRaw[i] = max(alphaRaw[i], Color.alpha(pixels[i]))
            }
        }

        // Magic Eraser Step 3: 3x3 morphological feathering to smooth silhouette boundary
        onProgress(0.80f)
        val outPixels = IntArray(total)
        for (y in 0 until h) {
            for (x in 0 until w) {
                val idx = y * w + x
                val px = pixels[idx]
                val r = Color.red(px)
                val g = Color.green(px)
                val b = Color.blue(px)
                val selfA = alphaRaw[idx]
                val finalA = if (x in 1 until (w - 1) && y in 1 until (h - 1) && selfA in 1..245) {
                    var sumA = selfA * 2
                    sumA += alphaRaw[idx - 1] + alphaRaw[idx + 1] + alphaRaw[idx - w] + alphaRaw[idx + w]
                    (sumA / 6).coerceIn(0, 255)
                } else {
                    selfA
                }
                outPixels[idx] = Color.argb(finalA, r, g, b)
            }
        }

        val cutoutBmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        cutoutBmp.setPixels(outPixels, 0, w, 0, 0, w, h)

        onProgress(0.90f)
        var finalBmp = cutoutBmp
        var pngBytes = compressPng(finalBmp)
        while (pngBytes.size > MAX_DATA_URI_BYTES && finalBmp.width > 128) {
            val smaller = Bitmap.createScaledBitmap(
                finalBmp,
                (finalBmp.width * 0.75f).toInt(),
                (finalBmp.height * 0.75f).toInt(),
                true
            )
            if (smaller != finalBmp) finalBmp.recycle()
            finalBmp = smaller
            pngBytes = compressPng(finalBmp)
        }

        val outW = finalBmp.width
        val outH = finalBmp.height
        finalBmp.recycle()

        val b64 = Base64.encodeToString(pngBytes, Base64.NO_WRAP)
        onProgress(1.0f)
        CutoutResult(
            dataUri = "data:image/png;base64,$b64",
            width = outW,
            height = outH
        )
    }

    private fun computeFourCornerClusters(pixels: IntArray, w: Int, h: Int): List<IntArray> {
        val patchW = max(4, w / 10)
        val patchH = max(4, h / 10)
        val corners = listOf(
            Pair(0 until patchW, 0 until patchH),
            Pair((w - patchW) until w, 0 until patchH),
            Pair(0 until patchW, (h - patchH) until h),
            Pair((w - patchW) until w, (h - patchH) until h)
        )
        return corners.map { (xs, ys) ->
            var sumR = 0L
            var sumG = 0L
            var sumB = 0L
            var count = 0L
            for (y in ys) {
                for (x in xs) {
                    val p = pixels[y * w + x]
                    sumR += Color.red(p)
                    sumG += Color.green(p)
                    sumB += Color.blue(p)
                    count++
                }
            }
            val safeCount = max(1L, count)
            intArrayOf((sumR / safeCount).toInt(), (sumG / safeCount).toInt(), (sumB / safeCount).toInt())
        }
    }

    private fun compressPng(bitmap: Bitmap): ByteArray {
        val out = ByteArrayOutputStream()
        bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
        return out.toByteArray()
    }
}
