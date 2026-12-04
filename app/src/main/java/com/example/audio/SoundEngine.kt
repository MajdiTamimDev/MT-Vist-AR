package com.example.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.SoundPool
import com.example.core.AppLogger
import com.example.data.CatalogRepository
import com.example.model.EntityAction
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

/**
 * Spatial 48 kHz / 16-bit PCM WAV sound engine.
 * Supports user-supplied WAV overrides at files/imports/<entityId>_<action>.wav
 * with synthesized 48kHz PCM WAV fallback cues.
 */
class SoundEngine(private val context: Context) {
    private val audioAttributes = AudioAttributes.Builder()
        .setUsage(AudioAttributes.USAGE_GAME)
        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
        .build()

    private val soundPool: SoundPool = SoundPool.Builder()
        .setMaxStreams(8)
        .setAudioAttributes(audioAttributes)
        .build()

    private val soundIdByKey = HashMap<String, Int>()
    private val loadedSoundIds = HashSet<Int>()
    private val fileByKey = HashMap<String, File>()
    private val activeFallbackPlayers = HashSet<MediaPlayer>()
    private val lock = Any()

    init {
        soundPool.setOnLoadCompleteListener { _, sampleId, status ->
            synchronized(lock) {
                if (status == 0) {
                    loadedSoundIds.add(sampleId)
                }
            }
        }
    }

    suspend fun ensureAllEntitySoundsPreloaded() = withContext(Dispatchers.IO) {
        val wavDir = File(context.cacheDir, "mt_wavs_48k").apply { mkdirs() }
        File(context.filesDir, "imports").mkdirs()
        for (entity in CatalogRepository.defaultEntities) {
            for (action in EntityAction.entries) {
                val key = soundKey(entity.id, action)
                val customFile = resolveCustomImportWav(entity.id, action)
                val targetFile = if (customFile != null) {
                    customFile
                } else {
                    val outFile = File(wavDir, "$key.wav")
                    if (!outFile.exists() || outFile.length() < 4096L) {
                        val wavBytes = synthesizeEntityActionWav(entity.id, entity.mass, action)
                        FileOutputStream(outFile).use { it.write(wavBytes) }
                    }
                    outFile
                }
                preloadWav(key, targetFile)
            }
        }
        AppLogger.info("SoundEngine", "Preloaded 48kHz audio cues (${soundIdByKey.size} streams)")
    }

    suspend fun ensureCustomEntitySounds(entityId: String, mass: Float) = withContext(Dispatchers.IO) {
        val wavDir = File(context.cacheDir, "mt_wavs_48k").apply { mkdirs() }
        for (action in EntityAction.entries) {
            val key = soundKey(entityId, action)
            val customFile = resolveCustomImportWav(entityId, action)
            val targetFile = if (customFile != null) {
                customFile
            } else {
                val outFile = File(wavDir, "$key.wav")
                if (!outFile.exists()) {
                    val wavBytes = synthesizeEntityActionWav(entityId, mass, action)
                    FileOutputStream(outFile).use { it.write(wavBytes) }
                }
                outFile
            }
            preloadWav(key, targetFile)
        }
    }

    private fun resolveCustomImportWav(entityId: String, action: EntityAction): File? {
        val importsDir = File(context.filesDir, "imports")
        if (!importsDir.isDirectory) return null
        val candidates = listOf(
            "${entityId}_${action.suffix}.wav",
            "${entityId}_${action.name.lowercase()}.wav",
            "${entityId}_${action.suffix.replaceFirstChar { it.uppercase() }}.wav"
        )
        return candidates
            .map { File(importsDir, it) }
            .firstOrNull { it.isFile && it.length() > 44L }
    }

    @Synchronized
    fun preloadWav(key: String, wavFile: File) {
        if (!wavFile.exists()) return
        fileByKey[key] = wavFile
        if (!soundIdByKey.containsKey(key)) {
            val sid = soundPool.load(wavFile.absolutePath, 1)
            if (sid > 0) {
                soundIdByKey[key] = sid
            }
        }
    }

    /**
     * Plays sound with optional stereo balance (-1f left .. +1f right) for spatial AR/VR cues.
     */
    fun playEntitySound(
        entityId: String,
        action: EntityAction,
        soundEnabled: Boolean,
        stereoPan: Float = 0f
    ): Boolean {
        if (!soundEnabled) return false
        val key = soundKey(entityId, action)
        val pan = stereoPan.coerceIn(-1f, 1f)
        val leftVol = if (pan > 0f) (1f - pan * 0.65f) else 0.95f
        val rightVol = if (pan < 0f) (1f + pan * 0.65f) else 0.95f

        val customOverride = resolveCustomImportWav(entityId, action)
        if (customOverride != null) {
            return playMediaPlayerFallback(customOverride, leftVol, rightVol)
        }

        val sid: Int?
        val ready: Boolean
        val fallbackFile: File?
        synchronized(lock) {
            sid = soundIdByKey[key]
            ready = sid != null && loadedSoundIds.contains(sid)
            fallbackFile = fileByKey[key]
        }

        if (sid != null && ready) {
            val streamId = soundPool.play(sid, leftVol, rightVol, 1, 0, 1.0f)
            if (streamId != 0) {
                return true
            }
        }

        if (fallbackFile != null && fallbackFile.exists()) {
            return playMediaPlayerFallback(fallbackFile, leftVol, rightVol)
        }
        return false
    }

    private fun playMediaPlayerFallback(file: File, leftVol: Float, rightVol: Float): Boolean {
        return try {
            val mp = MediaPlayer().apply {
                setAudioAttributes(audioAttributes)
                setDataSource(file.absolutePath)
                setVolume(leftVol, rightVol)
                setOnCompletionListener { player ->
                    synchronized(lock) { activeFallbackPlayers.remove(player) }
                    runCatching { player.release() }
                }
                setOnErrorListener { player, _, _ ->
                    synchronized(lock) { activeFallbackPlayers.remove(player) }
                    runCatching { player.release() }
                    true
                }
                prepare()
                start()
            }
            synchronized(lock) { activeFallbackPlayers.add(mp) }
            true
        } catch (_: Exception) {
            false
        }
    }

    fun release() {
        soundPool.release()
        synchronized(lock) {
            activeFallbackPlayers.forEach { player ->
                runCatching { player.release() }
            }
            activeFallbackPlayers.clear()
        }
    }

    private fun soundKey(entityId: String, action: EntityAction): String =
        "${entityId}_${action.suffix}"

    fun synthesizeEntityActionWav(entityId: String, mass: Float, action: EntityAction): ByteArray =
        Companion.synthesizeEntityActionWav(entityId, mass, action)

    companion object {
        const val SAMPLE_RATE = 48000
        const val BITS_PER_SAMPLE = 16
        const val CHANNELS = 1

        fun synthesizeEntityActionWav(entityId: String, mass: Float, action: EntityAction): ByteArray {
            val basePitch = when (entityId) {
                "panda" -> 290.0
                "lion" -> 135.0
                "dolphin" -> 920.0
                "trex" -> 88.0
                "triceratops" -> 112.0
                "lantern_obj" -> 660.0
                "compass_obj" -> 540.0
                "sportscar" -> 165.0
                "rover" -> 210.0
                "earth" -> 396.0
                "saturn" -> 312.0
                "rocket" -> 124.0
                "robot" -> 480.0
                "pyramid" -> 432.0
                else -> (360.0 / mass.coerceIn(0.6f, 2.8f))
            }

            val durationSec = when (action) {
                EntityAction.BASE -> 0.58
                EntityAction.EAT -> 0.52
                EntityAction.DRINK -> 0.56
                EntityAction.SHAKE -> 0.48
                EntityAction.TICKLE -> 0.54
                EntityAction.LISTEN -> 0.68
            }

            val sampleCount = (SAMPLE_RATE * durationSec).toInt()
            val pcm = ShortArray(sampleCount)
            val rng = Random(entityId.hashCode() * 31 + action.ordinal)

            var phase1 = 0.0
            var phase2 = 0.0
            var phase3 = 0.0

            for (i in 0 until sampleCount) {
                val t = i.toDouble() / SAMPLE_RATE
                val progress = t / durationSec
                val attack = (t / 0.018).coerceIn(0.0, 1.0)
                val decay = exp(-3.2 * progress)

                val signal: Double = when (action) {
                    EntityAction.EAT -> {
                        val bitePhase = (t * 6.5) % 1.0
                        val biteEnv = exp(-8.5 * bitePhase)
                        val crunchFreq = basePitch * (1.15 - 0.35 * bitePhase)
                        phase1 += 2.0 * PI * crunchFreq / SAMPLE_RATE
                        phase2 += 2.0 * PI * (crunchFreq * 2.04) / SAMPLE_RATE
                        val noise = (rng.nextDouble() * 2.0 - 1.0) * 0.24 * biteEnv
                        (sin(phase1) * 0.55 + sin(phase2) * 0.3) * biteEnv + noise
                    }
                    EntityAction.DRINK -> {
                        val glugStep = (t * 5.0).toInt()
                        val glugLocal = (t * 5.0) % 1.0
                        val freq = basePitch * 1.15 * (1.0 + 0.14 * glugStep + 0.55 * glugLocal)
                        phase1 += 2.0 * PI * freq / SAMPLE_RATE
                        phase2 += 2.0 * PI * (freq * 1.5) / SAMPLE_RATE
                        val bubbleEnv = sin(PI * glugLocal) * exp(-1.6 * glugLocal)
                        (sin(phase1) * 0.68 + sin(phase2) * 0.25) * bubbleEnv
                    }
                    EntityAction.SHAKE -> {
                        val freq = basePitch * (0.75 + 0.35 * sin(2.0 * PI * 14.0 * t))
                        phase1 += 2.0 * PI * freq / SAMPLE_RATE
                        phase2 += 2.0 * PI * (freq * 0.5) / SAMPLE_RATE
                        val rattle = (rng.nextDouble() * 2.0 - 1.0) * 0.2 * exp(-6.0 * progress)
                        (sin(phase1) * 0.5 + sin(phase2) * 0.45) * exp(-4.2 * progress) + rattle
                    }
                    EntityAction.TICKLE -> {
                        val noteIndex = (t * 7.5).toInt() % 4
                        val mult = listOf(1.0, 1.25, 1.5, 2.0)[noteIndex]
                        val vibrato = 1.0 + 0.04 * sin(2.0 * PI * 18.0 * t)
                        val freq = basePitch * mult * vibrato
                        phase1 += 2.0 * PI * freq / SAMPLE_RATE
                        phase2 += 2.0 * PI * (freq * 2.0) / SAMPLE_RATE
                        val pulse = 0.55 + 0.45 * sin(2.0 * PI * 7.5 * t)
                        (sin(phase1) * 0.62 + sin(phase2) * 0.26) * pulse * decay
                    }
                    EntityAction.LISTEN -> {
                        val fm = sin(2.0 * PI * (basePitch * 0.25) * t) * 0.35
                        val freq = basePitch * (1.0 + 0.08 * sin(2.0 * PI * 4.5 * t))
                        phase1 += 2.0 * PI * freq / SAMPLE_RATE
                        phase2 += 2.0 * PI * (freq * 1.498) / SAMPLE_RATE
                        phase3 += 2.0 * PI * (freq * 2.0) / SAMPLE_RATE
                        (sin(phase1 + fm) * 0.55 + sin(phase2) * 0.28 + sin(phase3) * 0.17) * exp(-2.2 * progress)
                    }
                    EntityAction.BASE -> {
                        val sweep = basePitch * (1.0 + 0.22 * sin(2.0 * PI * 3.0 * t))
                        phase1 += 2.0 * PI * sweep / SAMPLE_RATE
                        phase2 += 2.0 * PI * (sweep * 1.5) / SAMPLE_RATE
                        (sin(phase1) * 0.62 + sin(phase2) * 0.28) * decay
                    }
                }

                val sampleVal = (signal * attack * 0.86 * Short.MAX_VALUE).toInt()
                    .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                pcm[i] = sampleVal.toShort()
            }

            return encodePcm16MonoWav(pcm, SAMPLE_RATE)
        }

        private fun encodePcm16MonoWav(samples: ShortArray, sampleRate: Int): ByteArray {
            val dataSize = samples.size * 2
            val totalSize = 44 + dataSize
            val out = ByteArrayOutputStream(totalSize)
            val header = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN)
            header.put("RIFF".toByteArray(Charsets.US_ASCII))
            header.putInt(36 + dataSize)
            header.put("WAVE".toByteArray(Charsets.US_ASCII))
            header.put("fmt ".toByteArray(Charsets.US_ASCII))
            header.putInt(16)
            header.putShort(1)
            header.putShort(CHANNELS.toShort())
            header.putInt(sampleRate)
            header.putInt(sampleRate * CHANNELS * (BITS_PER_SAMPLE / 8))
            header.putShort((CHANNELS * (BITS_PER_SAMPLE / 8)).toShort())
            header.putShort(BITS_PER_SAMPLE.toShort())
            header.put("data".toByteArray(Charsets.US_ASCII))
            header.putInt(dataSize)
            out.write(header.array())

            val dataBuf = ByteBuffer.allocate(dataSize).order(ByteOrder.LITTLE_ENDIAN)
            for (s in samples) {
                dataBuf.putShort(s)
            }
            out.write(dataBuf.array())
            return out.toByteArray()
        }
    }
}
