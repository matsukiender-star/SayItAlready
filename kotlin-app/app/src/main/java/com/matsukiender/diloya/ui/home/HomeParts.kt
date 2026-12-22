package com.matsukiender.diloya.ui.home

import com.matsukiender.diloya.i18n.t
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.StartOffset
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.LinearGradientShader
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.matsukiender.diloya.data.Category
import com.matsukiender.diloya.ui.BodyStyle
import com.matsukiender.diloya.ui.DiloColors
import com.matsukiender.diloya.ui.DiloIcons
import com.matsukiender.diloya.ui.DiloLogo
import com.matsukiender.diloya.ui.DiloShapes
import com.matsukiender.diloya.ui.Fredoka
import com.matsukiender.diloya.ui.Gradients
import com.matsukiender.diloya.ui.LocalMotion
import com.matsukiender.diloya.ui.Motion
import com.matsukiender.diloya.ui.Pill
import com.matsukiender.diloya.ui.StrokeIcon
import com.matsukiender.diloya.ui.cssGradientLine
import com.matsukiender.diloya.ui.glow
import com.matsukiender.diloya.ui.pressScale
import com.matsukiender.diloya.ui.textShadow
import kotlinx.coroutines.launch
import androidx.compose.ui.graphics.vector.ImageVector

/** Line-height 1 como en CSS: la caja mide lo que la letra. */
val TightLine = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.Both)

/** Título «¡Dilo Ya!» con «Ya!» en el degradado de marca. */
@OptIn(androidx.compose.ui.text.ExperimentalTextApi::class)
fun brandTitle() = buildAnnotatedString {
    append("¡Dilo ")
    withStyle(SpanStyle(brush = Gradients.Brand)) { append("Ya!") }
}

@Composable
private fun IconBtn(icon: ImageVector, label: String, onClick: () -> Unit) {
    Box(
        Modifier.pressScale(0.9f, onClick = onClick)
            .size(44.dp).clip(CircleShape)
            .background(DiloColors.Surface)
            .border(1.dp, DiloColors.Stroke, CircleShape)
            .semantics { contentDescription = label; role = Role.Button },
        contentAlignment = Alignment.Center,
    ) { StrokeIcon(icon, 22.dp, DiloColors.Text) }
}

/** .header: logo con vaivén, título, subtítulo y botones de ayuda y ajustes. */
@Composable
fun HomeHeader(onHelp: () -> Unit, onSettings: () -> Unit, modifier: Modifier = Modifier) {
    Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            DiloLogo(Modifier.size(56.dp), bob = LocalMotion.current, glow = true)
            Column(Modifier.weight(1f)) {
                Text(
                    brandTitle(),
                    style = TextStyle(fontFamily = Fredoka, lineHeightStyle = TightLine),
                    color = DiloColors.Text, fontSize = 30.4.sp, lineHeight = 30.4.sp,
                    fontWeight = FontWeight.Bold, letterSpacing = (-0.01).em, maxLines = 1,
                )
                Text(
                    t("El juego de adivinar con el teléfono en la frente", "The guessing game with the phone on your forehead"),
                    style = BodyStyle, color = DiloColors.TextMuted, fontSize = 13.12.sp,
                    maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 4.dp),
                )
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            IconBtn(DiloIcons.Help, t("Cómo jugar", "How to play"), onHelp)
            IconBtn(DiloIcons.Gear, t("Ajustes", "Settings"), onSettings)
        }
    }
}

/**
 * .hero «¡Sorpréndeme!»: degradado de 3 colores al 200 % que se desliza
 * (8 s), brillo que cruza cada 4.5 s y dado que gira al tocar.
 */
@Composable
fun SurpriseHero(rolls: Int, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val motion = LocalMotion.current
    val shape = RoundedCornerShape(DiloShapes.RadiusLg)
    val infinite = rememberInfiniteTransition(label = "hero")
    val pan = if (motion) infinite.animateFloat(
        0f, 0f,
        infiniteRepeatable(keyframes {
            durationMillis = 8000
            0f at 0 using Motion.Ease
            1f at 4000 using Motion.Ease
            0f at 8000
        }),
        label = "pan",
    ).value else 0f
    val shine = if (motion) infinite.animateFloat(
        -1.2f, -1.2f,
        infiniteRepeatable(
            keyframes {
                durationMillis = 4500
                -1.2f at 0
                -1.2f at 2700 using Motion.CssEaseInOut
                1.2f at 4500
            },
            initialStartOffset = StartOffset(0),
        ),
        label = "shine",
    ).value else -1.2f
    var shineStarted by remember { mutableStateOf(!motion) }
    LaunchedEffect(Unit) { kotlinx.coroutines.delay(1200); shineStarted = true }
    val dice = remember { Animatable(0f) }
    LaunchedEffect(rolls) {
        if (rolls > 0 && motion) {
            dice.snapTo(0f)
            dice.animateTo(1f, tween(420, easing = Motion.EaseOut))
        }
    }
    val colors = remember { listOf(DiloColors.Brand3, DiloColors.Brand1, DiloColors.Brand2) }
    Row(
        modifier.fillMaxWidth()
            .pressScale(0.97f, onClick = onClick)
            .glow(DiloShapes.RadiusLg)
            .clip(shape)
            .drawBehind {
                // background-size: 200% 200%; background-position: <pan> 50%
                val img = Size(size.width * 2f, size.height * 2f)
                val origin = Offset(-size.width * pan, -size.height * 0.5f)
                val (s, e) = cssGradientLine(120f, img, origin)
                drawRect(ShaderBrush(LinearGradientShader(s, e, colors, listOf(0f, 0.55f, 1f))))
            }
            .drawWithContent {
                drawContent()
                if (!shineStarted) return@drawWithContent
                // linear-gradient(100deg, transparent 30%, blanco .35 50%, transparent 70%)
                val dx = size.width * shine
                val (s, e) = cssGradientLine(100f, size, Offset(dx, 0f))
                drawRect(
                    ShaderBrush(
                        LinearGradientShader(
                            s, e,
                            listOf(Color.Transparent, Color.White.copy(alpha = 0.35f), Color.Transparent),
                            listOf(0.3f, 0.5f, 0.7f),
                        ),
                    ),
                )
            }
            .semantics { role = Role.Button }
            .padding(horizontal = 18.dp, vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Text(
            "🎲",
            style = TextStyle(shadow = textShadow(Color.Black.copy(alpha = 0.3f), 4.dp, 8.dp), lineHeightStyle = TightLine),
            fontSize = 35.2.sp, lineHeight = 42.sp,
            modifier = Modifier.graphicsLayer {
                val v = dice.value
                // dice-roll: 0 → 200° y 1.3 a la mitad → 360° y 1
                val half = if (v < 0.5f) v / 0.5f else (v - 0.5f) / 0.5f
                rotationZ = if (v < 0.5f) 200f * half else 200f + 160f * half
                val sc = if (v < 0.5f) 1f + 0.3f * half else 1.3f - 0.3f * half
                scaleX = sc; scaleY = sc
            },
        )
        Column(Modifier.weight(1f)) {
            Text(t("¡Sorpréndeme!", "Surprise me!"), fontFamily = Fredoka, fontWeight = FontWeight.Bold, fontSize = 21.6.sp, color = DiloColors.Text)
            Text(t("Elige un mazo al azar y a jugar", "Pick a random deck and play"), style = BodyStyle, fontSize = 13.6.sp, color = DiloColors.Text.copy(alpha = 0.9f))
        }
        Box(
            Modifier.size(40.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.22f)),
            contentAlignment = Alignment.Center,
        ) { Text("→", style = BodyStyle, fontSize = 22.4.sp, fontWeight = FontWeight.ExtraBold, color = DiloColors.Text) }
    }
}

/** .search: píldora de 50 con lupa; al enfocar, borde y aro rosados. */
@Composable
fun SearchBox(query: String, onQuery: (String) -> Unit, modifier: Modifier = Modifier) {
    var focused by remember { mutableStateOf(false) }
    val border by animateColorAsState(
        if (focused) DiloColors.Brand1.copy(alpha = 0.6f) else DiloColors.Stroke, tween(Motion.FAST), label = "sb",
    )
    val ring by animateColorAsState(
        if (focused) DiloColors.Brand1.copy(alpha = 0.15f) else Color.Transparent, tween(Motion.FAST), label = "sr",
    )
    val focus = LocalFocusManager.current
    Row(
        modifier.fillMaxWidth().height(50.dp)
            .drawBehind {
                val g = 4.dp.toPx()
                drawRoundRect(ring, Offset(-g, -g), Size(size.width + 2 * g, size.height + 2 * g), CornerRadius(size.height / 2 + g))
            }
            .clip(Pill).background(DiloColors.Surface).border(1.dp, border, Pill)
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        StrokeIcon(DiloIcons.Search, 20.dp, DiloColors.TextMuted)
        Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
            if (query.isEmpty()) {
                Text(t("Buscar mazos o palabras…", "Search decks or words…"), style = BodyStyle, color = DiloColors.TextDim, fontSize = 16.sp, maxLines = 1)
            }
            BasicTextField(
                value = query, onValueChange = onQuery, singleLine = true,
                textStyle = BodyStyle.copy(fontSize = 16.sp),
                cursorBrush = SolidColor(DiloColors.Text),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { focus.clearFocus() }),
                modifier = Modifier.fillMaxWidth().onFocusChanged { focused = it.isFocused }
                    .then(t("Buscar mazos", "Search decks").let { l -> Modifier.semantics { contentDescription = l } }),
            )
        }
        if (query.isNotEmpty()) {
            Box(Modifier.pressScale(0.85f) { onQuery("") }.padding(2.dp)) {
                StrokeIcon(DiloIcons.Close, 16.dp, DiloColors.TextMuted)
            }
        }
    }
}

/** Saca un elemento del margen lateral (margin: 0 -16px). */
fun Modifier.bleed(h: Dp): Modifier = layout { m, c ->
    val extra = h.roundToPx() * 2
    val p = m.measure(c.copy(minWidth = c.minWidth + extra, maxWidth = c.maxWidth + extra))
    layout(c.maxWidth, p.height) { p.place(-h.roundToPx(), 0) }
}

/** .chips: filtros con desplazamiento; el elegido en blanco y centrado. */
@Composable
fun CategoryChips(categories: List<Category>, selected: String, onSelect: (String) -> Unit, modifier: Modifier = Modifier) {
    val state = rememberLazyListState()
    val scope = rememberCoroutineScope()
    LazyRow(
        state = state,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 2.dp),
        modifier = modifier.bleed(16.dp),
    ) {
        itemsIndexed(categories, key = { _, c -> c.id }) { index, c ->
            val active = c.id == selected
            val bg by animateColorAsState(if (active) DiloColors.Text else DiloColors.Surface, tween(Motion.DUR), label = "cbg")
            val stroke by animateColorAsState(if (active) DiloColors.Text else DiloColors.Stroke, tween(Motion.DUR), label = "cst")
            val fg by animateColorAsState(if (active) DiloColors.Bg else DiloColors.TextMuted, tween(Motion.DUR), label = "cfg")
            Text(
                "${c.icon} ${c.label}",
                style = BodyStyle, color = fg, fontSize = 14.4.sp, fontWeight = FontWeight.SemiBold,
                maxLines = 1, softWrap = false,
                modifier = Modifier
                    .pressScale(0.94f) {
                        onSelect(c.id)
                        scope.launch {
                            val info = state.layoutInfo
                            val item = info.visibleItemsInfo.firstOrNull { it.index == index }
                            val viewport = info.viewportEndOffset - info.viewportStartOffset
                            val offset = -(viewport - (item?.size ?: 0)) / 2
                            state.animateScrollToItem(index, offset)
                        }
                    }
                    .clip(Pill).background(bg).border(1.dp, stroke, Pill)
                    .semantics { role = Role.Tab }
                    .padding(horizontal = 15.dp, vertical = 9.dp),
            )
        }
    }
}

/** .deck-card-htp «¿Primera vez?» con la mano que saluda. */
@Composable
fun HelpCard(onClick: () -> Unit, modifier: Modifier = Modifier) {
    val motion = LocalMotion.current
    val wave = if (motion) rememberInfiniteTransition(label = "wave").animateFloat(
        0f, 0f,
        infiniteRepeatable(keyframes {
            durationMillis = 2400
            0f at 0 using Motion.CssEaseInOut
            16f at 240 using Motion.CssEaseInOut
            -8f at 480 using Motion.CssEaseInOut
            16f at 720 using Motion.CssEaseInOut
            -8f at 960 using Motion.CssEaseInOut
            0f at 1440
            0f at 2400
        }),
        label = "w",
    ).value else 0f
    val shape = RoundedCornerShape(DiloShapes.Radius)
    Row(
        modifier.fillMaxWidth().pressScale(0.97f, onClick = onClick)
            .clip(shape).background(DiloColors.Surface).border(1.dp, DiloColors.Stroke, shape)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            "👋", fontSize = 28.8.sp,
            modifier = Modifier.graphicsLayer { rotationZ = wave; transformOrigin = TransformOrigin(0.7f, 0.7f) },
        )
        Column(Modifier.weight(1f)) {
            Text(t("¿Primera vez?", "First time?"), style = BodyStyle, fontWeight = FontWeight.Bold, fontSize = 16.sp, color = DiloColors.Text)
            Text(t("Aprende a jugar en 30 segundos", "Learn to play in 30 seconds"), style = BodyStyle, fontSize = 14.72.sp, color = DiloColors.TextMuted)
        }
        Text("→", style = BodyStyle, fontWeight = FontWeight.ExtraBold, fontSize = 20.8.sp, color = DiloColors.Brand1)
    }
}

/** .deck-card-add: tarjeta punteada «＋ Crear mazo». */
@Composable
fun AddDeckCard(onClick: () -> Unit, modifier: Modifier = Modifier) {
    Column(
        modifier.fillMaxWidth().aspectRatio(1f / 1.08f)
            .pressScale(0.95f, onClick = onClick)
            .clip(RoundedCornerShape(DiloShapes.RadiusLg))
            .background(Color.White.copy(alpha = 0.03f))
            .drawBehind {
                val w = 2.dp.toPx()
                drawRoundRect(
                    Color.White.copy(alpha = 0.22f),
                    topLeft = Offset(w / 2, w / 2), size = Size(size.width - w, size.height - w),
                    cornerRadius = CornerRadius(DiloShapes.RadiusLg.toPx() - w / 2),
                    style = Stroke(w, pathEffect = PathEffect.dashPathEffect(floatArrayOf(6.dp.toPx(), 4.dp.toPx()))),
                )
            },
        verticalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text("＋", style = BodyStyle, fontSize = 35.2.sp, color = DiloColors.TextMuted)
        Text(t("Crear mazo", "Create deck"), style = BodyStyle, fontWeight = FontWeight.Bold, fontSize = 16.sp, color = DiloColors.TextMuted)
    }
}


/** Entrada al modo de personajes, entre ¡Sorpréndeme! y el buscador. */
@Composable
fun DuelCard(onClick: () -> Unit, modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(DiloShapes.Radius)
    Row(
        modifier.fillMaxWidth().pressScale(0.97f, onClick = onClick)
            .clip(shape)
            .background(androidx.compose.ui.graphics.Brush.horizontalGradient(listOf(Color(0xFFFF3D7F).copy(alpha = 0.28f), Color(0xFF29B6F6).copy(alpha = 0.28f))))
            .border(1.dp, DiloColors.Stroke, shape)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text("🎭", fontSize = 28.8.sp)
        Column(Modifier.weight(1f)) {
            Text(t("Modo personajes", "Character mode"), style = BodyStyle, fontWeight = FontWeight.Bold, fontSize = 16.sp, color = DiloColors.Text)
            Text(t("Dos adivinan a la vez y tú das las pistas", "Two guess at once while you give clues"), style = BodyStyle, fontSize = 14.72.sp, color = DiloColors.TextMuted)
        }
        Text("→", style = BodyStyle, fontWeight = FontWeight.ExtraBold, fontSize = 20.8.sp, color = DiloColors.Brand1)
    }
}
