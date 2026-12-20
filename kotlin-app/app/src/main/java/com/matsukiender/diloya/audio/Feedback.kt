package com.matsukiender.diloya.audio

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import com.matsukiender.diloya.data.Settings
import kotlin.concurrent.thread

/**
 * js/services/feedback.js: sonido + vibración por evento,
 * respetando los interruptores de Ajustes.
 */
class Feedback(context: Context, private val settings: () -> Settings) {
    private val vibrator: Vibrator? = if (Build.VERSION.SDK_INT >= 31) {
        (context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager)?.defaultVibrator
    } else {
        @Suppress("DEPRECATION")
        context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
    }

    init {
        thread(name = "sonidos", isDaemon = true) { SoundBank.prepare() }
    }

    fun correct() { sound("correct"); buzz(90) }
    fun skip() { sound("skip"); buzz(40, 50, 40) }
    fun tick(final: Boolean = false) { sound(if (final) "tickFinal" else "tick"); buzz(if (final) 180 else 60) }
    fun warning() { sound("warning"); buzz(90, 70, 90, 70, 90) }
    fun timesUp() { sound("timesUp"); buzz(500) }
    fun fanfare() { sound("fanfare") }
    fun tap() { buzz(20) }

    private fun sound(name: String) { if (settings().soundEnabled) SoundBank.play(name) }

    /** navigator.vibrate(): un número o un patrón vibra-pausa-vibra… */
    private fun buzz(vararg pattern: Long) {
        if (!settings().vibrationEnabled) return
        val v = vibrator ?: return
        runCatching {
            if (Build.VERSION.SDK_INT >= 26) {
                val effect = if (pattern.size == 1) {
                    VibrationEffect.createOneShot(pattern[0], VibrationEffect.DEFAULT_AMPLITUDE)
                } else {
                    VibrationEffect.createWaveform(longArrayOf(0L) + pattern, -1)
                }
                v.vibrate(effect)
            } else {
                @Suppress("DEPRECATION")
                if (pattern.size == 1) v.vibrate(pattern[0]) else v.vibrate(longArrayOf(0L) + pattern, -1)
            }
        }
    }

    private fun buzz(ms: Int) = buzz(ms.toLong())
    private fun buzz(vararg ms: Int) = buzz(*ms.map { it.toLong() }.toLongArray())
}
