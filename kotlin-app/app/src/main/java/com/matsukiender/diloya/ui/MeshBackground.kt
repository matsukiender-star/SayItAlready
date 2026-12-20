package com.matsukiender.diloya.ui

import android.os.Build
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.drawscope.DrawScope

import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.max

/** Un radial-gradient(R R at x% y%, color, transparent 70%) del fondo. */
private class Blob(val x: Float, val y: Float, val rVmax: Float, val color: Color)

private val layerA = listOf(
    Blob(0.15f, 0.20f, 35f, Color(124, 92, 255).copy(alpha = 0.55f)),
    Blob(0.85f, 0.15f, 30f, Color(255, 61, 127).copy(alpha = 0.40f)),
)
private val layerB = listOf(
    Blob(0.70f, 0.85f, 32f, Color(255, 154, 61).copy(alpha = 0.32f)),
    Blob(0.20f, 0.90f, 28f, Color(31, 224, 160).copy(alpha = 0.18f)),
)

private fun DrawScope.drawBlobs(blobs: List<Blob>, vmax: Float) {
    for (b in blobs) {
        val center = Offset(size.width * b.x, size.height * b.y)
        val r = b.rVmax * vmax
        drawCircle(
            Brush.radialGradient(0f to b.color, 0.7f to b.color.copy(alpha = 0f), center = center, radius = r),
            radius = r, center = center,
        )
    }
}

/**
 * Fondo «mesh» de css/base.css: dos capas de manchones de color con
 * opacity 0.55 y blur(60px), que se mueven lento (22 s y 28 s, alternando).
 * El desenfoque se aplica a cada capa ya dibujada y lo que se anima es
 * solo su posición, así el GPU no vuelve a dibujar los degradados.
 * En Android 7 a 11 no hay desenfoque y se ven los degradados, ya suaves.
 */
@Composable
fun MeshBackground(
    animated: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    val motion = LocalMotion.current && animated
    val zero = remember { object : State<Float> { override val value = 0f } }
    val transition = if (motion) rememberInfiniteTransition(label = "mesh") else null
    val a = transition?.animateFloat(
        0f, 1f, infiniteRepeatable(tween(22_000, easing = Motion.EaseInOut), RepeatMode.Reverse), label = "a",
    ) ?: zero
    val b = transition?.animateFloat(
        0f, 1f, infiniteRepeatable(tween(28_000, easing = Motion.EaseInOut), RepeatMode.Reverse), label = "b",
    ) ?: zero
    Box(modifier.fillMaxSize().background(DiloColors.Bg)) {
        BoxWithConstraints(Modifier.fillMaxSize()) {
            val vmax: Dp = max(maxWidth.value, maxHeight.value).dp / 100f
            MeshLayer(layerA, vmax, maxWidth, maxHeight, a, 6f, 8f, 8f)
            MeshLayer(layerB, vmax, maxWidth, maxHeight, b, -8f, -5f, -6f)
        }
        content()
    }
}

@Composable
private fun BoxScope.MeshLayer(
    blobs: List<Blob>,
    vmax: Dp,
    width: Dp,
    height: Dp,
    t: State<Float>,
    toX: Float,
    toY: Float,
    toRot: Float,
) {
    // inset: -20vmax
    val grow = vmax * 20f
    Box(
        Modifier.align(androidx.compose.ui.Alignment.Center)
            .requiredSize(width + grow * 2f, height + grow * 2f)
            .graphicsLayer {
                val p = t.value
                translationX = toX * vmax.toPx() * p
                translationY = toY * vmax.toPx() * p
                rotationZ = toRot * p
            },
    ) {
        Box(
            Modifier.fillMaxSize()
                .graphicsLayer {
                    alpha = 0.55f
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                        val r = 60.dp.toPx()
                        renderEffect = BlurEffect(r, r, TileMode.Decal)
                    }
                }
                .drawBehind { drawBlobs(blobs, vmax.toPx()) },
        )
    }
}
