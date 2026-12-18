package com.matsukiender.diloya.ui

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.matsukiender.diloya.data.Deck
import com.matsukiender.diloya.feedback.Feedback
import com.matsukiender.diloya.game.Answer
import com.matsukiender.diloya.game.Round
import com.matsukiender.diloya.sensor.TiltAction
import com.matsukiender.diloya.sensor.TiltDetector
import kotlinx.coroutines.delay

@Composable
fun CountdownScreen(deck: Deck, effectsOn: Boolean, onDone: () -> Unit) {
    var count by remember { mutableIntStateOf(3) }
    LaunchedEffect(Unit) {
        while (count > 0) { delay(800); count-- }
        onDone()
    }
    Box(
        Modifier.fillMaxSize().background(deckBrush(deck)),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text("Pon el celular en tu frente", color = Color.White, fontSize = 22.sp)
            Text(
                if (count > 0) count.toString() else "¡Ya!",
                color = Color.White, fontSize = 120.sp, fontWeight = FontWeight.Bold,
            )
            Text(deck.name, color = Color.White.copy(0.9f), fontSize = 20.sp)
        }
    }
}

@Composable
fun GameScreen(
    deck: Deck,
    difficulty: Int,
    effectsOn: Boolean,
    feedback: Feedback,
    onFinish: (Round) -> Unit,
) {
    val context = LocalContext.current
    val round = remember { Round(deck, difficulty) }
    var word by remember { mutableStateOf(round.current) }
    var secondsLeft by remember { mutableIntStateOf(round.durationSeconds) }
    var burst by remember { mutableIntStateOf(0) }
    var finished by remember { mutableStateOf(false) }

    fun finish() {
        if (finished) return
        finished = true
        feedback.finish()
        onFinish(round)
    }

    fun answer(a: Answer) {
        if (finished) return
        round.answer(a)
        if (a == Answer.CORRECT) { feedback.correct(); burst++ } else feedback.pass()
        word = round.current
        if (round.finished) finish()
    }

    LaunchedEffect(Unit) {
        while (secondsLeft > 0 && !finished) {
            delay(1000)
            secondsLeft--
            if (secondsLeft in 1..5) feedback.tick()
        }
        if (!finished) { round.timeUp(); finish() }
    }

    DisposableEffect(Unit) {
        val manager = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
        val sensor = manager.getDefaultSensor(Sensor.TYPE_GRAVITY)
            ?: manager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        val detector = TiltDetector()
        var calibrated = false
        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                val angle = detector.angleFromGravity(
                    event.values[0], event.values[1], event.values[2]
                )
                if (!calibrated) { detector.calibrate(angle); calibrated = true; return }
                when (detector.onAngle(angle, System.currentTimeMillis())) {
                    TiltAction.CORRECT -> answer(Answer.CORRECT)
                    TiltAction.PASS -> answer(Answer.PASS)
                    null -> Unit
                }
            }
            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
        }
        if (sensor != null) {
            manager.registerListener(listener, sensor, SensorManager.SENSOR_DELAY_GAME)
        }
        onDispose { manager.unregisterListener(listener) }
    }

    Box(Modifier.fillMaxSize().background(deckBrush(deck))) {
        Column(
            Modifier.fillMaxSize().padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Aciertos: ${round.score}", color = Color.White, fontSize = 20.sp)
                Text(
                    "$secondsLeft s",
                    color = if (secondsLeft <= 5) Color(0xFFFF5252) else Color.White,
                    fontSize = 24.sp, fontWeight = FontWeight.Bold,
                )
            }
            Text(
                word?.text ?: "",
                color = Color.White, fontSize = 64.sp, fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
            )
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                OutlinedButton(
                    onClick = { answer(Answer.PASS) },
                    modifier = Modifier.weight(1f),
                ) { Text("Pasar", fontSize = 22.sp, color = Color.White) }
                Button(
                    onClick = { answer(Answer.CORRECT) },
                    modifier = Modifier.weight(1f),
                ) { Text("¡Correcto!", fontSize = 22.sp) }
            }
        }
        ConfettiBurst(burst, effectsOn, Modifier.fillMaxSize())
    }
}

@Composable
fun SummaryScreen(deck: Deck, round: Round, effectsOn: Boolean, onHome: () -> Unit) {
    Box(Modifier.fillMaxSize().background(deckBrush(deck))) {
        Column(
            Modifier.fillMaxSize().padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                if (round.endedByWords) "¡Terminaste!" else "¡Tiempo!",
                color = Color.White, fontSize = 44.sp, fontWeight = FontWeight.Bold,
            )
            Text(
                "${round.score} aciertos de ${round.played.size}",
                color = Color.White, fontSize = 24.sp,
            )
            val stars = when {
                round.score >= 10 -> "★★★"
                round.score >= 6 -> "★★"
                round.score >= 3 -> "★"
                else -> ""
            }
            if (stars.isNotEmpty()) {
                Text(stars, color = Color(0xFFFFC107), fontSize = 40.sp)
            }
            Column(Modifier.weight(1f).padding(vertical = 16.dp)) {
                round.played.forEach { played ->
                    Text(
                        (if (played.answer == Answer.CORRECT) "✓ " else "✗ ") +
                            played.word.text,
                        color = Color.White, fontSize = 19.sp,
                    )
                }
            }
            Button(onClick = onHome, Modifier.fillMaxWidth()) {
                Text("Volver a los mazos", fontSize = 20.sp)
            }
        }
        ConfettiBurst(1, effectsOn, Modifier.fillMaxSize())
    }
}
