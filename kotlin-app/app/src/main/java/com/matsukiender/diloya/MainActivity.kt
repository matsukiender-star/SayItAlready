package com.matsukiender.diloya

import android.app.Activity
import android.content.pm.ActivityInfo
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import com.matsukiender.diloya.data.Deck
import com.matsukiender.diloya.data.DeckParser
import com.matsukiender.diloya.feedback.Feedback
import com.matsukiender.diloya.game.Phase
import com.matsukiender.diloya.game.Round
import com.matsukiender.diloya.ui.CountdownScreen
import com.matsukiender.diloya.ui.GameScreen
import com.matsukiender.diloya.ui.HomeScreen
import com.matsukiender.diloya.ui.SummaryScreen
import com.matsukiender.diloya.ui.animationsDisabled

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val decks = DeckParser.loadAll(this)
        val feedback = Feedback(this)
        setContent {
            MaterialTheme {
                Surface { DiloYaApp(decks, feedback) }
            }
        }
    }
}

@Composable
private fun DiloYaApp(decks: List<Deck>, feedback: Feedback) {
    var phase by remember { mutableStateOf(Phase.HOME) }
    var deck by remember { mutableStateOf<Deck?>(null) }
    var difficulty by remember { mutableStateOf(1) }
    var round by remember { mutableStateOf<Round?>(null) }
    var effectsOn by remember { mutableStateOf(true) }
    val noAnimations = animationsDisabled()
    val effects = effectsOn && !noAnimations

    // Horizontal y pantalla encendida solo en cuenta y partida.
    val activity = LocalContext.current as? Activity
    DisposableEffect(phase) {
        val inGame = phase == Phase.COUNTDOWN || phase == Phase.PLAYING
        activity?.requestedOrientation = if (inGame) {
            ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
        } else {
            ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        }
        if (inGame) {
            activity?.window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        } else {
            activity?.window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
        onDispose { }
    }

    when (phase) {
        Phase.HOME -> HomeScreen(decks, effectsOn, { effectsOn = it }) { chosen, diff ->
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
            } else {
                phase = Phase.HOME
            }
        }
    }
}
