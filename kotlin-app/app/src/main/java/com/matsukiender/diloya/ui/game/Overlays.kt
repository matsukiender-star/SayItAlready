package com.matsukiender.diloya.ui.game

import com.matsukiender.diloya.i18n.t
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.matsukiender.diloya.data.Deck
import com.matsukiender.diloya.ui.BodyStyle
import com.matsukiender.diloya.ui.DiloColors
import com.matsukiender.diloya.ui.Fredoka
import com.matsukiender.diloya.ui.Gradients
import com.matsukiender.diloya.ui.LocalMotion
import com.matsukiender.diloya.ui.LocalSafeArea
import com.matsukiender.diloya.ui.Motion
import com.matsukiender.diloya.ui.Pill
import com.matsukiender.diloya.ui.glow
import com.matsukiender.diloya.ui.pressScale
import com.matsukiender.diloya.ui.textShadow
import kotlin.math.min
import kotlinx.coroutines.launch
import androidx.compose.foundation.interaction.collectIsPressedAsState

/**
 * <game-countdown>: «¡Ponte el teléfono en la frente!», aro que se expande,
 * número que cae con rebote y la pista de controles abajo.
 */
@Composable
fun CountdownOverlay(
    deck: Deck,
    text: String,
    final: Boolean,
    tick: Int,
    hidden: Boolean,
    hint: String,
    title: String = t("¡Ponte el teléfono en la frente!", "Put the phone on your forehead!"),
    titleIcon: String = "📱",
) {
    val fade by animateFloatAsState(if (hidden) 0f else 1f, tween(360, easing = Motion.Ease), label = "cd")
    if (fade <= 0f && hidden) return
    val motion = LocalMotion.current
    val safe = LocalSafeArea.current
    val ring = remember { Animatable(1f) }
    val num = remember { Animatable(1f) }
    LaunchedEffect(tick) {
        if (tick > 0 && motion) {
            ring.snapTo(0f); num.snapTo(0f)
            kotlinx.coroutines.coroutineScope {
                launch { ring.animateTo(1f, tween(900, easing = Motion.EaseOut)) }
                launch { num.animateTo(1f, tween(900, easing = androidx.compose.animation.core.LinearEasing)) }
            }
        }
    }
    val phone = if (motion) rememberInfiniteTransition(label = "phone").animateFloat(
        0f, 1f, infiniteRepeatable(tween(900, easing = Motion.CssEaseInOut), RepeatMode.Reverse), label = "ph",
    ).value else 0f
    BoxWithConstraints(
        Modifier.fillMaxSize().graphicsLayer { alpha = fade }
            .background(com.matsukiender.diloya.ui.deckBrush(deck))
            .background(Color(6, 4, 18).copy(alpha = 0.35f))
            .clickable(remember { MutableInteractionSource() }, null) {},
        contentAlignment = Alignment.Center,
    ) {
        val vmin = min(maxWidth.value, maxHeight.value)
        Row(
            Modifier.align(Alignment.TopCenter).padding(top = 18.dp + safe.top),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                titleIcon, fontSize = 25.6.sp,
                modifier = Modifier.graphicsLayer { translationY = -6.dp.toPx() * phone; rotationZ = -12f * phone },
            )
            Text(title, style = BodyStyle, fontWeight = FontWeight.ExtraBold, fontSize = 18.4.sp)
        }
        // .countdown-ring: crece de 0.6 a 1.5 y se desvanece
        val ringSize = minOf(vmin * 0.48f, 260f).dp
        Box(
            Modifier.size(ringSize)
                .graphicsLayer {
                    val r = ring.value
                    val s = 0.6f + 0.9f * r
                    scaleX = s; scaleY = s
                    alpha = 1f - r
                }
                .border(6.dp, Color.White.copy(alpha = 0.85f), CircleShape),
        )
        // .countdown-num: count-pop
        val size = if (final) minOf(vmin * 0.30f, 160f) else minOf(vmin * 0.36f, 192f)
        Text(
            text,
            style = TextStyle(fontFamily = Fredoka, shadow = textShadow(Color.Black.copy(alpha = 0.35f), 10.dp, 40.dp)),
            fontWeight = FontWeight.Bold, fontSize = size.sp, lineHeight = size.sp,
            color = if (final) Color.White else DiloColors.Text,
            modifier = Modifier.graphicsLayer {
                val v = num.value
                // 0%: 2.2 y transparente · 35%: 0.92 · 60%: 1.04 · 100%: 1 (curva con rebote)
                fun e(t: Float) = Motion.EaseSpring.transform(t)
                val (s, a) = when {
                    v < 0.35f -> { val q = e(v / 0.35f); (2.2f + (0.92f - 2.2f) * q) to q.coerceIn(0f, 1f) }
                    v < 0.6f -> { val q = e((v - 0.35f) / 0.25f); (0.92f + 0.12f * q) to 1f }
                    else -> { val q = e((v - 0.6f) / 0.4f); (1.04f - 0.04f * q) to 1f }
                }
                scaleX = s; scaleY = s; alpha = a
            },
        )
        Text(
            hint, style = BodyStyle, fontWeight = FontWeight.Bold, fontSize = 16.sp, textAlign = TextAlign.Center,
            modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 18.dp + safe.bottom).graphicsLayer { alpha = 0.85f },
        )
    }
}

/** .pause-overlay: «Pausa» con Continuar y Salir al inicio. */
@Composable
fun PauseOverlay(visible: Boolean, onResume: () -> Unit, onQuit: () -> Unit) {
    val a by animateFloatAsState(if (visible) 1f else 0f, tween(Motion.DUR), label = "pause")
    val s by animateFloatAsState(if (visible) 1f else 0.9f, tween(Motion.SLOW, easing = Motion.EaseSpring), label = "pauseS")
    if (a <= 0f && !visible) return
    Box(
        Modifier.fillMaxSize().graphicsLayer { alpha = a }
            .background(Color(6, 4, 18).copy(alpha = 0.7f))
            .clickable(remember { MutableInteractionSource() }, null, enabled = visible) {},
        contentAlignment = Alignment.Center,
    ) {
        Column(
            Modifier.graphicsLayer { scaleX = s; scaleY = s },
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(t("Pausa", "Paused"), fontFamily = Fredoka, fontWeight = FontWeight.Bold, fontSize = 48.sp, color = DiloColors.Text)
            Text(
                t("Respira, el reloj está detenido.", "Take a breath, the clock is stopped."), style = BodyStyle, fontSize = 16.sp, color = DiloColors.TextMuted,
                modifier = Modifier.padding(bottom = 6.dp),
            )
            PauseBtn(t("▶ Continuar", "▶ Resume"), true, onResume)
            PauseBtn(t("Salir al inicio", "Back to home"), false, onQuit)
        }
    }
}

@Composable
private fun PauseBtn(text: String, primary: Boolean, onClick: () -> Unit) {
    Box(
        Modifier.pressScale(0.95f, onClick = onClick)
            .then(if (primary) Modifier.glow(999.dp).clip(Pill).background(Gradients.Brand) else Modifier.clip(Pill).background(Color.White.copy(alpha = 0.1f)))
            .widthIn(min = 240.dp).padding(horizontal = 24.dp, vertical = 14.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, style = BodyStyle, fontWeight = FontWeight.ExtraBold, fontSize = 17.6.sp, color = DiloColors.Text)
    }
}

/** .timesup-overlay: «¡Tiempo!» con degradado y salto. */
@OptIn(androidx.compose.ui.text.ExperimentalTextApi::class)
@Composable
fun TimesUpOverlay(visible: Boolean) {
    if (!visible) return
    val a = remember { Animatable(0f) }
    val p = remember { Animatable(0f) }
    LaunchedEffect(Unit) { a.animateTo(1f, tween(200)) }
    LaunchedEffect(Unit) { p.animateTo(1f, tween(900, easing = Motion.EaseSpring)) }
    BoxWithConstraints(
        Modifier.fillMaxSize().graphicsLayer { alpha = a.value }
            .background(Color(6, 4, 18).copy(alpha = 0.75f))
            .clickable(remember { MutableInteractionSource() }, null) {},
        contentAlignment = Alignment.Center,
    ) {
        val fs = minOf(min(maxWidth.value, maxHeight.value) * 0.22f, 144f)
        Text(
            t("¡Tiempo!", "Time's up!"),
            style = TextStyle(fontFamily = Fredoka, brush = Gradients.Brand),
            fontWeight = FontWeight.Bold, fontSize = fs.sp,
            modifier = Modifier.graphicsLayer {
                val v = p.value
                val (s, r) = if (v < 0.6f) (0.3f + 0.85f * v / 0.6f) to (-10f + 13f * v / 0.6f)
                else (1.15f - 0.15f * (v - 0.6f) / 0.4f) to (3f - 3f * (v - 0.6f) / 0.4f)
                scaleX = s; scaleY = s; rotationZ = r
            },
        )
    }
}

/** .tap-zones: mitades para pasar (izquierda) y acertar (derecha). */
@Composable
fun TapZones(onSkip: () -> Unit, onCorrect: () -> Unit) {
    val safe = LocalSafeArea.current
    Row(Modifier.fillMaxSize()) {
        TapZone(t("⏭ Pasar", "⏭ Pass"), Modifier.weight(1f), safe.bottom, onSkip)
        TapZone(t("✅ ¡Correcto!", "✅ Correct!"), Modifier.weight(1f), safe.bottom, onCorrect)
    }
}

@Composable
private fun TapZone(label: String, modifier: Modifier, bottom: androidx.compose.ui.unit.Dp, onClick: () -> Unit) {
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val skip = label.startsWith("⏭")
    Box(
        modifier.fillMaxSize()
            .then(
                // :active — degradado ámbar (pasar) o verde (acierto) desde el borde
                if (pressed) Modifier.background(
                    androidx.compose.ui.graphics.Brush.horizontalGradient(
                        if (skip) listOf(DiloColors.Skip.copy(alpha = 0.35f), Color.Transparent)
                        else listOf(Color.Transparent, DiloColors.Success.copy(alpha = 0.35f)),
                    ),
                ) else Modifier,
            )
            .clickable(source, null, onClick = onClick)
            .padding(bottom = 18.dp + bottom),
        contentAlignment = Alignment.BottomCenter,
    ) {
        Text(
            label, style = BodyStyle, fontWeight = FontWeight.ExtraBold, fontSize = 16.8.sp,
            modifier = Modifier.clip(Pill).background(Color.Black.copy(alpha = 0.25f)).padding(horizontal = 16.dp, vertical = 8.dp),
        )
    }
}

/** .swipe-hint con su vaivén. */
@Composable
fun SwipeHint(modifier: Modifier = Modifier) {
    val sway = if (LocalMotion.current) rememberInfiniteTransition(label = "sway").animateFloat(
        0f, 0f,
        infiniteRepeatable(androidx.compose.animation.core.keyframes {
            durationMillis = 2600
            0f at 0 using Motion.CssEaseInOut
            -10f at 650 using Motion.CssEaseInOut
            10f at 1950 using Motion.CssEaseInOut
            0f at 2600
        }),
        label = "s",
    ).value else 0f
    Text(
        t("⟵ Pasar · ¡Correcto! ⟶", "⟵ Pass · Correct! ⟶"), style = BodyStyle, fontWeight = FontWeight.Bold, fontSize = 15.2.sp,
        modifier = modifier.graphicsLayer { translationX = sway * density; alpha = 0.85f }
            .clip(Pill).background(Color.Black.copy(alpha = 0.25f)).padding(horizontal = 16.dp, vertical = 8.dp),
    )
}

/** .debug-overlay del giroscopio. */
@Composable
fun DebugOverlay(text: String, modifier: Modifier = Modifier) {
    Text(
        text, style = TextStyle(fontFamily = FontFamily.Monospace, fontSize = 11.sp, lineHeight = 15.4.sp, color = DiloColors.Text),
        modifier = modifier.clip(androidx.compose.foundation.shape.RoundedCornerShape(8.dp))
            .background(Color.Black.copy(alpha = 0.65f)).padding(horizontal = 10.dp, vertical = 6.dp),
    )
}

