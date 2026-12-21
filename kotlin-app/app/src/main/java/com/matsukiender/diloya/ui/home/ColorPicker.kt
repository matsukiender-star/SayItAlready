package com.matsukiender.diloya.ui.home

import com.matsukiender.diloya.i18n.t
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.matsukiender.diloya.ui.BodyStyle
import com.matsukiender.diloya.ui.DiloColors
import com.matsukiender.diloya.ui.pressScale

private fun hsv(h: Float, s: Float, v: Float): Long {
    val c = android.graphics.Color.HSVToColor(floatArrayOf(h, s, v))
    return c.toLong() and 0xFFFFFFFFL
}

/**
 * Selector de color, como el diálogo que Android abre para input[type=color]:
 * muestras rápidas y tono, saturación y brillo ajustables.
 */
@Composable
fun ColorPickerDialog(initial: Long, onPick: (Long) -> Unit, onDismiss: () -> Unit) {
    val start = remember {
        FloatArray(3).also { android.graphics.Color.colorToHSV(initial.toInt(), it) }
    }
    var h by remember { mutableFloatStateOf(start[0]) }
    var s by remember { mutableFloatStateOf(start[1]) }
    var v by remember { mutableFloatStateOf(start[2]) }
    val current = hsv(h, s, v)
    val swatches = remember {
        listOf(0f, 20f, 40f, 60f, 100f, 150f, 180f, 200f, 220f, 260f, 290f, 330f).flatMap { hue ->
            listOf(hsv(hue, 0.85f, 0.85f))
        } + listOf(0xFF212121L, 0xFF5D4037L, 0xFF37474FL, 0xFFFFFFFFL)
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = DiloColors.Bg2,
        confirmButton = { TextButton({ onPick(current) }) { Text(t("Listo", "Done"), color = DiloColors.Brand1) } },
        dismissButton = { TextButton(onDismiss) { Text(t("Cancelar", "Cancel"), color = DiloColors.TextMuted) } },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Box(Modifier.fillMaxWidth().height(44.dp).clip(RoundedCornerShape(12.dp)).background(Color(current)))
                swatches.chunked(8).forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        row.forEach { c ->
                            Box(
                                Modifier.weight(1f).aspectRatio(1f).pressScale(0.9f) {
                                    val hsvArr = FloatArray(3)
                                    android.graphics.Color.colorToHSV(c.toInt(), hsvArr)
                                    h = hsvArr[0]; s = hsvArr[1]; v = hsvArr[2]
                                }.clip(CircleShape).background(Color(c)).border(2.dp, DiloColors.Stroke, CircleShape),
                            )
                        }
                    }
                }
                Text(t("Tono", "Hue"), style = BodyStyle, color = DiloColors.TextMuted)
                Box(
                    Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)).background(
                        Brush.horizontalGradient((0..6).map { Color(hsv(it * 60f, 1f, 1f)) }),
                    ),
                )
                Slider(h, { h = it }, valueRange = 0f..360f, colors = SliderDefaults.colors(thumbColor = Color.White, activeTrackColor = Color.Transparent, inactiveTrackColor = Color.Transparent))
                Text(t("Saturación", "Saturation"), style = BodyStyle, color = DiloColors.TextMuted)
                Slider(s, { s = it }, colors = SliderDefaults.colors(thumbColor = Color.White, activeTrackColor = DiloColors.Brand1))
                Text(t("Brillo", "Brightness"), style = BodyStyle, color = DiloColors.TextMuted)
                Slider(v, { v = it }, colors = SliderDefaults.colors(thumbColor = Color.White, activeTrackColor = DiloColors.Brand1))
            }
        },
    )
}
