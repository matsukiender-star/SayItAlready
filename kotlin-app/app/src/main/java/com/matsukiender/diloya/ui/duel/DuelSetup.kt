package com.matsukiender.diloya.ui.duel

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.matsukiender.diloya.data.DUEL_MINUTES
import com.matsukiender.diloya.data.Deck
import com.matsukiender.diloya.i18n.t
import com.matsukiender.diloya.ui.BodyStyle
import com.matsukiender.diloya.ui.CloseButton
import com.matsukiender.diloya.ui.DialogLayer
import com.matsukiender.diloya.ui.DiloButton
import com.matsukiender.diloya.ui.DiloColors
import com.matsukiender.diloya.ui.DiloShapes
import com.matsukiender.diloya.ui.FitText
import com.matsukiender.diloya.ui.Fredoka
import com.matsukiender.diloya.ui.Segmented
import com.matsukiender.diloya.ui.deckBrush
import com.matsukiender.diloya.ui.home.Field
import com.matsukiender.diloya.ui.home.FieldLabel
import com.matsukiender.diloya.ui.pressScale
import com.matsukiender.diloya.ui.rise

/** Colores de cada mitad: rosa a la izquierda, azul a la derecha. */
val LeftColor = Color(0xFFFF3D7F)
val RightColor = Color(0xFF29B6F6)

/** El tema «Sorpresa»: cada ronda sale de un tema distinto. */
private const val SURPRISE = "__sorpresa"

/**
 * Antes de jugar el modo de personajes: cómo se juega en tres líneas, el
 * tema (o «Sorpresa»), los nombres de los dos jugadores y si la ronda tiene
 * tiempo. Nombres y tiempo se guardan para la próxima.
 */
@Composable
fun DuelSetupDialog(
    visible: Boolean,
    themes: List<Deck>,
    leftName: String,
    rightName: String,
    minutes: Int,
    onNames: (String, String) -> Unit,
    onMinutes: (Int) -> Unit,
    onDismiss: () -> Unit,
    /** null = Sorpresa. */
    onStart: (Deck?) -> Unit,
) {
    DialogLayer(visible && themes.isNotEmpty(), onDismiss) {
        var picked by remember { mutableStateOf(themes.firstOrNull()?.id) }
        val surprise = remember(themes) {
            Deck(
                id = SURPRISE, name = "Sorpresa", description = "", icon = "🎲", category = "",
                colorA = 0xFF7C5CFFL, colorB = 0xFF29B6F6L, words = emptyList(), nameEn = "Surprise",
            )
        }
        Box(Modifier.fillMaxWidth()) {
            Column(Modifier.fillMaxWidth()) {
                Text(
                    t("🎭 Modo personajes", "🎭 Character mode"), style = TextStyle(fontFamily = Fredoka),
                    fontWeight = FontWeight.Bold, fontSize = 25.6.sp, color = DiloColors.Text,
                    modifier = Modifier.padding(end = 40.dp, bottom = 8.dp),
                )
                Rule("1", t("Cada quien tiene un personaje secreto. La app se lo enseña a cada uno sin que el otro vea.", "Each of you gets a secret character. The app shows it to each one without the other seeing."), 0)
                Rule("2", t("Los dos personajes tienen algo en común. Háganse preguntas de sí o no para adivinar el del otro.", "Both characters have something in common. Ask yes-or-no questions to guess the other's."), 1)
                Rule("3", t("¿Ya sabes? Pica «¡Ya sé!» y di el nombre. Tienes 2 intentos por ronda; gana quien gane 2 de 3.", "Know it? Tap “I know!” and say the name. You get 2 tries per round; first to win 2 of 3 wins."), 2)

                FieldLabel(t("Tema", "Theme"))
                (themes + surprise).chunked(2).forEachIndexed { row, pair ->
                    Row(Modifier.fillMaxWidth().padding(bottom = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        pair.forEachIndexed { i, theme ->
                            ThemeTile(theme, theme.id == picked, Modifier.weight(1f).rise(theme.id, (row * 2 + i) * 50)) { picked = theme.id }
                        }
                        if (pair.size == 1) Spacer(Modifier.weight(1f))
                    }
                }

                Row(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Column(Modifier.weight(1f)) {
                        FieldLabel(t("Jugador 1", "Player 1"))
                        Field(leftName, { if (it.length <= 16) onNames(it, rightName) }, t("Nombre", "Name"))
                        Box(Modifier.padding(top = 6.dp).fillMaxWidth().height(4.dp).clip(RoundedCornerShape(2.dp)).background(LeftColor))
                    }
                    Column(Modifier.weight(1f)) {
                        FieldLabel(t("Jugador 2", "Player 2"))
                        Field(rightName, { if (it.length <= 16) onNames(leftName, it) }, t("Nombre", "Name"))
                        Box(Modifier.padding(top = 6.dp).fillMaxWidth().height(4.dp).clip(RoundedCornerShape(2.dp)).background(RightColor))
                    }
                }
                Column(Modifier.padding(top = 14.dp, bottom = 16.dp)) {
                    FieldLabel(t("Tiempo por ronda", "Time per round"))
                    Segmented(
                        DUEL_MINUTES.map { m -> m to if (m == 0) t("Sin tiempo", "No limit") else "$m min" },
                        minutes, onMinutes,
                    )
                }
                DiloButton(t("¡Jugar!", "Play!"), xl = true) {
                    if (picked == SURPRISE) onStart(null) else themes.firstOrNull { it.id == picked }?.let(onStart)
                }
            }
            CloseButton(onDismiss, Modifier.align(Alignment.TopEnd).offset(x = 8.dp, y = (-12).dp))
        }
    }
}

@Composable
private fun Rule(n: String, text: String, index: Int) {
    Row(Modifier.fillMaxWidth().padding(bottom = 8.dp).rise(n, index * 60), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
            n, style = BodyStyle, fontWeight = FontWeight.ExtraBold, fontSize = 13.sp, color = DiloColors.Text,
            textAlign = TextAlign.Center,
            modifier = Modifier.clip(RoundedCornerShape(50)).background(DiloColors.Brand1.copy(alpha = 0.3f)).padding(horizontal = 8.dp, vertical = 2.dp),
        )
        Text(text, style = BodyStyle, fontSize = 14.4.sp, color = DiloColors.TextMuted, modifier = Modifier.weight(1f))
    }
    if (index == 2) Spacer(Modifier.height(10.dp))
}

@Composable
private fun ThemeTile(theme: Deck, selected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val shape = RoundedCornerShape(DiloShapes.Radius)
    Column(
        modifier.pressScale(0.95f, onClick = onClick)
            .graphicsLayer { alpha = if (selected) 1f else 0.78f }
            .clip(shape).background(deckBrush(theme))
            .border(if (selected) 3.dp else 1.dp, if (selected) Color.White else DiloColors.Stroke, shape)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(theme.icon, fontSize = 24.sp, modifier = Modifier.weight(1f))
            if (selected) Text("✓", style = BodyStyle, fontWeight = FontWeight.ExtraBold, fontSize = 18.sp, color = Color.White)
        }
        FitText(theme.title, style = TextStyle(fontFamily = Fredoka), fontWeight = FontWeight.Bold, fontSize = 16.sp, color = Color.White)
        Text(
            if (theme.id == SURPRISE) t("Un tema por ronda", "A theme per round") else t("${theme.words.size} personajes", "${theme.words.size} characters"),
            style = BodyStyle, fontSize = 12.sp, color = Color.White.copy(alpha = 0.85f),
        )
    }
}
