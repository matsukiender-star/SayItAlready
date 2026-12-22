package com.matsukiender.diloya.ui.home

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.LocalActivityResultRegistryOwner
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.matsukiender.diloya.data.Deck
import com.matsukiender.diloya.data.DeckCode
import com.matsukiender.diloya.i18n.t
import com.matsukiender.diloya.i18n.wordsCount
import com.matsukiender.diloya.share.QrCameraView
import com.matsukiender.diloya.share.QrCode
import com.matsukiender.diloya.share.ShareFiles
import com.matsukiender.diloya.ui.BodyStyle
import com.matsukiender.diloya.ui.BtnKind
import com.matsukiender.diloya.ui.CloseButton
import com.matsukiender.diloya.ui.DialogLayer
import com.matsukiender.diloya.ui.DiloButton
import com.matsukiender.diloya.ui.DiloColors
import com.matsukiender.diloya.ui.DiloShapes
import com.matsukiender.diloya.ui.Fredoka
import com.matsukiender.diloya.ui.LocalMotion
import com.matsukiender.diloya.ui.Motion
import com.matsukiender.diloya.ui.Pill
import com.matsukiender.diloya.ui.deckBrush
import com.matsukiender.diloya.ui.enterOnce
import com.matsukiender.diloya.ui.pressScale
import com.matsukiender.diloya.ui.rise
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

// ---- Compartir (pestaña del editor) ----

/**
 * Pestaña «Compartir» del editor: el QR del mazo, «Copiar código» y
 * «Enviar archivo». Comparte lo que hay en el editor, aunque no esté guardado.
 */
@Composable
internal fun SharePane(deck: Deck, sharerName: String, onSharerName: (String) -> Unit, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val ready = deck.name.isNotBlank() && deck.words.isNotEmpty()
    val link = remember(deck.copy(id = ""), sharerName) { if (ready) DeckCode.link(DeckCode.encode(deck, sharerName)) else "" }
    val fits = ready && link.length <= DeckCode.QR_MAX
    val qr = remember(link, fits) { if (fits) runCatching { QrCode.bitmap(link).asImageBitmap() }.getOrNull() else null }
    var copied by remember { mutableStateOf(0) }
    LaunchedEffect(copied) { if (copied > 0) { delay(2200); copied = 0 } }

    Column(modifier.fillMaxWidth()) {
        Column(Modifier.padding(bottom = 14.dp)) {
            FieldLabel(t("Tu nombre (opcional)", "Your name (optional)"))
            Field(sharerName, { if (it.length <= 30) onSharerName(it) }, t("Así sabrán quién lo mandó", "So they know who sent it"))
        }
        if (!ready) {
            Text(
                t("Ponle nombre y al menos una palabra en la pestaña Editor para compartirlo.", "Give it a name and at least one word in the Editor tab to share it."),
                style = BodyStyle, fontSize = 14.72.sp, color = DiloColors.TextMuted, textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp),
            )
            return@Column
        }
        if (qr != null) {
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                Image(
                    qr, t("Código QR del mazo", "Deck QR code"),
                    filterQuality = FilterQuality.None,
                    modifier = Modifier.fillMaxWidth(0.86f).aspectRatio(1f)
                        .enterOnce(link.length / 64, 420, Motion.EaseSpring, fromScale = 0.9f)
                        .clip(RoundedCornerShape(DiloShapes.Radius)).background(Color.White).padding(10.dp),
                )
            }
            Text(
                t("En el otro celular: Recibir mazo → Escanear QR", "On the other phone: Get a deck → Scan QR"),
                style = BodyStyle, fontSize = 13.6.sp, color = DiloColors.TextMuted, textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(top = 10.dp),
            )
        } else {
            Text(
                t("Este mazo es muy grande para un código QR. Mándalo como archivo o copia el código.", "This deck is too big for a QR code. Send it as a file or copy the code."),
                style = BodyStyle, fontSize = 14.72.sp, color = DiloColors.TextMuted, textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(DiloShapes.RadiusSm)).background(DiloColors.Surface).padding(14.dp),
            )
        }
        Column(Modifier.fillMaxWidth().padding(top = 14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            DiloButton(
                if (copied > 0) t("¡Código copiado! ✅", "Code copied! ✅") else t("📋 Copiar código", "📋 Copy code"),
                Modifier.fillMaxWidth(), kind = BtnKind.Ghost,
            ) {
                clipboard.setText(AnnotatedString(link))
                copied++
            }
            DiloButton(t("📤 Enviar archivo", "📤 Send file"), Modifier.fillMaxWidth(), kind = BtnKind.Ghost) {
                runCatching { ShareFiles.sendFile(context, deck.name, link) }
            }
        }
    }
}

// ---- Recibir (Escanear QR, Abrir archivo, Pegar código) ----

/**
 * «Recibir mazo»: los tres caminos del plan con botones visibles. La cámara
 * se pide al tocar «Escanear QR», no antes; si la niegan, quedan los otros dos.
 */
@Composable
fun ReceiveDialog(
    visible: Boolean,
    error: String?,
    onDismiss: () -> Unit,
    onScan: () -> Unit,
    onText: (String) -> Unit,
    onError: (String) -> Unit,
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    // En las capturas de prueba no hay actividad que reciba resultados.
    val canAsk = LocalActivityResultRegistryOwner.current != null
    var askCamera: () -> Unit = { onError(t("No se pudo abrir la cámara aquí.", "Couldn't open the camera here.")) }
    var pickFile: () -> Unit = { onError(t("No se pudo abrir el selector de archivos.", "Couldn't open the file picker.")) }
    if (canAsk) {
        val camera = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            if (granted) onScan()
            else onError(t("Sin permiso de cámara no se puede escanear. Puedes abrir el archivo o pegar el código.", "Without camera permission it can't scan. You can open the file or paste the code."))
        }
        val files = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
            if (uri != null) {
                val text = ShareFiles.read(context, uri)
                if (text == null) onError(t("No se pudo leer ese archivo.", "Couldn't read that file.")) else onText(text)
            }
        }
        askCamera = {
            if (ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) onScan()
            else camera.launch(Manifest.permission.CAMERA)
        }
        pickFile = { runCatching { files.launch(arrayOf("*/*")) } }
    }

    DialogLayer(visible, onDismiss) {
        Box(Modifier.fillMaxWidth()) {
            Column(Modifier.fillMaxWidth()) {
                Text(
                    t("Recibir mazo", "Get a deck"), style = TextStyle(fontFamily = Fredoka), fontWeight = FontWeight.Bold,
                    fontSize = 25.6.sp, color = DiloColors.Text, modifier = Modifier.padding(end = 40.dp, bottom = 4.dp),
                )
                Text(
                    t("Agrega el mazo que te compartió alguien. Todo funciona sin internet.", "Add a deck someone shared with you. It all works offline."),
                    style = BodyStyle, fontSize = 14.72.sp, color = DiloColors.TextMuted, modifier = Modifier.padding(bottom = 16.dp),
                )
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    ReceiveOption("📷", t("Escanear QR", "Scan QR"), t("Con la cámara, sin salir de la app", "With the camera, without leaving the app"), 0, askCamera)
                    ReceiveOption("📁", t("Abrir archivo", "Open file"), t("Un archivo .diloya que te mandaron", "A .diloya file someone sent you"), 1, pickFile)
                    ReceiveOption("📋", t("Pegar código", "Paste code"), t("El código que copiaste de un mensaje", "The code you copied from a message"), 2) {
                        val text = clipboard.getText()?.text.orEmpty()
                        if (text.isBlank()) onError(t("No hay nada copiado. Copia el código del mensaje y vuelve a tocar aquí.", "Nothing is copied. Copy the code from the message and tap here again."))
                        else onText(text)
                    }
                }
                if (error != null) {
                    Text(
                        error, style = BodyStyle, fontSize = 14.08.sp, color = DiloColors.Danger,
                        modifier = Modifier.padding(top = 14.dp).rise(error),
                    )
                }
            }
            CloseButton(onDismiss, Modifier.align(Alignment.TopEnd).offset(x = 8.dp, y = (-12).dp))
        }
    }
}

@Composable
private fun ReceiveOption(icon: String, title: String, hint: String, index: Int, onClick: () -> Unit) {
    val shape = RoundedCornerShape(DiloShapes.Radius)
    Row(
        Modifier.fillMaxWidth().rise(Unit, 60 * index).pressScale(0.97f, onClick = onClick)
            .clip(shape).background(DiloColors.Surface).border(1.dp, DiloColors.Stroke, shape)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Text(icon, fontSize = 28.sp)
        Column(Modifier.weight(1f)) {
            Text(title, style = BodyStyle, fontWeight = FontWeight.Bold, fontSize = 16.sp, color = DiloColors.Text)
            Text(hint, style = BodyStyle, fontSize = 13.6.sp, color = DiloColors.TextMuted)
        }
        Text("→", style = BodyStyle, fontWeight = FontWeight.ExtraBold, fontSize = 20.8.sp, color = DiloColors.Brand1)
    }
}

/** El escáner: la cámara en un cuadro con esquinas y una línea que baja. Se apaga al cerrar. */
@Composable
fun ScannerDialog(visible: Boolean, onDismiss: () -> Unit, onCode: (String) -> Unit, onCameraError: () -> Unit, camera: Boolean = true) {
    DialogLayer(visible, onDismiss) {
        val motion = LocalMotion.current
        val sweep = if (motion) rememberInfiniteTransition(label = "scan").animateFloat(
            0.08f, 0.92f, infiniteRepeatable(tween(1800, easing = LinearEasing), RepeatMode.Reverse), label = "y",
        ).value else 0.42f
        Box(Modifier.fillMaxWidth()) {
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    t("Escanear QR", "Scan QR"), style = TextStyle(fontFamily = Fredoka), fontWeight = FontWeight.Bold,
                    fontSize = 25.6.sp, color = DiloColors.Text, modifier = Modifier.fillMaxWidth().padding(end = 40.dp, bottom = 14.dp),
                )
                val shape = RoundedCornerShape(DiloShapes.RadiusLg)
                Box(Modifier.fillMaxWidth().aspectRatio(1f).clip(shape).background(Color.Black)) {
                    if (visible && camera) {
                        QrCameraView(onCode, onCameraError, Modifier.fillMaxSize())
                    } else {
                        Box(
                            Modifier.fillMaxSize().background(
                                Brush.radialGradient(listOf(Color(0xFF2A2350), Color(0xFF0C0A1D))),
                            ),
                        )
                    }
                    Canvas(Modifier.fillMaxSize()) {
                        val inset = size.minDimension * 0.14f
                        val arm = size.minDimension * 0.16f
                        val w = 5.dp.toPx()
                        val brush = Brush.linearGradient(listOf(DiloColors.Brand1, DiloColors.Brand2), Offset.Zero, Offset(size.width, size.height))
                        val l = inset; val tp = inset; val r = size.width - inset; val b = size.height - inset
                        val corners = Path().apply {
                            moveTo(l, tp + arm); lineTo(l, tp); lineTo(l + arm, tp)
                            moveTo(r - arm, tp); lineTo(r, tp); lineTo(r, tp + arm)
                            moveTo(r, b - arm); lineTo(r, b); lineTo(r - arm, b)
                            moveTo(l + arm, b); lineTo(l, b); lineTo(l, b - arm)
                        }
                        drawPath(corners, brush, style = Stroke(w, cap = StrokeCap.Round))
                        val y = tp + (b - tp) * sweep
                        drawLine(
                            Brush.horizontalGradient(listOf(Color.Transparent, DiloColors.Brand1, Color.Transparent), l, r),
                            Offset(l + w, y), Offset(r - w, y), strokeWidth = 3.dp.toPx(), cap = StrokeCap.Round,
                        )
                    }
                }
                Text(
                    t("Apunta al código QR del otro celular. Se lee solo.", "Point at the QR code on the other phone. It reads by itself."),
                    style = BodyStyle, fontSize = 14.72.sp, color = DiloColors.TextMuted, textAlign = TextAlign.Center,
                    modifier = Modifier.padding(top = 14.dp, bottom = 14.dp),
                )
                DiloButton(t("Cancelar", "Cancel"), kind = BtnKind.Ghost, onClick = onDismiss)
            }
            CloseButton(onDismiss, Modifier.align(Alignment.TopEnd).offset(x = 8.dp, y = (-12).dp))
        }
    }
}

// ---- Llegada del mazo (animación de entrega) ----

/** Qué hacer con un mazo recibido. */
sealed interface ImportChoice {
    data object Add : ImportChoice
    data object Replace : ImportChoice
    data object Copy : ImportChoice
}

/**
 * La carta del mazo llega girando desde arriba, rebota en su lugar, suelta
 * destellos y aparece «Compartido por X». Luego pregunta «¿Agregar el mazo X?»;
 * si ya hay uno propio con el mismo nombre, ofrece reemplazarlo o guardar una copia.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ImportDialog(
    received: DeckCode.Received?,
    visible: Boolean,
    existing: Deck?,
    onDismiss: () -> Unit,
    onChoose: (ImportChoice) -> Unit,
) {
    DialogLayer(visible && received != null, onDismiss) {
        val rec = received ?: return@DialogLayer
        val deck = rec.deck
        val motion = LocalMotion.current
        val arrive = remember(rec) { Animatable(if (motion) 0f else 1f) }
        val burst = remember(rec) { Animatable(if (motion) 0f else 0.42f) }
        val badge = remember(rec) { Animatable(if (motion) 0f else 1f) }
        LaunchedEffect(rec, visible) {
            if (!motion || !visible) return@LaunchedEffect
            arrive.snapTo(0f); burst.snapTo(0f); badge.snapTo(0f)
            delay(160)
            arrive.animateTo(1f, spring(dampingRatio = 0.55f, stiffness = 170f))
            launch { burst.animateTo(1f, tween(900, easing = Motion.EaseOut)) }
            badge.animateTo(1f, spring(dampingRatio = 0.45f, stiffness = 380f))
        }
        val examples = remember(rec) { deck.words.shuffled().take(4).map { it.text } }
        Box(Modifier.fillMaxWidth()) {
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    t("📬 ¡Te llegó un mazo!", "📬 A deck arrived!"), style = TextStyle(fontFamily = Fredoka),
                    fontWeight = FontWeight.Bold, fontSize = 25.6.sp, color = DiloColors.Text,
                    modifier = Modifier.fillMaxWidth().padding(end = 40.dp, bottom = 4.dp),
                )
                Box(Modifier.fillMaxWidth().height(250.dp), contentAlignment = Alignment.Center) {
                    Sparkles(burst.value, motion, Modifier.fillMaxSize())
                    DeckCard(
                        deck = deck, favorite = false, onOpen = {}, onToggleFavorite = {}, onEdit = null,
                        modifier = Modifier.width(168.dp).graphicsLayer {
                            val v = arrive.value
                            translationY = -280.dp.toPx() * (1f - v)
                            rotationZ = -22f * (1f - v)
                            val s = 0.55f + 0.45f * v
                            scaleX = s; scaleY = s
                            alpha = (v * 3f).coerceIn(0f, 1f)
                        },
                    )
                }
                rec.sharedBy?.let { by ->
                    Text(
                        t("Compartido por $by", "Shared by $by"), style = BodyStyle, fontSize = 13.6.sp,
                        fontWeight = FontWeight.Bold, color = DiloColors.Text,
                        modifier = Modifier.graphicsLayer {
                            val v = badge.value
                            scaleX = 0.6f + 0.4f * v; scaleY = 0.6f + 0.4f * v; alpha = v.coerceIn(0f, 1f)
                        }.clip(Pill).background(deckBrush(deck)).padding(horizontal = 14.dp, vertical = 6.dp),
                    )
                }
                Text(
                    t("¿Agregar el mazo «${deck.name}»?", "Add the deck “${deck.name}”?"),
                    style = BodyStyle, fontWeight = FontWeight.Bold, fontSize = 17.6.sp, color = DiloColors.Text,
                    textAlign = TextAlign.Center, modifier = Modifier.padding(top = 14.dp),
                )
                Text(
                    wordsCount(deck.words.size), style = BodyStyle, fontSize = 13.6.sp, color = DiloColors.TextMuted,
                    modifier = Modifier.padding(top = 2.dp, bottom = 10.dp),
                )
                FlowRow(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    examples.forEach { w ->
                        Text(
                            w, style = BodyStyle, fontSize = 14.4.sp, fontWeight = FontWeight.SemiBold, color = DiloColors.Text,
                            modifier = Modifier.clip(Pill).background(DiloColors.Surface2).border(1.dp, DiloColors.Stroke, Pill)
                                .padding(horizontal = 13.dp, vertical = 8.dp),
                        )
                    }
                }
                if (existing != null) {
                    Text(
                        t("Ya tienes un mazo propio llamado «${existing.name}». ¿Lo reemplazas o guardas este como copia?", "You already have a deck called “${existing.name}”. Replace it or save this one as a copy?"),
                        style = BodyStyle, fontSize = 14.08.sp, color = DiloColors.Skip, textAlign = TextAlign.Center,
                        modifier = Modifier.padding(top = 14.dp),
                    )
                    Row(Modifier.fillMaxWidth().padding(top = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        DiloButton(t("Reemplazar", "Replace"), Modifier.weight(1f), kind = BtnKind.Ghost) { onChoose(ImportChoice.Replace) }
                        DiloButton(t("Guardar copia", "Save copy"), Modifier.weight(1f)) { onChoose(ImportChoice.Copy) }
                    }
                    DiloButton(t("Cancelar", "Cancel"), Modifier.fillMaxWidth().padding(top = 8.dp), kind = BtnKind.Ghost, onClick = onDismiss)
                } else {
                    Row(Modifier.fillMaxWidth().padding(top = 18.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        DiloButton(t("Cancelar", "Cancel"), kind = BtnKind.Ghost, onClick = onDismiss)
                        DiloButton(t("Agregar mazo", "Add deck"), Modifier.weight(1f)) { onChoose(ImportChoice.Add) }
                    }
                }
            }
            CloseButton(onDismiss, Modifier.align(Alignment.TopEnd).offset(x = 8.dp, y = (-12).dp))
        }
    }
}

private val SPARK_COLORS = listOf(DiloColors.Gold, DiloColors.Brand1, DiloColors.Brand2, Color.White, DiloColors.Success, Color(0xFF7CF3FF))

/** Destellos de cuatro puntas que salen de la carta al llegar, dibujados en un solo Canvas. */
@Composable
private fun Sparkles(progress: Float, motion: Boolean, modifier: Modifier) {
    Canvas(modifier) {
        if (progress <= 0f) return@Canvas
        val c = Offset(size.width / 2, size.height / 2)
        val count = 14
        val fade = if (motion) (1f - progress).coerceIn(0f, 1f) else 0.9f
        for (i in 0 until count) {
            val a = (i / count.toFloat()) * 2 * PI + (if (i % 2 == 0) 0.0 else 0.18)
            val reach = (if (i % 2 == 0) 118f else 92f) + 70f * progress
            val p = Offset(c.x + cos(a).toFloat() * reach.dp.toPx(), c.y + sin(a).toFloat() * reach.dp.toPx() * 0.82f)
            val r = (if (i % 3 == 0) 9f else 6f).dp.toPx() * (0.6f + 0.4f * (1f - progress * 0.5f))
            val star = Path().apply {
                moveTo(p.x, p.y - r)
                quadraticTo(p.x, p.y, p.x + r, p.y)
                quadraticTo(p.x, p.y, p.x, p.y + r)
                quadraticTo(p.x, p.y, p.x - r, p.y)
                quadraticTo(p.x, p.y, p.x, p.y - r)
                close()
            }
            drawPath(star, SPARK_COLORS[i % SPARK_COLORS.size].copy(alpha = fade))
        }
    }
}

/** .deck-card-add en versión «Recibir mazo», junto a «＋ Crear mazo». */
@Composable
fun ReceiveDeckCard(onClick: () -> Unit, modifier: Modifier = Modifier) {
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
        Text("📥", fontSize = 32.sp)
        Text(t("Recibir mazo", "Get a deck"), style = BodyStyle, fontWeight = FontWeight.Bold, fontSize = 16.sp, color = DiloColors.TextMuted)
        Text(
            t("QR, archivo o código", "QR, file or code"), style = BodyStyle, fontSize = 12.sp, color = DiloColors.TextDim,
            textAlign = TextAlign.Center, modifier = Modifier.padding(horizontal = 8.dp),
        )
    }
}
