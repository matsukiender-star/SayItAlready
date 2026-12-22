package com.matsukiender.diloya.ui.game

import com.matsukiender.diloya.i18n.t
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.matsukiender.diloya.audio.Feedback
import com.matsukiender.diloya.data.Deck
import com.matsukiender.diloya.game.Answer
import com.matsukiender.diloya.game.PlayedWord
import com.matsukiender.diloya.game.verdict
import com.matsukiender.diloya.ui.BodyStyle
import com.matsukiender.diloya.ui.DiloColors
import com.matsukiender.diloya.ui.FitText
import com.matsukiender.diloya.ui.DiloShapes
import com.matsukiender.diloya.ui.Fredoka
import com.matsukiender.diloya.ui.Gradients
import com.matsukiender.diloya.ui.LocalMotion
import com.matsukiender.diloya.ui.LocalSafeArea
import com.matsukiender.diloya.ui.Motion
import com.matsukiender.diloya.ui.Pill
import com.matsukiender.diloya.ui.deckBrush
import com.matsukiender.diloya.ui.enterOnce
import com.matsukiender.diloya.ui.glow
import com.matsukiender.diloya.ui.pressScale
import com.matsukiender.diloya.ui.rise
import com.matsukiender.diloya.ui.shadowMd
import kotlinx.coroutines.delay
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt

private val DIFF_LABELS: List<String> get() = listOf(t("Fácil", "Easy"), "Normal", t("Difícil", "Hard"))

/** <round-summary>: veredicto, anillo de aciertos, estadísticas y palabras. */
@Composable
fun SummaryScreen(
    deck: Deck,
    results: List<PlayedWord>,
    feedback: Feedback,
    onReplay: () -> Unit,
    onHome: () -> Unit,
) {
    val safe = LocalSafeArea.current
    val motion = LocalMotion.current
    val total = results.size
    val correct = results.count { it.answer == Answer.CORRECT }
    val ratio = if (total > 0) correct.toFloat() / total else 0f
    val (emoji, text) = verdict(correct, total)
    var confetti by remember { mutableIntStateOf(0) }
    LaunchedEffect(Unit) {
        if (correct >= 3) { delay(350); confetti = min(60 + correct * 10, 220); feedback.fanfare() }
    }
    androidx.activity.compose.BackHandler { onHome() }

    Box(Modifier.fillMaxSize()) {
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Column(
                Modifier.widthIn(max = 560.dp).fillMaxWidth()
                    .padding(start = 16.dp, end = 16.dp, top = 22.dp + safe.top, bottom = 28.dp + safe.bottom),
                verticalArrangement = Arrangement.spacedBy(18.dp),
            ) {
                // .summary-head
                Column(Modifier.fillMaxWidth().rise(Unit), horizontalAlignment = Alignment.CenterHorizontally) {
                    Row(
                        Modifier.shadowMd(999.dp).clip(Pill).background(deckBrush(deck)).padding(horizontal = 14.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(deck.icon.ifEmpty { "🃏" }, fontSize = 14.4.sp)
                        Text(deck.title, style = BodyStyle, fontWeight = FontWeight.Bold, fontSize = 14.4.sp)
                    }
                    BoxWithConstraints(Modifier.fillMaxWidth().padding(top = 12.dp)) {
                        val fs = (maxWidth.value * 0.08f).coerceIn(28.8f, 38.4f)
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                emoji, fontSize = fs.sp,
                                modifier = Modifier.enterOnce(Unit, 900, Motion.EaseSpring, 300, fromScale = 0f, fromAlpha = 1f)
                                    .graphicsLayer { },
                            )
                            Text(
                                " $text", style = TextStyle(fontFamily = Fredoka), fontWeight = FontWeight.Bold,
                                fontSize = fs.sp, lineHeight = (fs * 1.1f).sp, textAlign = TextAlign.Center, color = DiloColors.Text,
                            )
                        }
                    }
                }

                // .score-card
                val cardShape = RoundedCornerShape(DiloShapes.RadiusLg)
                Row(
                    Modifier.fillMaxWidth().rise(Unit, 100).clip(cardShape).background(DiloColors.Surface)
                        .border(1.dp, DiloColors.Stroke, cardShape).padding(18.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(18.dp),
                ) {
                    ScoreRing(correct, ratio, motion)
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Stat(t("✅ Correctas", "✅ Correct"), "$correct")
                        Stat(t("⏭ Pasadas", "⏭ Passed"), "${total - correct}")
                        Stat(t("🎯 Precisión", "🎯 Accuracy"), "${(ratio * 100).roundToInt()}%")
                    }
                }

                // .actions
                Row(Modifier.fillMaxWidth().rise(Unit, 200), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    ActionBtn(t("🔄 Jugar otra vez", "🔄 Play again"), true, Modifier.weight(1f), onReplay)
                    ActionBtn(t("🃏 Cambiar mazo", "🃏 Change deck"), false, Modifier.weight(1f), onHome)
                }

                Text(
                    t("PALABRAS DE LA RONDA", "WORDS THIS ROUND"), style = BodyStyle, fontSize = 12.48.sp, fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 0.08.em, color = DiloColors.TextDim, modifier = Modifier.padding(top = 4.dp),
                )
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (results.isEmpty()) {
                        ResultRow(null, 0)
                    } else {
                        results.forEachIndexed { i, r -> ResultRow(r, i) }
                    }
                }
            }
        }
        if (confetti > 0) ConfettiCanvas(confetti)
    }
}

@Composable
private fun ScoreRing(correct: Int, ratio: Float, motion: Boolean) {
    val ring = remember { Animatable(0f) }
    LaunchedEffect(Unit) { if (motion) { delay(200); ring.animateTo(ratio, tween(1200, easing = Motion.EaseOut)) } else ring.snapTo(ratio) }
    var shown by remember { mutableIntStateOf(if (motion) 0 else correct) }
    val done = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        if (!motion) return@LaunchedEffect
        // countUp(): de 0 al total con desaceleración cúbica
        val duration = min(400 + correct * 60, 1400)
        val start = withFrameMillis { it }
        while (true) {
            val t = ((withFrameMillis { it } - start) / duration.toFloat()).coerceAtMost(1f)
            shown = (correct * (1 - (1 - t).pow(3))).roundToInt()
            if (t >= 1f) break
        }
        done.animateTo(1f, tween(500, easing = Motion.EaseSpring))
    }
    Box(Modifier.size(132.dp), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val k = size.width / 120f
            val stroke = 10f * k
            val r = 52f * k
            val tl = Offset(size.width / 2 - r, size.height / 2 - r)
            drawCircle(Color.White.copy(alpha = 0.1f), r, style = Stroke(stroke))
            if (ring.value > 0f) {
                drawArc(
                    Brush.linearGradient(listOf(DiloColors.Brand1, DiloColors.Brand2), start = Offset.Zero, end = Offset(size.width, size.height)),
                    -90f, 360f * ring.value, false, tl, Size(2 * r, 2 * r), style = Stroke(stroke, cap = StrokeCap.Round),
                )
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                "$shown", style = TextStyle(fontFamily = Fredoka, fontFeatureSettings = "tnum"), fontWeight = FontWeight.Bold,
                fontSize = 51.2.sp, lineHeight = 51.2.sp, color = DiloColors.Text,
                modifier = Modifier.graphicsLayer {
                    val v = done.value
                    val s = if (v <= 0f || v >= 1f) 1f else if (v < 0.5f) 1f + 0.25f * (v / 0.5f) else 1.25f - 0.25f * ((v - 0.5f) / 0.5f)
                    scaleX = s; scaleY = s
                },
            )
            Text(
                t("ACIERTOS", "CORRECT"), style = BodyStyle, fontSize = 12.sp, fontWeight = FontWeight.Bold,
                letterSpacing = 0.08.em, color = DiloColors.TextMuted,
            )
        }
    }
}

@Composable
private fun Stat(label: String, value: String) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(DiloShapes.RadiusSm)).background(Color.White.copy(alpha = 0.05f))
            .padding(horizontal = 12.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, style = BodyStyle, fontSize = 13.6.sp, color = DiloColors.TextMuted)
        Text(value, fontFamily = Fredoka, fontWeight = FontWeight.Bold, fontSize = 20.8.sp, color = DiloColors.Text)
    }
}

@Composable
private fun ActionBtn(text: String, primary: Boolean, modifier: Modifier, onClick: () -> Unit) {
    Box(
        modifier.pressScale(0.95f, onClick = onClick)
            .then(
                if (primary) Modifier.glow(999.dp).clip(Pill).background(Gradients.Brand)
                else Modifier.clip(Pill).background(DiloColors.Surface2).border(1.dp, DiloColors.Stroke, Pill),
            )
            .padding(horizontal = 12.dp, vertical = 15.dp),
        contentAlignment = Alignment.Center,
    ) { FitText(text, fontWeight = FontWeight.ExtraBold, fontSize = 16.sp) }
}

@Composable
private fun ResultRow(r: PlayedWord?, index: Int) {
    val shape = RoundedCornerShape(DiloShapes.Radius)
    val isCorrect = r?.answer == Answer.CORRECT
    Row(
        Modifier.fillMaxWidth()
            .enterOnce(index, 420, Motion.EaseOut, 300 + min(index, 30) * 45, fromX = (-16).dp)
            .clip(shape).background(DiloColors.Surface)
            .border(1.dp, if (isCorrect) DiloColors.Success.copy(alpha = 0.25f) else Color.Transparent, shape)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = if (r == null) Arrangement.Center else Arrangement.spacedBy(10.dp),
    ) {
        if (r == null) {
            Text(t("No se jugó ninguna palabra.", "No words were played."), style = BodyStyle, color = DiloColors.TextMuted)
            return@Row
        }
        Text(
            r.word, style = BodyStyle, fontWeight = FontWeight.SemiBold,
            color = if (isCorrect) DiloColors.Text else DiloColors.TextMuted, modifier = Modifier.weight(1f),
        )
        val (bg, fg) = when (r.difficulty) {
            0 -> DiloColors.Success.copy(alpha = 0.15f) to DiloColors.Success
            1 -> DiloColors.Brand3.copy(alpha = 0.2f) to Color(0xFFB6A6FF)
            else -> DiloColors.Brand1.copy(alpha = 0.18f) to Color(0xFFFF8FB3)
        }
        Text(
            DIFF_LABELS.getOrElse(r.difficulty) { "" }.uppercase(), style = BodyStyle, fontSize = 10.88.sp,
            fontWeight = FontWeight.ExtraBold, letterSpacing = 0.04.em, color = fg,
            modifier = Modifier.clip(Pill).background(bg).padding(horizontal = 8.dp, vertical = 2.dp),
        )
        Box(
            Modifier.size(28.dp).clip(CircleShape)
                .background(if (isCorrect) DiloColors.Success.copy(alpha = 0.18f) else DiloColors.Skip.copy(alpha = 0.16f)),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                if (isCorrect) "✓" else "↷", style = BodyStyle, fontWeight = FontWeight.ExtraBold,
                color = if (isCorrect) DiloColors.Success else DiloColors.Skip,
            )
        }
    }
}
