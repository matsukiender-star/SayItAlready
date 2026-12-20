package com.matsukiender.diloya.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.ln
import kotlin.math.exp
import kotlin.math.sin

private const val RATE = 44_100

private enum class Wave { SINE, TRIANGLE, SQUARE, SAWTOOTH }

private class Tone(val freq: Double, val dur: Double, val wave: Wave, val gain: Double, val delay: Double = 0.0)

/**
 * Los efectos de js/services/audio/sounds.js, sintetizados igual que con
 * Web Audio: osciladores con envolvente exponencial (sube en 12 ms y baja
 * hasta el final), sin archivos de audio. Cada sonido se genera una vez.
 */
object SoundBank {
    private val defs: Map<String, List<Tone>> = mapOf(
        "correct" to listOf(
            Tone(659.0, 0.09, Wave.TRIANGLE, 0.28),
            Tone(784.0, 0.09, Wave.TRIANGLE, 0.28, 0.08),
            Tone(1047.0, 0.18, Wave.TRIANGLE, 0.3, 0.16),
        ),
        "skip" to listOf(Tone(392.0, 0.11, Wave.SINE, 0.3), Tone(294.0, 0.16, Wave.SINE, 0.3, 0.11)),
        "tick" to listOf(Tone(587.0, 0.1, Wave.SQUARE, 0.12)),
        "tickFinal" to listOf(Tone(880.0, 0.25, Wave.SQUARE, 0.12)),
        "warning" to List(3) { Tone(880.0, 0.07, Wave.SQUARE, 0.16, it * 0.18) },
        "timesUp" to listOf(Tone(330.0, 0.22, Wave.SAWTOOTH, 0.18), Tone(220.0, 0.5, Wave.SAWTOOTH, 0.2, 0.2)),
        "fanfare" to listOf(523.0, 659.0, 784.0, 1047.0).mapIndexed { i, f -> Tone(f, 0.16, Wave.TRIANGLE, 0.22, i * 0.11) },
    )

    private val tracks = mutableMapOf<String, AudioTrack>()

    /** Genera los sonidos; llamar una vez fuera del hilo principal. */
    @Synchronized
    fun prepare() {
        if (tracks.isNotEmpty()) return
        for ((name, tones) in defs) runCatching { tracks[name] = build(render(tones)) }
    }

    @Synchronized
    fun play(name: String) {
        val t = tracks[name] ?: return
        runCatching {
            if (t.playState == AudioTrack.PLAYSTATE_PLAYING) t.stop()
            t.reloadStaticData()
            t.play()
        }
    }

    private fun render(tones: List<Tone>): ShortArray {
        val total = tones.maxOf { it.delay + it.dur + 0.02 }
        val buf = DoubleArray((total * RATE).toInt() + 1)
        for (t in tones) {
            val start = (t.delay * RATE).toInt()
            val n = ((t.dur + 0.02) * RATE).toInt()
            val attack = 0.012
            for (i in 0 until n) {
                val time = i.toDouble() / RATE
                // exponentialRampToValueAtTime de 0.0001 a gain y de vuelta a 0.0001
                val env = when {
                    time < attack -> 0.0001 * exp(ln(t.gain / 0.0001) * time / attack)
                    time < t.dur -> t.gain * exp(ln(0.0001 / t.gain) * (time - attack) / (t.dur - attack))
                    else -> 0.0001
                }
                val phase = t.freq * time
                val frac = phase - floor(phase)
                val s = when (t.wave) {
                    Wave.SINE -> sin(2 * PI * phase)
                    Wave.TRIANGLE -> 1 - 4 * abs(frac - 0.5)
                    Wave.SQUARE -> softSquare(phase)
                    Wave.SAWTOOTH -> softSaw(phase)
                }
                val idx = start + i
                if (idx < buf.size) buf[idx] += s * env
            }
        }
        return ShortArray(buf.size) { (buf[it].coerceIn(-1.0, 1.0) * Short.MAX_VALUE).toInt().toShort() }
    }

    // Formas de onda con pocos armónicos, como los osciladores de Web Audio (sin chirrido).
    private fun softSquare(phase: Double): Double {
        var s = 0.0
        var k = 1
        while (k <= 15) { s += sin(2 * PI * k * phase) / k; k += 2 }
        return s * 4 / PI
    }

    private fun softSaw(phase: Double): Double {
        var s = 0.0
        for (k in 1..12) s += (if (k % 2 == 0) -1 else 1) * sin(2 * PI * k * phase) / k
        return s * 2 / PI
    }

    private fun build(pcm: ShortArray): AudioTrack {
        val track = AudioTrack.Builder()
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_GAME)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build(),
            )
            .setAudioFormat(
                AudioFormat.Builder()
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .setSampleRate(RATE)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                    .build(),
            )
            .setTransferMode(AudioTrack.MODE_STATIC)
            .setBufferSizeInBytes(pcm.size * 2)
            .build()
        track.write(pcm, 0, pcm.size)
        return track
    }
}
