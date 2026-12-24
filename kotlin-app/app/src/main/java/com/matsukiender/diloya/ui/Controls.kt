package com.matsukiender.diloya.ui

import com.matsukiender.diloya.i18n.t
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp

val Pill = RoundedCornerShape(50)

/**
 * Texto de una sola línea que se encoge hasta caber, en vez de cortarse
 * («Comparti», «Actualiza»). Pasa con letra grande en Android o en inglés.
 * Mide el texto antes de dibujarlo con el ancho que le toca y baja la letra
 * de poco en poco hasta [minScale]; así nunca se ve un cuadro en blanco.
 */
@Composable
fun FitText(
    text: String,
    modifier: Modifier = Modifier,
    style: TextStyle = BodyStyle,
    color: Color = Color.Unspecified,
    fontSize: TextUnit = TextUnit.Unspecified,
    fontWeight: FontWeight? = null,
    textAlign: TextAlign? = null,
    minScale: Float = 0.62f,
) {
    val base = if (fontSize != TextUnit.Unspecified) fontSize else style.fontSize
    val measurer = rememberTextMeasurer()
    BoxWithConstraints(modifier, contentAlignment = Alignment.Center, propagateMinConstraints = false) {
        val max = constraints.maxWidth
        val size = remember(text, base, max, style, fontWeight) {
            if (max == Constraints.Infinity || !base.isSp) {
                base
            } else {
                var scale = 1f
                fun width(s: Float) = measurer.measure(
                    text, style.copy(fontSize = base * s, fontWeight = fontWeight ?: style.fontWeight),
                    maxLines = 1, softWrap = false,
                ).size.width
                while (scale > minScale && width(scale) > max) scale = (scale - 0.04f).coerceAtLeast(minScale)
                base * scale
            }
        }
        Text(
            text,
            style = style,
            color = color,
            fontSize = size,
            fontWeight = fontWeight,
            textAlign = textAlign,
            maxLines = 1,
            softWrap = false,
        )
    }
}

/**
 * Fila de botones donde el último es el principal y se queda con el resto
 * del ancho. Los de antes miden lo que necesitan, pero entre todos no pasan
 * de [share] del ancho: con letra grande se encogen ellos y el principal
 * nunca queda aplastado («Guarc»).
 */
@Composable
fun ButtonRow(modifier: Modifier = Modifier, gap: Dp = 8.dp, share: Float = 0.64f, content: @Composable () -> Unit) {
    Layout(content, modifier.fillMaxWidth()) { measurables, c ->
        val gapPx = gap.roundToPx()
        val n = measurables.size
        val total = (c.maxWidth - gapPx * (n - 1)).coerceAtLeast(0)
        val others = measurables.dropLast(1)
        val cap = if (others.isEmpty()) 0 else (total * share / others.size).toInt()
        val placedOthers = others.map { it.measure(Constraints(maxWidth = cap, maxHeight = c.maxHeight)) }
        val rest = (total - placedOthers.sumOf { it.width }).coerceAtLeast(0)
        val main = measurables.lastOrNull()?.measure(Constraints(minWidth = rest, maxWidth = rest, maxHeight = c.maxHeight))
        val all = placedOthers + listOfNotNull(main)
        val h = all.maxOfOrNull { it.height } ?: 0
        layout(c.maxWidth, h) {
            var x = 0
            all.forEach { p -> p.placeRelative(x, (h - p.height) / 2); x += p.width + gapPx }
        }
    }
}

/** .section-label: 0.75rem, 800, mayúsculas, espaciado 0.08em, --text-dim. */
@Composable
fun SectionLabel(
    text: String,
    modifier: Modifier = Modifier,
    size: TextUnit = 12.sp,
    spacing: Float = 0.08f,
    color: Color = DiloColors.TextDim,
) {
    Text(
        text.uppercase(),
        style = BodyStyle,
        color = color,
        fontSize = size,
        fontWeight = FontWeight.ExtraBold,
        letterSpacing = spacing.em,
        modifier = modifier,
    )
}

/** .segmented: grupo de botones en píldora, el elegido en blanco. */
@Composable
fun <T> Segmented(
    options: List<Pair<T, String>>,
    selected: T?,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier.fillMaxWidth()
            .clip(Pill)
            .background(Color.Black.copy(alpha = 0.28f))
            .border(1.dp, DiloColors.Stroke, Pill)
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        for ((value, label) in options) {
            SegmentButton(label, value == selected) { onSelect(value) }
        }
    }
}

@Composable
private fun RowScope.SegmentButton(label: String, active: Boolean, onClick: () -> Unit) {
    val bg by animateColorAsState(
        if (active) DiloColors.Text else Color.Transparent, tween(Motion.DUR, easing = Motion.EaseOut), label = "segBg",
    )
    val fg by animateColorAsState(if (active) DiloColors.Bg else DiloColors.TextMuted, tween(Motion.DUR), label = "segFg")
    val shadow by animateFloatAsState(if (active) 0.25f else 0f, tween(Motion.DUR), label = "segShadow")
    Box(
        Modifier.weight(1f)
            .boxShadow(Color.Black.copy(alpha = shadow), 2.dp, 8.dp, radius = 999.dp)
            .clip(Pill)
            .background(bg)
            .pressScale(0.94f, onClick = onClick)
            .semantics { role = Role.Tab }
            .padding(horizontal = 8.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        FitText(label, color = fg, fontSize = 14.72.sp, fontWeight = FontWeight.Bold)
    }
}

enum class BtnKind { Primary, Ghost, Danger }

/**
 * .btn (+ .btn-primary / .btn-ghost / .btn-danger). Con [xl] es .btn-xl:
 * ancho completo, Fredoka 1.45rem.
 */
@Composable
fun DiloButton(
    text: String,
    modifier: Modifier = Modifier,
    kind: BtnKind = BtnKind.Primary,
    xl: Boolean = false,
    glowAlpha: Float = 0.55f,
    padding: PaddingValues = if (xl) PaddingValues(24.dp, 18.dp) else PaddingValues(20.dp, 12.dp),
    onClick: () -> Unit,
) {
    val bgMod = when (kind) {
        BtnKind.Primary -> Modifier.boxShadow(DiloColors.Brand1.copy(alpha = glowAlpha), 10.dp, 40.dp, (-6).dp, 999.dp)
            .clip(Pill).background(Gradients.Brand)
        BtnKind.Ghost -> Modifier.clip(Pill).background(DiloColors.Surface2)
        BtnKind.Danger -> Modifier.clip(Pill).background(DiloColors.Danger.copy(alpha = 0.16f))
    }
    val color = if (kind == BtnKind.Danger) DiloColors.Danger else if (kind == BtnKind.Primary) Color.White else DiloColors.Text
    Box(
        modifier.then(if (xl) Modifier.fillMaxWidth() else Modifier)
            .pressScale(0.95f, onClick = onClick)
            .then(bgMod)
            .padding(padding),
        contentAlignment = Alignment.Center,
    ) {
        FitText(
            text,
            style = if (xl) TextStyle(fontFamily = Fredoka, letterSpacing = 0.01.em) else BodyStyle,
            color = color,
            fontSize = if (xl) 23.2.sp else 16.sp,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
        )
    }
}

/** .switch: 50 x 30, verde cuando está encendido, la bolita salta con rebote. */
@Composable
fun DiloSwitch(checked: Boolean, onChange: (Boolean) -> Unit, modifier: Modifier = Modifier) {
    val bg by animateColorAsState(if (checked) DiloColors.Success else Color.White.copy(alpha = 0.16f), tween(Motion.DUR), label = "sw")
    val x by animateFloatAsState(if (checked) 20f else 0f, tween(Motion.DUR, easing = Motion.EaseSpring), label = "swx")
    Box(
        modifier.size(50.dp, 30.dp).clip(Pill).background(bg)
            .clickable(remember { MutableInteractionSource() }, null) { onChange(!checked) }
            .semantics { role = Role.Switch },
    ) {
        Box(
            Modifier.offset(3.dp, 3.dp).graphicsLayer { translationX = x * density }
                .boxShadow(Color.Black.copy(alpha = 0.25f), 2.dp, 8.dp, radius = 12.dp)
                .size(24.dp).clip(CircleShape).background(Color.White),
        )
    }
}

/** .dialog-close: círculo de 38 con la X; al tocarlo gira 90°. */
@Composable
fun CloseButton(onClick: () -> Unit, modifier: Modifier = Modifier) {
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val p by animateFloatAsState(if (pressed) 1f else 0f, tween(Motion.DUR, easing = Motion.EaseSpring), label = "close")
    val label = t("Cerrar", "Close")
    Box(
        modifier.size(38.dp)
            .graphicsLayer { val s = 1f - 0.12f * p; scaleX = s; scaleY = s; rotationZ = 90f * p }
            .clip(CircleShape)
            .background(Color.White.copy(alpha = 0.1f))
            .clickable(source, null, onClick = onClick)
            .semantics { contentDescription = label; role = Role.Button },
        contentAlignment = Alignment.Center,
    ) { StrokeIcon(DiloIcons.Close, 20.dp, DiloColors.Text) }
}

/** Fondo de un elemento con un Brush y forma, atajo. */
fun Modifier.brushBg(brush: Brush, shape: androidx.compose.ui.graphics.Shape) = this.clip(shape).background(brush)

