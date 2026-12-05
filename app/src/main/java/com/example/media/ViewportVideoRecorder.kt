package com.example.media

import android.annotation.SuppressLint
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Rect
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaCodec
import android.media.MediaCodecInfo
import android.media.MediaFormat
import android.media.MediaMuxer
import android.media.MediaRecorder
import android.view.Surface
import java.io.File
import java.nio.ByteBuffer
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

class ViewportVideoRecorder {
    private var videoCodec: MediaCodec? = null
    private var audioCodec: MediaCodec? = null
    private var audioRecord: AudioRecord? = null
    private var audioThread: Thread? = null
    private var mediaMuxer: MediaMuxer? = null
    private var inputSurface: Surface? = null

    private var videoTrackIndex: Int = -1
    private var audioTrackIndex: Int = -1
    private var videoFormatAdded = false
    private var audioFormatAdded = false
    private var expectAudioTrack = false
    private var muxerStarted = false

    private var outputFile: File? = null
    private var targetWidth: Int = 720
    private var targetHeight: Int = 1280
    private val fps: Int = 20
    @Volatile
    private var recordingActive = false
    private var audioPtsUs = 0L

    @SuppressLint("MissingPermission")
    @Synchronized
    fun start(output: File, viewportWidth: Int, viewportHeight: Int, withAudio: Boolean = false): Boolean {
        return try {
            stopInternal()
            val safeW = max(1, viewportWidth)
            val safeH = max(1, viewportHeight)
            val maxEdge = 960f
            val scale = min(1f, maxEdge / max(safeW, safeH))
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

            val vCodec = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_VIDEO_AVC)
            vCodec.configure(format, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
            val surface = vCodec.createInputSurface()
            vCodec.start()

            val muxer = MediaMuxer(output.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)

            videoCodec = vCodec
            mediaMuxer = muxer
            inputSurface = surface
            outputFile = output
            videoTrackIndex = -1
            audioTrackIndex = -1
            videoFormatAdded = false
            audioFormatAdded = false
            expectAudioTrack = false
            muxerStarted = false
            recordingActive = true
            audioPtsUs = 0L

            if (withAudio) {
                tryStartAudioPipeline()
            }
            true
        } catch (_: Exception) {
            stopInternal()
            false
        }
    }

    @SuppressLint("MissingPermission")
    private fun tryStartAudioPipeline() {
        try {
            val sampleRate = 44100
            val minBuf = AudioRecord.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_IN_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            )
            if (minBuf <= 0) return

            val recorder = AudioRecord(
                MediaRecorder.AudioSource.MIC,
                sampleRate,
                AudioFormat.CHANNEL_IN_MONO,
                AudioFormat.ENCODING_PCM_16BIT,
                max(minBuf, 4096)
            )
            if (recorder.state != AudioRecord.STATE_INITIALIZED) {
                recorder.release()
                return
            }

            val audioFmt = MediaFormat.createAudioFormat(
                MediaFormat.MIMETYPE_AUDIO_AAC,
                sampleRate,
                1
            ).apply {
                setInteger(MediaFormat.KEY_AAC_PROFILE, MediaCodecInfo.CodecProfileLevel.AACObjectLC)
                setInteger(MediaFormat.KEY_BIT_RATE, 96_000)
                setInteger(MediaFormat.KEY_MAX_INPUT_SIZE, 8192)
            }

            val aCodec = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_AUDIO_AAC)
            aCodec.configure(audioFmt, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
            aCodec.start()
            recorder.startRecording()

            audioRecord = recorder
            audioCodec = aCodec
            expectAudioTrack = true

            val pcmBuf = ByteArray(2048)
            audioThread = Thread {
                while (recordingActive) {
                    val read = recorder.read(pcmBuf, 0, pcmBuf.size)
                    if (read > 0) {
                        val inIdx = aCodec.dequeueInputBuffer(5000L)
                        if (inIdx >= 0) {
                            val inBuf: ByteBuffer? = aCodec.getInputBuffer(inIdx)
                            inBuf?.clear()
                            inBuf?.put(pcmBuf, 0, read)
                            aCodec.queueInputBuffer(inIdx, 0, read, audioPtsUs, 0)
                            audioPtsUs += (read.toLong() * 1_000_000L) / (sampleRate * 2L)
                        }
                    }
                    drainAudioEncoder(aCodec, endOfStream = false)
                }
            }.apply {
                name = "mt-vist-audio-rec"
                start()
            }
        } catch (_: Exception) {
            expectAudioTrack = false
            runCatching { audioRecord?.release() }
            runCatching { audioCodec?.release() }
            audioRecord = null
            audioCodec = null
        }
    }

    @Synchronized
    fun pushFrame(frameBitmap: Bitmap) {
        val surface = inputSurface ?: return
        val codec = videoCodec ?: return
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
            drainVideoEncoder(codec, endOfStream = false)
        } catch (_: Exception) {
        }
    }

    @Synchronized
    fun stop(): File? {
        recordingActive = false
        runCatching { audioThread?.join(450L) }
        val vCodec = videoCodec
        val aCodec = audioCodec
        val file = outputFile
        try {
            if (vCodec != null) {
                vCodec.signalEndOfInputStream()
                drainVideoEncoder(vCodec, endOfStream = true)
            }
            if (aCodec != null) {
                val inIdx = aCodec.dequeueInputBuffer(5000L)
                if (inIdx >= 0) {
                    aCodec.queueInputBuffer(inIdx, 0, 0, audioPtsUs, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                }
                drainAudioEncoder(aCodec, endOfStream = true)
            }
        } catch (_: Exception) {
        } finally {
            stopInternal()
        }
        return if (file != null && file.exists() && file.length() > 0L) file else null
    }

    private fun tryStartMuxerLocked() {
        val muxer = mediaMuxer ?: return
        if (!muxerStarted && videoFormatAdded && (!expectAudioTrack || audioFormatAdded)) {
            muxer.start()
            muxerStarted = true
        }
    }

    private fun drainVideoEncoder(codec: MediaCodec, endOfStream: Boolean) {
        val bufferInfo = MediaCodec.BufferInfo()
        val muxer = mediaMuxer ?: return
        var attempts = 0
        while (attempts < 40) {
            attempts++
            val status = codec.dequeueOutputBuffer(bufferInfo, if (endOfStream) 10_000L else 0L)
            when {
                status == MediaCodec.INFO_TRY_AGAIN_LATER -> if (!endOfStream) break
                status == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                    synchronized(this) {
                        if (!videoFormatAdded) {
                            videoTrackIndex = muxer.addTrack(codec.outputFormat)
                            videoFormatAdded = true
                            tryStartMuxerLocked()
                        }
                    }
                }
                status >= 0 -> {
                    val encodedData = codec.getOutputBuffer(status)
                    synchronized(this) {
                        if (encodedData != null &&
                            (bufferInfo.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG) == 0 &&
                            bufferInfo.size > 0 &&
                            muxerStarted
                        ) {
                            encodedData.position(bufferInfo.offset)
                            encodedData.limit(bufferInfo.offset + bufferInfo.size)
                            muxer.writeSampleData(videoTrackIndex, encodedData, bufferInfo)
                        }
                    }
                    codec.releaseOutputBuffer(status, false)
                    if ((bufferInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) break
                }
            }
        }
    }

    private fun drainAudioEncoder(codec: MediaCodec, endOfStream: Boolean) {
        val bufferInfo = MediaCodec.BufferInfo()
        val muxer = mediaMuxer ?: return
        var attempts = 0
        while (attempts < 24) {
            attempts++
            val status = codec.dequeueOutputBuffer(bufferInfo, if (endOfStream) 5000L else 0L)
            when {
                status == MediaCodec.INFO_TRY_AGAIN_LATER -> if (!endOfStream) break
                status == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                    synchronized(this) {
                        if (!audioFormatAdded) {
                            audioTrackIndex = muxer.addTrack(codec.outputFormat)
                            audioFormatAdded = true
                            tryStartMuxerLocked()
                        }
                    }
                }
                status >= 0 -> {
                    val encodedData = codec.getOutputBuffer(status)
                    synchronized(this) {
                        if (encodedData != null &&
                            (bufferInfo.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG) == 0 &&
                            bufferInfo.size > 0 &&
                            muxerStarted &&
                            audioTrackIndex >= 0
                        ) {
                            encodedData.position(bufferInfo.offset)
                            encodedData.limit(bufferInfo.offset + bufferInfo.size)
                            muxer.writeSampleData(audioTrackIndex, encodedData, bufferInfo)
                        }
                    }
                    codec.releaseOutputBuffer(status, false)
                    if ((bufferInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) break
                }
            }
        }
    }

    private fun stopInternal() {
        recordingActive = false
        runCatching { audioRecord?.stop() }
        runCatching { audioRecord?.release() }
        runCatching { audioCodec?.stop() }
        runCatching { audioCodec?.release() }
        runCatching { videoCodec?.stop() }
        runCatching { videoCodec?.release() }
        runCatching { if (muxerStarted) mediaMuxer?.stop() }
        runCatching { mediaMuxer?.release() }
        runCatching { inputSurface?.release() }
        audioThread = null
        audioRecord = null
        audioCodec = null
        videoCodec = null
        mediaMuxer = null
        inputSurface = null
        videoTrackIndex = -1
        audioTrackIndex = -1
        videoFormatAdded = false
        audioFormatAdded = false
        expectAudioTrack = false
        muxerStarted = false
    }
}
