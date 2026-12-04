package com.mt3d.camera.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.io.IOException
import kotlin.math.PI
import kotlin.math.sin

class WavAudioEngine(private val context: Context) {

    private val sampleRate = 48000
    private val scope = CoroutineScope(Dispatchers.IO)

    fun playWavForEvent(eventKey: String, onStatus: (String) -> Unit) {
        scope.launch {
            val assetPath = "audio/wav/$eventKey.wav"
            val rawId = context.resources.getIdentifier(eventKey, "raw", context.packageName)

            val pcmData: ShortArray = try {
                when {
                    rawId != 0 -> {
                        val bytes = context.resources.openRawResource(rawId).use { it.readBytes() }
                        extractPcm16FromWav(bytes) ?: generateDistinctWavPcm(eventKey)
                    }
                    assetExists(assetPath) -> {
                        val bytes = context.assets.open(assetPath).use { it.readBytes() }
                        extractPcm16FromWav(bytes) ?: generateDistinctWavPcm(eventKey)
                    }
                    else -> generateDistinctWavPcm(eventKey)
                }
            } catch (_: IOException) {
                generateDistinctWavPcm(eventKey)
            }

            playPcmBuffer(pcmData)
            onStatus("صوت WAV نشط: $eventKey.wav (48kHz PCM)")
        }
    }

    private fun assetExists(path: String): Boolean {
        return try {
            context.assets.open(path).use { true }
        } catch (_: IOException) {
            false
        }
    }

    private fun extractPcm16FromWav(wavBytes: ByteArray): ShortArray? {
        if (wavBytes.size <= 44) return null
        val header = String(wavBytes, 0, 4, Charsets.US_ASCII)
        if (header != "RIFF") return null
        val pcmBytesCount = wavBytes.size - 44
        val shortsCount = pcmBytesCount / 2
        val out = ShortArray(shortsCount)
        var idx = 44
        for (i in 0 until shortsCount) {
            val lo = wavBytes[idx].toInt() and 0xFF
            val hi = wavBytes[idx + 1].toInt()
            out[i] = ((hi shl 8) or lo).toShort()
            idx += 2
        }
        return out
    }

    private fun generateDistinctWavPcm(eventKey: String): ShortArray {
        val durationSec = when (eventKey) {
            "feed", "drink" -> 0.70f
            "shake" -> 0.55f
            "tickle" -> 0.50f
            "robot_unit" -> 0.60f
            else -> 0.45f
        }
        val totalSamples = (sampleRate * durationSec).toInt()
        val buffer = ShortArray(totalSamples)

        val (baseFreq, modRate, modDepth) = when (eventKey) {
            "animal_mallard" -> Triple(310.0, 11.0, 120.0)
            "insect_beetle" -> Triple(820.0, 28.0, 180.0)
            "robot_unit" -> Triple(490.0, 6.0, 240.0)
            "feed" -> Triple(260.0, 14.0, 75.0)
            "drink" -> Triple(440.0, 9.0, 130.0)
            "shake" -> Triple(190.0, 26.0, 95.0)
            "tickle" -> Triple(680.0, 19.0, 160.0)
            "listen" -> Triple(520.0, 4.0, 60.0)
            else -> Triple(380.0, 8.0, 80.0)
        }

        for (i in 0 until totalSamples) {
            val t = i.toDouble() / sampleRate
            val envelope = sin(PI * (i.toDouble() / totalSamples)).coerceIn(0.0, 1.0)
            val freq = baseFreq + modDepth * sin(2.0 * PI * modRate * t)
            val sample = sin(2.0 * PI * freq * t) * envelope * 0.5
            buffer[i] = (sample * Short.MAX_VALUE).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
        return buffer
    }

    private fun playPcmBuffer(pcm: ShortArray) {
        val minBufferSize = AudioTrack.getMinBufferSize(
            sampleRate,
            AudioFormat.CHANNEL_OUT_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        ).coerceAtLeast(pcm.size * 2)

        val track = AudioTrack.Builder()
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()
            )
            .setAudioFormat(
                AudioFormat.Builder()
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .setSampleRate(sampleRate)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                    .build()
            )
            .setBufferSizeInBytes(minBufferSize)
            .setTransferMode(AudioTrack.MODE_STATIC)
            .build()

        track.write(pcm, 0, pcm.size)
        track.play()
    }
}

