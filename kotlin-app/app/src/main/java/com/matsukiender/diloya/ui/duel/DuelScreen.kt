package com.matsukiender.diloya.ui.duel

import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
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
import com.matsukiender.diloya.game.DuelPair
import com.matsukiender.diloya.game.DuelQueue
import com.matsukiender.diloya.game.Side
import com.matsukiender.diloya.i18n.t
import com.matsukiender.diloya.ui.BlurredWhen
import com.matsukiender.diloya.ui.BodyStyle
import com.matsukiender.diloya.ui.DiloColors
import com.matsukiender.diloya.ui.DiloShapes
import com.matsukiender.diloya.ui.FitText
import com.matsukiender.diloya.ui.Fredoka
import com.matsukiender.diloya.ui.LocalMotion
import com.matsukiender.diloya.ui.LocalSafeArea
import com.matsukiender.diloya.ui.Motion
import com.matsukiender.diloya.ui.Pill
import com.matsukiender.diloya.ui.boxShadow
import com.matsukiender.diloya.ui.enterOnce
import com.matsukiender.diloya.ui.game.CountdownOverlay
import com.matsukiender.diloya.ui.game.GameBackground
import com.matsukiender.diloya.ui.game.HudDeck
import com.matsukiender.diloya.ui.game.HudPill
import com.matsukiender.diloya.ui.game.ParticleBurst
import com.matsukiender.diloya.ui.game.PauseButton
import com.matsukiender.diloya.ui.game.PauseOverlay
import com.matsukiender.diloya.ui.game.TimerBar
import com.matsukiender.diloya.ui.game.TimesUpOverlay
import com.matsukiender.diloya.ui.pressScale
import com.matsukiender.diloya.ui.textShadow
import kotlinx.coroutines.delay
import kotlin.math.ceil

private const val WARNING_SECONDS = 5
private const val TIMES_UP_MS = 1100L

/** Lo que llega al resumen del modo de personajes. */
data class DuelResult(val pairs: List<DuelPair>, val left: Int, val right: Int)

/**
 * Partida del modo de personajes, en horizontal: quien da las pistas ve
 * dos mitades, una por jugador, con un personaje del mismo tema en cada
 * una. Toca «¡Lo adivinó!» en la mitad del que acierte primero, o pasa la
 * pareja. Mismo reloj, cuenta 3-2-1, pausa y «¡Tiempo!» que el modo clásico.
 */
@Composable
fun DuelScreen(
    theme: Deck,
    leftName: String,
    rightName: String,
    settings: Settings,
    feedback: Feedback,
    onRoundEnd: (DuelResult) -> Unit,
    onHome: () -> Unit,
    /** Solo para las capturas de prueba: "countdown", "playing" o "paused". */
    preview: String? = null,
) {
    val safe = LocalSafeArea.current
    val duration = settings.timerDuration
    val queue = remember { DuelQueue(theme.words) }
    val skipCountdown = preview != null && preview != "countdown"
    var playing by remember { mutableStateOf(skipCountdown) }
    var ended by remember { mutableStateOf(false) }
    var paused by remember { mutableStateOf(preview == "paused") }
    var remaining by remember { mutableFloatStateOf(duration.toFloat()) }
    var second by remember { mutableIntStateOf(duration) }
    var warning by remember { mutableStateOf(false) }
    var beat by remember { mutableIntStateOf(0) }
    var pair by remember { mutableStateOf(queue.current) }
    var round by remember { mutableIntStateOf(0) }
    var leftScore by remember { mutableIntStateOf(if (preview == "playing") 3 else 0) }
    var rightScore by remember { mutableIntStateOf(if (preview == "playing") 2 else 0) }
    var leftWin by remember { mutableIntStateOf(0) }
    var rightWin by remember { mutableIntStateOf(0) }
    var burst by remember { mutableIntStateOf(0) }
    var timesUp by remember { mutableStateOf(false) }
    var cdText by remember { mutableStateOf(if (preview == "countdown") "3" else "") }
    var cdFinal by remember { mutableStateOf(false) }
    var cdTick by remember { mutableIntStateOf(0) }
    var cdHidden by remember { mutableStateOf(skipCountdown) }

    fun endRound() {
        if (ended) return
        ended = true
        queue.finish()
        feedback.timesUp()
        timesUp = true
    }

    fun guessed(side: Side) {
        if (!playing || paused || ended) return
        queue.guessed(side)
        feedback.correct()
        burst++
        if (side == Side.LEFT) { leftScore = queue.leftScore; leftWin++ } else { rightScore = queue.rightScore; rightWin++ }
        pair = queue.current; round = queue.round
    }

    fun pass() {
        if (!playing || paused || ended) return
        queue.pass()
        feedback.skip()
        pair = queue.current; round = queue.round
    }

    LaunchedEffect(Unit) {
        if (skipCountdown) return@LaunchedEffect
        for ((i, step) in listOf("3", "2", "1", t("¡Ya!", "Go!")).withIndex()) {
            while (paused) delay(200)
            val final = i == 3
            cdText = step; cdFinal = final; cdTick++
            feedback.tick(final)
            delay(if (final) 650L else 900L)
        }
        while (paused) delay(200)
        cdHidden = true
        if (!ended) playing = true
    }

    LaunchedEffect(playing, paused) {
        if (!playing || paused || preview != null) return@LaunchedEffect
        val startRemaining = remaining
        val start = withFrameMillis { it }
        while (true) {
            val now = withFrameMillis { it }
            remaining = (startRemaining - (now - start) / 1000f).coerceAtLeast(0f)
            val s = ceil(remaining).toInt()
            if (s != second) { second = s; if (s in 1..WARNING_SECONDS) beat++ }
            if (!warning && remaining <= WARNING_SECONDS) { warning = true; feedback.warning() }
            if (remaining <= 0f) { endRound(); break }
        }
    }

    LaunchedEffect(timesUp) {
        if (timesUp && preview == null) {
            delay(TIMES_UP_MS)
            onRoundEnd(DuelResult(queue.results, queue.leftScore, queue.rightScore))
        }
    }

    BackHandler {
        if (ended) onHome() else if (!paused) paused = true else onHome()
    }
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    DisposableEffect(lifecycle) {
        val obs = LifecycleEventObserver { _, e -> if (e == Lifecycle.Event.ON_STOP && !ended) paused = true }
        lifecycle.addObserver(obs)
        onDispose { lifecycle.removeObserver(obs) }
    }

    val left = leftName.ifBlank { t("Jugador 1", "Player 1") }
    val right = rightName.ifBlank { t("Jugador 2", "Player 2") }
    Box(Modifier.fillMaxSize()) {
        BlurredWhen(paused || timesUp, if (timesUp) 10.dp else 16.dp, Modifier.fillMaxSize()) {
            GameBackground(theme)
            Column(Modifier.fillMaxSize()) {
                Row(
                    Modifier.fillMaxWidth().padding(top = 14.dp + safe.top, start = max(16.dp, safe.left), end = max(70.dp, safe.right)),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    HudPill("⏱", "$second", beat, 0, warning)
                    Box(Modifier.weight(1f).padding(horizontal = 12.dp), contentAlignment = Alignment.Center) { HudDeck(theme) }
                    PassButton(::pass)
                }
                Row(
                    Modifier.weight(1f).fillMaxWidth().padding(
                        start = max(16.dp, safe.left), end = max(16.dp, safe.right), top = 12.dp, bottom = 14.dp + safe.bottom,
                    ),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    DuelHalf(left, leftScore, pair.left.shown, LeftColor, round, leftWin, Modifier.weight(1f)) { guessed(Side.LEFT) }
                    DuelHalf(right, rightScore, pair.right.shown, RightColor, round, rightWin, Modifier.weight(1f)) { guessed(Side.RIGHT) }
                }
            }
            TimerBar({ remaining / duration }, warning, Modifier.align(Alignment.TopStart))
            ParticleBurst(burst)
            CountdownOverlay(
                theme, cdText, cdFinal, cdTick, cdHidden,
                hint = t("Tú das las pistas: que no vean la pantalla", "You give the clues: don't let them see the screen"),
                title = t("¡Sostén el celular y da pistas!", "Hold the phone and give clues!"),
                titleIcon = "🎭",
            )
        }
        PauseButton(
            Modifier.align(Alignment.TopEnd).padding(top = 12.dp + safe.top, end = max(14.dp, safe.right))
                .pressScale(0.88f) { if (!ended) paused = !paused }.size(46.dp)
                .then(t("Pausa", "Pause").let { l -> Modifier.semantics { contentDescription = l } }),
        )
        PauseOverlay(paused, onResume = { paused = false }, onQuit = { ended = true; onHome() })
        TimesUpOverlay(timesUp)
    }
}

/** «Pasar pareja»: salen dos personajes nuevos y nadie gana el punto. */
@Composable
private fun PassButton(onClick: () -> Unit) {
    Box(
        Modifier.pressScale(0.92f, onClick = onClick).clip(Pill).background(DiloColors.Surface2)
            .border(1.dp, DiloColors.Stroke, Pill).padding(horizontal = 16.dp, vertical = 9.dp),
    ) { FitText(t("⏭ Pasar pareja", "⏭ Skip pair"), fontWeight = FontWeight.ExtraBold, fontSize = 15.sp, color = DiloColors.Text) }
}

/**
 * Una mitad: nombre y puntos del jugador, su personaje en grande (entra con
 * rebote en cada pareja) y el botón grande «¡Lo adivinó!». Al ganar el
 * punto, la mitad se ilumina un momento con su color.
 */
@Composable
private fun DuelHalf(
    player: String,
    score: Int,
    character: String,
    color: Color,
    round: Int,
    wins: Int,
    modifier: Modifier,
    onGuessed: () -> Unit,
) {
    val motion = LocalMotion.current
    val glow = remember { Animatable(0f) }
    LaunchedEffect(wins) {
        if (wins > 0 && motion) { glow.snapTo(1f); glow.animateTo(0f, tween(700, easing = Motion.EaseOut)) }
    }
    val bump = remember { Animatable(1f) }
    LaunchedEffect(wins) {
        if (wins > 0 && motion) { bump.snapTo(1.35f); bump.animateTo(1f, tween(420, easing = Motion.EaseSpring)) }
    }
    val border by animateColorAsState(color.copy(alpha = 0.55f), label = "hb")
    val shape = RoundedCornerShape(DiloShapes.RadiusLg)
    Column(
        modifier.fillMaxSize()
            .clip(shape)
            .background(Brush.verticalGradient(listOf(color.copy(alpha = 0.28f + 0.35f * glow.value), Color.Black.copy(alpha = 0.35f))))
            .border(2.dp, border, shape)
            .padding(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FitText(player, Modifier.weight(1f), fontWeight = FontWeight.ExtraBold, fontSize = 17.sp, color = DiloColors.Text)
            Text(
                "$score", style = TextStyle(fontFamily = Fredoka), fontWeight = FontWeight.Bold, fontSize = 22.sp, color = Color.White,
                modifier = Modifier.graphicsLayer { scaleX = bump.value; scaleY = bump.value }
                    .clip(Pill).background(color).padding(horizontal = 14.dp, vertical = 2.dp),
            )
        }
        Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
            val size = when {
                character.length <= 10 -> 46.sp
                character.length <= 16 -> 38.sp
                else -> 30.sp
            }
            Text(
                character,
                style = TextStyle(fontFamily = Fredoka, shadow = textShadow(Color.Black.copy(alpha = 0.35f), 4.dp, 16.dp)),
                fontWeight = FontWeight.Bold, fontSize = size, lineHeight = size * 1.05f, color = Color.White,
                textAlign = TextAlign.Center, maxLines = 3,
                modifier = Modifier.enterOnce(round to character, 460, Motion.EaseSpring, fromY = 24.dp, fromScale = 0.82f),
            )
        }
        Box(
            Modifier.fillMaxWidth()
                .pressScale(0.95f, onClick = onGuessed)
                .boxShadow(color.copy(alpha = 0.55f), 8.dp, 28.dp, (-6).dp, 999.dp)
                .clip(Pill).background(color)
                .padding(horizontal = 16.dp, vertical = 14.dp),
            contentAlignment = Alignment.Center,
        ) { FitText(t("¡Lo adivinó! ✅", "Got it! ✅"), fontWeight = FontWeight.ExtraBold, fontSize = 20.sp, color = Color.White) }
    }
}
