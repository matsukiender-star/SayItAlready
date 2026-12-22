package com.matsukiender.diloya.ui.game

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.matsukiender.diloya.data.Deck
import com.matsukiender.diloya.ui.BodyStyle
import com.matsukiender.diloya.ui.DiloColors
import com.matsukiender.diloya.ui.Fredoka
import com.matsukiender.diloya.ui.LocalMotion
import com.matsukiender.diloya.ui.Motion
import com.matsukiender.diloya.ui.Pill
import com.matsukiender.diloya.ui.boxShadow
import com.matsukiender.diloya.ui.deckBrush
import com.matsukiender.diloya.ui.textShadow
import kotlin.math.sqrt

/**
 * .bg de la partida: degradado del mazo, brillo y sombra que se mueven
 * (14 s, alternando) y viñeta en los bordes.
 */
@Composable
fun GameBackground(deck: Deck, modifier: Modifier = Modifier) {
    val brush = remember(deck.id) { deckBrush(deck) }
    val motion = LocalMotion.current
    val t: Float = if (motion) rememberInfiniteTransition(label = "bg").animateFloat(
        0f, 1f, infiniteRepeatable(tween(14_000, easing = Motion.CssEaseInOut), RepeatMode.Reverse), label = "drift",
    ).value else 0f
    Box(
        modifier.fillMaxSize().background(brush).drawBehind {
            val w = size.width
            val h = size.height
            // ::before con inset -30 %: mide 1.6 veces la pantalla
            val ew = w * 1.6f
            val eh = h * 1.6f
            translate(ew * 0.08f * t, eh * 0.06f * t) {
                rotate(10f * t, pivot = Offset(w / 2f, h / 2f)) {
                    ellipseGlow(Offset(ew * 0.3f - w * 0.3f, eh * 0.3f - h * 0.3f), ew * 0.4f, eh * 0.5f, Color.White.copy(alpha = 0.22f))
                    ellipseGlow(Offset(ew * 0.75f - w * 0.3f, eh * 0.7f - h * 0.3f), ew * 0.4f, eh * 0.5f, Color.Black.copy(alpha = 0.25f))
                }
            }
            // ::after — radial-gradient(ellipse at center, transparent 40%, negro .45)
            val rx = w / 2f * sqrt(2f)
            val ry = h / 2f * sqrt(2f)
            scale(1f, ry / rx, pivot = Offset(w / 2f, h / 2f)) {
                drawRect(
                    Brush.radialGradient(
                        0.4f to Color.Transparent, 1f to Color.Black.copy(alpha = 0.45f),
                        center = Offset(w / 2f, h / 2f), radius = rx,
                    ),
                    topLeft = Offset(0f, h / 2f - rx), size = Size(w, rx * 2f),
                )
            }
        },
    )
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.ellipseGlow(c: Offset, rx: Float, ry: Float, color: Color) {
    scale(1f, ry / rx, pivot = c) {
        drawCircle(
            Brush.radialGradient(0f to color, 0.7f to color.copy(alpha = 0f), center = c, radius = rx),
            radius = rx, center = c,
        )
    }
}

/** .timer-bar: barra blanca con brillo; en los últimos segundos, roja. */
@Composable
fun TimerBar(fraction: () -> Float, warning: Boolean, modifier: Modifier = Modifier) {
    Box(modifier.fillMaxWidth().height(7.dp).background(Color.Black.copy(alpha = 0.25f))) {
        Box(
            Modifier.fillMaxSize()
                .graphicsLayer {
                    scaleX = fraction().coerceIn(0f, 1f)
                    transformOrigin = androidx.compose.ui.graphics.TransformOrigin(0f, 0.5f)
                }
                .boxShadow(
                    if (warning) DiloColors.Danger else Color.White.copy(alpha = 0.7f), 0.dp, if (warning) 18.dp else 16.dp, radius = 0.dp,
                )
                .background(
                    if (warning) Brush.horizontalGradient(listOf(DiloColors.Danger, Color(0xFFFF9A9A)))
                    else Brush.horizontalGradient(listOf(Color.White, Color.White.copy(alpha = 0.75f))),
                ),
        )
    }
}

/** .hud-pill: ⏱ o ✅ con número en Fredoka; [beat] y [bump] repiten sus saltos. */
@Composable
fun HudPill(icon: String, value: String, beat: Int, bump: Int, warning: Boolean, modifier: Modifier = Modifier) {
    val b = remember { Animatable(0f) }
    val u = remember { Animatable(0f) }
    LaunchedEffect(beat) { if (beat > 0) { b.snapTo(0f); b.animateTo(1f, tween(600, easing = Motion.EaseSpring)) } }
    LaunchedEffect(bump) { if (bump > 0) { u.snapTo(0f); u.animateTo(1f, tween(450, easing = Motion.EaseSpring)) } }
    val bumpPeak = if (u.value in 0.0001f..0.9999f) (if (u.value < 0.35f) u.value / 0.35f else 1f - (u.value - 0.35f) / 0.65f) else 0f
    val bg = when {
        bumpPeak > 0f -> androidx.compose.ui.graphics.lerp(Color.Black.copy(alpha = 0.28f), DiloColors.Success, bumpPeak)
        warning -> DiloColors.Danger
        else -> Color.Black.copy(alpha = 0.28f)
    }
    Row(
        modifier
            .graphicsLayer {
                val beatPeak = if (b.value in 0.0001f..0.9999f) (if (b.value < 0.3f) b.value / 0.3f else 1f - (b.value - 0.3f) / 0.7f) else 0f
                val s = 1f + 0.3f * beatPeak + 0.35f * bumpPeak
                scaleX = s; scaleY = s
                rotationZ = -6f * bumpPeak
            }
            .clip(Pill).background(bg)
            .widthIn(min = 78.dp).padding(horizontal = 14.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(icon, fontSize = 16.sp)
        Text(value, style = TextStyle(fontFamily = Fredoka, fontFeatureSettings = "tnum"), fontWeight = FontWeight.Bold, fontSize = 20.8.sp, color = DiloColors.Text)
    }
}

/** .hud-deck: ícono y nombre del mazo al centro del marcador. */
@Composable
fun HudDeck(deck: Deck, modifier: Modifier = Modifier) {
    Row(modifier.graphicsLayer { alpha = 0.9f }, horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(deck.icon.ifEmpty { "🃏" }, fontSize = 20.8.sp)
        Text(
            deck.title, style = BodyStyle.copy(shadow = textShadow(Color.Black.copy(alpha = 0.3f), 2.dp, 8.dp)),
            fontWeight = FontWeight.Bold, fontSize = 16.sp, maxLines = 1,
            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
        )
    }
}

/** .menu-btn: botón redondo de pausa con dos barras. */
@Composable
fun PauseButton(modifier: Modifier = Modifier) {
    Box(modifier.background(Color.Black.copy(alpha = 0.28f), androidx.compose.foundation.shape.CircleShape), contentAlignment = Alignment.Center) {
        Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            repeat(2) { Box(Modifier.padding(0.dp).clip(RoundedCornerShape(3.dp)).background(Color.White).size(5.dp, 18.dp)) }
        }
    }
}


/** Marco común: z-index fijo de cada capa del juego. */
@Composable
fun Layer(modifier: Modifier = Modifier, content: @Composable BoxScope.() -> Unit) = Box(modifier.fillMaxSize(), content = content)

