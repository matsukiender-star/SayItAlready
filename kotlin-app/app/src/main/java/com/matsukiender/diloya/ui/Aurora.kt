package com.matsukiender.diloya.ui

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.background
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import android.os.Build
import kotlin.math.max

private class Orb(val x: Float, val y: Float, val r: Float, val color: Color, val dx: Float, val dy: Float)

// Los cuatro manchones de color del fondo de la 2.0.0 (css/base.css).
private val orbs = listOf(
    Orb(0.15f, 0.20f, 0.55f, Color(0xFF7C5CFF).copy(alpha = 0.42f), 0.10f, 0.08f),
    Orb(0.85f, 0.15f, 0.48f, Color(0xFFFF3D7F).copy(alpha = 0.30f), 0.08f, 0.10f),
    Orb(0.70f, 0.85f, 0.52f, Color(0xFFFF9A3D).copy(alpha = 0.24f), -0.10f, -0.06f),
    Orb(0.20f, 0.90f, 0.45f, Color(0xFF1FE0A0).copy(alpha = 0.14f), -0.08f, -0.05f),
)

private fun DrawScope.drawOrbs(t: Float) {
    val base = max(size.width, size.height)
    orbs.forEach { o ->
        val center = Offset(
            (o.x + o.dx * t) * size.width,
            (o.y + o.dy * t) * size.height,
        )
        val radius = o.r * base
        // El degradado radial ya se desvanece suave: no hace falta blur.
        drawCircle(
            Brush.radialGradient(
                0f to o.color, 0.45f to o.color.copy(alpha = o.color.alpha * 0.45f), 1f to Color.Transparent,
                center = center, radius = radius,
            ),
            radius = radius, center = center,
        )
    }
}

/**
 * Fondo con manchones de color como la 2.0.0.
 * En Android 12 o más se desenfoca de verdad con el GPU (RenderEffect),
 * que es mucho más barato que el blur del WebView. En Android 7 a 11 no
 * existe ese desenfoque y se ve el degradado radial, que ya es suave.
 * Con [animated] se mueve muy lento; el valor solo se lee al dibujar,
 * así que no recompone nada. En la partida va quieto y sin blur.
 */
@Composable
fun AuroraBackground(
    animated: Boolean,
    blurred: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    val t: State<Float> = if (animated) {
        rememberInfiniteTransition(label = "aurora").animateFloat(
            initialValue = 0f, targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(22_000, easing = LinearEasing), RepeatMode.Reverse),
            label = "drift",
        )
    } else {
        remember { object : State<Float> { override val value = 0f } }
    }
    val canBlur = blurred && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    Box(modifier.fillMaxSize().background(DiloColors.Bg)) {
        Box(
            Modifier.fillMaxSize()
                .graphicsLayer {
                    if (canBlur) {
                        val r = 60.dp.toPx()
                        renderEffect = BlurEffect(r, r, TileMode.Decal)
                    }
                }
                .drawBehind { drawOrbs(t.value) }
        )
        content()
    }
}
