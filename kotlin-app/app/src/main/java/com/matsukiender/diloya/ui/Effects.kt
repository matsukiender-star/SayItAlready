package com.matsukiender.diloya.ui

import android.provider.Settings
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/** true si Android tiene las animaciones apagadas. */
@Composable
fun animationsDisabled(): Boolean {
    val context = LocalContext.current
    return remember {
        Settings.Global.getFloat(
            context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f
        ) == 0f
    }
}

private data class Particle(
    val angle: Float, val speed: Float, val size: Float,
    val color: Color, val star: Boolean,
)

/**
 * Confeti y estrellas en un solo Canvas, con tope de piezas.
 * Sin desenfoque y sin capas a pantalla completa animadas.
 */
@Composable
fun ConfettiBurst(trigger: Int, enabled: Boolean, modifier: Modifier = Modifier) {
    if (!enabled || trigger == 0) return
    val particles = remember(trigger) {
        val colors = listOf(
            Color(0xFFFFC107), Color(0xFF4CAF50), Color(0xFF03A9F4),
            Color(0xFFE91E63), Color(0xFFFFFFFF),
        )
        List(60) {
            Particle(
                angle = Random.nextFloat() * 360f,
                speed = 0.25f + Random.nextFloat() * 0.75f,
                size = 6f + Random.nextFloat() * 10f,
                color = colors[it % colors.size],
                star = it % 3 == 0,
            )
        }
    }
    var progress by remember(trigger) { mutableFloatStateOf(0f) }
    LaunchedEffect(trigger) {
        val start = withFrameNanos { it }
        while (progress < 1f) {
            val now = withFrameNanos { it }
            progress = ((now - start) / 900_000_000f).coerceAtMost(1f)
        }
    }
    if (progress >= 1f) return
    Canvas(modifier) {
        val cx = size.width / 2f
        val cy = size.height / 2f
        val maxDist = size.minDimension * 0.45f
        particles.forEach { p ->
            val dist = maxDist * p.speed * progress
            val rad = Math.toRadians(p.angle.toDouble())
            val x = cx + (cos(rad) * dist).toFloat()
            val y = cy + (sin(rad) * dist).toFloat() + progress * progress * 120f
            val alpha = 1f - progress
            if (p.star) {
                drawLine(p.color.copy(alpha), Offset(x - p.size, y), Offset(x + p.size, y), 3f)
                drawLine(p.color.copy(alpha), Offset(x, y - p.size), Offset(x, y + p.size), 3f)
            } else {
                drawCircle(p.color.copy(alpha), p.size / 2f, Offset(x, y))
            }
        }
    }
}
