package com.example.media

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Rect
import android.media.MediaCodec
import android.media.MediaCodecInfo
import android.media.MediaFormat
import android.media.MediaMuxer
import android.view.Surface
import java.io.File
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

class ViewportVideoRecorder {
    private var mediaCodec: MediaCodec? = null
    private var mediaMuxer: MediaMuxer? = null
    private var inputSurface: Surface? = null
    private var trackIndex: Int = -1
    private var muxerStarted: Boolean = false
    private var outputFile: File? = null
    private var targetWidth: Int = 720
    private var targetHeight: Int = 1280
    private var frameCount: Long = 0L
    private val fps: Int = 20

    @Synchronized
    fun start(output: File, viewportWidth: Int, viewportHeight: Int): Boolean {
        return try {
            stopInternal()
            val safeW = max(1, viewportWidth)
            val safeH = max(1, viewportHeight)
            val maxEdge = 960f
            val scale = min(1f, maxEdge / max(safeW, safeH))
            // Keep proportional dimensions in both Portrait and Landscape, rounded to multiples of 16
            targetWidth = max(128, ((safeW * scale) / 16f).roundToInt() * 16)
            targetHeight = max(128, ((safeH * scale) / 16f).roundToInt() * 16)

            val format = MediaFormat.createVideoFormat(
                MediaFormat.MIMETYPE_VIDEO_AVC,
                targetWidth,
                targetHeight
            ).apply {
                setInteger(
                    MediaFormat.KEY_COLOR_FORMAT,
                    MediaCodecInfo.CodecCapabilities.COLOR_FormatSurface
                )
                setInteger(MediaFormat.KEY_BIT_RATE, 3_500_000)
                setInteger(MediaFormat.KEY_FRAME_RATE, fps)
                setInteger(MediaFormat.KEY_I_FRAME_INTERVAL, 1)
            }

            val codec = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_VIDEO_AVC)
            codec.configure(format, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
            val surface = codec.createInputSurface()
            codec.start()

            val muxer = MediaMuxer(output.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)

            mediaCodec = codec
            mediaMuxer = muxer
            inputSurface = surface
            outputFile = output
            trackIndex = -1
            muxerStarted = false
            frameCount = 0L
            true
        } catch (_: Exception) {
            stopInternal()
            false
        }
    }

    @Synchronized
    fun pushFrame(frameBitmap: Bitmap) {
        val surface = inputSurface ?: return
        val codec = mediaCodec ?: return
        try {
            val canvas: Canvas = surface.lockCanvas(null)
            try {
                canvas.drawBitmap(
                    frameBitmap,
                    Rect(0, 0, frameBitmap.width, frameBitmap.height),
                    Rect(0, 0, targetWidth, targetHeight),
                    null
                )
            } finally {
                surface.unlockCanvasAndPost(canvas)
            }
            frameCount++
            drainEncoder(codec, endOfStream = false)
        } catch (_: Exception) {
        }
    }

    @Synchronized
    fun stop(): File? {
        val codec = mediaCodec
        val file = outputFile
        try {
            if (codec != null) {
                codec.signalEndOfInputStream()
                drainEncoder(codec, endOfStream = true)
            }
        } catch (_: Exception) {
        } finally {
            stopInternal()
        }
        return if (file != null && file.exists() && file.length() > 0L) file else null
    }

    private fun drainEncoder(codec: MediaCodec, endOfStream: Boolean) {
        val bufferInfo = MediaCodec.BufferInfo()
        val muxer = mediaMuxer ?: return
        var attempts = 0
        while (attempts < 40) {
            attempts++
            val status = codec.dequeueOutputBuffer(bufferInfo, if (endOfStream) 10_000L else 0L)
            when {
                status == MediaCodec.INFO_TRY_AGAIN_LATER -> {
                    if (!endOfStream) break
                }
                status == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                    if (!muxerStarted) {
                        trackIndex = muxer.addTrack(codec.outputFormat)
                        muxer.start()
                        muxerStarted = true
                    }
                }
                status >= 0 -> {
                    val encodedData = codec.getOutputBuffer(status)
                    if (encodedData != null &&
                        (bufferInfo.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG) == 0 &&
                        bufferInfo.size > 0 &&
                        muxerStarted
                    ) {
                        encodedData.position(bufferInfo.offset)
                        encodedData.limit(bufferInfo.offset + bufferInfo.size)
                        muxer.writeSampleData(trackIndex, encodedData, bufferInfo)
                    }
                    codec.releaseOutputBuffer(status, false)
                    if ((bufferInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) {
                        break
                    }
                }
            }
        }
    }

    private fun stopInternal() {
        try {
            mediaCodec?.stop()
        } catch (_: Exception) {
        }
        try {
            mediaCodec?.release()
        } catch (_: Exception) {
        }
        try {
            if (muxerStarted) mediaMuxer?.stop()
        } catch (_: Exception) {
        }
        try {
            mediaMuxer?.release()
        } catch (_: Exception) {
        }
        try {
            inputSurface?.release()
        } catch (_: Exception) {
        }
        mediaCodec = null
        mediaMuxer = null
        inputSurface = null
        trackIndex = -1
        muxerStarted = false
    }
}
