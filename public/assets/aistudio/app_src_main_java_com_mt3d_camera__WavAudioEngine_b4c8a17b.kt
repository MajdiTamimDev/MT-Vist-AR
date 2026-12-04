package com.mt3d.camera

import android.content.Context
import android.media.MediaPlayer
import java.io.File
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.sin

/** Creates distinct short 48 kHz / 16-bit PCM WAV cues and plays them without a fallback tone. */
class WavAudioEngine(private val context: Context) {
    private val cache = File(context.cacheDir, "mt_vist_ar_wav").apply { mkdirs() }
    private val players = mutableSetOf<MediaPlayer>()

    @Synchronized fun preloadWav(entity: String, action: String): File {
        val safe = (entity + "_" + action).replace(Regex("[^A-Za-z0-9_-]"), "_")
        val file = File(cache, "$safe.wav")
        if (file.exists() && file.length() > 44) return file
        val sampleRate = 48_000
        val durationMs = when (action) { "Feed" -> 360; "Drink" -> 520; "Shake" -> 420; "Tickle" -> 260; "Listen" -> 700; else -> 300 }
        val count = sampleRate * durationMs / 1000
        val payload = ByteBuffer.allocate(count * 2).order(ByteOrder.LITTLE_ENDIAN)
        val seed = (entity.hashCode() xor action.hashCode()).toLong()
        val base = 210.0 + Math.floorMod(seed, 420L)
        for (i in 0 until count) {
            val t = i.toDouble() / sampleRate
            val p = i.toDouble() / count
            val envelope = when { p < .12 -> p / .12; p > .82 -> (1.0-p)/.18; else -> 1.0 }
            val modulation = when (action) { "Shake" -> 1.0 + .22*sin(2*PI*8*t); "Tickle" -> 1.0 + .16*sin(2*PI*13*t); "Drink" -> 1.0 + .08*sin(2*PI*3*t); else -> 1.0 }
            val fundamental = sin(2*PI*base*modulation*t)
            val harmonic = .32*sin(2*PI*base*2.01*t) + .12*sin(2*PI*base*3.02*t)
            val sample = ((fundamental + harmonic) * envelope * 0.42 * Short.MAX_VALUE).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
            payload.putShort(sample.toShort())
        }
        val pcm = payload.array()
        FileOutputStream(file).use { out ->
            val header = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN)
            header.put("RIFF".toByteArray()); header.putInt(36 + pcm.size); header.put("WAVE".toByteArray())
            header.put("fmt ".toByteArray()); header.putInt(16); header.putShort(1.toShort()); header.putShort(1.toShort())
            header.putInt(sampleRate); header.putInt(sampleRate * 2); header.putShort(2.toShort()); header.putShort(16.toShort())
            header.put("data".toByteArray()); header.putInt(pcm.size)
            out.write(header.array()); out.write(pcm)
        }
        return file
    }

    /**
     * A user-supplied recording named <entity>_<action>.wav takes precedence.
     * Example: files/imports/lion_Feed.wav. Generated cues remain a fallback only;
     * they are synthetic effects, not natural animal recordings.
     */
    @Synchronized fun playEntitySound(entity: String, action: String) {
        val safe = (entity + "_" + action).replace(Regex("[^A-Za-z0-9_-]"), "_")
        val custom = File(context.filesDir, "imports/$safe.wav")
        val file = if (custom.isFile && custom.length() > 44) custom else preloadWav(entity, action)
        val player = MediaPlayer()
        players.add(player)
        player.setOnCompletionListener { it.release(); synchronized(this) { players.remove(it) } }
        player.setOnErrorListener { mp, _, _ -> mp.release(); synchronized(this) { players.remove(mp) }; true }
        try {
            player.setDataSource(file.absolutePath)
            player.setOnPreparedListener { it.start() }
            player.prepareAsync()
        } catch (_: Exception) {
            players.remove(player)
            runCatching { player.release() }
        }
    }

    @Synchronized fun release() { players.toList().forEach { runCatching { it.release() } }; players.clear() }
}
