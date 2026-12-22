package com.matsukiender.diloya.ui.update

import com.matsukiender.diloya.i18n.t
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.matsukiender.diloya.ui.BodyStyle
import com.matsukiender.diloya.ui.BtnKind
import com.matsukiender.diloya.ui.CloseButton
import com.matsukiender.diloya.ui.DialogLayer
import com.matsukiender.diloya.ui.DiloButton
import com.matsukiender.diloya.ui.DiloColors
import com.matsukiender.diloya.ui.DiloShapes
import com.matsukiender.diloya.ui.Fredoka
import com.matsukiender.diloya.ui.FitText
import com.matsukiender.diloya.ui.Gradients
import com.matsukiender.diloya.ui.LocalMotion
import com.matsukiender.diloya.ui.Motion
import com.matsukiender.diloya.ui.Pill
import com.matsukiender.diloya.ui.SectionLabel
import com.matsukiender.diloya.ui.pressScale
import com.matsukiender.diloya.ui.rise
import java.util.Locale

enum class UpdateBadge { UpToDate, Available, Version }

/** Botón de estado en píldora: verde al día, ámbar con versión nueva, o la versión con el degradado. */
@Composable
fun StatusPill(text: String, kind: UpdateBadge, modifier: Modifier = Modifier, onClick: (() -> Unit)? = null) {
    val base = if (onClick != null) modifier.pressScale(0.94f, onClick = onClick) else modifier
    val (fg, bg) = when (kind) {
        UpdateBadge.UpToDate -> DiloColors.Success to Modifier.background(DiloColors.Success.copy(alpha = 0.15f))
        UpdateBadge.Available -> DiloColors.Skip to Modifier.background(DiloColors.Skip.copy(alpha = 0.18f))
        UpdateBadge.Version -> Color.White to Modifier.background(Gradients.Brand)
    }
    FitText(
        text, fontSize = 13.6.sp, fontWeight = FontWeight.Bold, color = fg,
        modifier = base.clip(Pill).then(bg).padding(horizontal = 12.dp, vertical = 6.dp),
    )
}

/** Aviso del inicio, con el mismo cuerpo que la tarjeta «¿Primera vez?». */
@Composable
fun UpdateBanner(version: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val motion = LocalMotion.current
    val bob = if (motion) rememberInfiniteTransition(label = "bob").animateFloat(
        0f, 0f,
        infiniteRepeatable(keyframes {
            durationMillis = 2200
            0f at 0 using Motion.CssEaseInOut
            -5f at 550 using Motion.CssEaseInOut
            0f at 1100 using Motion.CssEaseInOut
            0f at 2200
        }),
        label = "b",
    ).value else 0f
    val shape = RoundedCornerShape(DiloShapes.Radius)
    Row(
        modifier.fillMaxWidth().pressScale(0.97f, onClick = onClick)
            .clip(shape)
            .background(Brush.linearGradient(listOf(DiloColors.Brand1.copy(alpha = 0.16f), DiloColors.Brand3.copy(alpha = 0.16f))))
            .border(1.dp, DiloColors.Brand1.copy(alpha = 0.35f), shape)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text("🚀", fontSize = 28.8.sp, modifier = Modifier.graphicsLayer { translationY = bob * density })
        Column(Modifier.weight(1f)) {
            Text(t("Hay una versión nueva: $version", "A new version is out: $version"), style = BodyStyle, fontWeight = FontWeight.Bold, fontSize = 16.sp, color = DiloColors.Text)
            Text(t("Toca para ver qué trae", "Tap to see what's new"), style = BodyStyle, fontSize = 14.72.sp, color = DiloColors.TextMuted)
        }
        Text("→", style = BodyStyle, fontWeight = FontWeight.ExtraBold, fontSize = 20.8.sp, color = DiloColors.Brand1)
    }
}

/** Pantalla del actualizador: notas, descarga con sha256 e instalación. */
@Composable
fun UpdateDialog(update: UpdateController) {
    DialogLayer(update.dialogOpen && update.release != null, onDismiss = update::dismiss) {
        val rel = update.release ?: return@DialogLayer
        Box(Modifier.fillMaxWidth()) {
            Column(Modifier.fillMaxWidth()) {
                Text(
                    title(update.phase), style = TextStyle(fontFamily = Fredoka), fontWeight = FontWeight.Bold,
                    fontSize = 25.6.sp, color = DiloColors.Text, modifier = Modifier.padding(end = 40.dp, bottom = 10.dp),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(bottom = 16.dp)) {
                    StatusPill("v${rel.version}", UpdateBadge.Version)
                    if (rel.prerelease) {
                        Text(
                            t("Versión de prueba", "Test version"), style = BodyStyle, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = DiloColors.Skip,
                            modifier = Modifier.clip(Pill).background(DiloColors.Skip.copy(alpha = 0.15f)).padding(horizontal = 10.dp, vertical = 4.dp),
                        )
                    }
                }
                Box(Modifier.rise(update.phase, durationMs = Motion.DUR)) {
                    when (update.phase) {
                        UpdatePhase.Info -> InfoPane(update, rel.notes, rel.apkSize)
                        UpdatePhase.Permission -> MessagePane(
                            "🔐",
                            t("Android te va a pedir permitir «Instalar apps desconocidas» para Dilo Ya. Es solo para que Dilo Ya pueda instalar sus propias versiones nuevas.", "Android will ask you to allow «Install unknown apps» for Dilo Ya. It's only so Dilo Ya can install its own new versions."),
                            t("Actívalo, regresa y toca Actualizar otra vez.", "Turn it on, come back and tap Update again."),
                            t("Ahora no", "Not now") to update::dismiss, t("Ir al ajuste", "Open setting") to update::openPermission,
                        )
                        UpdatePhase.Downloading -> DownloadPane(update.progress, rel.apkSize, update::dismiss)
                        UpdatePhase.Installing -> MessagePane(
                            "📦",
                            t("Se abrió el instalador de Android. Toca Actualizar para terminar.", "The Android installer is open. Tap Update to finish."),
                            t("Tus mazos, favoritos y ajustes se quedan como están.", "Your decks, favorites and settings stay as they are."),
                            null, t("Listo", "Done") to update::dismiss,
                        )
                        UpdatePhase.BadHash -> MessagePane(
                            "⚠️",
                            t("La descarga no coincide con la huella sha256 que publica GitHub, así que la borré sin instalar nada.", "The download doesn't match the sha256 fingerprint GitHub publishes, so I deleted it without installing anything."),
                            t("Puede ser una descarga incompleta. Prueba otra vez.", "It may be an incomplete download. Try again."),
                            t("Cerrar", "Close") to update::dismiss, t("Reintentar", "Retry") to update::startUpdate,
                        )
                        UpdatePhase.WrongApp -> MessagePane(
                            "🔑",
                            t("Esta versión se firmó con otra llave, y Android no deja instalarla encima de la que tienes.", "This version was signed with another key, and Android won't install it over the one you have."),
                            t("Para pasarte a ella, desinstala Dilo Ya y descárgala desde GitHub.", "To switch to it, uninstall Dilo Ya and download it from GitHub."),
                            null, t("Cerrar", "Close") to update::dismiss,
                        )
                        UpdatePhase.Failed -> MessagePane(
                            "📡",
                            t("No se pudo descargar la actualización.", "Couldn't download the update."),
                            t("Revisa tu conexión y vuelve a intentarlo.", "Check your connection and try again."),
                            t("Cerrar", "Close") to update::dismiss, t("Reintentar", "Retry") to update::startUpdate,
                        )
                    }
                }
            }
            CloseButton(update::dismiss, Modifier.align(Alignment.TopEnd).offset(x = 8.dp, y = (-12).dp))
        }
    }
}

private fun title(phase: UpdatePhase) = when (phase) {
    UpdatePhase.Info, UpdatePhase.Permission -> t("Hay una versión nueva", "A new version is out")
    UpdatePhase.Downloading -> t("Descargando…", "Downloading…")
    UpdatePhase.Installing -> t("Casi listo", "Almost done")
    UpdatePhase.BadHash -> t("La descarga no pasó la revisión", "The download failed the check")
    UpdatePhase.WrongApp -> t("No se puede instalar encima", "Can't install over it")
    UpdatePhase.Failed -> t("No se pudo descargar", "Download failed")
}

private fun mb(bytes: Long) = String.format(Locale.US, "%.1f MB", bytes / 1_000_000.0)

@Composable
private fun InfoPane(update: UpdateController, notes: String, size: Long) {
    Column(Modifier.fillMaxWidth()) {
        SectionLabel(t("Qué trae", "What's new"), Modifier.padding(bottom = 8.dp))
        Box(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(DiloShapes.RadiusSm))
                .background(Color.Black.copy(alpha = 0.22f)).border(1.dp, DiloColors.Stroke, RoundedCornerShape(DiloShapes.RadiusSm))
                .padding(14.dp),
        ) { Notes(notes.ifBlank { t("Sin notas.", "No notes.") }) }
        if (size > 0) {
            Text(
                t("Descarga de ${mb(size)} · se revisa con sha256 antes de instalar", "${mb(size)} download · checked with sha256 before installing"),
                style = BodyStyle, fontSize = 12.8.sp, color = DiloColors.TextDim, modifier = Modifier.padding(top = 10.dp),
            )
        }
        Row(Modifier.fillMaxWidth().padding(top = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            DiloButton(t("Ahora no", "Not now"), kind = BtnKind.Ghost, onClick = update::dismiss)
            DiloButton(t("Actualizar", "Update"), Modifier.weight(1f), onClick = update::startUpdate)
        }
    }
}

@Composable
private fun DownloadPane(progress: Float, size: Long, onCancel: () -> Unit) {
    val shown by animateFloatAsState(progress, tween(Motion.FAST), label = "dl")
    Column(Modifier.fillMaxWidth()) {
        Box(Modifier.fillMaxWidth().height(14.dp).clip(Pill).background(DiloColors.Surface2)) {
            Box(Modifier.fillMaxHeight().fillMaxWidth(shown.coerceIn(0.02f, 1f)).clip(Pill).background(Gradients.Brand))
        }
        Row(Modifier.fillMaxWidth().padding(top = 10.dp)) {
            Text("${(progress * 100).toInt()} %", style = BodyStyle, fontWeight = FontWeight.Bold, fontSize = 15.2.sp, color = DiloColors.Text, modifier = Modifier.weight(1f))
            if (size > 0) Text(t("${mb((size * progress).toLong())} de ${mb(size)}", "${mb((size * progress).toLong())} of ${mb(size)}"), style = BodyStyle, fontSize = 13.6.sp, color = DiloColors.TextDim)
        }
        Text(
            t("Si cierras esta ventana, la descarga se cancela.", "If you close this window, the download is canceled."),
            style = BodyStyle, fontSize = 12.8.sp, color = DiloColors.TextDim, modifier = Modifier.padding(top = 10.dp),
        )
        Row(Modifier.fillMaxWidth().padding(top = 16.dp)) {
            DiloButton(t("Cancelar", "Cancel"), Modifier.weight(1f), kind = BtnKind.Ghost, onClick = onCancel)
        }
    }
}

@Composable
private fun MessagePane(
    emoji: String,
    text: String,
    hint: String,
    secondary: Pair<String, () -> Unit>?,
    primary: Pair<String, () -> Unit>,
) {
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(emoji, fontSize = 44.sp, modifier = Modifier.padding(bottom = 10.dp))
        Text(text, style = BodyStyle, fontSize = 15.2.sp, color = DiloColors.Text, textAlign = TextAlign.Center)
        Text(hint, style = BodyStyle, fontSize = 13.6.sp, color = DiloColors.TextMuted, textAlign = TextAlign.Center, modifier = Modifier.padding(top = 8.dp))
        Row(Modifier.fillMaxWidth().padding(top = 18.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            secondary?.let { (label, action) -> DiloButton(label, kind = BtnKind.Ghost, onClick = action) }
            DiloButton(primary.first, Modifier.weight(1f), onClick = primary.second)
        }
    }
}

/** Notas del release en Markdown sencillo: títulos, listas y negritas. */
@Composable
private fun Notes(markdown: String) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        for (raw in markdown.lines()) {
            val line = raw.trim()
            if (line.isEmpty()) continue
            when {
                line.startsWith("#") -> Text(
                    rich(line.trimStart('#').trim()), style = BodyStyle, fontWeight = FontWeight.Bold, fontSize = 15.2.sp,
                    color = DiloColors.Text, modifier = Modifier.padding(top = 6.dp),
                )
                line.startsWith("- ") || line.startsWith("* ") -> Bullet("•", line.drop(2))
                Regex("^\\d+\\.\\s").containsMatchIn(line) -> Bullet(line.substringBefore('.') + ".", line.substringAfter(". "))
                else -> Text(rich(line), style = BodyStyle, fontSize = 14.08.sp, color = DiloColors.TextMuted)
            }
        }
    }
}

@Composable
private fun Bullet(mark: String, text: String) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(mark, style = BodyStyle, fontSize = 14.08.sp, color = DiloColors.Brand1, fontWeight = FontWeight.Bold)
        Text(rich(text), style = BodyStyle, fontSize = 14.08.sp, color = DiloColors.TextMuted, modifier = Modifier.weight(1f))
    }
}

/** **negritas** y `código` sin marcas. */
private fun rich(text: String): AnnotatedString = buildAnnotatedString {
    val parts = text.replace("`", "").split("**")
    parts.forEachIndexed { i, part ->
        if (i % 2 == 1) withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = DiloColors.Text)) { append(part) } else append(part)
    }
}
