package com.example.hardware

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager

class DiceHapticEngine(context: Context) {

    private val vibrator: Vibrator? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        val manager = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
        manager?.defaultVibrator
    } else {
        @Suppress("DEPRECATION")
        context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
    }

    fun tapPickup() = vibrateOneShot(durationMs = 14L, amplitude = 95)

    fun tapRattle() = vibrateOneShot(durationMs = 10L, amplitude = 75)

    fun tapCollision(intensity: Float = 0.6f) {
        val amp = (55 + intensity.coerceIn(0f, 1f) * 140).toInt().coerceIn(30, 230)
        vibrateOneShot(durationMs = 12L, amplitude = amp)
    }

    fun tapLanding(massMultiplier: Float = 1.0f) {
        val dur = (18L * massMultiplier.coerceIn(0.6f, 1.8f)).toLong().coerceIn(12L, 40L)
        val amp = (110 * massMultiplier.coerceIn(0.6f, 1.6f)).toInt().coerceIn(70, 240)
        vibrateOneShot(durationMs = dur, amplitude = amp)
    }

    fun tapCookIgnite() {
        if (vibrator == null || !vibrator.hasVibrator()) return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val timings = longArrayOf(0, 18, 28, 24)
            val amps = intArrayOf(0, 140, 0, 220)
            vibrator.vibrate(VibrationEffect.createWaveform(timings, amps, -1))
        } else {
            @Suppress("DEPRECATION")
            vibrator.vibrate(35L)
        }
    }

    fun tapCancelSnap() = vibrateOneShot(durationMs = 20L, amplitude = 140)

    fun tapCriticalMax() {
        if (vibrator == null || !vibrator.hasVibrator()) return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val timings = longArrayOf(0, 16, 35, 30)
            val amps = intArrayOf(0, 160, 0, 240)
            vibrator.vibrate(VibrationEffect.createWaveform(timings, amps, -1))
        } else {
            @Suppress("DEPRECATION")
            vibrator.vibrate(40L)
        }
    }

    private fun vibrateOneShot(durationMs: Long, amplitude: Int) {
        val v = vibrator ?: return
        if (!v.hasVibrator()) return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            v.vibrate(VibrationEffect.createOneShot(durationMs, amplitude.coerceIn(1, 255)))
        } else {
            @Suppress("DEPRECATION")
            v.vibrate(durationMs)
        }
    }
}
