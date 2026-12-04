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
        onProgress(0.15f)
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

        onProgress(0.42f)
        val w = working.width
        val h = working.height
        val pixels = IntArray(w * h)
        working.getPixels(pixels, 0, w, 0, 0, w, h)

        // Build 4 corner/edge clusters
        val clusters = computeFourCornerClusters(pixels, w, h)
        val baseThreshold = if (strongCutout) 68.0 else 48.0
        val featherBand = if (strongCutout) 26.0 else 18.0

        val outPixels = IntArray(w * h)
        val cx = w * 0.5
        val cy = h * 0.5
        val rx = max(1.0, w * 0.44)
        val ry = max(1.0, h * 0.44)

        for (y in 0 until h) {
            if (y % 64 == 0) {
                onProgress(0.42f + 0.38f * (y.toFloat() / h))
            }
            for (x in 0 until w) {
                val idx = y * w + x
                val px = pixels[idx]
                val a = Color.alpha(px)
                if (a < 16) {
                    outPixels[idx] = Color.TRANSPARENT
                    continue
                }

                val r = Color.red(px)
                val g = Color.green(px)
                val b = Color.blue(px)

                // Minimum color distance to the 4 edge clusters
                var minDist = Double.MAX_VALUE
                for (c in clusters) {
                    val dr = (r - c[0]).toDouble()
                    val dg = (g - c[1]).toDouble()
                    val db = (b - c[2]).toDouble()
                    val dist = sqrt(dr * dr + dg * dg + db * db)
                    if (dist < minDist) minDist = dist
                }

                // Local edge contrast saliency (neighbor difference)
                val rightPx = if (x + 1 < w) pixels[idx + 1] else px
                val downPx = if (y + 1 < h) pixels[idx + w] else px
                val edgeEnergy = abs(r - Color.red(rightPx)) +
                    abs(g - Color.green(rightPx)) +
                    abs(b - Color.blue(rightPx)) +
                    abs(r - Color.red(downPx)) +
                    abs(g - Color.green(downPx)) +
                    abs(b - Color.blue(downPx))

                // Central saliency boost so central foreground subject stays intact in complex BGs
                val nx = (x - cx) / rx
                val ny = (y - cy) / ry
                val radial = sqrt(nx * nx + ny * ny)
                val centerBias = if (radial < 0.72) 18.0 else if (radial > 1.08) -18.0 else 0.0
                val saliencyBoost = if (strongCutout) {
                    centerBias + min(22.0, edgeEnergy * 0.14)
                } else {
                    centerBias * 0.5 + min(14.0, edgeEnergy * 0.1)
                }

                val effectiveDist = minDist + saliencyBoost
                val newAlpha = when {
                    effectiveDist <= baseThreshold -> 0
                    effectiveDist >= baseThreshold + featherBand -> a
                    else -> {
                        val t = (effectiveDist - baseThreshold) / featherBand
                        (a * t).toInt().coerceIn(0, 255)
                    }
                }
                outPixels[idx] = Color.argb(newAlpha, r, g, b)
            }
        }

        val cutoutBmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        cutoutBmp.setPixels(outPixels, 0, w, 0, 0, w, h)
        working.recycle()

        onProgress(0.88f)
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
