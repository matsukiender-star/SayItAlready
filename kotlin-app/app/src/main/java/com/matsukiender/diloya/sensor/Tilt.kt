package com.matsukiender.diloya.sensor

import kotlin.math.atan2
import kotlin.math.sqrt

enum class TiltAction { CORRECT, PASS }

/**
 * Inclinación por vector de gravedad, sin ángulos del navegador.
 * El ángulo respecto a la vertical no tiene el salto de 90 grados
 * y funciona sin giroscopio. Centro calibrado 65-115, zona neutral
 * al 55 por ciento del umbral, espera de 600 ms entre gestos.
 */
class TiltDetector(
    val thresholdDegrees: Double = 30.0,
    private val cooldownMs: Long = 600,
) {
    companion object {
        val THRESHOLDS = listOf(38.0, 30.0, 23.0) // baja, media, alta
        const val NEUTRAL_RATIO = 0.55
        const val CENTER_MIN = 65.0
        const val CENTER_MAX = 115.0
    }

    var center: Double = 90.0
        private set
    private var armed = true
    private var lastActionMs: Long? = null

    fun calibrate(angleDegrees: Double) {
        center = angleDegrees.coerceIn(CENTER_MIN, CENTER_MAX)
        armed = true
    }

    /** Ángulo del teléfono respecto a la vertical, 0 a 180. */
    fun angleFromGravity(x: Float, y: Float, z: Float): Double {
        val horizontal = sqrt((x * x + y * y).toDouble())
        return Math.toDegrees(atan2(horizontal, -z.toDouble()))
    }

    fun onAngle(angleDegrees: Double, nowMs: Long): TiltAction? {
        val delta = angleDegrees - center
        if (kotlin.math.abs(delta) <= thresholdDegrees * NEUTRAL_RATIO) {
            armed = true
            return null
        }
        val last = lastActionMs
        if (!armed || (last != null && nowMs - last < cooldownMs)) return null
        return when {
            delta <= -thresholdDegrees -> fire(TiltAction.CORRECT, nowMs)
            delta >= thresholdDegrees -> fire(TiltAction.PASS, nowMs)
            else -> null
        }
    }

    private fun fire(action: TiltAction, nowMs: Long): TiltAction {
        armed = false
        lastActionMs = nowMs
        return action
    }
}
