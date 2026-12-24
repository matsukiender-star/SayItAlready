package com.matsukiender.diloya.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import com.matsukiender.diloya.i18n.Lang
import com.matsukiender.diloya.i18n.t
import java.io.File

enum class ControlMode(val id: String, private val labelEs: String, private val labelEn: String, private val hintEs: String, private val hintEn: String) {
    GYRO("gyro", "📱 Giroscopio", "📱 Gyroscope", "Inclina hacia abajo ✅ · hacia arriba ⏭", "Tilt down ✅ · up ⏭"),
    SWIPE("swipe", "👆 Deslizar", "👆 Swipe", "Desliza → ✅ · ← ⏭", "Swipe → ✅ · ← ⏭"),
    TOUCH("touch", "🔘 Botones", "🔘 Buttons", "Toca derecha ✅ · izquierda ⏭", "Tap right ✅ · left ⏭");

    val label: String get() = t(labelEs, labelEn)
    val hint: String get() = t(hintEs, hintEn)

    companion object {
        fun of(id: String?) = entries.firstOrNull { it.id == id } ?: GYRO
    }
}

/** Opciones de tiempo por ronda del modo de personajes (0 = sin tiempo). */
val DUEL_MINUTES = listOf(0, 5, 10, 20)

/** Ajustes de js/services/storage/settings.js, con los mismos valores por defecto. */
data class Settings(
    val soundEnabled: Boolean = true,
    val vibrationEnabled: Boolean = true,
    val controlMode: ControlMode = ControlMode.GYRO,
    val timerDuration: Int = 60,
    val tiltSensitivity: String = "media",
    val debugOverlay: Boolean = false,
    /** Actualizador (plan 3.2): buscar al abrir, encendido por defecto. */
    val updateOnOpen: Boolean = true,
    /** «Recibir versiones de prueba»: también ofrece los prereleases. */
    val betaUpdates: Boolean = false,
    /** Idioma de la interfaz: "es" (por defecto) o "en". */
    val language: String = Lang.ES,
    /** «Tu nombre» al compartir un mazo: sale como «Compartido por …». */
    val sharerName: String = "",
    /** Nombres de los dos que adivinan en el modo de personajes. */
    val duelLeft: String = "",
    val duelRight: String = "",
    /** Modo de personajes: minutos por ronda; 0 = sin tiempo (por defecto). */
    val duelMinutes: Int = 0,
    /** El impostor: los nombres de la última partida (3 a 10). */
    val impostorPlayers: List<String> = emptyList(),
    /** El impostor: cuántos impostores (1, o 2 desde 6 jugadores). */
    val impostorCount: Int = 1,
    /** El impostor: si el impostor ve el tema de la palabra (encendido por defecto). */
    val impostorHint: Boolean = true,
)

/**
 * Todo lo que la 2.0.0 guardaba en localStorage e IndexedDB, en dos archivos
 * JSON: ajustes, favoritos, historial de partidas, si ya vio la ayuda,
 * y los mazos propios. Se escriben completos y con renombre atómico.
 */
class Store(context: Context) {
    private val file = File(context.filesDir, "ajustes.json")
    private val decksFile = File(context.filesDir, "mazos.json")

    var settings = Settings(); private set
    var favorites: Set<String> = emptySet(); private set
    var history: Map<String, Long> = emptyMap(); private set
    var helpSeen = false; private set
    var customDecks: List<Deck> = emptyList(); private set
    /** Cuándo se consultaron los releases por última vez (ms). */
    var lastUpdateCheck = 0L; private set
    /** Última versión nueva encontrada, en JSON, para avisar sin volver a consultar. */
    var pendingUpdate: String? = null; private set

    init {
        runCatching {
            if (file.exists()) {
                val o = JSONObject(file.readText())
                val s = o.optJSONObject("ajustes") ?: JSONObject()
                settings = Settings(
                    soundEnabled = s.optBoolean("soundEnabled", true),
                    vibrationEnabled = s.optBoolean("vibrationEnabled", true),
                    controlMode = ControlMode.of(s.optString("controlMode")),
                    timerDuration = s.optInt("timerDuration", 60),
                    tiltSensitivity = s.optString("tiltSensitivity", "media"),
                    debugOverlay = s.optBoolean("debugOverlay", false),
                    updateOnOpen = s.optBoolean("updateOnOpen", true),
                    betaUpdates = s.optBoolean("betaUpdates", false),
                    language = Lang.of(s.optString("language")),
                    sharerName = s.optString("sharerName").take(30),
                    duelLeft = s.optString("duelLeft").take(16),
                    duelRight = s.optString("duelRight").take(16),
                    duelMinutes = s.optInt("duelMinutes", 0).takeIf { it in DUEL_MINUTES } ?: 0,
                    impostorPlayers = s.optJSONArray("impostorPlayers")?.let { a ->
                        List(a.length()) { a.optString(it).take(16) }.take(10)
                    } ?: emptyList(),
                    impostorCount = s.optInt("impostorCount", 1).coerceIn(1, 2),
                    impostorHint = s.optBoolean("impostorHint", true),
                )
                val favs = o.optJSONArray("favoritos") ?: JSONArray()
                favorites = List(favs.length()) { favs.getString(it) }.toSet()
                val h = o.optJSONObject("historial") ?: JSONObject()
                history = h.keys().asSequence().associateWith { h.getLong(it) }
                helpSeen = o.optBoolean("ayudaVista", false)
                lastUpdateCheck = o.optLong("ultimaBusqueda", 0L)
                pendingUpdate = o.optJSONObject("actualizacion")?.toString()
            }
        }
        runCatching {
            if (decksFile.exists()) {
                val arr = JSONArray(decksFile.readText())
                customDecks = List(arr.length()) { DeckParser.fromJson(arr.getJSONObject(it), custom = true) }
            }
        }
    }

    /** hasSeenHelp(): la vio o ya jugó alguna vez. */
    val hasSeenHelp: Boolean get() = helpSeen || history.isNotEmpty()

    fun updateSettings(change: (Settings) -> Settings) { settings = change(settings); save() }

    fun toggleFavorite(id: String): Boolean {
        val fav = id !in favorites
        favorites = if (fav) favorites + id else favorites - id
        save()
        return fav
    }

    fun recordPlay(id: String) { history = history + (id to System.currentTimeMillis()); save() }

    fun recordUpdateCheck(at: Long, found: String?) { lastUpdateCheck = at; pendingUpdate = found; save() }

    fun markHelpSeen() { if (!helpSeen) { helpSeen = true; save() } }

    fun saveDeck(deck: Deck) {
        customDecks = customDecks.filter { it.id != deck.id } + deck.copy(custom = true)
        saveDecks()
    }

    fun deleteDeck(id: String) { customDecks = customDecks.filter { it.id != id }; saveDecks() }

    private fun save() {
        val s = settings
        val o = JSONObject()
            .put(
                "ajustes",
                JSONObject()
                    .put("soundEnabled", s.soundEnabled)
                    .put("vibrationEnabled", s.vibrationEnabled)
                    .put("controlMode", s.controlMode.id)
                    .put("timerDuration", s.timerDuration)
                    .put("tiltSensitivity", s.tiltSensitivity)
                    .put("debugOverlay", s.debugOverlay)
                    .put("updateOnOpen", s.updateOnOpen)
                    .put("betaUpdates", s.betaUpdates)
                    .put("language", s.language)
                    .put("sharerName", s.sharerName)
                    .put("duelLeft", s.duelLeft)
                    .put("duelRight", s.duelRight)
                    .put("duelMinutes", s.duelMinutes)
                    .put("impostorPlayers", JSONArray(s.impostorPlayers))
                    .put("impostorCount", s.impostorCount)
                    .put("impostorHint", s.impostorHint),
            )
            .put("favoritos", JSONArray(favorites.sorted()))
            .put("historial", JSONObject(history))
            .put("ayudaVista", helpSeen)
            .put("ultimaBusqueda", lastUpdateCheck)
        pendingUpdate?.let { o.put("actualizacion", JSONObject(it)) }
        write(file, o.toString())
    }

    private fun saveDecks() = write(decksFile, JSONArray(customDecks.map { DeckParser.toJson(it) }).toString())

    private fun write(target: File, text: String) {
        runCatching {
            val tmp = File(target.parentFile, target.name + ".tmp")
            tmp.writeText(text)
            tmp.renameTo(target)
        }
    }
}
