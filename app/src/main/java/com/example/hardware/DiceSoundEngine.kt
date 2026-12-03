package com.example.hardware

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.io.File
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

class DiceSoundEngine(context: Context) {
    private val appContext = context.applicationContext
    private val soundPool: SoundPool
    private var clackId: Int = 0
    private var thudId: Int = 0
    private var rattleId: Int = 0
    private var cookId: Int = 0
    private var critId: Int = 0
    @Volatile private var isReady = false

    init {
        val attrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_GAME)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()
        soundPool = SoundPool.Builder()
            .setMaxStreams(10)
            .setAudioAttributes(attrs)
            .build()

        CoroutineScope(Dispatchers.IO).launch {
            prepareSynthSounds()
        }
    }

    private fun prepareSynthSounds() {
        val dir = File(appContext.cacheDir, "dice_sfx").apply { mkdirs() }
        val sampleRate = 22050

        val clackFile = File(dir, "clack.wav")
        writeWav(clackFile, sampleRate, synthClack(sampleRate))
        clackId = soundPool.load(clackFile.absolutePath, 1)

        val thudFile = File(dir, "thud.wav")
        writeWav(thudFile, sampleRate, synthThud(sampleRate))
        thudId = soundPool.load(thudFile.absolutePath, 1)

        val rattleFile = File(dir, "rattle.wav")
        writeWav(rattleFile, sampleRate, synthRattle(sampleRate))
        rattleId = soundPool.load(rattleFile.absolutePath, 1)

        val cookFile = File(dir, "cook.wav")
        writeWav(cookFile, sampleRate, synthCookIgnite(sampleRate))
        cookId = soundPool.load(cookFile.absolutePath, 1)

        val critFile = File(dir, "crit.wav")
        writeWav(critFile, sampleRate, synthCritChime(sampleRate))
        critId = soundPool.load(critFile.absolutePath, 1)

        isReady = true
    }

    fun playClack(intensity: Float = 0.7f, massMultiplier: Float = 1.0f) {
        if (!isReady || clackId == 0) return
        val vol = intensity.coerceIn(0.12f, 0.95f)
        val pitch = (1.12f / massMultiplier.coerceIn(0.55f, 1.8f)) * (0.94f + Random.nextFloat() * 0.12f)
        soundPool.play(clackId, vol, vol, 1, 0, pitch.coerceIn(0.55f, 1.85f))
    }

    fun playThud(intensity: Float = 0.65f, massMultiplier: Float = 1.0f) {
        if (!isReady || thudId == 0) return
        val vol = intensity.coerceIn(0.15f, 0.95f)
        val pitch = (1.05f / massMultiplier.coerceIn(0.55f, 1.8f)) * (0.95f + Random.nextFloat() * 0.1f)
        soundPool.play(thudId, vol, vol, 1, 0, pitch.coerceIn(0.55f, 1.65f))
    }

    fun playRattle(massMultiplier: Float = 1.0f) {
        if (!isReady || rattleId == 0) return
        val pitch = (1.08f / massMultiplier.coerceIn(0.6f, 1.7f)) * (0.9f + Random.nextFloat() * 0.2f)
        soundPool.play(rattleId, 0.55f, 0.55f, 1, 0, pitch.coerceIn(0.6f, 1.8f))
    }

    fun playCookIgnite() {
        if (!isReady || cookId == 0) return
        soundPool.play(cookId, 0.7f, 0.7f, 2, 0, 1.0f)
    }

    fun playCritChime() {
        if (!isReady || critId == 0) return
        soundPool.play(critId, 0.65f, 0.65f, 2, 0, 1.0f)
    }

    fun release() {
        soundPool.release()
    }

    private fun synthClack(sr: Int): ShortArray {
        val len = (sr * 0.045f).toInt()
        val rng = Random(42)
        return ShortArray(len) { i ->
            val t = i.toFloat() / sr
            val env = exp(-t * 95f)
            val body = sin(2.0 * PI * 920.0 * t) * 0.55 +
                sin(2.0 * PI * 1860.0 * t) * 0.3 +
                (rng.nextDouble() * 2.0 - 1.0) * 0.25 * exp(-t * 160f)
            (body * env * 26000.0).toInt().coerceIn(-32767, 32767).toShort()
        }
    }

    private fun synthThud(sr: Int): ShortArray {
        val len = (sr * 0.075f).toInt()
        val rng = Random(77)
        return ShortArray(len) { i ->
            val t = i.toFloat() / sr
            val env = exp(-t * 58f)
            val freq = 140.0 + 90.0 * exp(-t * 80.0)
            val body = sin(2.0 * PI * freq * t) * 0.8 +
                sin(2.0 * PI * 310.0 * t) * 0.25 * exp(-t * 90f) +
                (rng.nextDouble() * 2.0 - 1.0) * 0.15 * exp(-t * 120f)
            (body * env * 27000.0).toInt().coerceIn(-32767, 32767).toShort()
        }
    }

    private fun synthRattle(sr: Int): ShortArray {
        val len = (sr * 0.09f).toInt()
        val rng = Random(108)
        return ShortArray(len) { i ->
            val t = i.toFloat() / sr
            val hit1 = exp(-t * 120f)
            val hit2 = if (t > 0.036f) exp(-(t - 0.036f) * 130f) * 0.85f else 0f
            val env = hit1 + hit2
            val wave = sin(2.0 * PI * 1180.0 * t) * 0.5 +
                sin(2.0 * PI * 2140.0 * t) * 0.28 +
                (rng.nextDouble() * 2.0 - 1.0) * 0.3
            (wave * env * 21000.0).toInt().coerceIn(-32767, 32767).toShort()
        }
    }

    private fun synthCookIgnite(sr: Int): ShortArray {
        val len = (sr * 0.22f).toInt()
        return ShortArray(len) { i ->
            val t = i.toFloat() / sr
            val env = (1f - exp(-t * 55f)) * exp(-t * 11f)
            val sweep = 440.0 + t * 1450.0
            val wave = sin(2.0 * PI * sweep * t) * 0.6 + sin(2.0 * PI * sweep * 1.5 * t) * 0.35
            (wave * env * 22000.0).toInt().coerceIn(-32767, 32767).toShort()
        }
    }

    private fun synthCritChime(sr: Int): ShortArray {
        val len = (sr * 0.36f).toInt()
        return ShortArray(len) { i ->
            val t = i.toFloat() / sr
            val env = (1f - exp(-t * 70f)) * exp(-t * 7.5f)
            val chord = sin(2.0 * PI * 587.33 * t) * 0.45 +
                sin(2.0 * PI * 880.0 * t) * 0.35 +
                sin(2.0 * PI * 1174.66 * t) * 0.2
            (chord * env * 22000.0).toInt().coerceIn(-32767, 32767).toShort()
        }
    }

    private fun writeWav(file: File, sampleRate: Int, samples: ShortArray) {
        val dataSize = samples.size * 2
        val header = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN).apply {
            put("RIFF".toByteArray())
            putInt(36 + dataSize)
            put("WAVE".toByteArray())
            put("fmt ".toByteArray())
            putInt(16)
            putShort(1)
            putShort(1)
            putInt(sampleRate)
            putInt(sampleRate * 2)
            putShort(2)
            putShort(16)
            put("data".toByteArray())
            putInt(dataSize)
        }
        val body = ByteBuffer.allocate(dataSize).order(ByteOrder.LITTLE_ENDIAN)
        samples.forEach { body.putShort(it) }
        FileOutputStream(file).use { out ->
            out.write(header.array())
            out.write(body.array())
        }
    }
}
