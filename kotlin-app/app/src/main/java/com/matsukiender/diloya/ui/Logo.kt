package com.matsukiender.diloya.ui

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer

/**
 * icons/icon-nobg.svg dibujado con Canvas: burbuja blanca con «¡!» y rayitas.
 * [bob] activa @keyframes logo-bob (4 s) del encabezado; [glow] añade
 * el drop-shadow rosa del encabezado.
 */
@Composable
fun DiloLogo(modifier: Modifier = Modifier, bob: Boolean = false, glow: Boolean = false) {
    val t = if (bob) {
        rememberInfiniteTransition(label = "logo").animateFloat(
            0f, 1f, infiniteRepeatable(tween(2000, easing = Motion.EaseInOut), RepeatMode.Reverse),
            label = "bob",
        )
    } else null
    val ink = Brush.verticalGradient(listOf(DiloColors.Brand1, Color(0xFFFF7A45)), startY = -86f, endY = 74f)
    Canvas(
        modifier.graphicsLayer {
            val b = t?.value ?: 0f
            rotationZ = -6f + 10f * b
            translationY = -4f * density * b
        },
    ) {
        val k = size.minDimension / 512f
        scale(k, pivot = Offset.Zero) {
            translate(256f, 246f) {
                rotate(-8f, pivot = Offset.Zero) {
                    if (glow) {
                        // filter: drop-shadow(0 8px 18px rgb(255 61 127 / 0.45)) en px del logo
                        drawBoxShadow(
                            DiloColors.Brand1.copy(alpha = 0.45f), 8f * density / k, 18f * density / k, 0f, 56f,
                            Size(300f, 214f), Offset(-150f, -118f),
                        )
                    }
                    // <feDropShadow dy=14 stdDeviation=14 #2a0a3d 0.45>
                    drawBoxShadow(Color(0xFF2A0A3D).copy(alpha = 0.45f), 14f, 28f, 0f, 56f, Size(300f, 214f), Offset(-150f, -118f))
                    drawRoundRect(Color.White, Offset(-150f, -118f), Size(300f, 214f), CornerRadius(56f))
                    val tail = Path().apply { moveTo(-70f, 92f); lineTo(-24f, 92f); lineTo(-96f, 168f); close() }
                    drawPath(tail, Color.White)
                    drawRoundRect(ink, Offset(-62f, -14f), Size(34f, 88f), CornerRadius(14f))
                    drawCircle(ink, 19f, Offset(-45f, -48f))
                    drawRoundRect(ink, Offset(28f, -86f), Size(34f, 88f), CornerRadius(14f))
                    drawCircle(ink, 19f, Offset(45f, 36f))
                }
            }
            val ray = DiloColors.Brand2.copy(alpha = 0.9f)
            drawLine(ray, Offset(428f, 250f), Offset(470f, 236f), 22f, StrokeCap.Round)
            drawLine(ray, Offset(420f, 306f), Offset(462f, 318f), 22f, StrokeCap.Round)
            drawLine(ray, Offset(74f, 168f), Offset(40f, 140f), 22f, StrokeCap.Round)
        }
    }
}
