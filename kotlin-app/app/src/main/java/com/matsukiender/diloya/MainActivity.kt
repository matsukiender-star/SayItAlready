package com.matsukiender.diloya

import android.app.Activity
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
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.matsukiender.diloya.data.Deck
import com.matsukiender.diloya.data.DeckParser
import com.matsukiender.diloya.data.Prefs
import com.matsukiender.diloya.feedback.Feedback
import com.matsukiender.diloya.game.Phase
import com.matsukiender.diloya.game.Round
import com.matsukiender.diloya.ui.AuroraBackground
import com.matsukiender.diloya.ui.CountdownScreen
import com.matsukiender.diloya.ui.DiloTheme
import com.matsukiender.diloya.ui.GameScreen
import com.matsukiender.diloya.ui.SummaryScreen
import com.matsukiender.diloya.ui.animationsDisabled
import com.matsukiender.diloya.ui.home.HomeScreen

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        val decks = DeckParser.loadAll(this)
        val feedback = Feedback(this)
        val prefs = Prefs(this)
        setContent {
            DiloTheme { DiloYaApp(decks, feedback, prefs) }
        }
    }
}

@Composable
private fun DiloYaApp(decks: List<Deck>, feedback: Feedback, prefs: Prefs) {
    var phase by remember { mutableStateOf(Phase.HOME) }
    var deck by remember { mutableStateOf<Deck?>(null) }
    var difficulty by remember { mutableStateOf(1) }
    var round by remember { mutableStateOf<Round?>(null) }
    var effectsOn by remember { mutableStateOf(prefs.effectsOn) }
    var favorites by remember { mutableStateOf(prefs.favorites) }
    val entered = remember { mutableSetOf<String>() }
    val noAnimations = animationsDisabled()
    val effects = effectsOn && !noAnimations
    val inGame = phase == Phase.COUNTDOWN || phase == Phase.PLAYING

    // Horizontal, pantalla encendida y sin barras solo en cuenta y partida.
    val activity = LocalContext.current as? Activity
    DisposableEffect(inGame) {
        val window = activity?.window
        activity?.requestedOrientation = if (inGame) {
            ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
        } else {
            ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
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

    // Un solo fondo para toda la app: nunca se queda un cuadro vacío entre pantallas.
    AuroraBackground(
        animated = effects && (phase == Phase.HOME || phase == Phase.SUMMARY),
        blurred = effects && !inGame,
    ) {
        AnimatedContent(
            targetState = phase,
            transitionSpec = {
                val ms = if (effects) 280 else 0
                fadeIn(tween(ms)) togetherWith fadeOut(tween(ms))
            },
            label = "pantallas",
        ) { current ->
            when (current) {
                Phase.HOME -> HomeScreen(
                    decks = decks,
                    favorites = favorites,
                    effectsOn = effects,
                    entered = entered,
                    onToggleFavorite = { id -> prefs.toggleFavorite(id); favorites = prefs.favorites },
                    onEffectsChange = { on -> prefs.setEffects(on); effectsOn = on },
                ) { chosen, diff ->
                    deck = chosen
                    difficulty = diff
                    phase = Phase.COUNTDOWN
                }
                Phase.COUNTDOWN -> deck?.let {
                    CountdownScreen(it, effects) { phase = Phase.PLAYING }
                }
                Phase.PLAYING -> deck?.let {
                    GameScreen(it, difficulty, effects, feedback) { finished ->
                        round = finished
                        phase = Phase.SUMMARY
                    }
                }
                Phase.SUMMARY -> {
                    val currentDeck = deck
                    val currentRound = round
                    if (currentDeck != null && currentRound != null) {
                        SummaryScreen(currentDeck, currentRound, effects) { phase = Phase.HOME }
                    }
                }
            }
        }
    }
}
