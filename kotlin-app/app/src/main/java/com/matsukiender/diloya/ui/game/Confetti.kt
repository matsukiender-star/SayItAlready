package com.matsukiender.diloya.ui.game

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import com.matsukiender.diloya.ui.LocalMotion
import kotlin.math.PI
import kotlin.math.cos
import kotlin.random.Random

private val COLORS = listOf(
    Color(0xFFFF3D7F), Color(0xFFFF9A3D), Color(0xFFFFD34D), Color(0xFF1FE0A0),
    Color(0xFF7CF3FF), Color(0xFF7C5CFF), Color.White,
)

private class Piece(
    var x: Float, var y: Float, var vx: Float, var vy: Float,
    val w: Float, val h: Float, var rot: Float, val vr: Float, var tilt: Float,
    val color: Color, val circle: Boolean,
)

/**
 * effects/confetti.js: piezas que salen de los lados con gravedad y
 * arrastre, giran y se desvanecen al final (3.8 s). Mismas cuentas que en
 * el canvas, en px de CSS (dp), a 60 pasos por segundo.
 */
@Composable
fun ConfettiCanvas(count: Int, durationMs: Long = 3800) {
    if (!LocalMotion.current) return
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val pieces = remember(count) { spawn(count, maxWidth.value, maxHeight.value) }
        var t by remember { mutableLongStateOf(0L) }
        LaunchedEffect(count) {
            val start = withFrameMillis { it }
            var steps = 0L
            while (t < durationMs) {
                val now = withFrameMillis { it }
                // Avanza la física a 60 pasos por segundo, como requestAnimationFrame.
                val target = (now - start) * 60 / 1000
                while (steps < target) { pieces.forEach(::step); steps++ }
                t = now - start
            }
        }
        Canvas(Modifier.fillMaxSize()) {
            if (t >= durationMs) return@Canvas
            val d = density
            val fade = if (t > durationMs - 800) ((durationMs - t) / 800f).coerceAtLeast(0f) else 1f
            for (p in pieces) {
                translate(p.x * d, p.y * d) {
                    rotate(p.rot * 180f / PI.toFloat(), pivot = Offset.Zero) {
                        scale(1f, cos(p.tilt), pivot = Offset.Zero) {
                            val c = p.color.copy(alpha = fade)
                            if (p.circle) drawCircle(c, p.w / 2f * d, Offset.Zero)
                            else drawRect(c, Offset(-p.w / 2f * d, -p.h / 2f * d), Size(p.w * d, p.h * d))
                        }
                    }
                }
            }
        }
    }
}

private fun spawn(count: Int, w: Float, h: Float): List<Piece> = List(count) { i ->
    val left = i % 2 == 0
    Piece(
        x = if (left) w * 0.1f else w * 0.9f, y = h * 0.35f,
        vx = (if (left) 1 else -1) * (4 + Random.nextFloat() * 9), vy = -(9 + Random.nextFloat() * 12),
        w = 6 + Random.nextFloat() * 8, h = 8 + Random.nextFloat() * 10,
        rot = Random.nextFloat() * PI.toFloat(), vr = (Random.nextFloat() - 0.5f) * 0.35f, tilt = Random.nextFloat() * PI.toFloat(),
        color = COLORS[i % COLORS.size], circle = Random.nextFloat() < 0.3f,
    )
}

private fun step(p: Piece) {
    p.vx *= 0.985f
    p.vy = p.vy * 0.985f + 0.32f
    p.x += p.vx; p.y += p.vy
    p.rot += p.vr
    p.tilt += 0.08f
}
