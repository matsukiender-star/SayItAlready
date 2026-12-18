package com.matsukiender.diloya.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

enum class ControlMode(val id: String, val label: String, val hint: String) {
    GYRO("gyro", "📱 Giroscopio", "Inclina hacia abajo ✅ · hacia arriba ⏭"),
    SWIPE("swipe", "👆 Deslizar", "Desliza → ✅ · ← ⏭"),
    TOUCH("touch", "🔘 Botones", "Toca derecha ✅ · izquierda ⏭");

    companion object {
        fun of(id: String?) = entries.firstOrNull { it.id == id } ?: GYRO
    }
}

/** Ajustes de js/services/storage/settings.js, con los mismos valores por defecto. */
data class Settings(
    val soundEnabled: Boolean = true,
    val vibrationEnabled: Boolean = true,
    val controlMode: ControlMode = ControlMode.GYRO,
    val timerDuration: Int = 60,
    val tiltSensitivity: String = "media",
    val debugOverlay: Boolean = false,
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
                )
                val favs = o.optJSONArray("favoritos") ?: JSONArray()
                favorites = List(favs.length()) { favs.getString(it) }.toSet()
                val h = o.optJSONObject("historial") ?: JSONObject()
                history = h.keys().asSequence().associateWith { h.getLong(it) }
                helpSeen = o.optBoolean("ayudaVista", false)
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
                    .put("debugOverlay", s.debugOverlay),
            )
            .put("favoritos", JSONArray(favorites.sorted()))
            .put("historial", JSONObject(history))
            .put("ayudaVista", helpSeen)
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
