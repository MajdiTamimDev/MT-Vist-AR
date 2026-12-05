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
 * Generates species-distinct 48kHz WAV cues for all 32+ entities & emotions,
 * and supports custom overrides at files/imports/<entityId>_<action>.wav.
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
                    val outFile = File(wavDir, "${key}_v3.wav")
                    if (!outFile.exists() || outFile.length() < 4096L) {
                        val wavBytes = synthesizeEntityActionWav(entity.id, entity.mass, action)
                        FileOutputStream(outFile).use { it.write(wavBytes) }
                    }
                    outFile
                }
                preloadWav(key, targetFile)
            }
        }
        AppLogger.info("SoundEngine", "Preloaded 48kHz PCM WAV streams (${soundIdByKey.size} cues)")
    }

    suspend fun ensureCustomEntitySounds(entityId: String, mass: Float) = withContext(Dispatchers.IO) {
        val wavDir = File(context.cacheDir, "mt_wavs_48k").apply { mkdirs() }
        for (action in EntityAction.entries) {
            val key = soundKey(entityId, action)
            val customFile = resolveCustomImportWav(entityId, action)
            val targetFile = if (customFile != null) {
                customFile
            } else {
                val outFile = File(wavDir, "${key}_v3.wav")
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
                "duck" -> 425.0
                "penguin" -> 510.0
                "eagle" -> 1650.0
                "macaw" -> 920.0
                "panda" -> 340.0
                "lion" -> 114.0
                "tiger" -> 104.0
                "cheetah" -> 580.0
                "bear" -> 96.0
                "wolf" -> 310.0
                "dog" -> 265.0
                "golden_retriever" -> 240.0
                "pug" -> 345.0
                "horse" -> 380.0
                "pony" -> 460.0
                "goat" -> 330.0
                "cat" -> 540.0
                "hedgehog" -> 760.0
                "dolphin" -> 1180.0
                "shark" -> 86.0
                "octopus" -> 210.0
                "turtle" -> 195.0
                "anglerfish" -> 168.0
                "trex" -> 76.0
                "triceratops" -> 98.0
                "crocodile" -> 82.0
                "snake" -> 640.0
                "human" -> 440.0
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
                EntityAction.BASE -> 0.72
                EntityAction.EAT -> 0.66
                EntityAction.DRINK -> 0.68
                EntityAction.SHAKE -> 0.58
                EntityAction.TICKLE -> 0.64
                EntityAction.LISTEN -> 0.84
            }

            val sampleCount = (SAMPLE_RATE * durationSec).toInt()
            val pcm = ShortArray(sampleCount)
            val rng = Random(entityId.hashCode() * 31 + action.ordinal)

            var phase1 = 0.0
            var phase2 = 0.0
            var phase3 = 0.0

            val isRoarPredator = entityId in setOf("trex", "triceratops", "lion", "tiger", "bear", "crocodile")
            val isCanine = entityId in setOf("dog", "golden_retriever", "pug")
            val isVehicleOrRocket = entityId in setOf("sportscar", "rover", "rocket")
            val isAquatic = entityId in setOf("dolphin", "shark", "octopus", "turtle", "anglerfish")

            for (i in 0 until sampleCount) {
                val t = i.toDouble() / SAMPLE_RATE
                val progress = t / durationSec
                val attack = (t / 0.018).coerceIn(0.0, 1.0)
                val decay = exp(-2.4 * progress)

                val signal: Double = when (action) {
                    EntityAction.EAT -> {
                        val crunchRate = if (isRoarPredator) 5.5 else 7.2
                        val bitePhase = (t * crunchRate) % 1.0
                        val biteEnv = exp(-7.0 * bitePhase)
                        val crunchFreq = basePitch * (1.24 - 0.40 * bitePhase)
                        phase1 += 2.0 * PI * crunchFreq / SAMPLE_RATE
                        phase2 += 2.0 * PI * (crunchFreq * 2.15) / SAMPLE_RATE
                        val crispNoise = (rng.nextDouble() * 2.0 - 1.0) * 0.28 * biteEnv
                        // Happy thankful ascending chime in final 25% of feeding cue
                        val happyChime = if (progress > 0.72) {
                            val u = (progress - 0.72) / 0.28
                            sin(2.0 * PI * 660.0 * t + sin(2.0 * PI * 880.0 * t) * 0.3) * 0.24 * sin(PI * u)
                        } else 0.0
                        (sin(phase1) * 0.50 + sin(phase2) * 0.28) * biteEnv + crispNoise + happyChime
                    }
                    EntityAction.DRINK -> {
                        val glugStep = (t * 6.0).toInt()
                        val glugLocal = (t * 6.0) % 1.0
                        val bubbleFreq = (basePitch.coerceIn(220.0, 520.0)) * (1.0 + 0.16 * glugStep + 0.68 * glugLocal)
                        phase1 += 2.0 * PI * bubbleFreq / SAMPLE_RATE
                        phase2 += 2.0 * PI * (bubbleFreq * 1.5) / SAMPLE_RATE
                        val bubbleEnv = sin(PI * glugLocal) * exp(-1.2 * glugLocal)
                        val happyChime = if (progress > 0.74) 0.20 * sin(2.0 * PI * 784.0 * t) * exp(-4.0 * (progress - 0.74)) else 0.0
                        (sin(phase1) * 0.68 + sin(phase2) * 0.24) * bubbleEnv + happyChime
                    }
                    EntityAction.SHAKE -> {
                        // Dizzy wobbly warble indicating upset / dizzy motion
                        val wobble = 1.0 + 0.35 * sin(2.0 * PI * 12.5 * t)
                        val descend = 1.0 - 0.28 * progress
                        val dizzyFreq = (basePitch.coerceIn(140.0, 520.0)) * wobble * descend
                        phase1 += 2.0 * PI * dizzyFreq / SAMPLE_RATE
                        phase2 += 2.0 * PI * (dizzyFreq * 0.5) / SAMPLE_RATE
                        val rattle = (rng.nextDouble() * 2.0 - 1.0) * 0.14 * exp(-4.5 * progress)
                        (sin(phase1) * 0.56 + sin(phase2) * 0.32) * exp(-2.8 * progress) + rattle
                    }
                    EntityAction.TICKLE -> {
                        // Cheerful giggling arpeggio!
                        val noteIndex = (t * 9.0).toInt() % 5
                        val mult = listOf(1.0, 1.25, 1.5, 1.875, 2.0)[noteIndex]
                        val vibrato = 1.0 + 0.05 * sin(2.0 * PI * 18.0 * t)
                        val freq = (basePitch.coerceIn(260.0, 900.0)) * mult * vibrato
                        phase1 += 2.0 * PI * freq / SAMPLE_RATE
                        phase2 += 2.0 * PI * (freq * 2.0) / SAMPLE_RATE
                        val gigglePulse = 0.55 + 0.45 * sin(2.0 * PI * 9.0 * t)
                        (sin(phase1) * 0.62 + sin(phase2) * 0.26) * gigglePulse * decay
                    }
                    EntityAction.LISTEN, EntityAction.BASE -> {
                        when {
                            entityId == "duck" -> {
                                // Realistic 3-burst nasal "quack-quack-quack" formant
                                val burstLocal = (t * 3.8) % 1.0
                                val env = exp(-5.4 * burstLocal) * sin(PI * burstLocal.coerceIn(0.0, 1.0))
                                val f = 430.0 * (1.16 - 0.32 * burstLocal)
                                phase1 += 2.0 * PI * f / SAMPLE_RATE
                                phase2 += 2.0 * PI * (f * 2.02) / SAMPLE_RATE
                                phase3 += 2.0 * PI * (f * 3.05) / SAMPLE_RATE
                                val nasal = sin(phase1) * 0.44 + sin(phase2) * 0.34 + sin(phase3) * 0.24
                                nasal * env * 1.15
                            }
                            entityId == "penguin" || entityId == "macaw" -> {
                                val pulse = (t * 4.5) % 1.0
                                val env = sin(PI * pulse) * exp(-2.6 * pulse)
                                val f = basePitch * (1.0 + 0.35 * sin(2.0 * PI * 5.0 * t))
                                phase1 += 2.0 * PI * f / SAMPLE_RATE
                                phase2 += 2.0 * PI * (f * 1.65) / SAMPLE_RATE
                                (sin(phase1) * 0.60 + sin(phase2) * 0.28) * env
                            }
                            entityId == "eagle" -> {
                                val glide = basePitch * (1.05 - 0.38 * progress) * (1.0 + 0.03 * sin(2.0 * PI * 28.0 * t))
                                phase1 += 2.0 * PI * glide / SAMPLE_RATE
                                phase2 += 2.0 * PI * (glide * 1.5) / SAMPLE_RATE
                                (sin(phase1) * 0.62 + sin(phase2) * 0.24) * exp(-1.9 * progress)
                            }
                            entityId == "cat" -> {
                                // Expressive Meow + gentle purr
                                val contour = 0.85 + 0.45 * sin(PI * progress) - 0.22 * progress
                                val f = basePitch * contour
                                phase1 += 2.0 * PI * f / SAMPLE_RATE
                                phase2 += 2.0 * PI * (f * 2.0) / SAMPLE_RATE
                                val purr = 0.78 + 0.22 * sin(2.0 * PI * 26.0 * t)
                                (sin(phase1) * 0.60 + sin(phase2) * 0.22) * sin(PI * progress) * purr
                            }
                            isCanine -> {
                                // Crisp energetic double bark
                                val barkLocal = (t * 2.8) % 1.0
                                val barkEnv = if (barkLocal < 0.45) exp(-8.5 * barkLocal) else 0.0
                                val f = basePitch * (1.35 - 0.65 * barkLocal)
                                phase1 += 2.0 * PI * f / SAMPLE_RATE
                                phase2 += 2.0 * PI * (f * 1.95) / SAMPLE_RATE
                                val rasp = (rng.nextDouble() * 2.0 - 1.0) * 0.20 * barkEnv
                                (sin(phase1) * 0.56 + sin(phase2) * 0.28) * barkEnv + rasp
                            }
                            entityId == "wolf" -> {
                                val howl = basePitch * (0.85 + 0.58 * sin(PI * progress))
                                phase1 += 2.0 * PI * howl / SAMPLE_RATE
                                phase2 += 2.0 * PI * (howl * 1.498) / SAMPLE_RATE
                                (sin(phase1) * 0.65 + sin(phase2) * 0.22) * sin(PI * progress)
                            }
                            entityId == "horse" || entityId == "pony" -> {
                                val whinny = basePitch * (1.35 - 0.55 * progress) * (1.0 + 0.10 * sin(2.0 * PI * 18.0 * t))
                                phase1 += 2.0 * PI * whinny / SAMPLE_RATE
                                phase2 += 2.0 * PI * (whinny * 2.0) / SAMPLE_RATE
                                (sin(phase1) * 0.55 + sin(phase2) * 0.28) * decay
                            }
                            entityId == "goat" -> {
                                val bleat = 0.55 + 0.45 * sin(2.0 * PI * 22.0 * t)
                                val f = basePitch * (1.0 + 0.12 * sin(PI * progress))
                                phase1 += 2.0 * PI * f / SAMPLE_RATE
                                phase2 += 2.0 * PI * (f * 2.1) / SAMPLE_RATE
                                (sin(phase1) * 0.55 + sin(phase2) * 0.30) * bleat * decay
                            }
                            entityId == "snake" -> {
                                val sss = (rng.nextDouble() * 2.0 - 1.0) * 0.42 * sin(PI * progress)
                                phase1 += 2.0 * PI * 3200.0 / SAMPLE_RATE
                                sss + sin(phase1) * 0.14 * sin(PI * progress)
                            }
                            isRoarPredator -> {
                                val contour = 1.0 + 0.32 * sin(PI * progress) - 0.25 * progress
                                val f0 = basePitch * contour * (1.0 + 0.06 * sin(2.0 * PI * 24.0 * t))
                                phase1 += 2.0 * PI * f0 / SAMPLE_RATE
                                phase2 += 2.0 * PI * (f0 * 2.01) / SAMPLE_RATE
                                phase3 += 2.0 * PI * (f0 * 3.03) / SAMPLE_RATE
                                val roarRasp = (rng.nextDouble() * 2.0 - 1.0) * 0.22 * sin(PI * progress)
                                (sin(phase1) * 0.52 + sin(phase2) * 0.26 + sin(phase3) * 0.14) * exp(-1.8 * progress) + roarRasp
                            }
                            isAquatic -> {
                                val chirp = basePitch * (1.0 + 0.55 * sin(2.0 * PI * 4.2 * t))
                                phase1 += 2.0 * PI * chirp / SAMPLE_RATE
                                phase2 += 2.0 * PI * (chirp * 1.5) / SAMPLE_RATE
                                val click = if ((i % (SAMPLE_RATE / 20)) < 45) 0.26 else 0.0
                                (sin(phase1) * 0.62 + sin(phase2) * 0.24) * decay + click * (rng.nextDouble() * 2.0 - 1.0)
                            }
                            isVehicleOrRocket -> {
                                val rev = if (entityId == "rocket") (0.75 + 1.15 * progress) else (0.85 + 0.75 * sin(PI * progress))
                                val motor = basePitch * rev
                                phase1 += 2.0 * PI * motor / SAMPLE_RATE
                                phase2 += 2.0 * PI * (motor * 2.0) / SAMPLE_RATE
                                phase3 += 2.0 * PI * (motor * 3.0) / SAMPLE_RATE
                                val exhaust = (rng.nextDouble() * 2.0 - 1.0) * (if (entityId == "rocket") 0.32 else 0.14)
                                (sin(phase1) * 0.45 + sin(phase2) * 0.30 + sin(phase3) * 0.16) * exp(-1.7 * progress) + exhaust * exp(-1.5 * progress)
                            }
                            entityId == "robot" -> {
                                val step = (t * 9.0).toInt() % 4
                                val f = basePitch * listOf(1.0, 1.5, 1.25, 2.0)[step]
                                phase1 += 2.0 * PI * f / SAMPLE_RATE
                                phase2 += 2.0 * PI * (f * 2.5) / SAMPLE_RATE
                                (sin(phase1) * 0.65 + sin(phase2) * 0.22) * decay
                            }
                            else -> {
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
