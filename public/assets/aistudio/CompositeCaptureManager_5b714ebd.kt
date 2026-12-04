package com.mt3d.camera.capture

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.os.Build
import android.provider.MediaStore
import com.mt3d.camera.model.DisplayMode
import com.mt3d.camera.model.PhysicsState
import com.mt3d.camera.model.SpecimenItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.OutputStream

class CompositeCaptureManager(private val context: Context) {

    suspend fun captureCompositePhoto(
        displayMode: DisplayMode,
        specimen: SpecimenItem,
        physics: PhysicsState,
        tintArgb: Int
    ): Result<String> = withContext(Dispatchers.IO) {
        try {
            val width = 1080
            val height = 1920
            val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bitmap)

            canvas.drawColor(Color.parseColor("#0B101B"))

            val cx = width * 0.5f + (physics.posX * 260f)
            val cy = height * 0.46f + (physics.posY * 260f)
            val radius = (150f * physics.scaleFactor).coerceIn(80f, 280f)

            val subjectPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = tintArgb
                style = Paint.Style.FILL
            }
            canvas.drawCircle(cx, cy, radius, subjectPaint)

            val badgePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#182236")
            }
            canvas.drawRect(48f, 64f, width - 48f, 168f, badgePaint)

            val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                textSize = 36f
            }
            canvas.drawText(
                "MT 3D+Camera | ${displayMode.label} | ${specimen.name}",
                76f,
                128f,
                textPaint
            )

            val savedUri = saveBitmapToGallery(bitmap, "MT3DCamera_${System.currentTimeMillis()}.png")
                ?: return@withContext Result.failure(IllegalStateException("فشل حفظ الصورة في المعرض"))

            Result.success(savedUri)
        } catch (ex: Exception) {
            Result.failure(ex)
        }
    }

    private fun saveBitmapToGallery(bitmap: Bitmap, displayName: String): String? {
        val values = ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, displayName)
            put(MediaStore.Images.Media.MIME_TYPE, "image/png")
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                put(MediaStore.Images.Media.RELATIVE_PATH, "Pictures/MT3DCamera")
                put(MediaStore.Images.Media.IS_PENDING, 1)
            }
        }

        val resolver = context.contentResolver
        val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values) ?: return null
        val out: OutputStream? = resolver.openOutputStream(uri) ?: run {
            resolver.delete(uri, null, null)
            return null
        }
        out.use { stream -> bitmap.compress(Bitmap.CompressFormat.PNG, 95, stream) }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            values.clear()
            values.put(MediaStore.Images.Media.IS_PENDING, 0)
            resolver.update(uri, values, null, null)
        }
        return uri.toString()
    }
}

