package com.matsukiender.diloya.ui.home

import com.matsukiender.diloya.i18n.wordsCount
import com.matsukiender.diloya.i18n.t
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.matsukiender.diloya.data.Deck
import com.matsukiender.diloya.ui.BodyStyle
import com.matsukiender.diloya.ui.DiloColors
import com.matsukiender.diloya.ui.DiloShapes
import com.matsukiender.diloya.ui.Fredoka
import com.matsukiender.diloya.ui.LocalMotion
import com.matsukiender.diloya.ui.Motion
import com.matsukiender.diloya.ui.deckBrush
import com.matsukiender.diloya.ui.pressScale
import com.matsukiender.diloya.ui.shadowMd
import com.matsukiender.diloya.ui.textShadow
import kotlin.math.hypot

/**
 * Entrada card-in con retraso escalonado, medida desde [startMs] (el momento
 * en que se dibujó la lista), como en la web: las tarjetas que se ven al
 * desplazar ya terminaron su animación y no la repiten tarde.
 */
fun Modifier.cardInAt(startMs: Long, delayMs: Int): Modifier = composed {
    val motion = LocalMotion.current
    val duration = 560f
    val initial = remember(startMs) {
        if (!motion) 1f else ((System.currentTimeMillis() - startMs - delayMs) / duration).coerceIn(0f, 1f)
    }
    val f = remember(startMs) { Animatable(initial) }
    LaunchedEffect(startMs) {
        if (f.value >= 1f) return@LaunchedEffect
        val wait = startMs + delayMs - System.currentTimeMillis()
        if (wait > 0) kotlinx.coroutines.delay(wait)
        f.animateTo(1f, tween(((1f - f.value) * duration).toInt().coerceAtLeast(1), easing = LinearEasing))
    }
    graphicsLayer {
        val v = Motion.EaseSpring.transform(f.value)
        alpha = v.coerceIn(0f, 1f)
        translationY = 26.dp.toPx() * (1f - v)
        val s = 0.92f + 0.08f * v
        scaleX = s; scaleY = s
    }
}

/** <deck-card>: degradado del mazo, brillo, viñeta, ícono, nombre y estrella. */
@Composable
fun DeckCard(
    deck: Deck,
    favorite: Boolean,
    onOpen: () -> Unit,
    onToggleFavorite: () -> Unit,
    onEdit: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(DiloShapes.RadiusLg)
    val brush = remember(deck.id, deck.colorA, deck.colorB) { deckBrush(deck) }
    Box(
        modifier.fillMaxWidth().aspectRatio(1f / 1.08f)
            .pressScale(0.95f, durationMs = 120, onClick = onOpen)
            .shadowMd(DiloShapes.RadiusLg)
            .clip(shape)
            .background(brush)
            .drawWithContent {
                // ::before — radial-gradient(circle at 30% 0%, blanco .35, transparent 55%), opacity .55
                val c = Offset(size.width * 0.3f, 0f)
                val r = hypot(size.width * 0.7f, size.height)
                drawRect(
                    Brush.radialGradient(
                        0f to Color.White.copy(alpha = 0.35f * 0.55f), 0.55f to Color.Transparent,
                        center = c, radius = r,
                    ),
                )
                // ::after — viñeta inferior desde el 45 %
                val top = size.height * 0.45f
                drawRect(
                    Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.38f)), startY = top, endY = size.height),
                    topLeft = Offset(0f, top),
                )
                drawContent()
                // inset 0 1px 0 rgb(255 255 255 / .25): filo claro arriba
                val rr = DiloShapes.RadiusLg.toPx()
                val outer = Path().apply { addRoundRect(RoundRect(0f, 0f, size.width, size.height, CornerRadius(rr))) }
                val inner = Path().apply { addRoundRect(RoundRect(0f, 1.dp.toPx(), size.width, size.height + 1.dp.toPx(), CornerRadius(rr))) }
                val edge = Path().apply { op(outer, inner, PathOperation.Difference) }
                drawPath(edge, Color.White.copy(alpha = 0.25f))
            }
            .then("${deck.title}, ${wordsCount(deck.words.size)}".let { l -> Modifier.semantics { role = Role.Button; contentDescription = l } }),
    ) {
        Column(Modifier.fillMaxSize().padding(14.dp)) {
            Text(
                deck.icon.ifEmpty { "🃏" },
                style = TextStyle(shadow = textShadow(Color.Black.copy(alpha = 0.3f), 6.dp, 10.dp), lineHeightStyle = TightLine),
                fontSize = 45.3.sp, lineHeight = 45.3.sp,
            )
            Box(Modifier.weight(1f))
            Text(
                deck.title,
                style = TextStyle(fontFamily = Fredoka, shadow = textShadow(Color.Black.copy(alpha = 0.3f), 2.dp, 8.dp)),
                fontWeight = FontWeight.Bold, fontSize = 17.92.sp, lineHeight = 19.7.sp, color = DiloColors.Text,
            )
            Text(
                wordsCount(deck.words.size),
                style = BodyStyle, fontSize = 12.sp, fontWeight = FontWeight.SemiBold,
                color = DiloColors.Text.copy(alpha = 0.85f), modifier = Modifier.padding(top = 3.dp),
            )
        }
        FavoriteStar(favorite, onToggleFavorite, Modifier.align(Alignment.TopEnd).padding(top = 10.dp, end = 10.dp))
        if (onEdit != null) {
            CircleBtn(Modifier.align(Alignment.TopEnd).padding(top = 10.dp, end = 50.dp), t("Editar mazo", "Edit deck"), onEdit) {
                Text("✏️", fontSize = 14.4.sp)
            }
        }
    }
}

@Composable
private fun CircleBtn(modifier: Modifier, label: String, onClick: () -> Unit, content: @Composable () -> Unit) {
    Box(
        modifier.pressScale(0.85f, onClick = onClick).size(34.dp).clip(CircleShape)
            .background(Color.Black.copy(alpha = 0.18f))
            .semantics { contentDescription = label; role = Role.Button },
        contentAlignment = Alignment.Center,
    ) { content() }
}

/** .fav: ☆ / ★ dorada con el salto fav-pop. */
@Composable
private fun FavoriteStar(active: Boolean, onToggle: () -> Unit, modifier: Modifier) {
    var pops by remember { mutableIntStateOf(0) }
    val pop = remember { Animatable(0f) }
    LaunchedEffect(pops) {
        if (pops > 0) { pop.snapTo(0f); pop.animateTo(1f, tween(480, easing = Motion.EaseSpring)) }
    }
    val bg by animateColorAsState(Color.Black.copy(alpha = if (active) 0.28f else 0.18f), tween(Motion.FAST), label = "favbg")
    Box(
        modifier
            .pressScale(0.85f) { pops++; onToggle() }
            .graphicsLayer {
                // fav-pop: 1 → 1.5 y -12° al 40 % → 1
                val v = pop.value
                val (s, r) = if (v < 0.4f) (1f + 0.5f * v / 0.4f) to (-12f * v / 0.4f)
                else (1.5f - 0.5f * (v - 0.4f) / 0.6f) to (-12f + 12f * (v - 0.4f) / 0.6f)
                if (pops > 0) { scaleX = s; scaleY = s; rotationZ = r }
            }
            .size(34.dp).clip(CircleShape).background(bg)
            .then((if (active) t("Quitar de favoritos", "Remove from favorites") else t("Agregar a favoritos", "Add to favorites")).let { l -> Modifier.semantics { contentDescription = l; role = Role.Button } }),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            if (active) "★" else "☆", style = BodyStyle, fontSize = 16.8.sp,
            color = if (active) DiloColors.Gold else Color.White.copy(alpha = 0.85f),
        )
    }
}
