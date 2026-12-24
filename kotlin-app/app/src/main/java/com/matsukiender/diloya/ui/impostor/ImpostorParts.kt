package com.matsukiender.diloya.ui.impostor

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
import com.matsukiender.diloya.game.ImpostorGame
import com.matsukiender.diloya.game.ImpostorRound
import com.matsukiender.diloya.game.ImpostorWin
import com.matsukiender.diloya.i18n.t
import com.matsukiender.diloya.ui.BodyStyle
import com.matsukiender.diloya.ui.BtnKind
import com.matsukiender.diloya.ui.ButtonRow
import com.matsukiender.diloya.ui.CloseButton
import com.matsukiender.diloya.ui.DialogLayer
import com.matsukiender.diloya.ui.DiloButton
import com.matsukiender.diloya.ui.DiloColors
import com.matsukiender.diloya.ui.DiloShapes
import com.matsukiender.diloya.ui.FitText
import com.matsukiender.diloya.ui.Fredoka
import com.matsukiender.diloya.ui.LocalSafeArea
import com.matsukiender.diloya.ui.Motion
import com.matsukiender.diloya.ui.Pill
import com.matsukiender.diloya.ui.SectionLabel
import com.matsukiender.diloya.ui.Segmented
import com.matsukiender.diloya.ui.deckBrush
import com.matsukiender.diloya.ui.enterOnce
import com.matsukiender.diloya.ui.game.ConfettiCanvas
import com.matsukiender.diloya.ui.home.Field
import com.matsukiender.diloya.ui.home.FieldLabel
import com.matsukiender.diloya.ui.home.SwitchRow
import com.matsukiender.diloya.ui.pressScale
import com.matsukiender.diloya.ui.rise

/** El mazo «Sorpresa»: cada ronda sale de un mazo distinto. */
private const val SURPRISE = "__sorpresa"

/** Nombre que se usa si alguien deja su lugar en blanco. */
fun impostorName(name: String, index: Int): String = name.trim().ifBlank { t("Jugador ${index + 1}", "Player ${index + 1}") }

/**
 * Antes de jugar El impostor: cómo se juega en tres líneas, los nombres
 * (de 3 a 10), de qué mazo salen las palabras, cuántos impostores y si el
 * impostor ve el tema. Todo se guarda para la próxima.
 */
@Composable
fun ImpostorSetupDialog(
    visible: Boolean,
    decks: List<Deck>,
    players: List<String>,
    impostors: Int,
    hint: Boolean,
    onPlayers: (List<String>) -> Unit,
    onImpostors: (Int) -> Unit,
    onHint: (Boolean) -> Unit,
    onDismiss: () -> Unit,
    /** null = Sorpresa. */
    onStart: (Deck?) -> Unit,
) {
    DialogLayer(visible && decks.isNotEmpty(), onDismiss) {
        var picked by remember { mutableStateOf(SURPRISE) }
        val names = if (players.size >= ImpostorGame.MIN_PLAYERS) players else players + List(ImpostorGame.MIN_PLAYERS - players.size) { "" }
        LaunchedEffect(names.size) { if (names.size != players.size) onPlayers(names) }
        val maxImp = ImpostorGame.maxImpostors(names.size)
        Box(Modifier.fillMaxWidth()) {
            Column(Modifier.fillMaxWidth()) {
                Text(
                    t("🕵️ El impostor", "🕵️ The impostor"), style = TextStyle(fontFamily = Fredoka),
                    fontWeight = FontWeight.Bold, fontSize = 25.6.sp, color = DiloColors.Text,
                    modifier = Modifier.padding(end = 40.dp, bottom = 8.dp),
                )
                Rule("1", t("Todos ven la misma palabra secreta, menos el impostor. Se pasan el cel uno por uno.", "Everyone sees the same secret word except the impostor. Pass the phone one by one."), 0)
                Rule("2", t("Cada quien dice una sola palabra que tenga que ver con la secreta, sin decirla.", "Each player says one word related to the secret one, without saying it."), 1)
                Rule("3", t("Voten a quién expulsar. Si atrapan al impostor, tiene un intento de adivinar la palabra.", "Vote someone out. If you catch the impostor, they get one try to guess the word."), 2)

                FieldLabel(t("Jugadores (${names.size})", "Players (${names.size})"))
                names.forEachIndexed { i, name ->
                    Row(Modifier.fillMaxWidth().padding(bottom = 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Box(Modifier.size(28.dp).clip(CircleShape).background(ImpostorColor), contentAlignment = Alignment.Center) {
                            Text("${i + 1}", style = BodyStyle, fontWeight = FontWeight.ExtraBold, fontSize = 13.sp, color = Color.White)
                        }
                        Field(
                            name, { v -> if (v.length <= 16) onPlayers(names.toMutableList().also { it[i] = v }) },
                            t("Jugador ${i + 1}", "Player ${i + 1}"), Modifier.weight(1f),
                        )
                        if (names.size > ImpostorGame.MIN_PLAYERS) {
                            Box(
                                Modifier.size(36.dp).pressScale(0.9f) {
                                    onPlayers(names.toMutableList().also { it.removeAt(i) })
                                    if (ImpostorGame.maxImpostors(names.size - 1) < impostors) onImpostors(1)
                                }.clip(CircleShape).background(Color.White.copy(alpha = 0.08f)),
                                contentAlignment = Alignment.Center,
                            ) { Text("✕", style = BodyStyle, fontWeight = FontWeight.ExtraBold, fontSize = 15.sp, color = DiloColors.TextMuted) }
                        }
                    }
                }
                if (names.size < ImpostorGame.MAX_PLAYERS) {
                    DiloButton(t("＋ Agregar jugador", "＋ Add player"), Modifier.fillMaxWidth(), kind = BtnKind.Ghost) { onPlayers(names + "") }
                }

                Column(Modifier.padding(top = 14.dp)) {
                    FieldLabel(t("Palabras de", "Words from"))
                    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        DeckChip("🎲", t("Sorpresa", "Surprise"), picked == SURPRISE, Brush.linearGradient(listOf(ImpostorColor, Color(0xFF29B6F6)))) { picked = SURPRISE }
                        decks.forEach { d -> DeckChip(d.icon, d.title, picked == d.id, deckBrush(d)) { picked = d.id } }
                    }
                }
                Column(Modifier.padding(top = 14.dp)) {
                    FieldLabel(t("Impostores", "Impostors"))
                    Segmented(
                        listOf(1 to t("1 impostor", "1 impostor"), 2 to t("2 impostores", "2 impostors")),
                        impostors.coerceAtMost(maxImp), { v -> if (v <= maxImp) onImpostors(v) },
                    )
                    if (maxImp < 2) {
                        Text(
                            t("Con 6 jugadores o más se pueden 2.", "With 6 or more players you can have 2."),
                            style = BodyStyle, fontSize = 12.sp, color = DiloColors.TextDim, modifier = Modifier.padding(top = 6.dp),
                        )
                    }
                }
                Column(Modifier.padding(top = 6.dp, bottom = 12.dp)) {
                    SwitchRow(t("🔎 El impostor ve el tema", "🔎 The impostor sees the theme"), hint, false, onHint)
                }
                DiloButton(t("¡Jugar!", "Play!"), xl = true) {
                    if (picked == SURPRISE) onStart(null) else decks.firstOrNull { it.id == picked }?.let(onStart)
                }
            }
            CloseButton(onDismiss, Modifier.align(Alignment.TopEnd).offset(x = 8.dp, y = (-12).dp))
        }
    }
}

@Composable
private fun Rule(n: String, text: String, index: Int) {
    Row(Modifier.fillMaxWidth().padding(bottom = if (index == 2) 18.dp else 8.dp).rise(n, index * 60), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
            n, style = BodyStyle, fontWeight = FontWeight.ExtraBold, fontSize = 13.sp, color = DiloColors.Text, textAlign = TextAlign.Center,
            modifier = Modifier.clip(RoundedCornerShape(50)).background(ImpostorColor.copy(alpha = 0.35f)).padding(horizontal = 8.dp, vertical = 2.dp),
        )
        Text(text, style = BodyStyle, fontSize = 14.4.sp, color = DiloColors.TextMuted, modifier = Modifier.weight(1f))
    }
}

@Composable
private fun DeckChip(icon: String, title: String, selected: Boolean, brush: Brush, onClick: () -> Unit) {
    Row(
        Modifier.pressScale(0.94f, onClick = onClick)
            .clip(Pill).background(brush)
            .border(if (selected) 3.dp else 1.dp, if (selected) Color.White else DiloColors.Stroke, Pill)
            .padding(horizontal = 14.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(icon.ifEmpty { "🃏" }, fontSize = 16.sp)
        Text(title, style = BodyStyle, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = Color.White, maxLines = 1)
        if (selected) Text("✓", style = BodyStyle, fontWeight = FontWeight.ExtraBold, fontSize = 14.sp, color = Color.White)
    }
}

/**
 * Resumen de El impostor: quién va ganando por puntos y cada ronda, con la
 * palabra, quién era el impostor y quién ganó.
 */
@Composable
fun ImpostorSummaryScreen(
    result: ImpostorResult,
    feedback: Feedback,
    onRematch: () -> Unit,
    onHome: () -> Unit,
) {
    val safe = LocalSafeArea.current
    val ranking = result.players.indices.sortedByDescending { result.points[it] }
    val top = result.points.maxOrNull() ?: 0
    val leaders = ranking.filter { result.points[it] == top && top > 0 }
    LaunchedEffect(Unit) { if (leaders.isNotEmpty()) feedback.fanfare() }
    Box(Modifier.fillMaxSize()) {
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState())
                .padding(start = 16.dp, end = 16.dp, top = 24.dp + safe.top, bottom = 24.dp + safe.bottom),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text(
                t("🕵️ El impostor", "🕵️ The impostor"), style = BodyStyle, fontWeight = FontWeight.Bold, fontSize = 16.sp, color = Color.White,
                modifier = Modifier.rise(Unit).clip(Pill).background(ImpostorColor).padding(horizontal = 16.dp, vertical = 7.dp),
            )
            Text(
                when {
                    leaders.isEmpty() -> t("Nadie sumó puntos", "Nobody scored")
                    leaders.size == 1 -> t("🏆 ¡Ganó ${result.players[leaders[0]]}!", "🏆 ${result.players[leaders[0]]} wins!")
                    else -> t("🤝 ¡Empate entre ${leaders.joinToString(" y ") { result.players[it] }}!", "🤝 Tie: ${leaders.joinToString(" and ") { result.players[it] }}!")
                },
                style = TextStyle(fontFamily = Fredoka), fontWeight = FontWeight.Bold, fontSize = 30.sp, color = DiloColors.Text,
                textAlign = TextAlign.Center, modifier = Modifier.enterOnce(Unit, 600, Motion.EaseSpring, 120, fromScale = 0.7f),
            )
            Column(Modifier.fillMaxWidth().widthIn(max = 520.dp).rise(Unit, 180), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                ranking.forEach { p ->
                    val won = p in leaders
                    val shape = RoundedCornerShape(DiloShapes.Radius)
                    Row(
                        Modifier.fillMaxWidth().clip(shape)
                            .background(Brush.horizontalGradient(listOf(ImpostorColor.copy(alpha = if (won) 0.55f else 0.25f), Color.Black.copy(alpha = 0.3f))))
                            .border(if (won) 3.dp else 1.dp, if (won) DiloColors.Gold else DiloColors.Stroke, shape)
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        FitText((if (won) "👑 " else "") + result.players[p], Modifier.weight(1f), fontWeight = FontWeight.ExtraBold, fontSize = 17.sp, color = DiloColors.Text)
                        Text(
                            "${result.points[p]}", style = TextStyle(fontFamily = Fredoka), fontWeight = FontWeight.Bold, fontSize = 24.sp, color = Color.White,
                        )
                        Text(
                            if (result.points[p] == 1) t(" punto", " point") else t(" puntos", " points"),
                            style = BodyStyle, fontSize = 13.sp, color = DiloColors.TextMuted,
                        )
                    }
                }
            }
            ButtonRow(Modifier.widthIn(max = 520.dp).rise(Unit, 240)) {
                DiloButton(t("🏠 Inicio", "🏠 Home"), kind = BtnKind.Ghost, onClick = onHome)
                DiloButton(t("🔄 Otra partida", "🔄 Play again"), onClick = onRematch)
            }
            if (result.rounds.isNotEmpty()) {
                SectionLabel(t("Rondas", "Rounds"), Modifier.fillMaxWidth())
                result.rounds.forEachIndexed { i, r -> RoundRow(r, result.players, Modifier.rise(i, 260 + i * 40)) }
            }
        }
        if (leaders.size == 1) ConfettiCanvas(120)
    }
}

@Composable
private fun RoundRow(round: ImpostorRound, players: List<String>, modifier: Modifier) {
    val shape = RoundedCornerShape(DiloShapes.RadiusSm)
    Row(
        modifier.fillMaxWidth().clip(shape).background(DiloColors.Surface).border(1.dp, DiloColors.Stroke, shape)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Column(Modifier.weight(1f)) {
            Text(round.word.shown, style = BodyStyle, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold, color = DiloColors.Text, maxLines = 2)
            Text(
                "${round.deck.icon} ${round.deck.title} · 🕵️ " + round.impostors.sorted().joinToString { players[it] },
                style = BodyStyle, fontSize = 12.sp, color = DiloColors.TextDim, maxLines = 1,
            )
        }
        val (label, color) = when (round.winner) {
            ImpostorWin.GROUP -> t("Grupo", "Group") to Color(0xFF00E39A)
            ImpostorWin.STOLEN -> t("Robada", "Stolen") to DiloColors.Gold
            else -> t("Impostor", "Impostor") to Color(0xFFFF5470)
        }
        Text(
            label, style = BodyStyle, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, color = color, maxLines = 1,
            modifier = Modifier.clip(Pill).background(color.copy(alpha = 0.16f)).padding(horizontal = 8.dp, vertical = 3.dp),
        )
    }
}
