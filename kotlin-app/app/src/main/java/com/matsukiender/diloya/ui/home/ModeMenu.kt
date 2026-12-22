package com.matsukiender.diloya.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.matsukiender.diloya.i18n.t
import com.matsukiender.diloya.ui.BodyStyle
import com.matsukiender.diloya.ui.CssLinearGradient
import com.matsukiender.diloya.ui.DiloColors
import com.matsukiender.diloya.ui.DiloShapes
import com.matsukiender.diloya.ui.Fredoka
import com.matsukiender.diloya.ui.Pill
import com.matsukiender.diloya.ui.boxShadow
import com.matsukiender.diloya.ui.pressScale
import com.matsukiender.diloya.ui.textShadow

/** Las secciones del inicio: el menú de modos o la lista de mazos del modo clásico. */
object HomeSection {
    const val MENU = "menu"
    const val CLASSIC = "clasico"
}

/**
 * Tarjeta grande de un modo en el menú de inicio: degradado propio, ícono,
 * nombre, una línea de cómo se juega y un dato (cuántos mazos o temas).
 */
@Composable
fun ModeCard(
    icon: String,
    title: String,
    blurb: String,
    meta: String,
    colors: List<Color>,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(DiloShapes.RadiusLg)
    Row(
        modifier.fillMaxWidth()
            .pressScale(0.97f, onClick = onClick)
            .boxShadow(colors.first().copy(alpha = 0.45f), 10.dp, 34.dp, (-8).dp, DiloShapes.RadiusLg)
            .clip(shape)
            .background(CssLinearGradient(125f, colors))
            .drawBehind {
                drawRect(
                    Brush.radialGradient(
                        listOf(Color.White.copy(alpha = 0.28f), Color.Transparent),
                        center = Offset(size.width * 0.12f, 0f), radius = size.width * 0.7f,
                    ),
                )
            }
            .semantics { role = Role.Button }
            .padding(horizontal = 18.dp, vertical = 20.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text(icon, style = TextStyle(shadow = textShadow(Color.Black.copy(alpha = 0.3f), 4.dp, 10.dp)), fontSize = 44.sp)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(
                title, style = TextStyle(fontFamily = Fredoka, shadow = textShadow(Color.Black.copy(alpha = 0.25f), 2.dp, 8.dp)),
                fontWeight = FontWeight.Bold, fontSize = 24.sp, lineHeight = 26.sp, color = Color.White,
            )
            Text(blurb, style = BodyStyle, fontSize = 14.4.sp, color = Color.White.copy(alpha = 0.92f))
            Text(
                meta, style = BodyStyle, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color.White,
                modifier = Modifier.padding(top = 4.dp).clip(Pill).background(Color.Black.copy(alpha = 0.22f)).padding(horizontal = 10.dp, vertical = 3.dp),
            )
        }
        Box(Modifier.size(40.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.22f)), contentAlignment = Alignment.Center) {
            Text("→", style = BodyStyle, fontSize = 22.4.sp, fontWeight = FontWeight.ExtraBold, color = Color.White)
        }
    }
}

/** Lugar para el siguiente modo, con borde punteado como «＋ Crear mazo». */
@Composable
fun ComingSoonCard(modifier: Modifier = Modifier) {
    val radius = DiloShapes.RadiusLg
    Row(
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
            .padding(horizontal = 18.dp, vertical = 18.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text("✨", fontSize = 36.sp)
        Column(Modifier.weight(1f)) {
            Text(t("Otro modo viene en camino", "Another mode is on the way"), style = BodyStyle, fontWeight = FontWeight.Bold, fontSize = 16.sp, color = DiloColors.TextMuted)
            Text(t("Muy pronto en Dilo Ya", "Coming soon to Dilo Ya"), style = BodyStyle, fontSize = 13.6.sp, color = DiloColors.TextDim)
        }
    }
}

/** Botón redondo «←» para volver al menú de modos. */
@Composable
fun BackToMenuButton(onClick: () -> Unit, modifier: Modifier = Modifier) {
    val label = t("Volver a los modos", "Back to modes")
    Box(
        modifier.pressScale(0.9f, onClick = onClick)
            .size(44.dp).clip(CircleShape)
            .background(DiloColors.Surface)
            .border(1.dp, DiloColors.Stroke, CircleShape)
            .semantics { contentDescription = label; role = Role.Button },
        contentAlignment = Alignment.Center,
    ) { Text("←", style = BodyStyle, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold, color = DiloColors.Text) }
}
