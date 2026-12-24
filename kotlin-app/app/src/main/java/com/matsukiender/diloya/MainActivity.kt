package com.matsukiender.diloya

import android.app.Activity
import android.content.Intent
import android.content.pm.ActivityInfo
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.matsukiender.diloya.audio.Feedback
import com.matsukiender.diloya.data.ControlMode
import com.matsukiender.diloya.data.Deck
import com.matsukiender.diloya.data.DeckParser
import com.matsukiender.diloya.data.Characters
import com.matsukiender.diloya.data.Store
import com.matsukiender.diloya.ui.duel.DuelResult
import com.matsukiender.diloya.ui.duel.DuelScreen
import com.matsukiender.diloya.ui.duel.DuelSummaryScreen
import com.matsukiender.diloya.ui.impostor.ImpostorResult
import com.matsukiender.diloya.ui.impostor.ImpostorScreen
import com.matsukiender.diloya.ui.impostor.ImpostorSummaryScreen
import com.matsukiender.diloya.game.PlayedWord
import com.matsukiender.diloya.i18n.Lang
import com.matsukiender.diloya.share.ShareFiles
import com.matsukiender.diloya.ui.DiloTheme
import com.matsukiender.diloya.ui.LocalMotion
import com.matsukiender.diloya.ui.LocalSafeArea
import com.matsukiender.diloya.ui.MeshBackground
import com.matsukiender.diloya.ui.SafeArea
import com.matsukiender.diloya.ui.animationsDisabled
import com.matsukiender.diloya.ui.game.GameScreen
import com.matsukiender.diloya.ui.game.SummaryScreen
import com.matsukiender.diloya.ui.home.HomeScreen
import com.matsukiender.diloya.ui.home.HomeSection
import com.matsukiender.diloya.ui.home.tiltAvailable

/** Las «páginas» de la 2.0.0: index.html y game.html (partida y resumen). */
private sealed interface Screen {
    data object Home : Screen
    data class Game(val deck: Deck, val difficulty: Int, val mode: ControlMode, val round: Int) : Screen
    data class Summary(val deck: Deck, val difficulty: Int, val mode: ControlMode, val results: List<PlayedWord>) : Screen
    /** Modo de personajes (3.3.0): partida y resumen. */
    /** [theme] null = Sorpresa: cada ronda sale de un tema distinto. */
    data class Duel(val theme: Deck?, val left: String, val right: String, val round: Int) : Screen
    /** El impostor: [deck] null = Sorpresa. */
    data class Impostor(val players: List<String>, val deck: Deck?, val impostors: Int, val hint: Boolean, val round: Int) : Screen
    data class ImpostorSummary(val game: Impostor, val result: ImpostorResult) : Screen
    data class DuelSummary(val theme: Deck?, val left: String, val right: String, val result: DuelResult) : Screen
}

class MainActivity : ComponentActivity() {
    private val insets = mutableStateOf(WindowInsetsCompat.CONSUMED)
    /** Un mazo que llegó de fuera: un QR leído con la cámara del sistema o un archivo .diloya. */
    private val incoming = mutableStateOf<String?>(null)

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        receive(intent)
    }

    private fun receive(intent: Intent?) {
        if (intent?.action != Intent.ACTION_VIEW) return
        val uri = intent.data ?: return
        incoming.value = when (uri.scheme) {
            "diloya" -> uri.toString()
            "content", "file" -> ShareFiles.read(this, uri).orEmpty()
            else -> return
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        val decks = DeckParser.loadAll(this)
        val themes = runCatching { Characters.loadAll(this) }.getOrDefault(emptyList())
        val store = Store(this)
        Lang.start(store.settings.language)
        val feedback = Feedback(this) { store.settings }
        if (savedInstanceState == null) receive(intent)
        // env(safe-area-inset-*): se leen de la ventana directamente.
        ViewCompat.setOnApplyWindowInsetsListener(window.decorView) { v, w ->
            insets.value = w
            ViewCompat.onApplyWindowInsets(v, w)
        }
        setContent {
            val density = LocalDensity.current
            val bars = insets.value.getInsets(WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout())
            val safe = with(density) { SafeArea(bars.top.toDp(), bars.bottom.toDp(), bars.left.toDp(), bars.right.toDp()) }
            CompositionLocalProvider(LocalSafeArea provides safe, LocalMotion provides !animationsDisabled()) {
                DiloTheme { DiloYaApp(decks, themes, store, feedback, incoming.value) { incoming.value = null } }
            }
        }
    }
}

@Composable
private fun DiloYaApp(
    decks: List<Deck>,
    themes: List<Deck>,
    store: Store,
    feedback: Feedback,
    incoming: String?,
    onIncomingHandled: () -> Unit,
) {
    var screen by remember { mutableStateOf<Screen>(Screen.Home) }
    // Menú de modos o lista de mazos: al volver de una partida se queda donde estabas.
    var homeSection by remember { mutableStateOf(HomeSection.MENU) }
    val inGame = screen is Screen.Game || screen is Screen.Duel || screen is Screen.Impostor
    val context = LocalContext.current

    // Partida: pantalla encendida y sin barras (keepAwake, setImmersive). El modo
    // clásico va en horizontal (lockLandscape); el de personajes, en vertical,
    // porque el celular pasa de mano en mano.
    val landscape = screen is Screen.Game
    val activity = context as? Activity
    DisposableEffect(inGame, landscape) {
        val window = activity?.window
        activity?.requestedOrientation = when {
            landscape -> ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
            inGame -> ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
            else -> ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        }
        if (window != null) {
            val bars = WindowCompat.getInsetsController(window, window.decorView)
            if (inGame) {
                window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                bars.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                bars.hide(WindowInsetsCompat.Type.systemBars())
            } else {
                window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                bars.show(WindowInsetsCompat.Type.systemBars())
            }
        }
        onDispose { }
    }

    // Un solo fondo para toda la app: entre pantallas nunca queda un cuadro vacío.
    MeshBackground(animated = !inGame) {
        AnimatedContent(
            targetState = screen,
            transitionSpec = { fadeIn(tween(250)) togetherWith fadeOut(tween(250)) },
            contentKey = { s ->
                when (s) {
                    is Screen.Game -> "game-${s.round}"
                    is Screen.Duel -> "duel-${s.round}"
                    is Screen.Impostor -> "impostor-${s.round}"
                    else -> s::class.simpleName
                }
            },
            label = "pantallas",
        ) { current ->
            when (current) {
                Screen.Home -> HomeScreen(
                    decks, store, feedback,
                    onPlay = { deck, difficulty ->
                        var mode = store.settings.controlMode
                        if (mode == ControlMode.GYRO && !tiltAvailable(context)) mode = ControlMode.TOUCH // sin sensor → botones
                        screen = Screen.Game(deck, difficulty, mode, 0)
                    },
                    incoming = incoming,
                    onIncomingHandled = onIncomingHandled,
                    themes = themes,
                    onDuel = { theme, left, right -> screen = Screen.Duel(theme, left, right, 0) },
                    onImpostor = { players, deck, impostors, hint -> screen = Screen.Impostor(players, deck, impostors, hint, 0) },
                    section = homeSection,
                    onSection = { homeSection = it },
                )
                is Screen.Game -> GameScreen(
                    deck = current.deck,
                    difficulty = current.difficulty,
                    controlMode = current.mode,
                    settings = store.settings,
                    feedback = feedback,
                    onRoundEnd = { results -> screen = Screen.Summary(current.deck, current.difficulty, current.mode, results) },
                    onHome = { screen = Screen.Home },
                )
                is Screen.Duel -> DuelScreen(
                    themes = current.theme?.let { listOf(it) } ?: themes,
                    surprise = current.theme == null,
                    leftName = current.left,
                    rightName = current.right,
                    settings = store.settings,
                    feedback = feedback,
                    onRoundEnd = { result -> screen = Screen.DuelSummary(current.theme, current.left, current.right, result) },
                    onHome = { screen = Screen.Home },
                )
                is Screen.Impostor -> ImpostorScreen(
                    players = current.players,
                    decks = current.deck?.let { listOf(it) } ?: (decks + themes),
                    surprise = current.deck == null,
                    impostors = current.impostors,
                    hint = current.hint,
                    feedback = feedback,
                    onEnd = { result -> screen = Screen.ImpostorSummary(current, result) },
                    onHome = { screen = Screen.Home },
                )
                is Screen.ImpostorSummary -> ImpostorSummaryScreen(
                    result = current.result,
                    feedback = feedback,
                    onRematch = { screen = current.game.copy(round = System.identityHashCode(current) + 1) },
                    onHome = { screen = Screen.Home },
                )
                is Screen.DuelSummary -> DuelSummaryScreen(
                    theme = current.theme,
                    leftName = current.left,
                    rightName = current.right,
                    result = current.result,
                    feedback = feedback,
                    onRematch = { screen = Screen.Duel(current.theme, current.left, current.right, System.identityHashCode(current) + 1) },
                    onHome = { screen = Screen.Home },
                )
                is Screen.Summary -> SummaryScreen(
                    deck = current.deck,
                    results = current.results,
                    feedback = feedback,
                    onReplay = { screen = Screen.Game(current.deck, current.difficulty, current.mode, System.identityHashCode(current) + 1) },
                    onHome = { screen = Screen.Home },
                )
            }
        }
    }
}
