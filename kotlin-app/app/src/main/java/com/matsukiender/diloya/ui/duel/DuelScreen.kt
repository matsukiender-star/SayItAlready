package com.matsukiender.diloya.ui.duel

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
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
import com.matsukiender.diloya.data.Settings
import com.matsukiender.diloya.game.DuelMatch
import com.matsukiender.diloya.game.DuelPair
import com.matsukiender.diloya.game.Guess
import com.matsukiender.diloya.game.Side
import com.matsukiender.diloya.i18n.t
import com.matsukiender.diloya.ui.BlurredWhen
import com.matsukiender.diloya.ui.BodyStyle
import com.matsukiender.diloya.ui.BtnKind
import com.matsukiender.diloya.ui.ButtonRow
import com.matsukiender.diloya.ui.CloseButton
import com.matsukiender.diloya.ui.DialogLayer
import com.matsukiender.diloya.ui.DialogStyle
import com.matsukiender.diloya.ui.DiloButton
import com.matsukiender.diloya.ui.DiloColors
import com.matsukiender.diloya.ui.DiloShapes
import com.matsukiender.diloya.ui.FitText
import com.matsukiender.diloya.ui.Fredoka
import com.matsukiender.diloya.ui.LocalMotion
import com.matsukiender.diloya.ui.LocalSafeArea
import com.matsukiender.diloya.ui.Motion
import com.matsukiender.diloya.ui.Pill
import com.matsukiender.diloya.ui.SectionLabel
import com.matsukiender.diloya.ui.boxShadow
import com.matsukiender.diloya.ui.deckBrush
import com.matsukiender.diloya.ui.enterOnce
import com.matsukiender.diloya.ui.game.ConfettiCanvas
import com.matsukiender.diloya.ui.game.GameBackground
import com.matsukiender.diloya.ui.game.HudPill
import com.matsukiender.diloya.ui.game.ParticleBurst
import com.matsukiender.diloya.ui.game.PauseButton
import com.matsukiender.diloya.ui.game.PauseOverlay
import com.matsukiender.diloya.ui.game.TimerBar
import com.matsukiender.diloya.ui.pressScale
import com.matsukiender.diloya.ui.rise
import com.matsukiender.diloya.ui.textShadow
import kotlinx.coroutines.delay
import kotlin.math.ceil
import kotlin.random.Random

private const val WARNING_SECONDS = 30

/** Lo que llega al resumen del modo de personajes: cada ronda y las rondas ganadas. */
data class DuelResult(val pairs: List<DuelPair>, val left: Int, val right: Int)

/** En qué paso va la ronda. */
private enum class Phase { INTRO, PEEK_LEFT, PEEK_RIGHT, ASK, JUDGE, REVEAL }

/**
 * Partida del modo de personajes, en vertical: el celular pasa de mano en
 * mano. Cada ronda la app dice qué tienen en común los dos personajes, cada
 * jugador ve el suyo a solas (manteniendo presionado) y luego se hacen
 * preguntas sin reloj, o con el tiempo que eligieron. Quien cree saber pica
 * «¡Ya sé!», dice el nombre y el otro confirma. Dos intentos por ronda;
 * gana la partida quien gane 2 de 3.
 */
@Composable
fun DuelScreen(
    themes: List<Deck>,
    surprise: Boolean,
    leftName: String,
    rightName: String,
    settings: Settings,
    feedback: Feedback,
    onRoundEnd: (DuelResult) -> Unit,
    onHome: () -> Unit,
    /**
     * Solo para las capturas de prueba: "intro", "peek", "peek:shown",
     * "ask", "ask:timer", "miss", "judge", "reveal", "reveal:out" o "paused".
     */
    preview: String? = null,
) {
    val safe = LocalSafeArea.current
    val match = remember { DuelMatch(themes, surprise, if (preview != null) Random(7) else Random.Default) }
    val minutes = if (preview == "ask:timer") 5 else settings.duelMinutes
    val duration = minutes * 60f
    var pair by remember { mutableStateOf(match.current) }
    var phase by remember {
        mutableStateOf(
            when (preview) {
                "peek", "peek:shown" -> Phase.PEEK_LEFT
                "ask", "ask:timer", "miss", "paused" -> Phase.ASK
                "judge" -> Phase.JUDGE
                "reveal", "reveal:out" -> Phase.REVEAL
                else -> Phase.INTRO
            },
        )
    }
    var guesser by remember { mutableStateOf(Side.LEFT) }
    var paused by remember { mutableStateOf(preview == "paused") }
    var ideasOpen by remember { mutableStateOf(false) }
    var missNote by remember { mutableStateOf<String?>(null) }
    var missTick by remember { mutableIntStateOf(0) }
    var remaining by remember { mutableFloatStateOf(duration) }
    var second by remember { mutableIntStateOf(duration.toInt()) }
    var beat by remember { mutableIntStateOf(0) }
    var warning by remember { mutableStateOf(false) }
    var burst by remember { mutableIntStateOf(0) }
    var revealKey by remember { mutableIntStateOf(0) }

    val left = leftName.ifBlank { t("Jugador 1", "Player 1") }
    val right = rightName.ifBlank { t("Jugador 2", "Player 2") }
    fun name(side: Side) = if (side == Side.LEFT) left else right
    fun color(side: Side) = if (side == Side.LEFT) LeftColor else RightColor

    // Estados de ejemplo para las capturas: un fallo, o una ronda ya ganada.
    LaunchedEffect(Unit) {
        when (preview) {
            "miss" -> { match.guess(Side.RIGHT, false); pair = match.current; missNote = t("$right falló. Le queda 1 intento.", "$right missed. 1 try left.") }
            "judge" -> guesser = Side.LEFT
            "reveal" -> { match.guess(Side.RIGHT, false); match.guess(Side.LEFT, true); pair = match.current }
            "reveal:out" -> { match.guess(Side.LEFT, false); match.guess(Side.LEFT, false); pair = match.current }
        }
    }

    fun startRound() {
        remaining = duration; second = duration.toInt(); warning = false
        pair = match.current
        phase = Phase.INTRO
    }

    fun reveal() {
        revealKey++
        if (pair.winner != null) { feedback.correct(); burst++ } else feedback.timesUp()
        phase = Phase.REVEAL
    }

    fun answer(rightGuess: Boolean) {
        val side = guesser
        when (match.guess(side, rightGuess)) {
            Guess.RIGHT, Guess.OUT -> { pair = match.current; reveal() }
            Guess.MISS -> {
                pair = match.current
                feedback.skip()
                val n = match.attemptsLeft(side)
                missNote = t(
                    "${name(side)} falló. Le queda $n ${if (n == 1) "intento" else "intentos"}.",
                    "${name(side)} missed. $n ${if (n == 1) "try" else "tries"} left.",
                )
                missTick++
                phase = Phase.ASK
            }
        }
    }

    // Reloj opcional: corre mientras se pregunta o se confirma, nunca en pausa.
    val clockOn = minutes > 0 && (phase == Phase.ASK || phase == Phase.JUDGE) && !paused
    LaunchedEffect(clockOn) {
        if (!clockOn || preview != null) return@LaunchedEffect
        val startRemaining = remaining
        val start = withFrameMillis { it }
        while (true) {
            val now = withFrameMillis { it }
            remaining = (startRemaining - (now - start) / 1000f).coerceAtLeast(0f)
            val s = ceil(remaining).toInt()
            if (s != second) { second = s; if (s in 1..10) beat++ }
            if (!warning && remaining <= WARNING_SECONDS) { warning = true; feedback.warning() }
            if (remaining <= 0f) {
                match.timeUp(); pair = match.current
                reveal(); break
            }
        }
    }

    LaunchedEffect(missTick) {
        if (missTick > 0) { delay(3200); missNote = null }
    }

    BackHandler {
        when {
            ideasOpen -> ideasOpen = false
            phase == Phase.JUDGE -> phase = Phase.ASK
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
        BlurredWhen(paused || ideasOpen, 16.dp, Modifier.fillMaxSize()) {
            GameBackground(pair.theme)
            Column(
                Modifier.fillMaxSize().padding(
                    top = 14.dp + safe.top, bottom = 16.dp + safe.bottom,
                    start = max(16.dp, safe.left), end = max(16.dp, safe.right),
                ),
            ) {
                TopBar(pair, match.round, match.bestOf, minutes, second, beat, warning)
                Box(Modifier.weight(1f).fillMaxWidth().padding(top = 12.dp)) {
                    when (phase) {
                        Phase.INTRO -> IntroStep(pair, match, left, right) { phase = Phase.PEEK_LEFT }
                        Phase.PEEK_LEFT -> PeekStep(
                            Side.LEFT, left, right, pair.left.shown, LeftColor, feedback, forceShown = preview == "peek:shown",
                        ) { phase = Phase.PEEK_RIGHT }
                        Phase.PEEK_RIGHT -> PeekStep(Side.RIGHT, right, left, pair.right.shown, RightColor, feedback) { phase = Phase.ASK }
                        Phase.ASK -> AskStep(
                            pair, match, left, right, missNote, feedback,
                            onKnow = { side -> guesser = side; feedback.tap(); phase = Phase.JUDGE },
                            onIdeas = { ideasOpen = true },
                        )
                        Phase.JUDGE -> JudgeStep(
                            name(guesser), name(guesser.other), color(guesser), color(guesser.other),
                            onRight = { answer(true) }, onWrong = { answer(false) }, onCancel = { phase = Phase.ASK },
                        )
                        Phase.REVEAL -> RevealStep(pair, match, left, right, revealKey) {
                            if (match.finished) onRoundEnd(DuelResult(match.results, match.leftWins, match.rightWins))
                            else { match.next(); startRound() }
                        }
                    }
                }
            }
            if (minutes > 0) TimerBar({ remaining / duration }, warning, Modifier.padding(top = safe.top))
            ParticleBurst(burst)
            if (phase == Phase.REVEAL && pair.winner != null) ConfettiCanvas(90 + revealKey)
        }
        PauseButton(
            Modifier.align(Alignment.TopEnd).padding(top = 10.dp + safe.top, end = max(14.dp, safe.right))
                .pressScale(0.88f) { paused = !paused }.size(44.dp)
                .then(t("Pausa", "Pause").let { l -> Modifier.semantics { contentDescription = l } }),
        )
        QuestionIdeas(ideasOpen) { ideasOpen = false }
        PauseOverlay(paused, onResume = { paused = false }, onQuit = { match.finish(); onHome() })
    }
}

/** Arriba: el tema de la ronda, en qué ronda van y el reloj si eligieron tiempo. */
@Composable
private fun TopBar(pair: DuelPair, round: Int, bestOf: Int, minutes: Int, second: Int, beat: Int, warning: Boolean) {
    Row(Modifier.fillMaxWidth().padding(end = 54.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            Modifier.weight(1f, fill = false).clip(Pill).background(deckBrush(pair.theme)).padding(horizontal = 14.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(pair.theme.icon, fontSize = 16.sp)
            FitText(pair.theme.title, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = Color.White)
        }
        Text(
            if (round <= bestOf) t("Ronda $round de $bestOf", "Round $round of $bestOf") else t("Ronda $round · extra", "Round $round · extra"), style = BodyStyle, fontWeight = FontWeight.ExtraBold,
            fontSize = 13.sp, color = DiloColors.TextMuted, maxLines = 1,
            modifier = Modifier.clip(Pill).background(Color.Black.copy(alpha = 0.28f)).padding(horizontal = 12.dp, vertical = 7.dp),
        )
        if (minutes > 0) HudPill("⏱", "%d:%02d".format(second / 60, second % 60), beat, 0, warning)
    }
}

/** «Tienen en común»: la pista de la pareja, o el tema si no hay etiquetas. */
@Composable
private fun CommonCard(pair: DuelPair, modifier: Modifier = Modifier, big: Boolean = false) {
    val shape = RoundedCornerShape(DiloShapes.Radius)
    Column(
        modifier.fillMaxWidth().clip(shape).background(Color.Black.copy(alpha = 0.3f)).border(1.dp, DiloColors.Stroke, shape)
            .padding(horizontal = 16.dp, vertical = if (big) 16.dp else 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        SectionLabel(t("🔗 Los dos personajes…", "🔗 Both characters…"), color = DiloColors.TextMuted)
        Text(
            pair.common?.shown ?: t("Son del tema ${pair.theme.title}", "Are from ${pair.theme.title}"),
            style = TextStyle(fontFamily = Fredoka), fontWeight = FontWeight.Bold, fontSize = if (big) 24.sp else 18.sp,
            color = Color.White, textAlign = TextAlign.Center, modifier = Modifier.padding(top = 4.dp),
        )
    }
}

/** Marcador: rondas ganadas de cada quien. */
@Composable
private fun Score(leftWins: Int, rightWins: Int, left: String, right: String, modifier: Modifier = Modifier) {
    Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        ScoreChip(left, leftWins, LeftColor, Modifier.weight(1f))
        Text("vs", style = BodyStyle, fontWeight = FontWeight.ExtraBold, fontSize = 13.sp, color = DiloColors.TextMuted)
        ScoreChip(right, rightWins, RightColor, Modifier.weight(1f))
    }
}

@Composable
private fun ScoreChip(name: String, wins: Int, color: Color, modifier: Modifier) {
    Row(
        modifier.clip(Pill).background(color.copy(alpha = 0.22f)).border(1.dp, color.copy(alpha = 0.6f), Pill)
            .padding(start = 14.dp, end = 6.dp, top = 5.dp, bottom = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        FitText(name, Modifier.weight(1f), fontWeight = FontWeight.ExtraBold, fontSize = 15.sp, color = DiloColors.Text)
        Text(
            "$wins", style = TextStyle(fontFamily = Fredoka), fontWeight = FontWeight.Bold, fontSize = 18.sp, color = Color.White,
            modifier = Modifier.clip(Pill).background(color).padding(horizontal = 12.dp, vertical = 1.dp),
        )
    }
}

/** Inicio de ronda: qué tienen en común y quién ve primero su personaje. */
@Composable
private fun IntroStep(pair: DuelPair, match: DuelMatch, left: String, right: String, onDeal: () -> Unit) {
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(18.dp, Alignment.CenterVertically),
    ) {
        Text(
            t("Ronda ${match.round}", "Round ${match.round}"), style = TextStyle(fontFamily = Fredoka), fontWeight = FontWeight.Bold,
            fontSize = 44.sp, color = DiloColors.Text,
            modifier = Modifier.enterOnce(match.round, 560, Motion.EaseSpring, fromScale = 0.7f),
        )
        Score(match.leftWins, match.rightWins, left, right, Modifier.widthIn(max = 460.dp).rise(match.round, 80))
        CommonCard(pair, Modifier.widthIn(max = 460.dp).rise(match.round, 160), big = true)
        Text(
            t(
                "Cada quien va a ver su personaje a solas. Luego se hacen preguntas de sí o no hasta adivinar el del otro.",
                "Each of you sees your own character alone. Then ask yes-or-no questions until you guess the other's.",
            ),
            style = BodyStyle, fontSize = 15.sp, color = DiloColors.TextMuted, textAlign = TextAlign.Center,
            modifier = Modifier.widthIn(max = 420.dp).rise(match.round, 220),
        )
        DiloButton(t("🎭 Repartir personajes", "🎭 Deal characters"), Modifier.widthIn(max = 460.dp).rise(match.round, 280), xl = true, onClick = onDeal)
        Text(
            t("Empieza $left", "$left goes first"), style = BodyStyle, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = DiloColors.TextMuted,
        )
    }
}

/**
 * Pasar el celular: «Pásale el cel a Octa». El personaje solo se ve
 * mientras se mantiene presionada la tarjeta; al soltar se oculta.
 */
@Composable
private fun PeekStep(
    side: Side,
    player: String,
    other: String,
    character: String,
    color: Color,
    feedback: Feedback,
    forceShown: Boolean = false,
    onDone: () -> Unit,
) {
    var seen by remember(side) { mutableStateOf(forceShown) }
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
    ) {
        Text(
            t("Pásale el cel a", "Hand the phone to"), style = BodyStyle, fontSize = 16.sp, color = DiloColors.TextMuted,
            modifier = Modifier.rise(side),
        )
        Text(
            player, style = TextStyle(fontFamily = Fredoka, shadow = textShadow(Color.Black.copy(alpha = 0.35f), 3.dp, 12.dp)),
            fontWeight = FontWeight.Bold, fontSize = 40.sp, color = color, textAlign = TextAlign.Center, maxLines = 2,
            modifier = Modifier.enterOnce(side, 520, Motion.EaseSpring, fromScale = 0.8f),
        )
        Text(
            t("🔒 Que $other no vea la pantalla", "🔒 Don't let $other see the screen"),
            style = BodyStyle, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = DiloColors.Text, textAlign = TextAlign.Center,
            modifier = Modifier.clip(Pill).background(Color.Black.copy(alpha = 0.3f)).padding(horizontal = 14.dp, vertical = 7.dp),
        )
        HoldCard(
            character, color, Modifier.fillMaxWidth().widthIn(max = 460.dp).heightIn(min = 230.dp).rise(side, 120),
            forceShown = forceShown, big = true,
        ) { seen = true; feedback.tap() }
        Text(
            t("Tu misión: adivinar el personaje de $other.", "Your goal: guess $other's character."),
            style = BodyStyle, fontSize = 14.sp, color = DiloColors.TextMuted, textAlign = TextAlign.Center,
        )
        val a by animateFloatAsState(if (seen) 1f else 0.45f, tween(Motion.DUR), label = "peekDone")
        DiloButton(
            if (seen) t("✓ Ya lo vi", "✓ Got it") else t("Primero míralo", "Look at it first"),
            Modifier.widthIn(max = 460.dp).graphicsLayer { alpha = a }, xl = true,
        ) { if (seen) onDone() }
    }
}

/**
 * Tarjeta que solo muestra el personaje mientras se mantiene presionada,
 * con un pequeño giro al voltearse. [onPeek] avisa la primera vez y cada vez.
 */
@Composable
private fun HoldCard(
    character: String,
    color: Color,
    modifier: Modifier,
    forceShown: Boolean = false,
    big: Boolean = false,
    onPeek: () -> Unit = {},
) {
    var pressed by remember { mutableStateOf(false) }
    val shown = pressed || forceShown
    val motion = LocalMotion.current
    val flip by animateFloatAsState(if (shown) 1f else 0f, tween(if (motion) 260 else 0, easing = Motion.EaseOut), label = "flip")
    val shape = RoundedCornerShape(DiloShapes.RadiusLg)
    Box(
        modifier
            .pointerInput(Unit) {
                detectTapGestures(onPress = {
                    pressed = true; onPeek()
                    tryAwaitRelease()
                    pressed = false
                })
            }
            .graphicsLayer {
                rotationY = if (flip < 0.5f) flip * 180f else (flip - 1f) * 180f
                cameraDistance = 14f * density
            }
            .boxShadow(color.copy(alpha = if (shown) 0.5f else 0.25f), 8.dp, 30.dp, (-6).dp, DiloShapes.RadiusLg)
            .clip(shape)
            .background(
                if (flip >= 0.5f) Brush.verticalGradient(listOf(color.copy(alpha = 0.85f), color.copy(alpha = 0.45f)))
                else Brush.verticalGradient(listOf(Color.Black.copy(alpha = 0.45f), Color.Black.copy(alpha = 0.3f))),
            )
            .border(2.dp, color.copy(alpha = 0.7f), shape)
            .padding(18.dp),
        contentAlignment = Alignment.Center,
    ) {
        if (flip >= 0.5f) {
            val size = when {
                !big -> 24.sp
                character.length <= 10 -> 46.sp
                character.length <= 16 -> 38.sp
                else -> 30.sp
            }
            Text(
                character,
                style = TextStyle(fontFamily = Fredoka, shadow = textShadow(Color.Black.copy(alpha = 0.35f), 4.dp, 16.dp)),
                fontWeight = FontWeight.Bold, fontSize = size, lineHeight = size * 1.05f, color = Color.White,
                textAlign = TextAlign.Center, maxLines = 3,
            )
        } else {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("👆", fontSize = if (big) 40.sp else 20.sp)
                Text(
                    if (big) t("Mantén presionado para ver tu personaje", "Press and hold to see your character")
                    else t("Mantén presionado para ver el tuyo", "Hold to see yours"),
                    style = BodyStyle, fontWeight = FontWeight.Bold, fontSize = if (big) 17.sp else 13.sp,
                    color = DiloColors.Text, textAlign = TextAlign.Center,
                )
            }
        }
    }
}

/** A preguntar: una tarjeta por jugador con sus intentos, «ver el mío» y «¡Ya sé!». */
@Composable
private fun AskStep(
    pair: DuelPair,
    match: DuelMatch,
    left: String,
    right: String,
    missNote: String?,
    feedback: Feedback,
    onKnow: (Side) -> Unit,
    onIdeas: () -> Unit,
) {
    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        CommonCard(pair)
        PlayerCard(Side.LEFT, left, pair.left.shown, match.attemptsLeft(Side.LEFT), match.attempts, match.leftWins, LeftColor, feedback, Modifier.weight(1f)) { onKnow(Side.LEFT) }
        PlayerCard(Side.RIGHT, right, pair.right.shown, match.attemptsLeft(Side.RIGHT), match.attempts, match.rightWins, RightColor, feedback, Modifier.weight(1f)) { onKnow(Side.RIGHT) }
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            if (missNote != null) {
                Text(
                    "❌ $missNote", style = BodyStyle, fontWeight = FontWeight.ExtraBold, fontSize = 15.sp, color = Color.White,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.enterOnce(missNote, 420, Motion.EaseSpring, fromY = 12.dp, fromScale = 0.9f)
                        .clip(Pill).background(DiloColors.Danger.copy(alpha = 0.85f)).padding(horizontal = 18.dp, vertical = 10.dp),
                )
            } else {
                DiloButton(t("❔ Ideas de preguntas", "❔ Question ideas"), Modifier.fillMaxWidth(), kind = BtnKind.Ghost, onClick = onIdeas)
            }
        }
    }
}

@Composable
private fun PlayerCard(
    side: Side,
    player: String,
    character: String,
    attemptsLeft: Int,
    attempts: Int,
    wins: Int,
    color: Color,
    feedback: Feedback,
    modifier: Modifier,
    onKnow: () -> Unit,
) {
    val shape = RoundedCornerShape(DiloShapes.RadiusLg)
    Column(
        modifier.fillMaxWidth().clip(shape)
            .background(Brush.verticalGradient(listOf(color.copy(alpha = 0.3f), Color.Black.copy(alpha = 0.35f))))
            .border(2.dp, color.copy(alpha = 0.55f), shape)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FitText(player, Modifier.weight(1f), fontWeight = FontWeight.ExtraBold, fontSize = 19.sp, color = DiloColors.Text)
            Row(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
                repeat(attempts) { i ->
                    Box(
                        Modifier.size(12.dp).clip(CircleShape)
                            .background(if (i < attemptsLeft) color else Color.White.copy(alpha = 0.18f)),
                    )
                }
            }
            Text(
                "$wins", style = TextStyle(fontFamily = Fredoka), fontWeight = FontWeight.Bold, fontSize = 18.sp, color = Color.White,
                modifier = Modifier.clip(Pill).background(color).padding(horizontal = 12.dp, vertical = 1.dp),
            )
        }
        HoldCard(character, color, Modifier.weight(1f).fillMaxWidth(), onPeek = { feedback.tap() })
        Box(
            Modifier.fillMaxWidth()
                .pressScale(0.95f, onClick = onKnow)
                .boxShadow(color.copy(alpha = 0.55f), 8.dp, 26.dp, (-6).dp, 999.dp)
                .clip(Pill).background(color)
                .padding(horizontal = 16.dp, vertical = 13.dp),
            contentAlignment = Alignment.Center,
        ) {
            FitText(
                t("💡 ¡Ya sé! (${attemptsLeft} ${if (attemptsLeft == 1) "intento" else "intentos"})", "💡 I know! ($attemptsLeft ${if (attemptsLeft == 1) "try" else "tries"})"),
                fontWeight = FontWeight.ExtraBold, fontSize = 18.sp, color = Color.White,
            )
        }
    }
}

/**
 * «¡Ya sé!»: quien adivina dice el nombre en voz alta y el dueño del
 * personaje confirma. Si falla no se revela nada.
 */
@Composable
private fun JudgeStep(
    guesser: String,
    owner: String,
    guesserColor: Color,
    ownerColor: Color,
    onRight: () -> Unit,
    onWrong: () -> Unit,
    onCancel: () -> Unit,
) {
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
    ) {
        Text("💡", fontSize = 56.sp, modifier = Modifier.enterOnce(guesser, 520, Motion.EaseSpring, fromScale = 0.5f))
        Text(
            t("¡$guesser dice que ya sabe!", "$guesser says they know!"), style = TextStyle(fontFamily = Fredoka),
            fontWeight = FontWeight.Bold, fontSize = 30.sp, color = guesserColor, textAlign = TextAlign.Center,
            modifier = Modifier.rise(guesser, 60),
        )
        Text(
            t("$guesser, di en voz alta quién crees que es el personaje de $owner.", "$guesser, say out loud who you think $owner's character is."),
            style = BodyStyle, fontSize = 16.sp, color = DiloColors.TextMuted, textAlign = TextAlign.Center,
            modifier = Modifier.widthIn(max = 420.dp).rise(guesser, 120),
        )
        Text(
            t("$owner, ¿le atinó?", "$owner, did they get it?"), style = TextStyle(fontFamily = Fredoka), fontWeight = FontWeight.Bold,
            fontSize = 24.sp, color = ownerColor, textAlign = TextAlign.Center, modifier = Modifier.rise(guesser, 180),
        )
        ButtonRow(Modifier.widthIn(max = 460.dp).rise(guesser, 240)) {
            DiloButton(t("❌ No", "❌ No"), kind = BtnKind.Danger, onClick = onWrong)
            DiloButton(t("✅ Sí, le atinó", "✅ Yes, got it"), onClick = onRight)
        }
        DiloButton(t("↩ Mejor todavía no", "↩ Not yet"), kind = BtnKind.Ghost, onClick = onCancel)
    }
}

/** Fin de la ronda: se voltean los dos personajes y se ve quién ganó. */
@Composable
private fun RevealStep(pair: DuelPair, match: DuelMatch, left: String, right: String, key: Int, onNext: () -> Unit) {
    val winner = pair.winner
    fun name(side: Side) = if (side == Side.LEFT) left else right
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(14.dp, Alignment.CenterVertically),
    ) {
        Text(
            when {
                winner == null -> t("⏱ ¡Se acabó el tiempo!", "⏱ Time's up!")
                pair.byMisses -> t("🏆 Ronda para ${name(winner)}", "🏆 ${name(winner)} takes the round")
                else -> t("🏆 ¡${name(winner)} adivinó!", "🏆 ${name(winner)} got it!")
            },
            style = TextStyle(fontFamily = Fredoka), fontWeight = FontWeight.Bold, fontSize = 32.sp, color = DiloColors.Text,
            textAlign = TextAlign.Center, modifier = Modifier.enterOnce(key, 600, Motion.EaseSpring, fromScale = 0.7f),
        )
        Text(
            when {
                winner == null -> t("Nadie gana esta ronda.", "Nobody wins this round.")
                pair.byMisses -> t("A ${name(winner.other)} se le acabaron los intentos.", "${name(winner.other)} ran out of tries.")
                else -> t("Adivinó el personaje de ${name(winner.other)}.", "They guessed ${name(winner.other)}'s character.")
            },
            style = BodyStyle, fontWeight = FontWeight.Bold, fontSize = 15.sp, color = DiloColors.Text, textAlign = TextAlign.Center,
            modifier = Modifier.clip(Pill).background(Color.Black.copy(alpha = 0.3f)).padding(horizontal = 14.dp, vertical = 6.dp),
        )
        Row(Modifier.fillMaxWidth().widthIn(max = 520.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            RevealCard(left, pair.left.shown, LeftColor, winner == Side.LEFT, Modifier.weight(1f).enterOnce(key, 560, Motion.EaseSpring, 120, fromY = 24.dp, fromScale = 0.85f))
            RevealCard(right, pair.right.shown, RightColor, winner == Side.RIGHT, Modifier.weight(1f).enterOnce(key, 560, Motion.EaseSpring, 220, fromY = 24.dp, fromScale = 0.85f))
        }
        CommonCard(pair, Modifier.widthIn(max = 520.dp))
        Score(match.leftWins, match.rightWins, left, right, Modifier.widthIn(max = 520.dp))
        DiloButton(
            if (match.finished) t("🏁 Ver resultados", "🏁 See results") else t("▶ Siguiente ronda", "▶ Next round"),
            Modifier.widthIn(max = 520.dp), xl = true, onClick = onNext,
        )
    }
}

@Composable
private fun RevealCard(player: String, character: String, color: Color, won: Boolean, modifier: Modifier) {
    val shape = RoundedCornerShape(DiloShapes.Radius)
    Column(
        modifier.clip(shape)
            .background(Brush.verticalGradient(listOf(color.copy(alpha = 0.55f), Color.Black.copy(alpha = 0.3f))))
            .border(if (won) 3.dp else 1.dp, if (won) DiloColors.Gold else DiloColors.Stroke, shape)
            .padding(horizontal = 12.dp, vertical = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        FitText(t("El de $player", "$player's"), fontWeight = FontWeight.ExtraBold, fontSize = 13.sp, color = Color.White.copy(alpha = 0.85f))
        Box(Modifier.heightIn(min = 70.dp), contentAlignment = Alignment.Center) {
            Text(
                character, style = TextStyle(fontFamily = Fredoka), fontWeight = FontWeight.Bold,
                fontSize = if (character.length <= 12) 24.sp else 20.sp, color = Color.White, textAlign = TextAlign.Center, maxLines = 3,
            )
        }
        if (won) Text(t("👑 Ganó la ronda", "👑 Won the round"), style = BodyStyle, fontWeight = FontWeight.ExtraBold, fontSize = 12.sp, color = DiloColors.Gold)
    }
}

/** Preguntas de ejemplo para cuando se atoran. */
private val IDEAS = listOf(
    "¿Es una persona real?" to "Is it a real person?",
    "¿Es humano?" to "Is it human?",
    "¿Es hombre?" to "Is it a man?",
    "¿Es de los buenos?" to "Is it one of the good guys?",
    "¿Tiene poderes?" to "Does it have powers?",
    "¿Puede volar?" to "Can it fly?",
    "¿Sale en una caricatura?" to "Is it from a cartoon?",
    "¿Sale en una película?" to "Is it from a movie?",
    "¿Sale en un videojuego?" to "Is it from a video game?",
    "¿Es japonés?" to "Is it from Japan?",
    "¿Es el protagonista de su historia?" to "Is it the main character of its story?",
    "¿Usa máscara, casco o sombrero?" to "Does it wear a mask, helmet or hat?",
    "¿Tiene pelo largo?" to "Does it have long hair?",
    "¿Es famoso desde antes del 2000?" to "Was it famous before 2000?",
    "¿Tiene un compañero o una mascota?" to "Does it have a sidekick or a pet?",
)

@Composable
private fun QuestionIdeas(visible: Boolean, onDismiss: () -> Unit) {
    DialogLayer(visible, onDismiss, style = DialogStyle.Sheet) {
        Box(Modifier.fillMaxWidth()) {
            Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    t("❔ Ideas de preguntas", "❔ Question ideas"), style = TextStyle(fontFamily = Fredoka),
                    fontWeight = FontWeight.Bold, fontSize = 24.sp, color = DiloColors.Text, modifier = Modifier.padding(end = 40.dp),
                )
                Text(
                    t("Solo se contestan con sí o no. Por turnos o como salga.", "Answer only yes or no. Take turns or just go."),
                    style = BodyStyle, fontSize = 14.sp, color = DiloColors.TextMuted, modifier = Modifier.padding(bottom = 4.dp),
                )
                IDEAS.forEachIndexed { i, (es, en) ->
                    val shape = RoundedCornerShape(DiloShapes.RadiusSm)
                    Text(
                        t(es, en), style = BodyStyle, fontWeight = FontWeight.Bold, fontSize = 15.sp, color = DiloColors.Text,
                        modifier = Modifier.fillMaxWidth().rise(es, i * 25).clip(shape).background(DiloColors.Surface)
                            .border(1.dp, DiloColors.Stroke, shape).padding(horizontal = 14.dp, vertical = 10.dp),
                    )
                }
                Spacer(Modifier.height(4.dp))
                DiloButton(t("Listo", "Done"), Modifier.fillMaxWidth(), onClick = onDismiss)
            }
            CloseButton(onDismiss, Modifier.align(Alignment.TopEnd))
        }
    }
}
