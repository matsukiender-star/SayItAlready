package com.matsukiender.diloya.ui.home

import com.matsukiender.diloya.i18n.Lang
import com.matsukiender.diloya.i18n.t
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.InlineTextContent
import androidx.compose.foundation.text.appendInlineContent
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.Placeholder
import androidx.compose.ui.text.PlaceholderVerticalAlign
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.matsukiender.diloya.ui.BodyStyle
import com.matsukiender.diloya.ui.CloseButton
import com.matsukiender.diloya.ui.DialogLayer
import com.matsukiender.diloya.ui.DiloButton
import com.matsukiender.diloya.ui.DiloColors
import com.matsukiender.diloya.ui.DiloShapes
import com.matsukiender.diloya.ui.Fredoka
import com.matsukiender.diloya.ui.Gradients
import com.matsukiender.diloya.ui.LocalMotion
import com.matsukiender.diloya.ui.Motion
import com.matsukiender.diloya.ui.pressScale
import com.matsukiender.diloya.ui.rise

private class HelpPage(val hero: List<String>, val tiltPhone: Boolean, val title: String, val intro: String, val steps: List<AnnotatedString>)

/** Texto con partes en negrita: «**negrita** normal». Y [kbd] para teclas. */
private fun rich(src: String): AnnotatedString = buildAnnotatedString {
    val parts = Regex("""\*\*(.+?)\*\*|\[(.+?)]""").findAll(src)
    var last = 0
    for (m in parts) {
        append(src.substring(last, m.range.first))
        val bold = m.groupValues[1]
        val key = m.groupValues[2]
        if (bold.isNotEmpty()) {
            withStyle(SpanStyle(color = DiloColors.Text, fontWeight = FontWeight.Bold)) { append(bold) }
        } else {
            appendInlineContent("kbd:$key", key)
        }
        last = m.range.last + 1
    }
    append(src.substring(last))
}

private fun helpPages() = listOf(
    HelpPage(
        listOf("📱", "🙂"), true, t("Cómo jugar", "How to play"), t("Un juego de adivinanzas para jugar en grupo.", "A guessing game to play in a group."),
        listOf(
            t("**Elige un mazo.** Películas, animales, mímica… ¡el que tu grupo domine!", "**Pick a deck.** Movies, animals, charades… whatever your group knows best!"),
            t("**Ponte el teléfono en la frente** con la pantalla hacia tus amigos. Tú no puedes ver la palabra.", "**Put the phone on your forehead** with the screen facing your friends. You can't see the word."),
            t("**Tus amigos te dan pistas** sin decir la palabra: pueden describir, actuar o hacer sonidos.", "**Your friends give you clues** without saying the word: they can describe it, act it out or make sounds."),
            t("**Inclina hacia abajo** si adivinaste ✅ o **hacia arriba** para pasar ⏭️.", "**Tilt down** if you got it ✅ or **up** to pass ⏭️."),
            t("**¡Gánale al reloj!** Adivina todas las que puedas antes de que se acabe el tiempo.", "**Beat the clock!** Guess as many as you can before time runs out."),
        ).map(::rich),
    ),
    HelpPage(
        listOf("↕️"), false, t("Controles", "Controls"), t("Cámbialos en ⚙️ Ajustes.", "Change them in ⚙️ Settings."),
        listOf(
            t("**Giroscopio:** inclina el teléfono. Al terminar la cuenta 3-2-1 se calibra con tu postura.", "**Gyroscope:** tilt the phone. When the 3-2-1 countdown ends it calibrates to your posture."),
            t("**Deslizar:** desliza a la derecha para acierto y a la izquierda para pasar.", "**Swipe:** swipe right for correct and left to pass."),
            t("**Botones:** toca la mitad derecha (acierto) o izquierda (pasar).", "**Buttons:** tap the right half (correct) or the left half (pass)."),
            t("**Teclado:** [Espacio] acierto, [Enter] pasar, [Esc] pausa.", "**Keyboard:** [Space] correct, [Enter] pass, [Esc] pause."),
            t("**Sensibilidad:** si el giroscopio cuenta de más o de menos, ajústala en Ajustes.", "**Sensitivity:** if the gyroscope counts too much or too little, adjust it in Settings."),
        ).map(::rich),
    ),
    HelpPage(
        listOf("🛠️"), false, t("Crea tus mazos", "Make your decks"), t("Haz mazos con chistes locales y compártelos.", "Make decks with your inside jokes and share them."),
        listOf(
            t("**Toca la tarjeta ＋ Crear mazo** al final de la lista.", "**Tap the ＋ Create deck card** at the end of the list."),
            t("**Ponle nombre, ícono y colores**, y agrega palabras de dificultad Fácil, Normal o Difícil.", "**Give it a name, icon and colors**, and add words with Easy, Normal or Hard difficulty."),
            t("**Compártelos** con su código QR, un archivo o copiando el código. Para agregar uno que te mandaron, toca **Recibir mazo**.", "**Share them** with their QR code, a file or by copying the code. To add one someone sent you, tap **Get a deck**."),
            t("**Edita o borra** tus mazos con el botón ✏️ de su tarjeta.", "**Edit or delete** your decks with the ✏️ button on their card."),
        ).map(::rich),
    ),
)

/** <kbd>: tecla con fondo claro. */
private fun kbdContent(keys: List<String>): Map<String, InlineTextContent> = keys.associate { key ->
    "kbd:$key" to InlineTextContent(
        Placeholder((key.length * 0.5f + 0.9f).em, 1.45.em, PlaceholderVerticalAlign.TextCenter),
    ) {
        Box(
            Modifier.clip(RoundedCornerShape(6.dp)).background(Color.White.copy(alpha = 0.12f)).padding(horizontal = 6.dp, vertical = 1.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(key, style = BodyStyle, fontSize = 11.8.sp, fontWeight = FontWeight.Bold, color = DiloColors.Text, maxLines = 1)
        }
    }
}

/** <help-dialog>: «Cómo jugar» en tres páginas con puntos. */
@Composable
fun HelpDialog(visible: Boolean, onDismiss: () -> Unit, initialPage: Int = 0) {
    DialogLayer(visible, onDismiss) {
        var page by remember { mutableIntStateOf(initialPage) }
        LaunchedEffect(visible) { if (visible) page = initialPage }
        val pages = helpPages()
        val last = pages.size - 1
        val p = pages[page]
        Box(Modifier.fillMaxWidth()) {
            Column(Modifier.fillMaxWidth()) {
                Column(Modifier.rise(page)) {
                    HelpHero(p)
                    Text(
                        p.title, style = TextStyle(fontFamily = Fredoka), fontWeight = FontWeight.Bold, fontSize = 25.6.sp,
                        color = DiloColors.Text, modifier = Modifier.padding(bottom = 6.dp),
                    )
                    Text(p.intro, style = BodyStyle, fontSize = 16.sp, color = DiloColors.TextMuted, modifier = Modifier.padding(bottom = 14.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        val kbd = remember(Lang.code) { kbdContent(listOf(t("Espacio", "Space"), "Enter", "Esc")) }
                        p.steps.forEachIndexed { i, step ->
                            Box(
                                Modifier.fillMaxWidth().clip(RoundedCornerShape(DiloShapes.Radius)).background(DiloColors.Surface)
                                    .padding(start = 50.dp, end = 12.dp, top = 12.dp, bottom = 12.dp),
                            ) {
                                Text(
                                    step, inlineContent = kbd, style = BodyStyle, fontSize = 14.72.sp, lineHeight = 20.6.sp,
                                    color = DiloColors.TextMuted,
                                )
                                Box(
                                    Modifier.offset(x = (-38).dp).size(26.dp).clip(CircleShape).background(Gradients.Brand),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text("${i + 1}", style = BodyStyle, fontWeight = FontWeight.ExtraBold, fontSize = 13.6.sp, color = Color.White)
                                }
                            }
                        }
                    }
                }
                Row(Modifier.fillMaxWidth().padding(top = 18.dp), verticalAlignment = Alignment.CenterVertically) {
                    NavBtn(t("← Atrás", "← Back"), page > 0) { page = (page - 1).coerceAtLeast(0) }
                    Box(Modifier.weight(1f), contentAlignment = Alignment.Center) { Dots(pages.size, page) }
                    NavBtn(t("Siguiente →", "Next →"), page < last) { page = (page + 1).coerceAtMost(last) }
                }
                if (page == last) {
                    DiloButton(t("¡Entendido!", "Got it!"), Modifier.fillMaxWidth().padding(top = 12.dp), onClick = onDismiss)
                }
            }
            CloseButton(onDismiss, Modifier.align(Alignment.TopEnd).offset(x = 8.dp, y = (-12).dp))
        }
    }
}

@Composable
private fun HelpHero(p: HelpPage) {
    val motion = LocalMotion.current
    val infinite = rememberInfiniteTransition(label = "htp")
    val tilt = if (motion) infinite.animateFloat(
        0f, 0f,
        infiniteRepeatable(keyframes {
            durationMillis = 2400
            0f at 0 using Motion.CssEaseInOut
            -22f at 600 using Motion.CssEaseInOut
            22f at 1440 using Motion.CssEaseInOut
            0f at 2400
        }),
        label = "tilt",
    ).value else 0f
    val float = if (motion) infinite.animateFloat(
        0f, 1f, infiniteRepeatable(tween(1300, easing = Motion.CssEaseInOut), RepeatMode.Reverse), label = "float",
    ).value else 0f
    Row(
        Modifier.fillMaxWidth().padding(bottom = 8.dp).height(92.dp)
            .clip(RoundedCornerShape(DiloShapes.Radius)).background(Gradients.Brand3),
        horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        p.hero.forEachIndexed { i, e ->
            Text(
                e, fontSize = 48.sp,
                modifier = Modifier.graphicsLayer {
                    if (p.tiltPhone && i == 0) {
                        transformOrigin = TransformOrigin(0.5f, 1f)
                        rotationZ = tilt
                    } else if (!p.tiltPhone) {
                        translationY = -8.dp.toPx() * float
                        rotationZ = -4f + 8f * float
                    }
                },
            )
        }
    }
}

@Composable
private fun NavBtn(text: String, visible: Boolean, onClick: () -> Unit) {
    Text(
        text, style = BodyStyle, fontWeight = FontWeight.Bold, fontSize = 16.sp, color = DiloColors.TextMuted,
        modifier = Modifier.graphicsLayer { alpha = if (visible) 1f else 0f }
            .then(if (visible) Modifier.pressScale(0.95f, onClick = onClick) else Modifier)
            .padding(horizontal = 12.dp, vertical = 10.dp),
    )
}

@Composable
private fun Dots(count: Int, active: Int) {
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        repeat(count) { i ->
            val w by animateDpAsState(if (i == active) 22.dp else 8.dp, tween(Motion.DUR, easing = Motion.EaseOut), label = "dot")
            val c by animateColorAsState(if (i == active) DiloColors.Brand1 else Color.White.copy(alpha = 0.25f), tween(Motion.DUR), label = "dotc")
            Box(Modifier.width(w).height(8.dp).clip(RoundedCornerShape(4.dp)).background(c))
        }
    }
}
