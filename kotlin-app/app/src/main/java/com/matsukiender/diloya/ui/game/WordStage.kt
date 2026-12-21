package com.matsukiender.diloya.ui.game

import com.matsukiender.diloya.i18n.t
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.matsukiender.diloya.data.Word
import com.matsukiender.diloya.ui.DiloColors
import com.matsukiender.diloya.ui.Fredoka
import com.matsukiender.diloya.ui.LocalMotion
import com.matsukiender.diloya.ui.Motion
import com.matsukiender.diloya.ui.drawBoxShadow
import com.matsukiender.diloya.ui.textShadow
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

enum class Exit { CORRECT, SKIP, FADE }

class StageCard(val id: Int, val text: String, val image: String? = null) {
    var exit by mutableStateOf<Exit?>(null)
}

/** Las tarjetas en escena: la que sale y la que entra pueden convivir. */
class WordStageState {
    val cards = mutableStateListOf<StageCard>()
    private var next = 0

    /** show() de word-stage.js: saca la tarjeta actual y pone [word]. */
    fun show(word: Word?, exit: Exit = Exit.FADE) {
        cards.lastOrNull { it.exit == null }?.exit = exit
        if (word != null) cards.add(StageCard(next++, word.shown, word.image))
    }
}

/** Escala de letra según el largo del texto (fontScale de word-stage.js). */
private fun fontScale(text: String): Float = when {
    text.length > 40 -> 0.5f
    text.length > 26 -> 0.62f
    text.length > 16 -> 0.78f
    else -> 1f
}

private fun ease(t: Float) = Motion.EaseInOut.transform(t.coerceIn(0f, 1f))

/** .stage con sus .word-card de cristal. */
@Composable
fun WordStage(state: WordStageState, modifier: Modifier = Modifier, images: Map<String, ImageBitmap> = emptyMap()) {
    BoxWithConstraints(modifier, contentAlignment = Alignment.Center) {
        val screenW = maxWidth
        val vmin = min(maxWidth.value, maxHeight.value)
        val cardW = minOf(screenW * 0.86f, 900.dp)
        val minH = maxHeight * 0.52f
        val baseSize = (vmin * 0.11f).coerceIn(41.6f, 102.4f)
        for (card in state.cards) {
            key(card.id) {
                WordCard(card, card.image?.let { images[it] }, cardW, minH, baseSize) { state.cards.remove(card) }
            }
        }
    }
}

@Composable
private fun WordCard(card: StageCard, image: ImageBitmap?, width: androidx.compose.ui.unit.Dp, minHeight: androidx.compose.ui.unit.Dp, baseSize: Float, onGone: () -> Unit) {
    val motion = LocalMotion.current
    val enter = remember { Animatable(if (motion) 0f else 1f) }
    val leave = remember { Animatable(0f) }
    LaunchedEffect(Unit) { if (motion) enter.animateTo(1f, tween(520, easing = Motion.EaseSpring)) }
    val exit = card.exit
    LaunchedEffect(exit) {
        if (exit == null) return@LaunchedEffect
        if (motion) {
            val ms = when (exit) { Exit.CORRECT -> 480; Exit.SKIP -> 440; Exit.FADE -> 300 }
            leave.animateTo(1f, tween(ms, easing = LinearEasing))
        }
        onGone()
    }
    val shape = RoundedCornerShape(34.dp)
    Box(
        Modifier.width(width).heightIn(min = minHeight)
            .graphicsLayer {
                cameraDistance = 1200.dp.toPx()
                val e = enter.value
                var a = e.coerceIn(0f, 1f)
                var ty = 40.dp.toPx() * (1f - e)
                var tx = 0f
                var rx = -35f * (1f - e)
                var rz = 0f
                var s = 0.85f + 0.15f * e
                val p = leave.value
                when (exit) {
                    Exit.CORRECT -> if (p < 0.3f) {
                        s *= 1f + 0.06f * ease(p / 0.3f)
                    } else {
                        val q = ease((p - 0.3f) / 0.7f)
                        a *= 1f - q
                        ty += -0.7f * size.height * q
                        rx += 40f * q
                        s *= 1.06f + (0.8f - 1.06f) * q
                    }
                    Exit.SKIP -> {
                        val q = ease(p)
                        a *= 1f - q; tx = -0.6f * size.width * q; rz = -12f * q; s *= 1f - 0.15f * q
                    }
                    Exit.FADE -> {
                        val q = Motion.Ease.transform(p)
                        a *= 1f - q; s *= 1f - 0.1f * q
                    }
                    null -> Unit
                }
                alpha = a; translationX = tx; translationY = ty; rotationX = rx; rotationZ = rz
                scaleX = s; scaleY = s
            }
            .drawBehind {
                val r = 34.dp.toPx()
                // 0 30px 60px -20px rgb(0 0 0 / .5)
                drawBoxShadow(Color.Black.copy(alpha = 0.5f), 30.dp.toPx(), 60.dp.toPx(), (-20).dp.toPx(), r)
                if (exit == Exit.CORRECT) {
                    val p = leave.value
                    val ring = if (p < 0.3f) ease(p / 0.3f) else 1f - ease((p - 0.3f) / 0.7f)
                    if (ring > 0f) {
                        drawBoxShadow(DiloColors.Success.copy(alpha = ring), 0f, 60.dp.toPx(), 0f, r)
                        val g = 6.dp.toPx() * ring
                        drawRoundRect(
                            DiloColors.Success.copy(alpha = ring), Offset(-g, -g), Size(size.width + 2 * g, size.height + 2 * g),
                            CornerRadius(r + g),
                        )
                    }
                }
            }
            .clip(shape)
            .background(Color.White.copy(alpha = 0.14f))
            .border(1.dp, Color.White.copy(alpha = 0.28f), shape)
            .drawWithContent {
                drawContent()
                // inset 0 1px 0 rgb(255 255 255 / .4)
                val r = 34.dp.toPx()
                val outer = Path().apply { addRoundRect(RoundRect(0f, 0f, size.width, size.height, CornerRadius(r))) }
                val inner = Path().apply { addRoundRect(RoundRect(0f, 1.dp.toPx(), size.width, size.height + 1.dp.toPx(), CornerRadius(r))) }
                drawPath(Path().apply { op(outer, inner, PathOperation.Difference) }, Color.White.copy(alpha = 0.4f))
            }
            .padding(horizontal = 32.dp, vertical = 24.dp),
        contentAlignment = Alignment.Center,
    ) {
        // Con imagen: la imagen a la izquierda y la palabra a la derecha, más chica.
        val size = baseSize * fontScale(card.text) * (if (image != null) 0.8f else 1f)
        if (image != null) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(24.dp)) {
                val imgShape = RoundedCornerShape(18.dp)
                Image(
                    image, contentDescription = null, contentScale = ContentScale.Fit,
                    modifier = Modifier.height(minHeight - 64.dp)
                        .aspectRatio(image.width.toFloat() / image.height.coerceAtLeast(1))
                        .clip(imgShape).border(1.dp, Color.White.copy(alpha = 0.28f), imgShape),
                )
                WordText(card.text, size, Modifier.weight(1f))
            }
        } else {
            WordText(card.text, size)
        }
    }
}

@Composable
private fun WordText(text: String, size: Float, modifier: Modifier = Modifier) {
        Text(
            text,
            modifier = modifier,
            style = TextStyle(
                fontFamily = Fredoka,
                shadow = textShadow(Color.Black.copy(alpha = 0.35f), 4.dp, 24.dp),
                lineBreak = LineBreak.Heading,
            ),
            fontWeight = FontWeight.Bold, fontSize = size.sp, lineHeight = (size * 1.05f).sp,
            letterSpacing = (-0.01).em, textAlign = TextAlign.Center, color = DiloColors.Text,
        )
}

/** .flash correct / skip: destello de color a pantalla completa con el texto. */
@Composable
fun FlashLayer(correct: Int, skip: Int, modifier: Modifier = Modifier) {
    Box(modifier.fillMaxSize()) {
        Flash(correct, t("¡Correcto!", "Correct!"), Color(31, 224, 160).copy(alpha = 0.85f), Color(0, 160, 110).copy(alpha = 0.9f))
        Flash(skip, t("¡Paso!", "Pass!"), Color(255, 176, 32).copy(alpha = 0.85f), Color(220, 110, 0).copy(alpha = 0.9f))
    }
}

private val FlashEasing = com.matsukiender.diloya.ui.CssCubic(0.3f, 0f, 0.6f, 1f)

@Composable
private fun Flash(trigger: Int, text: String, inner: Color, outer: Color) {
    if (trigger == 0) return
    val p = remember(trigger) { Animatable(0f) }
    val t = remember(trigger) { Animatable(0f) }
    LaunchedEffect(trigger) { p.animateTo(1f, tween(560, easing = FlashEasing)) }
    LaunchedEffect(trigger) { t.animateTo(1f, tween(520, easing = Motion.EaseSpring)) }
    if (p.value >= 1f) return
    BoxWithConstraints(
        Modifier.fillMaxSize()
            .graphicsLayer { alpha = 0.95f * (1f - p.value) }
            .drawBehind {
                // radial-gradient(circle, …): círculo hasta la esquina más lejana
                val r = kotlin.math.hypot(size.width / 2f, size.height / 2f)
                drawRect(Brush.radialGradient(listOf(inner, outer), center = Offset(size.width / 2f, size.height / 2f), radius = r))
            },
        contentAlignment = Alignment.Center,
    ) {
        val vmin = min(maxWidth.value, maxHeight.value)
        val fs = (vmin * 0.16f).coerceIn(48f, 128f)
        Text(
            text,
            style = TextStyle(fontFamily = Fredoka, shadow = textShadow(Color.Black.copy(alpha = 0.25f), 6.dp, 30.dp)),
            fontWeight = FontWeight.Bold, fontSize = fs.sp, color = DiloColors.Text,
            modifier = Modifier.graphicsLayer {
                // flash-text: 0.4 y -8° → 1.1 y 2° → 1
                val v = t.value
                val (s, r) = if (v < 0.5f) (0.4f + 0.7f * v / 0.5f) to (-8f + 10f * v / 0.5f)
                else (1.1f - 0.1f * (v - 0.5f) / 0.5f) to (2f - 2f * (v - 0.5f) / 0.5f)
                scaleX = s; scaleY = s; rotationZ = r
            },
        )
    }
}

private class Particle(val dx: Float, val dy: Float, val color: Color, val scale: Float)

private val PARTICLE_COLORS = listOf(Color(0xFF1FE0A0), Color.White, Color(0xFFFFD34D), Color(0xFF7CF3FF), Color(0xFFFF9A3D))

/** burst() de effects/particles.js: 18 cuadritos que salen del centro. */
@Composable
fun ParticleBurst(trigger: Int, modifier: Modifier = Modifier) {
    if (trigger == 0 || !LocalMotion.current) return
    val parts = remember(trigger) {
        List(18) { i ->
            val angle = (Math.PI * 2 * i / 18 + Random.nextDouble() * 0.4)
            val dist = 120 + Random.nextDouble() * 160
            Particle((cos(angle) * dist).toFloat(), (sin(angle) * dist).toFloat(), PARTICLE_COLORS[i % 5], 0.6f + Random.nextFloat() * 0.8f)
        }
    }
    val p = remember(trigger) { Animatable(0f) }
    LaunchedEffect(trigger) { p.animateTo(1f, tween(750, easing = Motion.EaseOut)) }
    if (p.value >= 1f) return
    Canvas(modifier.fillMaxSize()) {
        val v = p.value
        val cx = size.width / 2f
        val cy = size.height * 0.55f
        val half = 6.dp.toPx()
        for (pt in parts) {
            val x = cx + pt.dx * density * v
            val y = cy + pt.dy * density * v
            val s = pt.scale * (1f - v)
            if (s <= 0f) continue
            rotate(240f * v, pivot = Offset(x, y)) {
                drawRoundRect(
                    pt.color.copy(alpha = 1f - v), Offset(x - half * s, y - half * s), Size(2 * half * s, 2 * half * s),
                    CornerRadius(3.dp.toPx() * s),
                )
            }
        }
    }
}

