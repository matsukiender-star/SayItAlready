package com.matsukiender.diloya.ui.duel

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.matsukiender.diloya.audio.Feedback
import com.matsukiender.diloya.data.Deck
import com.matsukiender.diloya.game.DuelPair
import com.matsukiender.diloya.game.Side
import com.matsukiender.diloya.i18n.t
import com.matsukiender.diloya.ui.BodyStyle
import com.matsukiender.diloya.ui.BtnKind
import com.matsukiender.diloya.ui.ButtonRow
import com.matsukiender.diloya.ui.DiloButton
import com.matsukiender.diloya.ui.DiloColors
import com.matsukiender.diloya.ui.DiloShapes
import com.matsukiender.diloya.ui.FitText
import com.matsukiender.diloya.ui.Fredoka
import com.matsukiender.diloya.ui.LocalSafeArea
import com.matsukiender.diloya.ui.Pill
import com.matsukiender.diloya.ui.SectionLabel
import com.matsukiender.diloya.ui.deckBrush
import com.matsukiender.diloya.ui.enterOnce
import com.matsukiender.diloya.ui.game.ConfettiCanvas
import com.matsukiender.diloya.ui.Motion
import com.matsukiender.diloya.ui.rise

/**
 * Resumen del modo de personajes: quién ganó la partida (o empate), las
 * rondas de cada quien y cada pareja que salió, con lo que tenían en común
 * y quién la ganó. [theme] es null si jugaron con «Sorpresa».
 */
@Composable
fun DuelSummaryScreen(
    theme: Deck?,
    leftName: String,
    rightName: String,
    result: DuelResult,
    feedback: Feedback,
    onRematch: () -> Unit,
    onHome: () -> Unit,
) {
    val safe = LocalSafeArea.current
    val left = leftName.ifBlank { t("Jugador 1", "Player 1") }
    val right = rightName.ifBlank { t("Jugador 2", "Player 2") }
    val winner = when {
        result.left > result.right -> Side.LEFT
        result.right > result.left -> Side.RIGHT
        else -> null
    }
    LaunchedEffect(Unit) { if (winner != null) feedback.fanfare() }
    Box(Modifier.fillMaxSize()) {
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState())
                .padding(start = 16.dp, end = 16.dp, top = 24.dp + safe.top, bottom = 24.dp + safe.bottom),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(
                if (theme != null) "${theme.icon} ${theme.title}" else t("🎲 Sorpresa", "🎲 Surprise"),
                style = BodyStyle, fontWeight = FontWeight.Bold, fontSize = 16.sp, color = Color.White,
                modifier = Modifier.rise(Unit).clip(Pill)
                    .background(if (theme != null) deckBrush(theme) else Brush.linearGradient(listOf(DiloColors.Brand3, RightColor)))
                    .padding(horizontal = 16.dp, vertical = 7.dp),
            )
            Text(
                when (winner) {
                    Side.LEFT -> t("🏆 ¡Ganó $left!", "🏆 $left wins!")
                    Side.RIGHT -> t("🏆 ¡Ganó $right!", "🏆 $right wins!")
                    null -> if (result.left == 0) t("⏱ Nadie ganó esta vez", "⏱ Nobody won this time") else t("🤝 ¡Empate!", "🤝 It's a tie!")
                },
                style = TextStyle(fontFamily = Fredoka), fontWeight = FontWeight.Bold, fontSize = 30.sp, color = DiloColors.Text,
                textAlign = TextAlign.Center, modifier = Modifier.enterOnce(Unit, 600, Motion.EaseSpring, 120, fromScale = 0.7f),
            )
            Row(Modifier.fillMaxWidth().widthIn(max = 520.dp).rise(Unit, 180), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                ScoreCard(left, result.left, LeftColor, winner == Side.LEFT, Modifier.weight(1f))
                ScoreCard(right, result.right, RightColor, winner == Side.RIGHT, Modifier.weight(1f))
            }
            ButtonRow(Modifier.widthIn(max = 520.dp).rise(Unit, 240)) {
                DiloButton(t("🏠 Inicio", "🏠 Home"), kind = BtnKind.Ghost, onClick = onHome)
                DiloButton(t("🔄 Revancha", "🔄 Rematch"), onClick = onRematch)
            }
            if (result.pairs.isNotEmpty()) {
                SectionLabel(t("Rondas", "Rounds"), Modifier.fillMaxWidth())
                result.pairs.forEachIndexed { i, p -> PairRow(p, left, right, Modifier.rise(p, 260 + i * 40)) }
            }
        }
        if (winner != null) ConfettiCanvas(120)
    }
}

@Composable
private fun ScoreCard(name: String, score: Int, color: Color, won: Boolean, modifier: Modifier) {
    val shape = RoundedCornerShape(DiloShapes.Radius)
    Column(
        modifier.clip(shape)
            .background(Brush.verticalGradient(listOf(color.copy(alpha = 0.35f), Color.Black.copy(alpha = 0.3f))))
            .border(if (won) 3.dp else 1.dp, if (won) DiloColors.Gold else DiloColors.Stroke, shape)
            .padding(vertical = 14.dp, horizontal = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        FitText((if (won) "👑 " else "") + name, fontWeight = FontWeight.ExtraBold, fontSize = 16.sp, color = DiloColors.Text)
        Text("$score", style = TextStyle(fontFamily = Fredoka), fontWeight = FontWeight.Bold, fontSize = 48.sp, color = Color.White)
        Text(if (score == 1) t("ronda", "round") else t("rondas", "rounds"), style = BodyStyle, fontSize = 13.sp, color = DiloColors.TextMuted)
    }
}

@Composable
private fun PairRow(pair: DuelPair, left: String, right: String, modifier: Modifier) {
    val shape = RoundedCornerShape(DiloShapes.RadiusSm)
    Column(
        modifier.fillMaxWidth().clip(shape).background(DiloColors.Surface).border(1.dp, DiloColors.Stroke, shape)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Name(pair.left.shown, LeftColor, pair.winner == Side.LEFT, Modifier.weight(1f))
            Text("vs", style = BodyStyle, fontSize = 12.sp, color = DiloColors.TextDim)
            Name(pair.right.shown, RightColor, pair.winner == Side.RIGHT, Modifier.weight(1f), TextAlign.End)
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                "${pair.theme.icon} " + (pair.common?.shown ?: pair.theme.title), style = BodyStyle, fontSize = 12.sp,
                color = DiloColors.TextDim, maxLines = 1, modifier = Modifier.weight(1f),
            )
            val (label, color) = when (pair.winner) {
                Side.LEFT -> left to LeftColor
                Side.RIGHT -> right to RightColor
                null -> t("Tiempo", "Time") to DiloColors.Skip
            }
            Text(
                label, style = BodyStyle, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, color = color, maxLines = 1,
                modifier = Modifier.widthIn(max = 110.dp).clip(Pill).background(color.copy(alpha = 0.16f)).padding(horizontal = 8.dp, vertical = 3.dp),
            )
        }
    }
}

@Composable
private fun Name(text: String, color: Color, won: Boolean, modifier: Modifier, align: TextAlign = TextAlign.Start) {
    Text(
        text, style = BodyStyle, fontSize = 15.sp, fontWeight = if (won) FontWeight.ExtraBold else FontWeight.Medium,
        color = if (won) color else DiloColors.TextMuted, textAlign = align, maxLines = 2, modifier = modifier,
    )
}
