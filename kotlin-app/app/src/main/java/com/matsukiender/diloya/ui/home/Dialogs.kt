package com.matsukiender.diloya.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.matsukiender.diloya.ui.DiloColors
import com.matsukiender.diloya.ui.Fredoka
import com.matsukiender.diloya.ui.pressClick

@Composable
private fun Panel(title: String, onClose: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    Dialog(onDismissRequest = onClose) {
        val shape = RoundedCornerShape(28.dp)
        Column(
            Modifier.fillMaxWidth().background(DiloColors.SurfaceStrong, shape)
                .border(1.dp, DiloColors.Stroke, shape)
                .padding(20.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(title, fontFamily = Fredoka, fontWeight = FontWeight.Bold, fontSize = 24.sp,
                    color = DiloColors.Text, modifier = Modifier.weight(1f))
                Text("Cerrar", color = DiloColors.Brand1, fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.pressClick(0.9f, onClose).padding(8.dp))
            }
            Column(
                Modifier.padding(top = 10.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                content = content,
            )
        }
    }
}

@Composable
fun SettingsDialog(effectsOn: Boolean, onEffectsChange: (Boolean) -> Unit, onClose: () -> Unit) {
    Panel("Ajustes", onClose) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Efectos visuales", color = DiloColors.Text, fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
                Text(
                    "Fondo animado, brillos, confeti y estrellas. Apágalos si tu celular va lento.",
                    color = DiloColors.TextMuted, fontSize = 13.sp,
                )
            }
            Switch(
                effectsOn, onEffectsChange,
                colors = SwitchDefaults.colors(checkedTrackColor = DiloColors.Brand1),
            )
        }
        Text(
            "Si Android tiene las animaciones quitadas, la app también las quita.",
            color = DiloColors.TextDim, fontSize = 12.sp,
        )
    }
}

private val steps = listOf(
    "Elige un mazo." to " Películas, animales, mímica… ¡el que tu grupo domine!",
    "Ponte el teléfono en la frente" to " con la pantalla hacia tus amigos. Tú no puedes ver la palabra.",
    "Tus amigos te dan pistas" to " sin decir la palabra: pueden describir, actuar o hacer sonidos.",
    "Inclina hacia abajo" to " si adivinaste ✅ o hacia arriba para pasar ⏭️. Los botones también sirven.",
    "¡Gánale al reloj!" to " Adivina todas las que puedas antes de que se acabe el tiempo.",
)

@Composable
fun HelpDialog(onClose: () -> Unit) {
    Panel("Cómo jugar", onClose) {
        Text("Un juego de adivinanzas para jugar en grupo.", color = DiloColors.TextMuted, fontSize = 14.sp)
        steps.forEachIndexed { i, (bold, rest) ->
            Text(
                buildAnnotatedString {
                    withStyle(SpanStyle(color = DiloColors.Brand2, fontWeight = FontWeight.Bold)) { append("${i + 1}. ") }
                    withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append(bold) }
                    append(rest)
                },
                color = DiloColors.Text, fontSize = 15.sp,
            )
        }
        Text(
            "Al terminar la cuenta 3-2-1 la app toma tu postura como punto de partida.",
            color = DiloColors.TextDim, fontSize = 12.sp,
        )
    }
}
