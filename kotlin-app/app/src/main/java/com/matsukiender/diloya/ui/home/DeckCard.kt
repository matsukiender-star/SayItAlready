package com.matsukiender.diloya.ui.home

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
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
import com.matsukiender.diloya.ui.DiloColors
import com.matsukiender.diloya.ui.Fredoka
import com.matsukiender.diloya.ui.deckBrush
import com.matsukiender.diloya.ui.pressClick
import kotlinx.coroutines.delay

/**
 * Tarjeta de mazo como la 2.0.0: degradado del mazo, brillo arriba,
 * viñeta abajo para leer el nombre y estrella de favorito.
 * [enterDelayMs] >= 0 hace la entrada con rebote; -1 la muestra quieta
 * (ya entró antes o los efectos están apagados), así no parpadea al volver.
 */
@Composable
fun DeckCard(
    deck: Deck,
    favorite: Boolean,
    enterDelayMs: Int,
    onOpen: () -> Unit,
    onToggleFavorite: () -> Unit,
) {
    val shape = RoundedCornerShape(28.dp)
    val enter = remember { Animatable(if (enterDelayMs >= 0) 0f else 1f) }
    LaunchedEffect(Unit) {
        if (enterDelayMs >= 0) {
            delay(enterDelayMs.toLong())
            enter.animateTo(1f, spring(dampingRatio = 0.62f, stiffness = Spring.StiffnessLow))
        }
    }
    Box(
        Modifier.fillMaxWidth().aspectRatio(1f / 1.08f)
            .graphicsLayer {
                val v = enter.value
                alpha = v.coerceIn(0f, 1f)
                val s = 0.86f + 0.14f * v
                scaleX = s; scaleY = s
                translationY = (1f - v) * 24.dp.toPx()
            }
            .shadow(10.dp, shape)
            .clip(shape)
            .background(deckBrush(deck))
            .drawWithContent {
                // brillo arriba a la izquierda, como el ::before de la 2.0.0
                drawRect(
                    Brush.radialGradient(
                        listOf(Color.White.copy(alpha = 0.22f), Color.Transparent),
                        center = Offset(size.width * 0.3f, 0f), radius = size.maxDimension * 0.6f,
                    )
                )
                // viñeta inferior para que el nombre se lea
                drawRect(
                    Brush.verticalGradient(
                        listOf(Color.Transparent, Color.Black.copy(alpha = 0.38f)),
                        startY = size.height * 0.45f, endY = size.height,
                    )
                )
                drawContent()
            }
            .pressClick(0.95f, onOpen)
            .semantics { role = Role.Button; contentDescription = "Mazo ${deck.name}" },
    ) {
        Text(
            deck.icon, fontSize = 44.sp,
            modifier = Modifier.align(Alignment.TopStart).padding(14.dp),
        )
        Column(Modifier.align(Alignment.BottomStart).padding(14.dp)) {
            Text(
                deck.name, color = Color.White, fontFamily = Fredoka, fontWeight = FontWeight.Bold,
                fontSize = 18.sp, lineHeight = 20.sp,
                style = TextStyle(shadow = Shadow(Color.Black.copy(alpha = 0.3f), Offset(0f, 2f), 8f)),
            )
            Text(
                "${deck.words.size} palabras", color = Color.White.copy(alpha = 0.85f),
                fontSize = 12.sp, fontWeight = FontWeight.SemiBold,
            )
        }
        FavoriteStar(favorite, onToggleFavorite, Modifier.align(Alignment.TopEnd).padding(10.dp))
    }
}

@Composable
private fun FavoriteStar(active: Boolean, onToggle: () -> Unit, modifier: Modifier) {
    var pops by remember { mutableIntStateOf(0) }
    val pop = remember { Animatable(0f) }
    LaunchedEffect(pops) {
        if (pops > 0) {
            pop.snapTo(0f)
            pop.animateTo(1f, tween(480))
        }
    }
    Box(
        modifier.size(34.dp)
            .background(Color.Black.copy(alpha = if (active) 0.28f else 0.18f), CircleShape)
            .pressClick(0.85f) { pops++; onToggle() }
            .semantics {
                role = Role.Button
                contentDescription = if (active) "Quitar de favoritos" else "Agregar a favoritos"
            },
        contentAlignment = Alignment.Center,
    ) {
        Text(
            if (active) "★" else "☆",
            color = if (active) DiloColors.Gold else Color.White.copy(alpha = 0.85f),
            fontSize = 17.sp,
            modifier = Modifier.graphicsLayer {
                val p = pop.value
                val bump = if (p < 0.4f) p / 0.4f else (1f - p) / 0.6f
                scaleX = 1f + 0.5f * bump; scaleY = 1f + 0.5f * bump
                rotationZ = -12f * bump
            },
        )
    }
}
