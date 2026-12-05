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
    private var lastStreamId: Int = 0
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
                    val outFile = File(wavDir, "${key}_v2.wav")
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
                val outFile = File(wavDir, "${key}_v2.wav")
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

    private fun stopActivePlayback() {
        val streamToStop: Int
        val playersToStop: List<MediaPlayer>
        synchronized(lock) {
            streamToStop = lastStreamId
            lastStreamId = 0
            playersToStop = activeFallbackPlayers.toList()
            activeFallbackPlayers.clear()
        }
        if (streamToStop != 0) {
            runCatching { soundPool.stop(streamToStop) }
        }
        playersToStop.forEach { mp ->
            runCatching {
                if (mp.isPlaying) mp.stop()
                mp.release()
            }
        }
    }

    /**
     * Plays sound cleanly without overlapping previous streams, with stereo pan (-1f..+1f).
     */
    fun playEntitySound(
        entityId: String,
        action: EntityAction,
        soundEnabled: Boolean,
        stereoPan: Float = 0f
    ): Boolean {
        if (!soundEnabled) return false
        stopActivePlayback()

        val key = soundKey(entityId, action)
        val pan = stereoPan.coerceIn(-1f, 1f)
        val leftVol = if (pan > 0f) (1f - pan * 0.65f) else 0.96f
        val rightVol = if (pan < 0f) (1f + pan * 0.65f) else 0.96f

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
                synchronized(lock) { lastStreamId = streamId }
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
        stopActivePlayback()
        soundPool.release()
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
                "panda" -> 340.0
                "lion" -> 118.0
                "dolphin" -> 1180.0
                "trex" -> 76.0
                "triceratops" -> 98.0
                "lantern_obj" -> 690.0
                "compass_obj" -> 560.0
                "sportscar" -> 142.0
                "rover" -> 235.0
                "earth" -> 396.0
                "saturn" -> 288.0
                "rocket" -> 108.0
                "robot" -> 520.0
                "pyramid" -> 432.0
                else -> (360.0 / mass.coerceIn(0.6f, 2.8f))
            }

            val durationSec = when (action) {
                EntityAction.BASE -> 0.68
                EntityAction.EAT -> 0.62
                EntityAction.DRINK -> 0.64
                EntityAction.SHAKE -> 0.54
                EntityAction.TICKLE -> 0.60
                EntityAction.LISTEN -> 0.78
            }

            val sampleCount = (SAMPLE_RATE * durationSec).toInt()
            val pcm = ShortArray(sampleCount)
            val rng = Random(entityId.hashCode() * 31 + action.ordinal)

            var phase1 = 0.0
            var phase2 = 0.0
            var phase3 = 0.0

            val isDinoOrLion = entityId == "trex" || entityId == "triceratops" || entityId == "lion"
            val isVehicleOrRocket = entityId == "sportscar" || entityId == "rover" || entityId == "rocket"
            val isDolphin = entityId == "dolphin"
            val isRobot = entityId == "robot"

            for (i in 0 until sampleCount) {
                val t = i.toDouble() / SAMPLE_RATE
                val progress = t / durationSec
                val attack = (t / 0.020).coerceIn(0.0, 1.0)
                val decay = exp(-2.6 * progress)

                val signal: Double = when (action) {
                    EntityAction.EAT -> {
                        val crunchRate = if (isDinoOrLion) 5.5 else 7.0
                        val bitePhase = (t * crunchRate) % 1.0
                        val biteEnv = exp(-7.5 * bitePhase)
                        val crunchFreq = basePitch * (1.25 - 0.42 * bitePhase)
                        phase1 += 2.0 * PI * crunchFreq / SAMPLE_RATE
                        phase2 += 2.0 * PI * (crunchFreq * 2.15) / SAMPLE_RATE
                        val crispNoise = (rng.nextDouble() * 2.0 - 1.0) * 0.28 * biteEnv
                        (sin(phase1) * 0.52 + sin(phase2) * 0.28) * biteEnv + crispNoise
                    }
                    EntityAction.DRINK -> {
                        val glugStep = (t * 6.0).toInt()
                        val glugLocal = (t * 6.0) % 1.0
                        val bubbleFreq = (basePitch.coerceIn(220.0, 520.0)) * (1.0 + 0.16 * glugStep + 0.68 * glugLocal)
                        phase1 += 2.0 * PI * bubbleFreq / SAMPLE_RATE
                        phase2 += 2.0 * PI * (bubbleFreq * 1.5) / SAMPLE_RATE
                        val bubbleEnv = sin(PI * glugLocal) * exp(-1.2 * glugLocal)
                        (sin(phase1) * 0.70 + sin(phase2) * 0.24) * bubbleEnv
                    }
                    EntityAction.SHAKE -> {
                        val bounceFreq = basePitch * (0.85 + 0.45 * sin(2.0 * PI * 11.0 * t))
                        phase1 += 2.0 * PI * bounceFreq / SAMPLE_RATE
                        phase2 += 2.0 * PI * (bounceFreq * 0.5) / SAMPLE_RATE
                        val rattle = (rng.nextDouble() * 2.0 - 1.0) * 0.16 * exp(-5.2 * progress)
                        (sin(phase1) * 0.55 + sin(phase2) * 0.35) * exp(-3.4 * progress) + rattle
                    }
                    EntityAction.TICKLE -> {
                        val noteIndex = (t * 8.0).toInt() % 5
                        val mult = listOf(1.0, 1.25, 1.5, 1.875, 2.0)[noteIndex]
                        val vibrato = 1.0 + 0.045 * sin(2.0 * PI * 16.0 * t)
                        val freq = (basePitch.coerceIn(240.0, 880.0)) * mult * vibrato
                        phase1 += 2.0 * PI * freq / SAMPLE_RATE
                        phase2 += 2.0 * PI * (freq * 2.0) / SAMPLE_RATE
                        val gigglePulse = 0.55 + 0.45 * sin(2.0 * PI * 8.0 * t)
                        (sin(phase1) * 0.62 + sin(phase2) * 0.25) * gigglePulse * decay
                    }
                    EntityAction.LISTEN, EntityAction.BASE -> {
                        when {
                            isDinoOrLion -> {
                                // Deep realistic roar formant with chest growl & air rasp
                                val contour = 1.0 + 0.32 * sin(PI * progress) - 0.25 * progress
                                val f0 = basePitch * contour * (1.0 + 0.06 * sin(2.0 * PI * 24.0 * t))
                                phase1 += 2.0 * PI * f0 / SAMPLE_RATE
                                phase2 += 2.0 * PI * (f0 * 2.01) / SAMPLE_RATE
                                phase3 += 2.0 * PI * (f0 * 3.03) / SAMPLE_RATE
                                val roarRasp = (rng.nextDouble() * 2.0 - 1.0) * 0.22 * sin(PI * progress)
                                (sin(phase1) * 0.52 + sin(phase2) * 0.26 + sin(phase3) * 0.14) * exp(-1.8 * progress) + roarRasp
                            }
                            isDolphin -> {
                                // Joyful whistling sweep + sonar clicks
                                val chirp = basePitch * (1.0 + 0.55 * sin(2.0 * PI * 4.5 * t))
                                phase1 += 2.0 * PI * chirp / SAMPLE_RATE
                                phase2 += 2.0 * PI * (chirp * 1.5) / SAMPLE_RATE
                                val click = if ((i % (SAMPLE_RATE / 22)) < 45) 0.32 else 0.0
                                (sin(phase1) * 0.65 + sin(phase2) * 0.22) * decay + click * (rng.nextDouble() * 2.0 - 1.0)
                            }
                            isVehicleOrRocket -> {
                                // Engine revving / rocket ignition harmonic sweep
                                val rev = if (entityId == "rocket") (0.75 + 1.15 * progress) else (0.85 + 0.75 * sin(PI * progress))
                                val motor = basePitch * rev
                                phase1 += 2.0 * PI * motor / SAMPLE_RATE
                                phase2 += 2.0 * PI * (motor * 2.0) / SAMPLE_RATE
                                phase3 += 2.0 * PI * (motor * 3.0) / SAMPLE_RATE
                                val exhaust = (rng.nextDouble() * 2.0 - 1.0) * (if (entityId == "rocket") 0.32 else 0.14)
                                (sin(phase1) * 0.45 + sin(phase2) * 0.30 + sin(phase3) * 0.16) * exp(-1.7 * progress) + exhaust * exp(-1.5 * progress)
                            }
                            isRobot -> {
                                // Playful melodic robot arpeggio chirps
                                val step = (t * 9.0).toInt() % 4
                                val f = basePitch * listOf(1.0, 1.5, 1.25, 2.0)[step]
                                phase1 += 2.0 * PI * f / SAMPLE_RATE
                                phase2 += 2.0 * PI * (f * 2.5) / SAMPLE_RATE
                                (sin(phase1) * 0.65 + sin(phase2) * 0.22) * decay
                            }
                            else -> {
                                // Panda gentle friendly call / Cosmic & Crystal harmonic chime
                                val sweep = basePitch * (1.0 + 0.18 * sin(2.0 * PI * 3.5 * t))
                                phase1 += 2.0 * PI * sweep / SAMPLE_RATE
                                phase2 += 2.0 * PI * (sweep * 1.498) / SAMPLE_RATE
                                phase3 += 2.0 * PI * (sweep * 2.0) / SAMPLE_RATE
                                (sin(phase1) * 0.56 + sin(phase2) * 0.28 + sin(phase3) * 0.14) * decay
                            }
                        }
                    }
                }

                val sampleVal = (signal * attack * 0.88 * Short.MAX_VALUE).toInt()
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
