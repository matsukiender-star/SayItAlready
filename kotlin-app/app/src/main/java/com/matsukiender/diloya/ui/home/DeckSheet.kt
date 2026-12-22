package com.matsukiender.diloya.ui.home

import com.matsukiender.diloya.i18n.wordsCount
import com.matsukiender.diloya.i18n.t
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.matsukiender.diloya.data.Deck
import com.matsukiender.diloya.data.Settings
import com.matsukiender.diloya.ui.BodyStyle
import com.matsukiender.diloya.ui.CloseButton
import com.matsukiender.diloya.ui.DialogLayer
import com.matsukiender.diloya.ui.DialogStyle
import com.matsukiender.diloya.ui.DiloButton
import com.matsukiender.diloya.ui.DiloColors
import com.matsukiender.diloya.ui.Fredoka
import com.matsukiender.diloya.ui.LocalMotion
import com.matsukiender.diloya.ui.LocalSafeArea
import com.matsukiender.diloya.ui.Motion
import com.matsukiender.diloya.ui.Pill
import com.matsukiender.diloya.ui.SectionLabel
import com.matsukiender.diloya.ui.Segmented
import com.matsukiender.diloya.ui.BtnKind
import com.matsukiender.diloya.ui.boxShadow
import com.matsukiender.diloya.ui.deckBrush
import com.matsukiender.diloya.ui.enterOnce
import com.matsukiender.diloya.ui.textShadow
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.hypot

private const val EXAMPLE_COUNT = 4

/** <deck-sheet>: hoja inferior con el mazo, ejemplos, dificultad y «¡Jugar!». */
@Composable
fun DeckSheet(
    deck: Deck?,
    visible: Boolean,
    settings: Settings,
    onDismiss: () -> Unit,
    onPlay: (Deck, Int) -> Unit,
    /** Mazos propios: abre el editor en «Compartir». */
    onShare: ((Deck) -> Unit)? = null,
) {
    DialogLayer(visible && deck != null, onDismiss, DialogStyle.Sheet) {
        if (deck != null) SheetContent(deck, visible, settings, onDismiss, onPlay, onShare)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SheetContent(
    deck: Deck,
    visible: Boolean,
    settings: Settings,
    onDismiss: () -> Unit,
    onPlay: (Deck, Int) -> Unit,
    onShare: ((Deck) -> Unit)?,
) {
    val motion = LocalMotion.current
    val safe = LocalSafeArea.current
    val scope = rememberCoroutineScope()
    val tagged = deck.hasDifficultyTags
    var difficulty by remember(deck.id) { mutableIntStateOf(if (tagged) 1 else 2) }
    var shuffleKey by remember(deck.id) { mutableIntStateOf(0) }
    val examples = remember(deck.id, difficulty, shuffleKey) {
        val pool = if (tagged) deck.words.filter { it.difficulty <= difficulty } else deck.words
        pool.shuffled().take(EXAMPLE_COUNT).map { it.shown }
    }
    var launching by remember(deck.id) { mutableStateOf(false) }
    val launch = remember(deck.id) { Animatable(0f) }

    // ---- .modal-card ----
    Box(
        Modifier.fillMaxWidth()
            .background(deckBrush(deck))
            .drawWithContent {
                drawRect(
                    Brush.radialGradient(
                        0f to Color.White.copy(alpha = 0.35f), 0.5f to Color.Transparent,
                        center = Offset(size.width * 0.2f, 0f), radius = hypot(size.width * 0.8f, size.height),
                    ),
                )
                drawRect(
                    Brush.verticalGradient(
                        0.6f to Color.Transparent, 1f to Color.Black.copy(alpha = 0.25f),
                    ),
                )
                drawContent()
            }
            .padding(start = 20.dp, end = 20.dp, top = 30.dp, bottom = 22.dp),
    ) {
        Box(
            Modifier.align(Alignment.TopCenter).padding(top = 0.dp).graphicsLayer { translationY = -22.dp.toPx() }
                .size(42.dp, 5.dp).clip(RoundedCornerShape(3.dp)).background(Color.White.copy(alpha = 0.45f)),
        )
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            ModalIcon(deck, visible && motion)
            Text(
                deck.title,
                style = TextStyle(fontFamily = Fredoka, shadow = textShadow(Color.Black.copy(alpha = 0.3f), 3.dp, 12.dp)),
                fontWeight = FontWeight.Bold, fontSize = 32.sp, lineHeight = 33.6.sp, color = DiloColors.Text,
                textAlign = TextAlign.Center, modifier = Modifier.padding(top = 6.dp),
            )
            if (deck.blurb.isNotEmpty()) {
                Text(
                    deck.blurb, style = BodyStyle, fontSize = 15.2.sp, color = DiloColors.Text.copy(alpha = 0.92f),
                    textAlign = TextAlign.Center, modifier = Modifier.padding(top = 6.dp),
                )
            }
            deck.sharedBy?.let { by ->
                Text(
                    t("Compartido por $by", "Shared by $by"), style = BodyStyle, fontSize = 13.6.sp,
                    color = DiloColors.Text.copy(alpha = 0.92f), modifier = Modifier.padding(top = 6.dp),
                )
            }
            Text(
                wordsCount(deck.words.size),
                style = BodyStyle, fontSize = 12.48.sp, fontWeight = FontWeight.Bold, color = DiloColors.Text,
                modifier = Modifier.padding(top = 12.dp).clip(Pill).background(Color.Black.copy(alpha = 0.22f))
                    .padding(horizontal = 12.dp, vertical = 4.dp),
            )
        }
        CloseButton(onDismiss, Modifier.align(Alignment.TopEnd).graphicsLayer {
            translationX = 8.dp.toPx(); translationY = -18.dp.toPx()
        })
    }

    // ---- .modal-body ----
    Column(
        Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 20.dp, bottom = 20.dp + safe.bottom),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        SectionLabel(t("Algunas palabras", "Some words"), Modifier.padding(bottom = 8.dp - 0.dp))
        FlowRow(
            Modifier.fillMaxWidth().padding(top = 0.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            examples.forEachIndexed { i, word ->
                Text(
                    word, style = BodyStyle, fontSize = 14.4.sp, fontWeight = FontWeight.SemiBold, color = DiloColors.Text,
                    modifier = Modifier
                        .enterOnce(examples to i, 420, Motion.EaseSpring, i * 60, fromY = 8.dp, fromScale = 0.85f)
                        .clip(Pill).background(DiloColors.Surface2).border(1.dp, DiloColors.Stroke, Pill)
                        .padding(horizontal = 13.dp, vertical = 8.dp),
                )
            }
        }
        if (tagged) {
            Column {
                SectionLabel(t("Dificultad", "Difficulty"), Modifier.padding(bottom = 8.dp))
                Segmented(
                    listOf(0 to t("Fácil", "Easy"), 1 to t("Normal", "Normal"), 2 to t("Difícil", "Hard")), difficulty,
                    { difficulty = it; shuffleKey++ },
                )
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterHorizontally)) {
            Text("⏱ ${settings.timerDuration} s", style = BodyStyle, fontSize = 13.6.sp, color = DiloColors.TextMuted)
            Text(settings.controlMode.label, style = BodyStyle, fontSize = 13.6.sp, color = DiloColors.TextMuted)
        }
        if (deck.custom && onShare != null) {
            DiloButton(t("📤 Compartir mazo", "📤 Share deck"), Modifier.fillMaxWidth(), kind = BtnKind.Ghost) { onShare(deck) }
        }
        StartButton(launch.value, launching) {
            if (launching) return@StartButton
            launching = true
            scope.launch {
                launch.animateTo(1f, tween(600, easing = Motion.EaseInOut))
            }
            scope.launch {
                delay(280)
                onPlay(deck, difficulty)
            }
        }
    }
}

/** .modal-icon: entra girando (icon-in) y luego flota (icon-float). */
@Composable
private fun ModalIcon(deck: Deck, animate: Boolean) {
    val enter = remember(deck.id) { Animatable(if (animate) 0f else 1f) }
    LaunchedEffect(deck.id, animate) {
        if (animate) { delay(120); enter.animateTo(1f, tween(640, easing = Motion.EaseSpring)) }
    }
    val float = if (animate) rememberInfiniteTransition(label = "float").animateFloat(
        0f, 1f, infiniteRepeatable(tween(1600, delayMillis = 0, easing = Motion.CssEaseInOut), RepeatMode.Reverse), label = "f",
    ) else null
    var floating by remember(deck.id) { mutableStateOf(false) }
    LaunchedEffect(deck.id, animate) { if (animate) { delay(600); floating = true } }
    Text(
        deck.icon.ifEmpty { "🃏" },
        style = TextStyle(shadow = textShadow(Color.Black.copy(alpha = 0.35f), 10.dp, 18.dp)),
        fontSize = 70.4.sp, lineHeight = 77.4.sp,
        modifier = Modifier.graphicsLayer {
            val e = enter.value
            val s = 0.3f + 0.7f * e
            scaleX = s; scaleY = s
            alpha = e.coerceIn(0f, 1f)
            var rot = -30f * (1f - e)
            if (floating && float != null) {
                val f = float.value
                translationY = -8.dp.toPx() * f
                rot += -4f + 8f * f
            }
            rotationZ = rot
        },
    )
}

/** «¡Jugar!» con pulse-glow (2.2 s) y el impulso al tocar (launch). */
@Composable
private fun StartButton(launch: Float, launching: Boolean, onClick: () -> Unit) {
    val pulse = if (LocalMotion.current) rememberInfiniteTransition(label = "pulse").animateFloat(
        0f, 1f, infiniteRepeatable(tween(1100, easing = Motion.CssEaseInOut), RepeatMode.Reverse), label = "p",
    ).value else 0f
    // pulse-glow: 0 10 30 -8 brand1 .6  ↔  0 14 44 -6 brand2 .85 (se mezclan las dos sombras)
    Box(
        Modifier.fillMaxWidth()
            .graphicsLayer {
                val s = when {
                    !launching -> 1f
                    launch < 0.4f -> 1f - 0.05f * (launch / 0.4f)
                    else -> 0.95f + 0.09f * ((launch - 0.4f) / 0.6f)
                }
                scaleX = s; scaleY = s
            }
            .boxShadow(DiloColors.Brand1.copy(alpha = 0.6f * (1f - pulse)), 10.dp, 30.dp, (-8).dp, 999.dp)
            .boxShadow(DiloColors.Brand2.copy(alpha = 0.85f * pulse), 14.dp, 44.dp, (-6).dp, 999.dp),
    ) {
        DiloButton(
            t("¡Jugar!", "Play!"), xl = true, glowAlpha = 0f,
            modifier = Modifier.clip(Pill).drawWithContent {
                drawContent()
                // filter: brightness(1.3) al final del impulso
                if (launching && launch > 0.4f) {
                    drawRect(Color.White.copy(alpha = 0.18f * ((launch - 0.4f) / 0.6f)), blendMode = BlendMode.Plus)
                }
            },
            onClick = onClick,
        )
    }
}
