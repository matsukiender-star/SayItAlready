package com.matsukiender.diloya.ui

import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Pantalla de «En reparación» para lo que todavía no funciona, con el mismo
 * borde punteado de la tarjeta «＋ Crear mazo» y la llave que se mueve
 * como la mano de «¿Primera vez?».
 */
@Composable
fun RepairNotice(
    title: String,
    message: String,
    modifier: Modifier = Modifier,
    hint: String? = null,
    eta: String? = null,
) {
    val motion = LocalMotion.current
    val swing = if (motion) rememberInfiniteTransition(label = "repair").animateFloat(
        0f, 0f,
        infiniteRepeatable(keyframes {
            durationMillis = 2600
            0f at 0 using Motion.CssEaseInOut
            -18f at 260 using Motion.CssEaseInOut
            12f at 520 using Motion.CssEaseInOut
            -18f at 780 using Motion.CssEaseInOut
            0f at 1100
            0f at 2600
        }),
        label = "s",
    ).value else 0f
    val radius = DiloShapes.RadiusLg
    Column(
        modifier.fillMaxWidth()
            .clip(RoundedCornerShape(radius))
            .background(Color.White.copy(alpha = 0.03f))
            .drawBehind {
                val w = 2.dp.toPx()
                drawRoundRect(
                    Color.White.copy(alpha = 0.22f),
                    topLeft = Offset(w / 2, w / 2), size = Size(size.width - w, size.height - w),
                    cornerRadius = CornerRadius(radius.toPx() - w / 2),
                    style = Stroke(w, pathEffect = PathEffect.dashPathEffect(floatArrayOf(6.dp.toPx(), 4.dp.toPx()))),
                )
            }
            .padding(horizontal = 20.dp, vertical = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            "🛠️", fontSize = 44.sp,
            modifier = Modifier.graphicsLayer { rotationZ = swing; transformOrigin = TransformOrigin(0.3f, 0.8f) },
        )
        Text(
            title, style = TextStyle(fontFamily = Fredoka), fontWeight = FontWeight.Bold, fontSize = 22.4.sp,
            color = DiloColors.Text, textAlign = TextAlign.Center,
        )
        if (eta != null) {
            Text(
                eta, style = BodyStyle, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = DiloColors.Brand3,
                modifier = Modifier.clip(Pill).background(DiloColors.Brand3.copy(alpha = 0.18f)).padding(horizontal = 10.dp, vertical = 4.dp),
            )
        }
        Text(message, style = BodyStyle, fontSize = 14.72.sp, color = DiloColors.TextMuted, textAlign = TextAlign.Center)
        if (hint != null) {
            Box(
                Modifier.padding(top = 6.dp).fillMaxWidth().clip(RoundedCornerShape(DiloShapes.RadiusSm))
                    .background(DiloColors.Surface).padding(12.dp),
            ) {
                Text(hint, style = BodyStyle, fontSize = 13.6.sp, color = DiloColors.Text, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
            }
        }
    }
}
