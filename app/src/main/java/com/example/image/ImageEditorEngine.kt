package com.example.image

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.Shader
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.max

data class ImageAdjustments(
    val brightness: Float = 0f,     // -100..100
    val contrast: Float = 1.0f,     // 0.5..1.8
    val saturation: Float = 1.0f,   // 0.0..2.0
    val vignette: Float = 0.0f,     // 0.0..0.75
    val sharpen: Float = 0.0f,      // 0.0..1.0
    val rotationDeg: Int = 0,       // 0, 90, 180, 270
    val flipHorizontal: Boolean = false
)

class ImageEditSession(initialBitmap: Bitmap) {
    val original: Bitmap = initialBitmap
    private val undoStack = ArrayDeque<ImageAdjustments>()
    private val redoStack = ArrayDeque<ImageAdjustments>()
    var currentAdjustments: ImageAdjustments = ImageAdjustments()
        private set

    fun applyChange(next: ImageAdjustments) {
        if (next == currentAdjustments) return
        undoStack.addLast(currentAdjustments)
        if (undoStack.size > 25) undoStack.removeFirst()
        redoStack.clear()
        currentAdjustments = next
    }

    fun canUndo(): Boolean = undoStack.isNotEmpty()
    fun canRedo(): Boolean = redoStack.isNotEmpty()

    fun undo(): ImageAdjustments {
        if (undoStack.isNotEmpty()) {
            redoStack.addLast(currentAdjustments)
            currentAdjustments = undoStack.removeLast()
        }
        return currentAdjustments
    }

    fun redo(): ImageAdjustments {
        if (redoStack.isNotEmpty()) {
            undoStack.addLast(currentAdjustments)
            currentAdjustments = redoStack.removeLast()
        }
        return currentAdjustments
    }

    fun reset(): ImageAdjustments {
        applyChange(ImageAdjustments())
        return currentAdjustments
    }
}

object ImageEditorEngine {
    suspend fun renderEditedBitmap(
        source: Bitmap,
        adj: ImageAdjustments,
        maxDimension: Int = 1280
    ): Bitmap = withContext(Dispatchers.Default) {
        val matrix = Matrix()
        if (adj.flipHorizontal) {
            matrix.postScale(-1f, 1f, source.width / 2f, source.height / 2f)
        }
        if (adj.rotationDeg % 360 != 0) {
            matrix.postRotate((adj.rotationDeg % 360).toFloat())
        }
        val transformed = if (adj.flipHorizontal || adj.rotationDeg % 360 != 0) {
            Bitmap.createBitmap(source, 0, 0, source.width, source.height, matrix, true)
        } else {
            source
        }

        val scale = if (max(transformed.width, transformed.height) > maxDimension) {
            maxDimension.toFloat() / max(transformed.width, transformed.height)
        } else 1f
        val targetW = max(2, (transformed.width * scale).toInt())
        val targetH = max(2, (transformed.height * scale).toInt())

        val result = Bitmap.createBitmap(targetW, targetH, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(result)

        val satMatrix = ColorMatrix().apply { setSaturation(adj.saturation) }
        val c = adj.contrast
        val t = (1f - c) * 128f + adj.brightness
        val toneMatrix = ColorMatrix(
            floatArrayOf(
                c, 0f, 0f, 0f, t,
                0f, c, 0f, 0f, t,
                0f, 0f, c, 0f, t,
                0f, 0f, 0f, 1f, 0f
            )
        )
        toneMatrix.preConcat(satMatrix)

        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
            colorFilter = ColorMatrixColorFilter(toneMatrix)
        }
        canvas.drawBitmap(
            transformed,
            android.graphics.Rect(0, 0, transformed.width, transformed.height),
            android.graphics.Rect(0, 0, targetW, targetH),
            paint
        )
        if (transformed !== source) transformed.recycle()

        if (adj.vignette > 0.01f) {
            val radius = max(targetW, targetH) * 0.72f
            val vigPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = RadialGradient(
                    targetW * 0.5f,
                    targetH * 0.5f,
                    radius,
                    intArrayOf(
                        Color.TRANSPARENT,
                        Color.argb((adj.vignette * 210f).toInt().coerceIn(0, 230), 4, 8, 18)
                    ),
                    floatArrayOf(0.45f, 1f),
                    Shader.TileMode.CLAMP
                )
            }
            canvas.drawRect(0f, 0f, targetW.toFloat(), targetH.toFloat(), vigPaint)
        }

        if (adj.sharpen > 0.05f) {
            applyUnsharpKernel(result, adj.sharpen)
        }
        result
    }

    private fun applyUnsharpKernel(bitmap: Bitmap, amount: Float) {
        val w = bitmap.width
        val h = bitmap.height
        if (w < 3 || h < 3) return
        val src = IntArray(w * h)
        bitmap.getPixels(src, 0, w, 0, 0, w, h)
        val out = src.copyOf()
        val k = amount.coerceIn(0f, 1f) * 0.65f
        for (y in 1 until h - 1) {
            for (x in 1 until w - 1) {
                val idx = y * w + x
                val c = src[idx]
                val up = src[idx - w]
                val dn = src[idx + w]
                val lf = src[idx - 1]
                val rt = src[idx + 1]
                val rAvg = (Color.red(up) + Color.red(dn) + Color.red(lf) + Color.red(rt)) * 0.25f
                val gAvg = (Color.green(up) + Color.green(dn) + Color.green(lf) + Color.green(rt)) * 0.25f
                val bAvg = (Color.blue(up) + Color.blue(dn) + Color.blue(lf) + Color.blue(rt)) * 0.25f
                val nr = (Color.red(c) + (Color.red(c) - rAvg) * k).toInt().coerceIn(0, 255)
                val ng = (Color.green(c) + (Color.green(c) - gAvg) * k).toInt().coerceIn(0, 255)
                val nb = (Color.blue(c) + (Color.blue(c) - bAvg) * k).toInt().coerceIn(0, 255)
                out[idx] = Color.argb(Color.alpha(c), nr, ng, nb)
            }
        }
        bitmap.setPixels(out, 0, w, 0, 0, w, h)
    }
}
