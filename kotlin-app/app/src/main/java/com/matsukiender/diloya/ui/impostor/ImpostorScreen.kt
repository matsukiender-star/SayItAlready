package com.matsukiender.diloya.ui.impostor

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.max
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.matsukiender.diloya.audio.Feedback
import com.matsukiender.diloya.data.Deck
import com.matsukiender.diloya.game.ImpostorGame
import com.matsukiender.diloya.game.ImpostorRound
import com.matsukiender.diloya.game.ImpostorWin
import com.matsukiender.diloya.game.Vote
import com.matsukiender.diloya.i18n.t
import com.matsukiender.diloya.ui.BlurredWhen
import com.matsukiender.diloya.ui.BodyStyle
import com.matsukiender.diloya.ui.BtnKind
import com.matsukiender.diloya.ui.ButtonRow
import com.matsukiender.diloya.ui.DiloButton
import com.matsukiender.diloya.ui.DiloColors
import com.matsukiender.diloya.ui.DiloShapes
import com.matsukiender.diloya.ui.FitText
import com.matsukiender.diloya.ui.Fredoka
import com.matsukiender.diloya.ui.LocalSafeArea
import com.matsukiender.diloya.ui.Motion
import com.matsukiender.diloya.ui.Pill
import com.matsukiender.diloya.ui.SectionLabel
import com.matsukiender.diloya.ui.duel.HoldCard
import com.matsukiender.diloya.ui.enterOnce
import com.matsukiender.diloya.ui.game.ConfettiCanvas
import com.matsukiender.diloya.ui.game.GameBackground
import com.matsukiender.diloya.ui.game.ParticleBurst
import com.matsukiender.diloya.ui.game.PauseButton
import com.matsukiender.diloya.ui.game.PauseOverlay
import com.matsukiender.diloya.ui.pressScale
import com.matsukiender.diloya.ui.rise
import com.matsukiender.diloya.ui.textShadow
import kotlin.random.Random

/** Color del modo: morado para todos, así nadie distingue al impostor por el color. */
val ImpostorColor = Color(0xFF7C5CFF)
private val CaughtColor = Color(0xFFFF5470)

/**
 * Fondo fijo del modo. No usa el del mazo porque, con la pista apagada, los
 * colores del mazo le dirían el tema al impostor.
 */
internal val ImpostorBackdrop = Deck(
    id = "__impostor", name = "El impostor", description = "", icon = "🕵️", category = "",
    colorA = 0xFF2A1B5EL, colorB = 0xFF8E1F4FL, words = emptyList(), nameEn = "The impostor",
)

/** Lo que llega al resumen: los jugadores, sus puntos y cada ronda. */
data class ImpostorResult(val players: List<String>, val points: List<Int>, val rounds: List<ImpostorRound>)

private enum class Phase { INTRO, PEEK, REPEEK, CLUES, VOTE, CONFIRM, EJECTED, REVEAL }

/**
 * Partida de El impostor, en vertical: el celular pasa de mano en mano. Cada
 * jugador ve a solas la palabra (o que es el impostor), dan pistas de una
 * palabra en el orden que sale, votan a quién expulsar y, si atrapan al
 * impostor, este tiene un intento de decir la palabra.
 */
@Composable
fun ImpostorScreen(
    players: List<String>,
    decks: List<Deck>,
    surprise: Boolean,
    impostors: Int,
    hint: Boolean,
    feedback: Feedback,
    onEnd: (ImpostorResult) -> Unit,
    onHome: () -> Unit,
    /**
     * Solo para las capturas de prueba: "intro", "peek", "peek:word",
     * "peek:impostor", "clues", "vote", "confirm", "innocent", "caught",
     * "reveal", "reveal:impostor" o "paused".
     */
    preview: String? = null,
) {
    val safe = LocalSafeArea.current
    val game = remember { ImpostorGame(players, decks, surprise, impostors, if (preview != null) Random(5) else Random.Default) }
    var round by remember { mutableStateOf(game.current) }
    // Para las capturas: el primer inocente y el primer impostor del orden de reparto.
    val firstInnocent = players.indices.first { !round.isImpostor(it) }
    val firstImpostor = players.indices.first { round.isImpostor(it) }
    var phase by remember {
        mutableStateOf(
            when (preview) {
                "peek", "peek:word", "peek:impostor" -> Phase.PEEK
                "clues", "paused" -> Phase.CLUES
                "vote" -> Phase.VOTE
                "confirm" -> Phase.CONFIRM
                "innocent", "caught" -> Phase.EJECTED
                "reveal", "reveal:impostor" -> Phase.REVEAL
                else -> Phase.INTRO
            },
        )
    }
    var peekIndex by remember { mutableIntStateOf(if (preview == "peek:impostor") firstImpostor else 0) }
    var repeek by remember { mutableIntStateOf(0) }
    var chosen by remember { mutableIntStateOf(firstImpostor) }
    var lastVote by remember { mutableStateOf<Vote?>(null) }
    var paused by remember { mutableStateOf(preview == "paused") }
    var burst by remember { mutableIntStateOf(0) }
    var revealKey by remember { mutableIntStateOf(0) }

    LaunchedEffect(Unit) {
        when (preview) {
            "peek:word" -> peekIndex = firstInnocent
            "innocent" -> { chosen = firstInnocent; lastVote = game.eject(firstInnocent); round = game.current }
            "caught" -> { chosen = firstImpostor; lastVote = game.eject(firstImpostor); round = game.current }
            "reveal" -> { game.eject(firstImpostor); game.impostorGuess(false); round = game.current }
            "reveal:impostor" -> { game.eject(firstImpostor); game.impostorGuess(true); round = game.current }
        }
    }

    fun reveal() {
        revealKey++
        if (round.winner == ImpostorWin.GROUP) { feedback.fanfare(); burst++ } else feedback.timesUp()
        phase = Phase.REVEAL
    }

    BackHandler {
        when {
            phase == Phase.CONFIRM -> phase = Phase.VOTE
            phase == Phase.REPEEK -> phase = Phase.CLUES
            !paused -> paused = true
            else -> onHome()
        }
    }
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    DisposableEffect(lifecycle) {
        val obs = LifecycleEventObserver { _, e -> if (e == Lifecycle.Event.ON_STOP && phase != Phase.REVEAL) paused = true }
        lifecycle.addObserver(obs)
        onDispose { lifecycle.removeObserver(obs) }
    }

    Box(Modifier.fillMaxSize()) {
        BlurredWhen(paused, 16.dp, Modifier.fillMaxSize()) {
            GameBackground(ImpostorBackdrop)
            Column(
                Modifier.fillMaxSize().padding(
                    top = 14.dp + safe.top, bottom = 16.dp + safe.bottom,
                    start = max(16.dp, safe.left), end = max(16.dp, safe.right),
                ),
            ) {
                TopBar(game.round, game.impostorCount)
                Box(Modifier.weight(1f).fillMaxWidth().padding(top = 12.dp)) {
                    when (phase) {
                        Phase.INTRO -> IntroStep(game, round, hint) { peekIndex = 0; phase = Phase.PEEK }
                        Phase.PEEK -> PeekStep(
                            players, peekIndex, round, hint, feedback, again = false,
                            forceShown = preview == "peek:word" || preview == "peek:impostor",
                        ) {
                            if (peekIndex + 1 < players.size) peekIndex++ else phase = Phase.CLUES
                        }
                        Phase.REPEEK -> PeekStep(players, repeek, round, hint, feedback, again = true) { phase = Phase.CLUES }
                        Phase.CLUES -> CluesStep(game, round, onPeek = { repeek = it; phase = Phase.REPEEK }) { phase = Phase.VOTE }
                        Phase.VOTE, Phase.CONFIRM -> VoteStep(game, round) { chosen = it; feedback.tap(); phase = Phase.CONFIRM }
                        Phase.EJECTED -> EjectedStep(
                            players[chosen], lastVote, game,
                            onGuess = { right -> game.impostorGuess(right); round = game.current; reveal() },
                            onContinue = { phase = Phase.CLUES },
                        )
                        Phase.REVEAL -> RevealStep(
                            game, round, revealKey,
                            onFinish = { onEnd(ImpostorResult(players, players.indices.map(game::points), game.results)) },
                        ) {
                            game.next(); round = game.current; peekIndex = 0; phase = Phase.INTRO
                        }
                    }
                }
            }
            if (phase == Phase.CONFIRM) {
                ConfirmEject(
                    players[chosen],
                    onYes = {
                        val v = game.eject(chosen)
                        lastVote = v
                        round = game.current
                        if (v == Vote.IMPOSTOR) { feedback.correct(); burst++ } else feedback.skip()
                        if (game.roundOver) reveal() else phase = Phase.EJECTED
                    },
                    onNo = { phase = Phase.VOTE },
                )
            }
            ParticleBurst(burst)
            if (phase == Phase.REVEAL && round.winner == ImpostorWin.GROUP) ConfettiCanvas(90 + revealKey)
        }
        PauseButton(
            Modifier.align(Alignment.TopEnd).padding(top = 10.dp + safe.top, end = max(14.dp, safe.right))
                .pressScale(0.88f) { paused = !paused }.size(44.dp)
                .then(t("Pausa", "Pause").let { l -> Modifier.semantics { contentDescription = l } }),
        )
        PauseOverlay(
            paused, onResume = { paused = false },
            onQuit = {
                if (game.results.isNotEmpty()) onEnd(ImpostorResult(players, players.indices.map(game::points), game.results))
                else onHome()
            },
        )
    }
}

@Composable
private fun TopBar(round: Int, impostors: Int) {
    Row(Modifier.fillMaxWidth().padding(end = 54.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            t("🕵️ El impostor", "🕵️ The impostor"), style = BodyStyle, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = Color.White,
            maxLines = 1, modifier = Modifier.clip(Pill).background(ImpostorColor.copy(alpha = 0.85f)).padding(horizontal = 14.dp, vertical = 7.dp),
        )
        Text(
            if (impostors == 1) t("Ronda $round · 1 impostor", "Round $round · 1 impostor")
            else t("Ronda $round · $impostors impostores", "Round $round · $impostors impostors"),
            style = BodyStyle, fontWeight = FontWeight.ExtraBold, fontSize = 13.sp, color = DiloColors.TextMuted, maxLines = 1,
            modifier = Modifier.clip(Pill).background(Color.Black.copy(alpha = 0.28f)).padding(horizontal = 12.dp, vertical = 7.dp),
        )
    }
}

/** Para centrar cada paso y que se pueda desplazar con letra grande. */
@Composable
private fun Step(key: Any?, content: @Composable () -> Unit) {
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
    ) { content() }
}

@Composable
private fun Title(text: String, key: Any?, color: Color = DiloColors.Text, size: Int = 34) {
    Text(
        text, style = TextStyle(fontFamily = Fredoka), fontWeight = FontWeight.Bold, fontSize = size.sp, color = color,
        textAlign = TextAlign.Center, modifier = Modifier.enterOnce(key, 560, Motion.EaseSpring, fromScale = 0.75f),
    )
}

@Composable
private fun Body(text: String, modifier: Modifier = Modifier) {
    Text(
        text, style = BodyStyle, fontSize = 15.sp, color = DiloColors.TextMuted, textAlign = TextAlign.Center,
        modifier = modifier.widthIn(max = 440.dp),
    )
}

/** Inicio de ronda: cuántos impostores hay y el tema, si la pista está encendida. */
@Composable
private fun IntroStep(game: ImpostorGame, round: ImpostorRound, hint: Boolean, onDeal: () -> Unit) = Step(game.round) {
    Title(t("Ronda ${game.round}", "Round ${game.round}"), game.round, size = 44)
    Text(
        if (game.impostorCount == 1) t("Hay 1 impostor entre ustedes", "There's 1 impostor among you")
        else t("Hay ${game.impostorCount} impostores entre ustedes", "There are ${game.impostorCount} impostors among you"),
        style = TextStyle(fontFamily = Fredoka), fontWeight = FontWeight.Bold, fontSize = 22.sp, color = Color.White,
        textAlign = TextAlign.Center, modifier = Modifier.rise(game.round, 80),
    )
    if (hint) {
        Text(
            t("Tema: ${round.deck.icon} ${round.deck.title}", "Theme: ${round.deck.icon} ${round.deck.title}"),
            style = BodyStyle, fontWeight = FontWeight.Bold, fontSize = 15.sp, color = Color.White,
            modifier = Modifier.rise(game.round, 120).clip(Pill).background(Color.Black.copy(alpha = 0.3f)).padding(horizontal = 14.dp, vertical = 7.dp),
        )
    }
    Body(
        t(
            "Todos van a ver la misma palabra secreta, menos el impostor. Pásense el cel uno por uno.",
            "Everyone sees the same secret word, except the impostor. Pass the phone one by one.",
        ),
        Modifier.rise(game.round, 160),
    )
    DiloButton(t("🕵️ Repartir palabras", "🕵️ Deal words"), Modifier.widthIn(max = 460.dp).rise(game.round, 220), xl = true, onClick = onDeal)
    Text(
        t("Empieza ${game.players.first()}", "${game.players.first()} goes first"),
        style = BodyStyle, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = DiloColors.TextMuted,
    )
}

/**
 * «Pásale el cel a Ana»: la tarjeta solo enseña la palabra (o «Eres el
 * impostor») mientras se mantiene presionada. El texto de abajo es igual
 * para todos, para que nadie se delate.
 */
@Composable
private fun PeekStep(
    players: List<String>,
    index: Int,
    round: ImpostorRound,
    hint: Boolean,
    feedback: Feedback,
    again: Boolean,
    forceShown: Boolean = false,
    onDone: () -> Unit,
) = Step(index to again) {
    var seen by remember(index, again) { mutableStateOf(forceShown) }
    val impostor = round.isImpostor(index)
    Text(t("Pásale el cel a", "Hand the phone to"), style = BodyStyle, fontSize = 16.sp, color = DiloColors.TextMuted)
    Text(
        players[index], style = TextStyle(fontFamily = Fredoka, shadow = textShadow(Color.Black.copy(alpha = 0.35f), 3.dp, 12.dp)),
        fontWeight = FontWeight.Bold, fontSize = 40.sp, color = Color.White, textAlign = TextAlign.Center, maxLines = 2,
        modifier = Modifier.enterOnce(index to again, 520, Motion.EaseSpring, fromScale = 0.8f),
    )
    Text(
        t("🔒 Que nadie más vea la pantalla", "🔒 Don't let anyone else see the screen"),
        style = BodyStyle, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = DiloColors.Text, textAlign = TextAlign.Center,
        modifier = Modifier.clip(Pill).background(Color.Black.copy(alpha = 0.3f)).padding(horizontal = 14.dp, vertical = 7.dp),
    )
    HoldCard(
        character = if (impostor) t("🕵️ Eres el impostor", "🕵️ You're the impostor") else round.word.shown,
        color = ImpostorColor,
        modifier = Modifier.fillMaxWidth().widthIn(max = 460.dp).heightIn(min = 230.dp).rise(index to again, 120),
        forceShown = forceShown,
        big = true,
        subtitle = when {
            !impostor -> t("Tema: ${round.deck.title}", "Theme: ${round.deck.title}")
            hint -> t("Tema: ${round.deck.title}", "Theme: ${round.deck.title}")
            else -> t("Ni el tema sabes: escucha bien", "You don't even know the theme: listen closely")
        },
        hiddenText = t("Mantén presionado para ver tu palabra", "Press and hold to see your word"),
    ) { seen = true; feedback.tap() }
    Body(t("Si eres el impostor, disimula. Si no, encuéntralo.", "If you're the impostor, blend in. If not, find them."))
    val a by animateFloatAsState(if (seen) 1f else 0.45f, tween(Motion.DUR), label = "peekDone")
    val label = when {
        !seen -> t("Primero mírala", "Look at it first")
        again -> t("✓ Listo, volver", "✓ Done, go back")
        index + 1 < players.size -> t("✓ Ya la vi, sigue ${players[index + 1]}", "✓ Seen it, ${players[index + 1]} is next")
        else -> t("✓ Ya la vi, a dar pistas", "✓ Seen it, time for clues")
    }
    DiloButton(label, Modifier.widthIn(max = 460.dp).graphicsLayer { alpha = a }, xl = true) { if (seen) onDone() }
    if (!again) Text("${index + 1} / ${players.size}", style = BodyStyle, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = DiloColors.TextMuted)
}

/** Ronda de pistas: el orden en que habla cada quien. Tocar un nombre vuelve a enseñar su palabra. */
@Composable
private fun CluesStep(game: ImpostorGame, round: ImpostorRound, onPeek: (Int) -> Unit, onVote: () -> Unit) {
    val alive = round.order.filter { round.alive(it) }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Title(t("🗣 Ronda de pistas", "🗣 Clue round"), round.ejected.size, size = 30)
        Body(
            t(
                "Cada quien dice una sola palabra que tenga que ver con la secreta, sin decirla. Den dos vueltas en este orden.",
                "Each player says one word related to the secret one, without saying it. Go around twice in this order.",
            ),
            Modifier.align(Alignment.CenterHorizontally),
        )
        if (round.ejected.isNotEmpty()) {
            Text(
                t("Fuera: ", "Out: ") + round.ejected.joinToString { game.players[it] },
                style = BodyStyle, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = DiloColors.TextMuted,
                modifier = Modifier.align(Alignment.CenterHorizontally),
            )
        }
        alive.forEachIndexed { i, p ->
            val shape = RoundedCornerShape(DiloShapes.Radius)
            Row(
                Modifier.fillMaxWidth().rise(p to round.ejected.size, i * 40)
                    .pressScale(0.97f) { onPeek(p) }
                    .clip(shape)
                    .background(if (i == 0) ImpostorColor.copy(alpha = 0.45f) else Color.Black.copy(alpha = 0.28f))
                    .border(if (i == 0) 2.dp else 1.dp, if (i == 0) ImpostorColor else DiloColors.Stroke, shape)
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(Modifier.size(30.dp).clip(CircleShape).background(ImpostorColor), contentAlignment = Alignment.Center) {
                    Text("${i + 1}", style = BodyStyle, fontWeight = FontWeight.ExtraBold, fontSize = 14.sp, color = Color.White)
                }
                FitText(game.players[p], Modifier.weight(1f), fontWeight = FontWeight.ExtraBold, fontSize = 17.sp, color = DiloColors.Text)
                if (i == 0) Text(t("empieza", "starts"), style = BodyStyle, fontWeight = FontWeight.Bold, fontSize = 12.sp, color = DiloColors.Text)
                Text("👁", fontSize = 16.sp)
            }
        }
        Text(
            t("¿Se te olvidó tu palabra? Toca tu nombre.", "Forgot your word? Tap your name."),
            style = BodyStyle, fontSize = 13.sp, color = DiloColors.TextMuted, modifier = Modifier.align(Alignment.CenterHorizontally),
        )
        DiloButton(t("🗳 A votar", "🗳 Vote"), Modifier.fillMaxWidth(), xl = true, onClick = onVote)
    }
}

/** Votación: se ponen de acuerdo en voz alta y tocan a quién expulsan. */
@Composable
private fun VoteStep(game: ImpostorGame, round: ImpostorRound, onPick: (Int) -> Unit) {
    val alive = round.order.filter { round.alive(it) }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Title(t("🗳 ¿A quién expulsan?", "🗳 Who gets voted out?"), "vote" to round.ejected.size, size = 30)
        Body(t("Pónganse de acuerdo y toquen un nombre.", "Agree out loud and tap a name."), Modifier.align(Alignment.CenterHorizontally))
        alive.chunked(2).forEachIndexed { row, pair ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                pair.forEachIndexed { i, p ->
                    val shape = RoundedCornerShape(DiloShapes.Radius)
                    Box(
                        Modifier.weight(1f).rise(p, (row * 2 + i) * 40)
                            .pressScale(0.95f) { onPick(p) }
                            .clip(shape).background(Color.Black.copy(alpha = 0.3f))
                            .border(2.dp, ImpostorColor.copy(alpha = 0.7f), shape)
                            .padding(horizontal = 12.dp, vertical = 22.dp),
                        contentAlignment = Alignment.Center,
                    ) { FitText(game.players[p], fontWeight = FontWeight.ExtraBold, fontSize = 19.sp, color = DiloColors.Text) }
                }
                if (pair.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun ConfirmEject(name: String, onYes: () -> Unit, onNo: () -> Unit) {
    Box(Modifier.fillMaxSize().background(Color(6, 4, 18).copy(alpha = 0.72f)), contentAlignment = Alignment.Center) {
        val shape = RoundedCornerShape(DiloShapes.RadiusLg)
        Column(
            Modifier.padding(24.dp).widthIn(max = 440.dp).enterOnce(name, 420, Motion.EaseSpring, fromScale = 0.9f)
                .clip(shape).background(DiloColors.Surface2).border(1.dp, DiloColors.Stroke, shape).padding(22.dp),
            horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text(
                t("¿Expulsar a $name?", "Vote out $name?"), style = TextStyle(fontFamily = Fredoka), fontWeight = FontWeight.Bold,
                fontSize = 26.sp, color = DiloColors.Text, textAlign = TextAlign.Center,
            )
            Body(t("Al expulsar se sabe si era el impostor.", "Once voted out, everyone sees if they were the impostor."))
            ButtonRow(Modifier.fillMaxWidth()) {
                DiloButton(t("Cancelar", "Cancel"), kind = BtnKind.Ghost, onClick = onNo)
                DiloButton(t("Sí, expulsar", "Yes, vote out"), kind = BtnKind.Danger, onClick = onYes)
            }
        }
    }
}

/**
 * Después de expulsar a alguien que no cerró la ronda: era inocente (otra
 * vuelta de pistas), era uno de dos impostores, o era el último y le toca su
 * intento de decir la palabra.
 */
@Composable
private fun EjectedStep(name: String, vote: Vote?, game: ImpostorGame, onGuess: (Boolean) -> Unit, onContinue: () -> Unit) =
    Step(name to vote) {
        if (vote == Vote.IMPOSTOR) {
            Text("🕵️", fontSize = 60.sp, modifier = Modifier.enterOnce(name, 520, Motion.EaseSpring, fromScale = 0.5f))
            Title(t("¡Atraparon a $name!", "You caught $name!"), name, CaughtColor, 32)
            if (game.awaitingGuess) {
                Body(t("$name, tienes un intento: di en voz alta cuál crees que es la palabra secreta.", "$name, you get one try: say out loud what you think the secret word is."))
                Text(
                    t("¿Le atinó?", "Did they get it?"), style = TextStyle(fontFamily = Fredoka), fontWeight = FontWeight.Bold,
                    fontSize = 24.sp, color = DiloColors.Text,
                )
                ButtonRow(Modifier.widthIn(max = 460.dp)) {
                    DiloButton(t("✅ Sí", "✅ Yes"), kind = BtnKind.Ghost) { onGuess(true) }
                    DiloButton(t("❌ No, ganamos", "❌ No, we win"), onClick = { onGuess(false) })
                }
            } else {
                Body(t("Era impostor, pero queda otro. Den otra vuelta de pistas.", "They were an impostor, but there's one more. Go around again."))
                DiloButton(t("🗣 Otra vuelta de pistas", "🗣 Another clue round"), Modifier.widthIn(max = 460.dp), xl = true, onClick = onContinue)
            }
        } else {
            Text("❌", fontSize = 56.sp, modifier = Modifier.enterOnce(name, 520, Motion.EaseSpring, fromScale = 0.5f))
            Title(t("$name no era el impostor", "$name wasn't the impostor"), name, size = 30)
            Body(t("El impostor sigue entre ustedes. Den otra vuelta de pistas.", "The impostor is still among you. Go around again."))
            DiloButton(t("🗣 Otra vuelta de pistas", "🗣 Another clue round"), Modifier.widthIn(max = 460.dp), xl = true, onClick = onContinue)
        }
    }

/** Fin de la ronda: quién ganó, la palabra, quién era el impostor y los puntos. */
@Composable
private fun RevealStep(game: ImpostorGame, round: ImpostorRound, key: Int, onFinish: () -> Unit, onNext: () -> Unit) = Step(key) {
    val names = round.impostors.sorted().joinToString(" y ") { game.players[it] }
    Title(
        when (round.winner) {
            ImpostorWin.GROUP -> t("🎉 ¡Ganó el grupo!", "🎉 The group wins!")
            ImpostorWin.STOLEN -> t("🕵️ ¡Se robó la ronda!", "🕵️ Round stolen!")
            else -> if (game.impostorCount == 1) t("🕵️ ¡Ganó el impostor!", "🕵️ The impostor wins!") else t("🕵️ ¡Ganaron los impostores!", "🕵️ The impostors win!")
        },
        key, size = 32,
    )
    Text(
        when (round.winner) {
            ImpostorWin.GROUP -> t("Atraparon al impostor y no adivinó la palabra.", "You caught the impostor and they missed the word.")
            ImpostorWin.STOLEN -> t("Lo atraparon, pero adivinó la palabra.", "You caught them, but they guessed the word.")
            else -> t("Quedaron tan pocos que ya no lo pueden atrapar.", "Too few are left to catch them now.")
        },
        style = BodyStyle, fontWeight = FontWeight.Bold, fontSize = 15.sp, color = DiloColors.Text, textAlign = TextAlign.Center,
        modifier = Modifier.clip(Pill).background(Color.Black.copy(alpha = 0.3f)).padding(horizontal = 14.dp, vertical = 6.dp),
    )
    val shape = RoundedCornerShape(DiloShapes.RadiusLg)
    Column(
        Modifier.fillMaxWidth().widthIn(max = 460.dp).enterOnce(key, 560, Motion.EaseSpring, 120, fromY = 24.dp, fromScale = 0.85f)
            .clip(shape).background(ImpostorColor.copy(alpha = 0.55f)).border(2.dp, ImpostorColor, shape).padding(18.dp),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        SectionLabel(t("La palabra era", "The word was"), color = DiloColors.Text)
        Text(
            round.word.shown, style = TextStyle(fontFamily = Fredoka), fontWeight = FontWeight.Bold, fontSize = 32.sp,
            color = Color.White, textAlign = TextAlign.Center,
        )
        Text("${round.deck.icon} ${round.deck.title}", style = BodyStyle, fontSize = 13.sp, color = Color.White.copy(alpha = 0.85f))
        Text(
            if (round.impostors.size == 1) t("🕵️ Impostor: $names", "🕵️ Impostor: $names") else t("🕵️ Impostores: $names", "🕵️ Impostors: $names"),
            style = BodyStyle, fontWeight = FontWeight.ExtraBold, fontSize = 15.sp, color = DiloColors.Gold, textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 4.dp),
        )
    }
    Scoreboard(game, round, Modifier.widthIn(max = 460.dp))
    ButtonRow(Modifier.widthIn(max = 460.dp)) {
        DiloButton(t("🏁 Terminar", "🏁 Finish"), kind = BtnKind.Ghost, onClick = onFinish)
        DiloButton(t("▶ Otra ronda", "▶ Next round"), onClick = onNext)
    }
}

/** Puntos de todos, con lo que sumó cada quien en esta ronda. */
@Composable
private fun Scoreboard(game: ImpostorGame, round: ImpostorRound, modifier: Modifier) {
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        game.ranking.forEach { p ->
            val gained = when {
                round.winner == ImpostorWin.GROUP && !round.isImpostor(p) -> 1
                round.winner != ImpostorWin.GROUP && round.isImpostor(p) -> 2
                else -> 0
            }
            Row(
                Modifier.fillMaxWidth().clip(Pill).background(Color.Black.copy(alpha = 0.28f)).padding(horizontal = 14.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                FitText((if (round.isImpostor(p)) "🕵️ " else "") + game.players[p], Modifier.weight(1f), fontWeight = FontWeight.Bold, fontSize = 15.sp, color = DiloColors.Text)
                if (gained > 0) Text("+$gained", style = BodyStyle, fontWeight = FontWeight.ExtraBold, fontSize = 13.sp, color = DiloColors.Gold)
                Text(
                    "${game.points(p)}", style = TextStyle(fontFamily = Fredoka), fontWeight = FontWeight.Bold, fontSize = 17.sp, color = Color.White,
                    modifier = Modifier.clip(Pill).background(ImpostorColor).padding(horizontal = 12.dp, vertical = 1.dp),
                )
            }
        }
    }
}
