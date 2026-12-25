package com.matsukiender.diloya.ui.duel

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.matsukiender.diloya.i18n.t
import com.matsukiender.diloya.ui.BodyStyle
import com.matsukiender.diloya.ui.DiloColors
import com.matsukiender.diloya.ui.DiloShapes
import com.matsukiender.diloya.ui.Fredoka
import com.matsukiender.diloya.ui.LocalMotion
import com.matsukiender.diloya.ui.Motion
import com.matsukiender.diloya.ui.Pill
import com.matsukiender.diloya.ui.boxShadow
import com.matsukiender.diloya.ui.textShadow

/**
 * Tarjeta que solo muestra el personaje mientras se mantiene presionada,
 * con un pequeño giro al voltearse. [onPeek] avisa la primera vez y cada vez.
 */
@Composable
internal fun HoldCard(
    character: String,
    color: Color,
    modifier: Modifier,
    forceShown: Boolean = false,
    big: Boolean = false,
    /** Línea chica bajo el texto revelado, como el tema en El impostor. */
    subtitle: String? = null,
    /** Texto de la tarjeta oculta; si no, «Mantén presionado para ver tu personaje». */
    hiddenText: String? = null,
    onPeek: () -> Unit = {},
) {
    var pressed by remember { mutableStateOf(false) }
    // El gesto se arma una sola vez: sin esto se quedaba con el aviso del primer
    // jugador y al segundo nunca se le marcaba como «ya lo vi».
    val peek by rememberUpdatedState(onPeek)
    val shown = pressed || forceShown
    val motion = LocalMotion.current
    val flip by animateFloatAsState(if (shown) 1f else 0f, tween(if (motion) 260 else 0, easing = Motion.EaseOut), label = "flip")
    val shape = RoundedCornerShape(DiloShapes.RadiusLg)
    Box(
        modifier
            .pointerInput(Unit) {
                detectTapGestures(onPress = {
                    pressed = true; peek()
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
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    character,
                    style = TextStyle(fontFamily = Fredoka, shadow = textShadow(Color.Black.copy(alpha = 0.35f), 4.dp, 16.dp)),
                    fontWeight = FontWeight.Bold, fontSize = size, lineHeight = size * 1.05f, color = Color.White,
                    textAlign = TextAlign.Center, maxLines = 3,
                )
                if (subtitle != null) {
                    Text(
                        subtitle, style = BodyStyle, fontWeight = FontWeight.Bold, fontSize = if (big) 16.sp else 12.sp,
                        color = Color.White, textAlign = TextAlign.Center,
                        modifier = Modifier.clip(Pill).background(Color.Black.copy(alpha = 0.25f)).padding(horizontal = 12.dp, vertical = 5.dp),
                    )
                }
            }
        } else {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("👆", fontSize = if (big) 40.sp else 20.sp)
                Text(
                    hiddenText ?: if (big) t("Mantén presionado para ver tu personaje", "Press and hold to see your character")
                    else t("Mantén presionado para ver el tuyo", "Hold to see yours"),
                    style = BodyStyle, fontWeight = FontWeight.Bold, fontSize = if (big) 17.sp else 13.sp,
                    color = DiloColors.Text, textAlign = TextAlign.Center,
                )
            }
        }
    }
}

