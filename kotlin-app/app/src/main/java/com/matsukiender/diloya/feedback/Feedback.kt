package com.matsukiender.diloya.feedback

import android.content.Context
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager

/** Vibración y tonos generados en el dispositivo, sin archivos de audio. */
class Feedback(context: Context) {
    private val vibrator: Vibrator? = if (Build.VERSION.SDK_INT >= 31) {
        (context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager)
            ?.defaultVibrator
    } else {
        @Suppress("DEPRECATION")
        context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
    }
    private val tones = ToneGenerator(AudioManager.STREAM_MUSIC, 60)

    fun correct() { buzz(80); tones.startTone(ToneGenerator.TONE_PROP_ACK, 150) }
    fun pass() { buzz(40); tones.startTone(ToneGenerator.TONE_PROP_NACK, 120) }
    fun tick() { tones.startTone(ToneGenerator.TONE_CDMA_PIP, 80) }
    fun finish() { buzz(200); tones.startTone(ToneGenerator.TONE_PROP_ACK, 400) }

    private fun buzz(ms: Long) {
        if (Build.VERSION.SDK_INT >= 26) {
            vibrator?.vibrate(VibrationEffect.createOneShot(ms, VibrationEffect.DEFAULT_AMPLITUDE))
        } else {
            @Suppress("DEPRECATION") vibrator?.vibrate(ms)
        }
    }
}
