package com.matsukiender.diloya.ui.game

import com.matsukiender.diloya.i18n.t
import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.SystemClock
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.focusable
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalContext
import androidx.compose.runtime.produceState
import com.matsukiender.diloya.data.DeckImages
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.max
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.compose.ui.platform.LocalLifecycleOwner
import com.matsukiender.diloya.audio.Feedback
import com.matsukiender.diloya.data.ControlMode
import com.matsukiender.diloya.data.Deck
import com.matsukiender.diloya.data.Settings
import com.matsukiender.diloya.game.Answer
import com.matsukiender.diloya.game.PlayedWord
import com.matsukiender.diloya.game.WordQueue
import com.matsukiender.diloya.sensor.TiltAction
import com.matsukiender.diloya.sensor.TiltDetector
import com.matsukiender.diloya.ui.BlurredWhen
import com.matsukiender.diloya.ui.LocalSafeArea
import com.matsukiender.diloya.ui.pressScale
import kotlinx.coroutines.delay
import kotlin.math.abs
import kotlin.math.ceil

private const val WARNING_SECONDS = 5
private const val TIMES_UP_MS = 1100L
private const val STEP_MS = 900L
private const val GO_MS = 650L

private enum class GameState { COUNTDOWN, PLAYING, ENDED }

/**
 * <game-screen> de la 2.0.0: cuenta 3-2-1, palabra en tarjeta de cristal,
 * marcador, controles (inclinar, deslizar o botones), pausa y «¡Tiempo!».
 */
@Composable
fun GameScreen(
    deck: Deck,
    difficulty: Int,
    controlMode: ControlMode,
    settings: Settings,
    feedback: Feedback,
    onRoundEnd: (List<PlayedWord>) -> Unit,
    onHome: () -> Unit,
    /** Solo para las capturas de prueba: "countdown", "playing", "paused" o "timesup". */
    preview: String? = null,
) {
    val safe = LocalSafeArea.current
    val duration = settings.timerDuration
    val queue = remember { WordQueue(deck.words, difficulty) }
    val stage = remember { WordStageState() }
    // Imágenes de las cartas: se decodifican fuera del hilo principal durante la
    // cuenta 3-2-1; en las capturas de prueba, al momento.
    val imgContext = LocalContext.current
    val images by produceState(
        initialValue = if (preview != null || deck.words.none { it.image != null }) DeckImages.load(imgContext, deck) else emptyMap(),
        deck,
    ) { if (value.isEmpty() && deck.words.any { it.image != null }) value = withContext(Dispatchers.IO) { DeckImages.load(imgContext, deck) } }
    val skipCountdown = preview != null && preview != "countdown"
    var state by remember { mutableStateOf(if (skipCountdown) GameState.PLAYING else GameState.COUNTDOWN) }
    var paused by remember { mutableStateOf(preview == "paused") }
    var remaining by remember { mutableFloatStateOf(duration.toFloat()) }
    var second by remember { mutableIntStateOf(duration) }
    var warning by remember { mutableStateOf(false) }
    var score by remember { mutableIntStateOf(0) }
    var beat by remember { mutableIntStateOf(0) }
    var bump by remember { mutableIntStateOf(0) }
    var flashCorrect by remember { mutableIntStateOf(0) }
    var flashSkip by remember { mutableIntStateOf(0) }
    var burst by remember { mutableIntStateOf(0) }
    var timesUp by remember { mutableStateOf(false) }
    var debugText by remember { mutableStateOf("") }
    // Cuenta regresiva
    var cdText by remember { mutableStateOf(if (preview == "countdown") "3" else "") }
    var cdFinal by remember { mutableStateOf(false) }
    var cdTick by remember { mutableIntStateOf(0) }
    var cdHidden by remember { mutableStateOf(skipCountdown) }
    if (skipCountdown) remember { stage.show(queue.currentWord); true }
    if (preview == "timesup") remember { timesUp = true; true }

    val tilt = remember(controlMode) {
        if (controlMode == ControlMode.GYRO) TiltDetector(TiltDetector.thresholdFor(settings.tiltSensitivity)) else null
    }

    fun endRound() {
        if (state == GameState.ENDED) return
        state = GameState.ENDED
        queue.finish()
        feedback.timesUp()
        timesUp = true
    }

    fun answer(result: Answer) {
        if (state != GameState.PLAYING || paused || queue.done) return
        queue.answer(result)
        val correct = result == Answer.CORRECT
        if (correct) { feedback.correct(); flashCorrect++; burst++; score = queue.correctCount; bump++ } else { feedback.skip(); flashSkip++ }
        stage.show(queue.currentWord, if (correct) Exit.CORRECT else Exit.SKIP)
        if (queue.done) endRound()
    }
    val answerRef = rememberUpdatedState(::answer)

    fun togglePause() {
        if (state == GameState.ENDED) return
        paused = !paused
    }

    // ---- Cuenta 3-2-1-¡Ya! ----
    LaunchedEffect(Unit) {
        if (skipCountdown) return@LaunchedEffect
        for ((i, step) in listOf("3", "2", "1", t("¡Ya!", "Go!")).withIndex()) {
            while (paused) delay(200)
            val final = i == 3
            cdText = step; cdFinal = final; cdTick++
            feedback.tick(final)
            delay(if (final) GO_MS else STEP_MS)
        }
        while (paused) delay(200)
        cdHidden = true
        if (state == GameState.ENDED) return@LaunchedEffect
        state = GameState.PLAYING
        stage.show(queue.currentWord)
        tilt?.calibrateFromReadings()
    }

    // ---- Reloj (requestAnimationFrame) ----
    LaunchedEffect(state, paused) {
        if (state != GameState.PLAYING || paused || preview != null) return@LaunchedEffect
        val startRemaining = remaining
        val start = withFrameMillis { it }
        while (true) {
            val now = withFrameMillis { it }
            remaining = (startRemaining - (now - start) / 1000f).coerceAtLeast(0f)
            val s = ceil(remaining).toInt()
            if (s != second) {
                second = s
                if (s in 1..WARNING_SECONDS) beat++
            }
            if (!warning && remaining <= WARNING_SECONDS) { warning = true; feedback.warning() }
            if (remaining <= 0f) { endRound(); break }
        }
    }

    LaunchedEffect(timesUp) {
        if (timesUp && preview == null) { delay(TIMES_UP_MS); onRoundEnd(queue.results) }
    }

    // ---- Giroscopio ----
    val context = LocalContext.current
    DisposableEffect(tilt, paused, state) {
        val sm = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
        val sensor = sm?.getDefaultSensor(Sensor.TYPE_GRAVITY) ?: sm?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        val listening = tilt != null && !paused && state != GameState.ENDED
        val listener = object : SensorEventListener {
            override fun onSensorChanged(e: SensorEvent) {
                val t = tilt ?: return
                val angle = t.angleFromGravity(e.values[0], e.values[1], e.values[2])
                t.record(angle)
                if (settings.debugOverlay) {
                    val d = t.debug(angle)
                    debugText = "ángulo:%.1f centro:%.1f Δ:%.1f umbral:%.0f\nestado:%s".format(d.angle, d.center, d.delta, d.threshold, d.state)
                }
                if (state != GameState.PLAYING) return
                when (t.onAngle(angle, SystemClock.uptimeMillis())) {
                    TiltAction.CORRECT -> answerRef.value(Answer.CORRECT)
                    TiltAction.PASS -> answerRef.value(Answer.SKIPPED)
                    null -> Unit
                }
            }
            override fun onAccuracyChanged(s: Sensor?, a: Int) = Unit
        }
        if (listening && sensor != null) sm?.registerListener(listener, sensor, SensorManager.SENSOR_DELAY_GAME)
        onDispose { sm?.unregisterListener(listener) }
    }

    // Atrás pausa; en pausa vuelve al inicio. Al salir de la app, pausa.
    BackHandler {
        if (state == GameState.ENDED) onHome()
        else if (!paused) paused = true
        else onHome()
    }
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    DisposableEffect(lifecycle) {
        val obs = LifecycleEventObserver { _, e -> if (e == Lifecycle.Event.ON_STOP && state != GameState.ENDED) paused = true }
        lifecycle.addObserver(obs)
        onDispose { lifecycle.removeObserver(obs) }
    }

    // Teclado (js/input/keyboard.js): Espacio/→/↓ acierto, Enter/←/↑ pasar, Esc/P pausa.
    val keys = remember { FocusRequester() }
    LaunchedEffect(Unit) { runCatching { keys.requestFocus() } }

    val density = LocalDensity.current
    Box(
        Modifier.fillMaxSize()
            .focusRequester(keys)
            .focusable()
            .onPreviewKeyEvent { e ->
                if (e.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                if (e.nativeKeyEvent.repeatCount > 0) return@onPreviewKeyEvent true
                when (e.key) {
                    Key.Escape, Key.P -> { togglePause(); true }
                    Key.Spacebar, Key.DirectionRight, Key.DirectionDown -> { answerRef.value(Answer.CORRECT); true }
                    Key.Enter, Key.NumPadEnter, Key.DirectionLeft, Key.DirectionUp -> { answerRef.value(Answer.SKIPPED); true }
                    else -> false
                }
            }
            .then(
                if (controlMode == ControlMode.SWIPE) Modifier.pointerInput(Unit) {
                    val minDx = with(density) { 60.dp.toPx() }
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        var last = down.position
                        while (true) {
                            val ev = awaitPointerEvent()
                            val ch = ev.changes.firstOrNull { it.id == down.id } ?: break
                            last = ch.position
                            if (!ch.pressed) break
                        }
                        val dx = last.x - down.position.x
                        val dy = abs(last.y - down.position.y)
                        if (!paused && abs(dx) >= minDx && dy / abs(dx) <= 0.7f) {
                            answerRef.value(if (dx > 0) Answer.CORRECT else Answer.SKIPPED)
                        }
                    }
                } else Modifier,
            ),
    ) {
        BlurredWhen(paused || timesUp, if (timesUp) 10.dp else 16.dp, Modifier.fillMaxSize()) {
            GameBackground(deck)
            Column(Modifier.fillMaxSize()) {
                Row(
                    Modifier.fillMaxWidth().padding(
                        top = 14.dp + safe.top, start = max(16.dp, safe.left), end = max(70.dp, safe.right),
                    ),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    HudPill("⏱", "$second", beat, 0, warning)
                    Box(Modifier.weight(1f).padding(horizontal = 12.dp), contentAlignment = Alignment.Center) { HudDeck(deck) }
                    HudPill("✅", "$score", 0, bump, false)
                }
                WordStage(stage, Modifier.weight(1f).fillMaxWidth(), images)
            }
            TimerBar({ remaining / duration }, warning, Modifier.align(Alignment.TopStart))
            if (controlMode == ControlMode.TOUCH) TapZones({ answer(Answer.SKIPPED) }, { answer(Answer.CORRECT) })
            if (controlMode == ControlMode.SWIPE) SwipeHint(Modifier.align(Alignment.BottomCenter).padding(bottom = 16.dp + safe.bottom))
            FlashLayer(flashCorrect, flashSkip)
            ParticleBurst(burst)
            if (settings.debugOverlay && tilt != null) DebugOverlay(debugText, Modifier.align(Alignment.BottomStart).padding(8.dp))
            CountdownOverlay(deck, cdText, cdFinal, cdTick, cdHidden, controlMode.hint)
        }
        PauseButton(
            Modifier.align(Alignment.TopEnd).padding(top = 12.dp + safe.top, end = max(14.dp, safe.right))
                .pressScale(0.88f) { togglePause() }.size(46.dp)
                .then(t("Pausa", "Pause").let { l -> Modifier.semantics { contentDescription = l } }),
        )
        PauseOverlay(paused, onResume = { paused = false }, onQuit = { state = GameState.ENDED; onHome() })
        TimesUpOverlay(timesUp)
    }
}
