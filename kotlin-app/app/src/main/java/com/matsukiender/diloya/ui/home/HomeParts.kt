package com.matsukiender.diloya.ui.home

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.matsukiender.diloya.data.Category
import com.matsukiender.diloya.ui.DiloColors
import com.matsukiender.diloya.ui.Fredoka
import com.matsukiender.diloya.ui.glass
import com.matsukiender.diloya.ui.pressClick

/** Logo de la burbuja «¡!», dibujado como icons/icon-nobg.svg, sin imagen. */
@Composable
fun DiloLogo(effectsOn: Boolean, modifier: Modifier = Modifier) {
    val bob = if (effectsOn) {
        rememberInfiniteTransition(label = "logo").animateFloat(
            0f, 1f, infiniteRepeatable(tween(2000, easing = FastOutSlowInEasing), RepeatMode.Reverse),
            label = "bob",
        )
    } else null
    val ink = Brush.verticalGradient(listOf(DiloColors.Brand1, Color(0xFFFF7A45)))
    Canvas(
        modifier.graphicsLayer {
            val b = bob?.value ?: 0.5f
            rotationZ = -6f + 10f * b
            translationY = -4.dp.toPx() * b
        }
    ) {
        scale(size.minDimension / 512f, pivot = Offset.Zero) {
            translate(256f, 246f) {
                rotate(-8f, pivot = Offset.Zero) {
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

@Composable
private fun RoundIconButton(label: String, symbol: String, onClick: () -> Unit) {
    Box(
        Modifier.size(44.dp).glass(CircleShape).pressClick(0.9f, onClick)
            .semantics { contentDescription = label; role = Role.Button },
        contentAlignment = Alignment.Center,
    ) {
        Text(symbol, color = DiloColors.Text, fontSize = 19.sp, fontWeight = FontWeight.SemiBold)
    }
}

@OptIn(ExperimentalTextApi::class)
@Composable
fun HomeHeader(effectsOn: Boolean, onHelp: () -> Unit, onSettings: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        DiloLogo(effectsOn, Modifier.size(56.dp))
        Column(Modifier.weight(1f).padding(start = 10.dp)) {
            Text(
                buildAnnotatedString {
                    append("¡Dilo ")
                    withStyle(SpanStyle(brush = DiloColors.BrandGradient)) { append("Ya!") }
                },
                fontFamily = Fredoka, fontWeight = FontWeight.Bold, fontSize = 34.sp,
                color = DiloColors.Text, lineHeight = 36.sp,
            )
            Text(
                "El juego de adivinar con el teléfono en la frente",
                color = DiloColors.TextMuted, fontSize = 13.sp,
                maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            RoundIconButton("Cómo jugar", "?", onHelp)
            RoundIconButton("Ajustes", "⚙", onSettings)
        }
    }
}

/** Botón grande «¡Sorpréndeme!» con degradado, brillo que pasa y dado que gira. */
@Composable
fun SurpriseHero(effectsOn: Boolean, onClick: () -> Unit) {
    val shape = RoundedCornerShape(28.dp)
    var rolls by remember { mutableIntStateOf(0) }
    val dice = remember { Animatable(0f) }
    LaunchedEffect(rolls) {
        if (rolls > 0 && effectsOn) {
            dice.snapTo(0f)
            dice.animateTo(1f, tween(420, easing = FastOutSlowInEasing))
        }
    }
    val shine = if (effectsOn) {
        rememberInfiniteTransition(label = "hero").animateFloat(
            0f, 1f,
            infiniteRepeatable(
                keyframes { durationMillis = 4500; 0f at 0; 0f at 2700; 1f at 4500 },
            ),
            label = "shine",
        )
    } else null
    Row(
        Modifier.fillMaxWidth()
            .shadow(18.dp, shape, ambientColor = DiloColors.Brand1, spotColor = DiloColors.Brand1)
            .clip(shape)
            .background(DiloColors.BrandGradient3)
            .drawWithContent {
                drawContent()
                val s = shine?.value ?: return@drawWithContent
                if (s <= 0f) return@drawWithContent
                val w = size.width
                val x = -w * 0.6f + s * w * 1.6f
                drawRect(
                    Brush.linearGradient(
                        listOf(Color.Transparent, Color.White.copy(alpha = 0.32f), Color.Transparent),
                        start = Offset(x, 0f), end = Offset(x + w * 0.35f, size.height),
                    )
                )
            }
            .pressClick(0.97f) { rolls++; onClick() }
            .padding(horizontal = 18.dp, vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            "🎲", fontSize = 36.sp,
            modifier = Modifier.graphicsLayer {
                rotationZ = 360f * dice.value
                val pop = 1f + 0.3f * (1f - kotlin.math.abs(dice.value * 2f - 1f))
                scaleX = pop; scaleY = pop
            },
        )
        Column(Modifier.weight(1f).padding(start = 14.dp)) {
            Text("¡Sorpréndeme!", fontFamily = Fredoka, fontWeight = FontWeight.Bold, fontSize = 22.sp, color = Color.White)
            Text("Elige un mazo al azar y a jugar", fontSize = 14.sp, color = Color.White.copy(alpha = 0.9f))
        }
        Box(
            Modifier.size(40.dp).background(Color.White.copy(alpha = 0.22f), CircleShape),
            contentAlignment = Alignment.Center,
        ) { Text("→", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold) }
    }
}

@Composable
fun SearchField(query: String, onQuery: (String) -> Unit) {
    val shape = RoundedCornerShape(50)
    Row(
        Modifier.fillMaxWidth().height(50.dp).glass(shape).padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text("🔍", fontSize = 16.sp, color = DiloColors.TextMuted)
        Box(Modifier.weight(1f).padding(start = 10.dp)) {
            if (query.isEmpty()) {
                Text("Buscar mazos o palabras…", color = DiloColors.TextDim, fontSize = 16.sp)
            }
            BasicTextField(
                value = query, onValueChange = onQuery, singleLine = true,
                textStyle = TextStyle(color = DiloColors.Text, fontSize = 16.sp),
                cursorBrush = SolidColor(DiloColors.Brand1),
                modifier = Modifier.fillMaxWidth(),
            )
        }
        if (query.isNotEmpty()) {
            Text(
                "✕", color = DiloColors.TextMuted, fontSize = 16.sp,
                modifier = Modifier.pressClick(0.85f) { onQuery("") }.padding(6.dp),
            )
        }
    }
}

/**
 * Filtros de categoría en fila que se desliza, con emoji y nombre bonito.
 * Cada chip mide lo que su texto y nunca se aplasta.
 */
@Composable
fun CategoryChips(categories: List<Category>, selected: String, onSelect: (String) -> Unit) {
    LazyRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        contentPadding = PaddingValues(0.dp),
        modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
    ) {
        items(categories, key = { it.id }) { c ->
            val active = c.id == selected
            val shape = RoundedCornerShape(50)
            val base = if (active) Modifier.background(DiloColors.Text, shape) else Modifier.glass(shape)
            Text(
                "${c.icon} ${c.label}",
                color = if (active) DiloColors.Bg else DiloColors.TextMuted,
                fontSize = 15.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, softWrap = false,
                modifier = base.pressClick { onSelect(c.id) }.padding(horizontal = 15.dp, vertical = 9.dp),
            )
        }
    }
}
