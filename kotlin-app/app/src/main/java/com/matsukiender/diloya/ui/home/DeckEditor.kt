package com.matsukiender.diloya.ui.home

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.WriterException
import com.google.zxing.common.BitMatrix
import com.google.zxing.qrcode.QRCodeWriter
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel
import com.matsukiender.diloya.data.Deck
import com.matsukiender.diloya.data.DeckParser
import com.matsukiender.diloya.data.DeckText
import com.matsukiender.diloya.data.DeckValidation
import com.matsukiender.diloya.data.Share
import com.matsukiender.diloya.data.Word
import com.matsukiender.diloya.ui.BodyStyle
import com.matsukiender.diloya.ui.BtnKind
import com.matsukiender.diloya.ui.CloseButton
import com.matsukiender.diloya.ui.CssLinearGradient
import com.matsukiender.diloya.ui.DialogLayer
import com.matsukiender.diloya.ui.DiloButton
import com.matsukiender.diloya.ui.DiloColors
import com.matsukiender.diloya.ui.DiloShapes
import com.matsukiender.diloya.ui.Fredoka
import com.matsukiender.diloya.ui.Motion
import com.matsukiender.diloya.ui.Segmented
import com.matsukiender.diloya.ui.pressScale
import com.matsukiender.diloya.ui.rise
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.json.JSONObject
import kotlin.random.Random

private class WordRow(val key: Long, text: String, difficulty: Int) {
    var text by mutableStateOf(text)
    var difficulty by mutableStateOf(difficulty)
}

/** DeckForm de la 2.0.0: campos del editor ⇄ mazo. */
private class FormState {
    var editingId: String? = null
    var icon by mutableStateOf("")
    var name by mutableStateOf("")
    var desc by mutableStateOf("")
    var color1 by mutableStateOf(DeckText.randomVividColor())
    var color2 by mutableStateOf(DeckText.randomVividColor())
    val words = mutableStateListOf<WordRow>()
    private var nextKey = 0L

    fun reset() {
        editingId = null; icon = ""; name = ""; desc = ""
        color1 = DeckText.randomVividColor(); color2 = DeckText.randomVividColor()
        words.clear()
    }

    fun fill(deck: Deck, keepId: Boolean) {
        if (keepId) editingId = deck.id
        icon = deck.icon; name = deck.name; desc = deck.description
        color1 = deck.colorA; color2 = deck.colorB
        words.clear()
        deck.words.forEach { add(it.text, it.difficulty) }
    }

    fun add(text: String = "", difficulty: Int = words.lastOrNull()?.difficulty ?: 0) {
        words.add(WordRow(nextKey++, text, difficulty))
    }

    fun read(): Deck {
        val n = name.trim()
        return Deck(
            id = editingId ?: "${DeckText.slugify(n).ifEmpty { "mazo" }}-${Random.nextInt(1000, 10000)}",
            name = n,
            description = desc.trim(),
            icon = icon.trim(),
            category = "",
            colorA = color1,
            colorB = color2,
            words = words.map { Word(it.text.trim(), it.difficulty) }.filter { it.text.isNotEmpty() },
            custom = true,
        )
    }
}

/** <deck-editor>: crear, editar e importar mazos, con JSON y código QR. */
@Composable
fun DeckEditor(
    request: EditorRequest?,
    visible: Boolean,
    onDismiss: () -> Unit,
    onSave: (Deck) -> Unit,
    onDelete: (Deck) -> Unit,
) {
    DialogLayer(visible && request != null, onDismiss) {
        val req = request ?: return@DialogLayer
        val form = remember { FormState() }
        var tab by remember { mutableStateOf("editor") }
        var json by remember { mutableStateOf("") }
        var error by remember { mutableStateOf("") }
        var confirmDelete by remember { mutableStateOf(false) }
        var qrDeck by remember { mutableStateOf<Deck?>(null) }
        val editing = (req as? EditorRequest.Edit)?.deck
        LaunchedEffect(req) {
            form.reset(); json = ""; error = ""; tab = "editor"
            when (req) {
                is EditorRequest.Edit -> form.fill(req.deck, keepId = true)
                is EditorRequest.Prefill -> form.fill(req.deck, keepId = false)
                EditorRequest.Create -> Unit
            }
        }
        fun switchTab(to: String) {
            if (tab == "json" && to != "json") {
                runCatching { form.fill(DeckParser.fromJson(JSONObject(json), true), keepId = editing != null) }
            }
            if (to == "json") json = DeckParser.toJson(form.read()).toString(2)
            if (to == "qr") qrDeck = form.read()
            tab = to
        }
        fun save() {
            error = ""
            try {
                val deck = if (tab == "json") DeckValidation.parse(json.trim()) else form.read()
                if (deck.name.isBlank()) throw IllegalStateException("El nombre es obligatorio")
                if (deck.words.isEmpty()) throw IllegalStateException("Agrega al menos una palabra")
                onSave(deck)
                onDismiss()
            } catch (e: Exception) {
                error = e.message ?: "No se pudo guardar"
            }
        }

        Box(Modifier.fillMaxWidth()) {
            Column(Modifier.fillMaxWidth()) {
                Text(
                    if (editing != null) "Editar mazo" else "Nuevo mazo",
                    style = TextStyle(fontFamily = Fredoka), fontWeight = FontWeight.Bold, fontSize = 25.6.sp,
                    color = DiloColors.Text, modifier = Modifier.padding(end = 40.dp, bottom = 6.dp),
                )
                Segmented(
                    listOf("editor" to "Editor", "json" to "JSON", "qr" to "Código QR"), tab, ::switchTab,
                    Modifier.padding(top = 12.dp, bottom = 16.dp),
                )
                when (tab) {
                    "editor" -> EditorPane(form, Modifier.rise(tab, durationMs = Motion.DUR))
                    "json" -> JsonPane(json, { json = it }, Modifier.rise(tab, durationMs = Motion.DUR))
                    else -> qrDeck?.let { QrPane(it, Modifier.rise(tab, durationMs = Motion.DUR)) }
                }
                if (error.isNotEmpty()) {
                    Text(error, style = BodyStyle, fontSize = 14.08.sp, color = DiloColors.Danger, modifier = Modifier.padding(top = 8.dp))
                }
                Row(Modifier.fillMaxWidth().padding(top = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (editing != null) DiloButton("Eliminar", kind = BtnKind.Danger) { confirmDelete = true }
                    DiloButton("Cancelar", kind = BtnKind.Ghost, onClick = onDismiss)
                    DiloButton("Guardar", Modifier.weight(1f), onClick = ::save)
                }
            }
            CloseButton(onDismiss, Modifier.align(Alignment.TopEnd).offset(x = 8.dp, y = (-12).dp))
        }
        if (confirmDelete && editing != null) {
            AlertDialog(
                onDismissRequest = { confirmDelete = false },
                text = { Text("¿Eliminar el mazo \"${editing.name}\"?", style = BodyStyle) },
                confirmButton = {
                    TextButton({ confirmDelete = false; onDelete(editing); onDismiss() }) { Text("Aceptar", color = DiloColors.Brand1) }
                },
                dismissButton = { TextButton({ confirmDelete = false }) { Text("Cancelar", color = DiloColors.TextMuted) } },
                containerColor = DiloColors.Bg2,
            )
        }
    }
}

@Composable
private fun FieldLabel(text: String) {
    Text(
        text.uppercase(), style = BodyStyle, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold,
        letterSpacing = 0.06.em, color = DiloColors.TextDim, modifier = Modifier.padding(bottom = 6.dp),
    )
}

/** input[type=text] de la 2.0.0: fondo oscuro, borde que se pinta al enfocar. */
@Composable
private fun Field(
    value: String,
    onValue: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    center: Boolean = false,
    size: Float = 16f,
    singleLine: Boolean = true,
    mono: Boolean = false,
    minHeight: Dp = 0.dp,
    readOnly: Boolean = false,
) {
    var focused by remember { mutableStateOf(false) }
    val border by animateColorAsState(if (focused) DiloColors.Brand1 else DiloColors.Stroke, tween(Motion.FAST), label = "fb")
    val shape = RoundedCornerShape(DiloShapes.RadiusSm)
    val style = TextStyle(
        fontFamily = if (mono) FontFamily.Monospace else com.matsukiender.diloya.ui.Inter,
        color = DiloColors.Text, fontSize = size.sp,
        textAlign = if (center) TextAlign.Center else TextAlign.Start,
    )
    Box(
        modifier.clip(shape).background(Color.Black.copy(alpha = 0.3f)).border(1.dp, border, shape)
            .heightIn(min = minHeight).padding(horizontal = 12.dp, vertical = 11.dp),
    ) {
        if (value.isEmpty()) {
            Text(placeholder, style = style.copy(color = DiloColors.Text.copy(alpha = 0.45f)), modifier = Modifier.fillMaxWidth(), maxLines = if (singleLine) 1 else 6)
        }
        BasicTextField(
            value, onValue, singleLine = singleLine, readOnly = readOnly, textStyle = style,
            cursorBrush = SolidColor(DiloColors.Text),
            modifier = Modifier.fillMaxWidth().onFocusChanged { focused = it.isFocused },
        )
    }
}

@Composable
private fun EditorPane(form: FormState, modifier: Modifier) {
    var picking by remember { mutableStateOf(0) }
    Column(modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth().padding(bottom = 14.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Column(Modifier.width(72.dp)) {
                FieldLabel("Ícono")
                Field(form.icon, { if (it.length <= 4) form.icon = it }, "🎲", center = true, size = 20.8f)
            }
            Column(Modifier.weight(1f)) {
                FieldLabel("Nombre")
                Field(form.name, { form.name = it }, "Mi mazo")
            }
        }
        Column(Modifier.padding(bottom = 14.dp)) {
            FieldLabel("Descripción")
            Field(form.desc, { form.desc = it }, "Un mazo divertido sobre…")
        }
        Column(Modifier.padding(bottom = 14.dp)) {
            FieldLabel("Colores")
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ColorDot(form.color1) { picking = 1 }
                ColorDot(form.color2) { picking = 2 }
                Box(
                    Modifier.weight(1f).height(44.dp).clip(RoundedCornerShape(DiloShapes.RadiusSm))
                        .background(CssLinearGradient(135f, listOf(Color(form.color1), Color(form.color2)))),
                )
            }
        }
        Column(Modifier.padding(bottom = 14.dp)) {
            FieldLabel("Palabras")
            form.words.forEach { row -> WordRowView(row) { form.words.remove(row) } }
            Box(
                Modifier.fillMaxWidth().padding(top = 4.dp)
                    .pressScale(0.97f) { form.add() }
                    .drawBehind {
                        val w = 1.5.dp.toPx()
                        drawRoundRect(
                            Color.White.copy(alpha = 0.22f), Offset(w / 2, w / 2), Size(size.width - w, size.height - w),
                            CornerRadius(DiloShapes.RadiusSm.toPx()),
                            style = Stroke(w, pathEffect = PathEffect.dashPathEffect(floatArrayOf(5.dp.toPx(), 4.dp.toPx()))),
                        )
                    }
                    .padding(11.dp),
                contentAlignment = Alignment.Center,
            ) { Text("＋ Agregar palabra", style = BodyStyle, fontWeight = FontWeight.Bold, color = DiloColors.TextMuted) }
        }
    }
    if (picking != 0) {
        ColorPickerDialog(
            if (picking == 1) form.color1 else form.color2,
            onPick = { c -> if (picking == 1) form.color1 = c else form.color2 = c; picking = 0 },
            onDismiss = { picking = 0 },
        )
    }
}

@Composable
private fun ColorDot(color: Long, onClick: () -> Unit) {
    Box(
        Modifier.pressScale(0.9f, onClick = onClick).size(44.dp).clip(CircleShape).background(Color(color))
            .border(2.dp, DiloColors.Stroke, CircleShape),
    )
}

private val DIFFICULTY_LABELS = listOf("Fácil", "Normal", "Difícil")

@Composable
private fun WordRowView(row: WordRow, onRemove: () -> Unit) {
    var menu by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(DiloShapes.RadiusSm)
    Row(
        Modifier.fillMaxWidth().padding(bottom = 6.dp).rise(row.key, durationMs = Motion.DUR),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Field(row.text, { row.text = it }, "Palabra o frase", Modifier.weight(1f))
        Box(Modifier.width(100.dp)) {
            Box(
                Modifier.fillMaxWidth().clip(shape).background(Color.Black.copy(alpha = 0.3f)).border(1.dp, DiloColors.Stroke, shape)
                    .pressScale(0.97f) { menu = true }.padding(horizontal = 12.dp, vertical = 11.dp),
            ) {
                Text("${DIFFICULTY_LABELS[row.difficulty]} ▾", style = BodyStyle, fontSize = 16.sp, maxLines = 1)
            }
            DropdownMenu(menu, { menu = false }, containerColor = DiloColors.Bg2) {
                DIFFICULTY_LABELS.forEachIndexed { i, label ->
                    DropdownMenuItem({ Text(label, style = BodyStyle) }, { row.difficulty = i; menu = false })
                }
            }
        }
        Box(
            Modifier.size(36.dp, 44.dp).clip(shape).pressScale(0.9f, onClick = onRemove),
            contentAlignment = Alignment.Center,
        ) { Text("✕", style = BodyStyle, color = DiloColors.TextDim) }
    }
}

@Composable
private fun JsonPane(json: String, onJson: (String) -> Unit, modifier: Modifier) {
    Field(
        json, onJson,
        "{\"id\":\"mi-mazo\",\"name\":\"Mi mazo\",\"icon\":\"🎲\",\"words\":[{\"text\":\"Ejemplo\",\"tags\":[\"difficulty:0\"]}]}",
        modifier.fillMaxWidth(), singleLine = false, mono = true, size = 12.8f, minHeight = 260.dp,
    )
}

@Composable
private fun QrPane(deck: Deck, modifier: Modifier) {
    val (url, error) = remember(deck) {
        when {
            deck.name.isEmpty() -> "" to "Primero ponle un nombre"
            deck.words.isEmpty() -> "" to "Primero agrega algunas palabras"
            else -> Share.deckUrl(deck) to ""
        }
    }
    val matrix: Result<BitMatrix>? = remember(url) {
        if (url.isEmpty()) null else runCatching {
            QRCodeWriter().encode(
                url, BarcodeFormat.QR_CODE, 0, 0,
                mapOf(EncodeHintType.MARGIN to 0, EncodeHintType.ERROR_CORRECTION to ErrorCorrectionLevel.L),
            )
        }
    }
    val clipboard = LocalClipboardManager.current
    val scope = rememberCoroutineScope()
    var copied by remember { mutableStateOf(false) }
    Column(modifier.fillMaxWidth()) {
        val bits = matrix?.getOrNull()
        if (bits != null) {
            Box(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(DiloShapes.Radius)).background(Color.White).padding(12.dp),
                contentAlignment = Alignment.Center,
            ) {
                Canvas(Modifier.widthIn(max = 280.dp).fillMaxWidth().aspectRatio(1f)) {
                    val cell = size.width / bits.width
                    for (y in 0 until bits.height) for (x in 0 until bits.width) {
                        if (bits[x, y]) drawRect(Color.Black, Offset(x * cell, y * cell), Size(cell + 0.5f, cell + 0.5f))
                    }
                }
            }
            Row(Modifier.fillMaxWidth().padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Field(url, {}, "", Modifier.weight(1f), readOnly = true)
                Box(
                    Modifier.height(46.dp).clip(RoundedCornerShape(DiloShapes.RadiusSm)).background(DiloColors.Surface2)
                        .pressScale(0.94f) {
                            clipboard.setText(AnnotatedString(url))
                            copied = true
                            scope.launch { delay(1500); copied = false }
                        }
                        .padding(horizontal = 14.dp),
                    contentAlignment = Alignment.Center,
                ) { Text(if (copied) "✓" else "📋", style = BodyStyle) }
            }
        }
        val msg = when {
            error.isNotEmpty() -> error
            matrix?.exceptionOrNull() is WriterException -> "El mazo tiene demasiadas palabras para un código QR"
            matrix?.isFailure == true -> "No se pudo generar el código QR"
            else -> ""
        }
        if (msg.isNotEmpty()) Text(msg, style = BodyStyle, fontSize = 14.08.sp, color = DiloColors.Danger, modifier = Modifier.padding(top = 8.dp))
    }
}
