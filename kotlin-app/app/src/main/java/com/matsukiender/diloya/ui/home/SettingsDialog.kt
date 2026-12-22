package com.matsukiender.diloya.ui.home

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorManager
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.matsukiender.diloya.data.ControlMode
import com.matsukiender.diloya.i18n.Lang
import com.matsukiender.diloya.i18n.t
import com.matsukiender.diloya.data.Store
import com.matsukiender.diloya.ui.BodyStyle
import com.matsukiender.diloya.ui.CloseButton
import com.matsukiender.diloya.ui.DialogLayer
import com.matsukiender.diloya.ui.DiloColors
import com.matsukiender.diloya.ui.DiloLogo
import com.matsukiender.diloya.ui.DiloShapes
import com.matsukiender.diloya.ui.DiloSwitch
import com.matsukiender.diloya.ui.Fredoka
import com.matsukiender.diloya.ui.Motion
import com.matsukiender.diloya.ui.Pill
import com.matsukiender.diloya.ui.Segmented
import com.matsukiender.diloya.ui.pressScale
import com.matsukiender.diloya.ui.BtnKind
import com.matsukiender.diloya.ui.DiloButton
import com.matsukiender.diloya.ui.update.StatusPill
import com.matsukiender.diloya.ui.update.UpdateBadge
import com.matsukiender.diloya.ui.update.UpdateController

/** ¿Hay sensor para inclinar? (isTiltUsable de la 2.0.0). */
fun tiltAvailable(context: Context): Boolean {
    val sm = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager ?: return false
    return sm.getDefaultSensor(Sensor.TYPE_GRAVITY) != null || sm.getDefaultSensor(Sensor.TYPE_ACCELEROMETER) != null
}

fun appVersion(context: Context): String = runCatching {
    context.packageManager.getPackageInfo(context.packageName, 0).versionName.orEmpty().removeSuffix("-debug")
}.getOrDefault("")

/** Encabezado de sección de ajustes: 0.78rem, 800, mayúsculas. */
@Composable
private fun SectionTitle(text: String) {
    Text(
        text.uppercase(), style = BodyStyle, fontSize = 12.48.sp, fontWeight = FontWeight.ExtraBold,
        letterSpacing = 0.08.em, color = DiloColors.TextDim, modifier = Modifier.padding(bottom = 10.dp),
    )
}

/** <settings-dialog>: controles, sensibilidad, duración y preferencias. Guarda al instante. */
@Composable
fun SettingsDialog(visible: Boolean, store: Store, updates: UpdateController, onDismiss: () -> Unit) {
    DialogLayer(visible, onDismiss) {
        val context = LocalContext.current
        val gyroOk = remember { tiltAvailable(context) }
        val updater = updates
        var s by remember { mutableStateOf(store.settings) }
        fun update(change: (com.matsukiender.diloya.data.Settings) -> com.matsukiender.diloya.data.Settings) {
            store.updateSettings(change); s = store.settings
        }
        androidx.compose.runtime.LaunchedEffect(Unit) {
            if (!gyroOk && s.controlMode == ControlMode.GYRO) update { it.copy(controlMode = ControlMode.TOUCH) }
        }

        Box(Modifier.fillMaxWidth()) {
            Column(Modifier.fillMaxWidth()) {
                // .settings-about
                Row(
                    Modifier.fillMaxWidth().padding(end = 40.dp, bottom = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    DiloLogo(Modifier.size(52.dp))
                    Column {
                        Text(brandTitle(), style = TextStyle(fontFamily = Fredoka), fontSize = 24.sp, fontWeight = FontWeight.Bold, color = DiloColors.Text)
                        Text("v${remember { appVersion(context) }}", style = BodyStyle, fontSize = 12.8.sp, color = DiloColors.TextDim)
                    }
                    Spacer(Modifier.weight(1f))
                    // Un solo botón de estado: verde si está al día, ámbar si hay versión nueva.
                    val rel = updater.release
                    when {
                        rel != null -> StatusPill(t("Actualizable ⚠️", "Update ⚠️"), UpdateBadge.Available) { onDismiss(); updater.open() }
                        updater.checkedOnce -> StatusPill(t("Actualizado ✅", "Up to date ✅"), UpdateBadge.UpToDate)
                    }
                }

                // Idioma de la interfaz: cambia al instante, sin reiniciar.
                Column(Modifier.padding(top = 20.dp)) {
                    SectionTitle(t("Idioma", "Language"))
                    Segmented(
                        listOf(Lang.ES to "🇲🇽 Español", Lang.EN to "🇺🇸 English"), Lang.code,
                        { v -> update { it.copy(language = v) }; Lang.code = v },
                    )
                    Text(
                        t("Los mazos incluidos también cambian de idioma. Tus mazos propios se quedan como los escribiste.", "The built-in decks switch language too. Your own decks stay as you wrote them."),
                        style = BodyStyle, fontSize = 12.8.sp, color = DiloColors.TextDim, modifier = Modifier.padding(top = 8.dp),
                    )
                }

                Column(Modifier.padding(top = 20.dp)) {
                    SectionTitle(t("Controles", "Controls"))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ControlTile("📱", t("Giroscopio", "Gyroscope"), if (gyroOk) "" else t("No disponible", "Not available"), s.controlMode == ControlMode.GYRO, gyroOk) {
                            update { it.copy(controlMode = ControlMode.GYRO) }
                        }
                        ControlTile("👆", t("Deslizar", "Swipe"), "", s.controlMode == ControlMode.SWIPE, true) {
                            update { it.copy(controlMode = ControlMode.SWIPE) }
                        }
                        ControlTile("🔘", t("Botones", "Buttons"), "", s.controlMode == ControlMode.TOUCH, true) {
                            update { it.copy(controlMode = ControlMode.TOUCH) }
                        }
                    }
                }

                val dim by animateFloatAsState(if (s.controlMode == ControlMode.GYRO) 1f else 0.4f, tween(Motion.DUR), label = "dim")
                Column(Modifier.padding(top = 20.dp).graphicsLayer { alpha = dim }) {
                    SectionTitle(t("Sensibilidad del giroscopio", "Gyroscope sensitivity"))
                    Segmented(
                        listOf("baja" to t("Baja", "Low"), "media" to t("Media", "Medium"), "alta" to t("Alta", "High")), s.tiltSensitivity,
                        { v -> update { it.copy(tiltSensitivity = v) } },
                    )
                    Text(
                        t("Alta = basta con inclinar un poco. Baja = hay que inclinar más.", "High = a small tilt is enough. Low = you have to tilt more."),
                        style = BodyStyle, fontSize = 12.8.sp, color = DiloColors.TextDim, modifier = Modifier.padding(top = 8.dp),
                    )
                }

                Column(Modifier.padding(top = 20.dp)) {
                    SectionTitle(t("Duración de la ronda", "Round length"))
                    Segmented(
                        listOf(30 to "30 s", 60 to "60 s", 90 to "90 s", 120 to "2 min"), s.timerDuration,
                        { v -> update { it.copy(timerDuration = v) } },
                    )
                }

                Column(Modifier.padding(top = 20.dp)) {
                    SectionTitle(t("Preferencias", "Preferences"))
                    SwitchRow(t("🔊 Efectos de sonido", "🔊 Sound effects"), s.soundEnabled, true) { v -> update { it.copy(soundEnabled = v) } }
                    SwitchRow(t("📳 Vibración", "📳 Vibration"), s.vibrationEnabled, true) { v -> update { it.copy(vibrationEnabled = v) } }
                    SwitchRow(t("🐞 Modo depuración del giroscopio", "🐞 Gyroscope debug mode"), s.debugOverlay, false) { v -> update { it.copy(debugOverlay = v) } }
                }

                // Actualizador interno (plan 3.2): la única conexión de la app.
                Column(Modifier.padding(top = 20.dp)) {
                    SectionTitle(t("Actualizaciones", "Updates"))
                    SwitchRow(t("🔄 Buscar actualizaciones al abrir", "🔄 Check for updates on launch"), s.updateOnOpen, true) { v -> update { it.copy(updateOnOpen = v) } }
                    SwitchRow(t("🧪 Recibir versiones de prueba", "🧪 Get test versions"), s.betaUpdates, false) { v ->
                        update { it.copy(betaUpdates = v) }
                        updater.resetChannel()
                    }
                    DiloButton(
                        if (updater.checking) t("Buscando…", "Checking…") else t("Buscar actualización", "Check for updates"),
                        Modifier.fillMaxWidth().padding(top = 8.dp), kind = BtnKind.Ghost,
                    ) { updater.manualCheck() }
                    Text(
                        updater.message ?: t("Solo consulta las versiones de Dilo Ya en GitHub, sin cuentas ni rastreo. Sin internet no hace nada.", "It only checks Dilo Ya's versions on GitHub, with no accounts or tracking. Offline it does nothing."),
                        style = BodyStyle, fontSize = 12.8.sp, color = if (updater.message != null) DiloColors.Text else DiloColors.TextDim,
                        modifier = Modifier.padding(top = 8.dp),
                    )
                }
            }
            CloseButton(onDismiss, Modifier.align(Alignment.TopEnd).offset(x = 8.dp, y = (-12).dp))
        }
    }
}

@Composable
private fun androidx.compose.foundation.layout.RowScope.ControlTile(
    emoji: String,
    label: String,
    status: String,
    checked: Boolean,
    enabled: Boolean,
    onPick: () -> Unit,
) {
    val shape = RoundedCornerShape(DiloShapes.Radius)
    val border by animateColorAsState(if (checked) DiloColors.Brand1 else Color.Transparent, tween(Motion.DUR), label = "tb")
    val bg by animateColorAsState(if (checked) DiloColors.Brand1.copy(alpha = 0.12f) else DiloColors.Surface, tween(Motion.DUR), label = "tbg")
    Column(
        Modifier.weight(1f)
            .graphicsLayer { alpha = if (enabled) 1f else 0.4f }
            .pressScale(0.95f, enabled = enabled, onClick = onPick)
            .clip(shape).background(bg).border(2.dp, border, shape)
            .padding(start = 6.dp, end = 6.dp, top = 14.dp, bottom = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(emoji, fontSize = 25.6.sp)
        Text(label, style = BodyStyle, fontWeight = FontWeight.Bold, fontSize = 14.08.sp, color = DiloColors.Text, maxLines = 1)
        Text(status, style = BodyStyle, fontSize = 11.2.sp, color = DiloColors.TextDim, modifier = Modifier.height(14.dp))
    }
}

@Composable
private fun SwitchRow(label: String, checked: Boolean, divider: Boolean, onChange: (Boolean) -> Unit) {
    Column {
        Row(
            Modifier.fillMaxWidth().pressScale(1f) { onChange(!checked) }.padding(vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(label, style = BodyStyle, fontSize = 15.2.sp, color = DiloColors.Text, modifier = Modifier.weight(1f))
            DiloSwitch(checked, onChange)
        }
        if (divider) Box(Modifier.fillMaxWidth().height(1.dp).background(Color.White.copy(alpha = 0.06f)))
    }
}
