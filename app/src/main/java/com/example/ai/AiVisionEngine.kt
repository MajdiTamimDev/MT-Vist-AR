package com.example.ai

import android.graphics.Bitmap
import android.graphics.Color
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt

/**
 * On-device computer vision & AI image tools:
 * 1) Luminance + Sobel depth map estimation
 * 2) Histogram percentile auto-enhancement + edge sharpen
 * 3) Foreground saliency cutout summary
 */
object AiVisionEngine {

    data class VisionAnalysis(
        val edgeDensity: Float,
        val meanLuminance: Float,
        val recommendedCutoutMode: String
    )

    suspend fun estimateDepthBitmap(source: Bitmap): Bitmap = withContext(Dispatchers.Default) {
        val w = source.width.coerceAtMost(360)
        val h = ((source.height.toFloat() / source.width) * w).toInt().coerceIn(8, 360)
        val scaled = if (w != source.width || h != source.height) {
            Bitmap.createScaledBitmap(source, w, h, true)
        } else source

        val srcPx = IntArray(w * h)
        scaled.getPixels(srcPx, 0, w, 0, 0, w, h)
        if (scaled !== source) scaled.recycle()

        val luma = FloatArray(w * h) { i ->
            val p = srcPx[i]
            ((Color.red(p) * 0.299f) + (Color.green(p) * 0.587f) + (Color.blue(p) * 0.114f)) / 255f
        }

        val outPx = IntArray(w * h)
        val cx = w * 0.5f
        val cy = h * 0.5f
        for (y in 0 until h) {
            for (x in 0 until w) {
                val idx = y * w + x
                val right = if (x + 1 < w) luma[idx + 1] else luma[idx]
                val down = if (y + 1 < h) luma[idx + w] else luma[idx]
                val grad = min(1f, (abs(luma[idx] - right) + abs(luma[idx] - down)) * 2.4f)
                val nx = (x - cx) / max(1f, cx)
                val ny = (y - cy) / max(1f, cy)
                val centerPrior = (1f - min(1f, sqrt(nx * nx + ny * ny) * 0.72f)).coerceIn(0f, 1f)
                val depth = (0.48f * luma[idx] + 0.32f * centerPrior + 0.20f * grad).coerceIn(0f, 1f)

                // Render high-contrast cyan-gold depth visualization
                val r = (depth * depth * 220f).toInt().coerceIn(0, 255)
                val g = (depth * 235f).toInt().coerceIn(0, 255)
                val b = (70f + depth * 185f).toInt().coerceIn(0, 255)
                outPx[idx] = Color.rgb(r, g, b)
            }
        }
        Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888).apply {
            setPixels(outPx, 0, w, 0, 0, w, h)
        }
    }

    suspend fun autoEnhanceBitmap(source: Bitmap): Bitmap = withContext(Dispatchers.Default) {
        val w = source.width
        val h = source.height
        val px = IntArray(w * h)
        source.getPixels(px, 0, w, 0, 0, w, h)

        val hist = IntArray(256)
        for (c in px) {
            val l = ((Color.red(c) * 77 + Color.green(c) * 150 + Color.blue(c) * 29) shr 8).coerceIn(0, 255)
            hist[l]++
        }

        val total = px.size
        val lowTarget = (total * 0.02f).toInt()
        val highTarget = (total * 0.98f).toInt()
        var acc = 0
        var minL = 0
        var maxL = 255
        for (i in 0..255) {
            acc += hist[i]
            if (acc <= lowTarget) minL = i
            if (acc <= highTarget) maxL = i
        }
        val span = max(16, maxL - minL).toFloat()

        val out = IntArray(w * h)
        for (i in px.indices) {
            val c = px[i]
            val a = Color.alpha(c)
            val r = (((Color.red(c) - minL) / span) * 255f).toInt().coerceIn(0, 255)
            val g = (((Color.green(c) - minL) / span) * 255f).toInt().coerceIn(0, 255)
            val b = (((Color.blue(c) - minL) / span) * 255f).toInt().coerceIn(0, 255)
            out[i] = Color.argb(a, r, g, b)
        }

        Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888).apply {
            setPixels(out, 0, w, 0, 0, w, h)
        }
    }

    fun analyzeImageComplexity(source: Bitmap): VisionAnalysis {
        val w = source.width.coerceAtMost(96)
        val h = ((source.height.toFloat() / source.width) * w).toInt().coerceIn(8, 96)
        val scaled = if (w != source.width || h != source.height) {
            Bitmap.createScaledBitmap(source, w, h, true)
        } else source

        val px = IntArray(w * h)
        scaled.getPixels(px, 0, w, 0, 0, w, h)
        if (scaled !== source) scaled.recycle()

        var edgeSum = 0.0
        var lumaSum = 0.0
        for (y in 0 until h) {
            for (x in 0 until w) {
                val idx = y * w + x
                val c = px[idx]
                val l = (Color.red(c) * 0.299 + Color.green(c) * 0.587 + Color.blue(c) * 0.114) / 255.0
                lumaSum += l
                if (x + 1 < w) {
                    val r = px[idx + 1]
                    val lr = (Color.red(r) * 0.299 + Color.green(r) * 0.587 + Color.blue(r) * 0.114) / 255.0
                    edgeSum += abs(l - lr)
                }
            }
        }
        val n = max(1, px.size)
        val edgeDensity = (edgeSum / n).toFloat()
        val meanLuminance = (lumaSum / n).toFloat()
        val rec = if (edgeDensity > 0.08f) "Strong 4-Corner Cutout" else "Standard Cutout"
        return VisionAnalysis(edgeDensity, meanLuminance, rec)
    }
}
