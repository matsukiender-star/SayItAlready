package com.matsukiender.diloya.ui.update

import com.matsukiender.diloya.i18n.t
import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.matsukiender.diloya.data.Store
import com.matsukiender.diloya.update.AppRelease
import com.matsukiender.diloya.update.CheckResult
import com.matsukiender.diloya.update.DownloadResult
import com.matsukiender.diloya.update.Installer
import com.matsukiender.diloya.update.Releases
import com.matsukiender.diloya.update.Updater
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import org.json.JSONObject

enum class UpdatePhase { Info, Permission, Downloading, Installing, BadHash, WrongApp, Failed }

/** «Ahora no» esconde el aviso hasta que la app se vuelva a abrir. */
private var dismissedThisRun: String? = null

private const val DAY_MS = 24L * 60 * 60 * 1000

/**
 * Estado del actualizador para el inicio y Ajustes. Solo vive en el inicio,
 * así que nunca consulta ni avisa durante una partida.
 */
class UpdateController(
    private val context: Context,
    private val store: Store,
    private val scope: CoroutineScope,
    preview: String? = null,
) {
    private val updater = Updater(context)
    private var job: Job? = null

    var release by mutableStateOf(cached())
        private set
    var bannerHidden by mutableStateOf(release != null && dismissedThisRun == release?.version)
        private set
    var checking by mutableStateOf(false)
        private set
    /** Resultado de «Buscar actualización» en Ajustes. */
    var message by mutableStateOf<String?>(null)
        private set
    var dialogOpen by mutableStateOf(false)
        private set
    var phase by mutableStateOf(UpdatePhase.Info)
        private set
    var progress by mutableFloatStateOf(0f)
        private set

    val showBanner: Boolean get() = release != null && !bannerHidden
    val checkedOnce: Boolean get() = store.lastUpdateCheck > 0

    init {
        if (preview != null) {
            release = UpdatePreview.sample
            bannerHidden = false
            when (preview) {
                "update" -> open()
                "update:permission" -> { open(); phase = UpdatePhase.Permission }
                "update:download" -> { open(); phase = UpdatePhase.Downloading; progress = 0.45f }
                "update:badhash" -> { open(); phase = UpdatePhase.BadHash }
            }
        }
    }

    private fun cached(): AppRelease? {
        val raw = store.pendingUpdate ?: return null
        val rel = runCatching { AppRelease.fromJson(JSONObject(raw)) }.getOrNull() ?: return null
        val current = updater.currentVersion()
        if (Releases.compare(rel.version, current) <= 0) return null
        if (rel.prerelease && !store.settings.betaUpdates) return null
        return rel
    }

    /** Al abrir el inicio: como máximo una vez al día y en silencio. */
    fun autoCheck() {
        if (!store.settings.updateOnOpen || checking) return
        if (System.currentTimeMillis() - store.lastUpdateCheck < DAY_MS) return
        scope.launch { run(manual = false) }
    }

    fun manualCheck() {
        if (checking) return
        scope.launch { run(manual = true) }
    }

    /** Al cambiar «Recibir versiones de prueba», lo guardado ya no vale. */
    fun resetChannel() {
        store.recordUpdateCheck(0L, null)
        release = null
        message = null
    }

    private suspend fun run(manual: Boolean) {
        checking = true
        message = null
        val result = updater.check(store.settings.betaUpdates)
        checking = false
        when (result) {
            CheckResult.Offline -> if (manual) message = t("Sin conexión. Prueba cuando tengas internet.", "No connection. Try again when you're online.")
            CheckResult.Failed -> if (manual) message = t("No se pudo consultar GitHub. Prueba más tarde.", "Couldn't reach GitHub. Try again later.")
            CheckResult.UpToDate -> {
                store.recordUpdateCheck(System.currentTimeMillis(), null)
                release = null
                if (manual) message = t("Ya tienes la versión más nueva.", "You have the newest version.")
            }
            is CheckResult.Available -> {
                store.recordUpdateCheck(System.currentTimeMillis(), result.release.toJson().toString())
                release = result.release
                bannerHidden = !manual && dismissedThisRun == result.release.version
                if (manual) open()
            }
        }
    }

    fun open() {
        if (release == null) return
        phase = UpdatePhase.Info
        progress = 0f
        dialogOpen = true
    }

    /** «Ahora no», la X o atrás: cancela la descarga y esconde el aviso. */
    fun dismiss() {
        job?.cancel()
        job = null
        dialogOpen = false
        dismissedThisRun = release?.version
        bannerHidden = true
    }

    fun startUpdate() {
        val rel = release ?: return
        if (!Installer.allowed(context)) {
            phase = UpdatePhase.Permission
            return
        }
        phase = UpdatePhase.Downloading
        progress = 0f
        job?.cancel()
        job = scope.launch {
            phase = when (val r = updater.download(rel) { p -> progress = p }) {
                is DownloadResult.Ready -> if (Installer.install(context, r.apk)) UpdatePhase.Installing else UpdatePhase.Failed
                DownloadResult.BadHash -> UpdatePhase.BadHash
                DownloadResult.WrongApp -> UpdatePhase.WrongApp
                DownloadResult.Failed -> UpdatePhase.Failed
            }
        }
    }

    /** Manda al ajuste de Android; al volver, «Actualizar» revisa otra vez. */
    fun openPermission() {
        Installer.openPermission(context)
        phase = UpdatePhase.Info
    }
}

/** Versión de ejemplo para las capturas de prueba. */
object UpdatePreview {
    val sample = AppRelease(
        version = "3.0.1",
        prerelease = false,
        notes = """
            ## ¡Dilo Ya! v3.0.1

            ### Qué hay de nuevo
            - El giroscopio responde mejor con el teléfono de lado.
            - Arreglos en el resumen de la ronda.

            ### Cómo instalar
            1. Toca **Actualizar** y espera la descarga.
            2. Android abre su instalador: toca **Actualizar**.
        """.trimIndent(),
        apkName = "DiloYa-v3.0.1.apk",
        apkUrl = "https://example.invalid/DiloYa-v3.0.1.apk",
        apkSize = 9_807_806,
        sha256 = "0".repeat(64),
        sha256Url = null,
    )
}
