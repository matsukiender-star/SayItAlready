package com.matsukiender.diloya.sensor

import kotlin.math.atan2
import kotlin.math.sqrt

enum class TiltAction { CORRECT, PASS }

/** Datos de cada lectura para el modo depuración del giroscopio. */
data class TiltDebug(val angle: Double, val delta: Double, val center: Double, val threshold: Double, val state: String)

/**
 * js/services/sensors/tilt-detector.js con el vector de gravedad en lugar de
 * los ángulos del navegador (sin el salto de 90°). Centro calibrado con las
 * últimas 12 lecturas y limitado a 65-115, zona neutral al 55 % del umbral
 * y 600 ms de espera entre gestos.
 */
class TiltDetector(
    val thresholdDegrees: Double = 30.0,
    private val cooldownMs: Long = 600,
) {
    companion object {
        /** SENSITIVITY_DEGREES: baja 38, media 30, alta 23. */
        fun thresholdFor(sensitivity: String): Double = when (sensitivity) {
            "baja" -> 38.0
            "alta" -> 23.0
            else -> 30.0
        }
        const val NEUTRAL_RATIO = 0.55
        const val CENTER_MIN = 65.0
        const val CENTER_MAX = 115.0
        private const val MAX_READINGS = 12
    }

    var center: Double = 90.0
        private set
    private var armed = true
    private var lastActionMs: Long? = null
    private val readings = ArrayDeque<Double>()

    /** Guarda una lectura para calibrar (mientras corre la cuenta). */
    fun record(angle: Double) {
        readings.addLast(angle)
        if (readings.size > MAX_READINGS) readings.removeFirst()
    }

    /** Fija la posición neutral con el promedio de las lecturas recientes. */
    fun calibrateFromReadings() {
        if (readings.isNotEmpty()) calibrate(readings.average())
    }

    fun calibrate(angleDegrees: Double) {
        center = angleDegrees.coerceIn(CENTER_MIN, CENTER_MAX)
        armed = true
    }

    /** Ángulo del teléfono respecto a la vertical, 0 a 180. */
    fun angleFromGravity(x: Float, y: Float, z: Float): Double {
        val horizontal = sqrt((x * x + y * y).toDouble())
        return Math.toDegrees(atan2(horizontal, -z.toDouble()))
    }

    fun debug(angle: Double) = TiltDebug(angle, angle - center, center, thresholdDegrees, if (armed) "neutral" else "fired")

    fun onAngle(angleDegrees: Double, nowMs: Long): TiltAction? {
        val delta = angleDegrees - center
        if (kotlin.math.abs(delta) <= thresholdDegrees * NEUTRAL_RATIO) {
            val last = lastActionMs
            if (last == null || nowMs - last >= cooldownMs) armed = true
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
