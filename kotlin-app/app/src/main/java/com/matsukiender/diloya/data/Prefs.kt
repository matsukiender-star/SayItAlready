package com.matsukiender.diloya.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

/**
 * Ajustes y favoritos en un solo archivo JSON, como dice el plan
 * (sin DataStore ni base de datos). Se escribe completo en cada cambio.
 */
class Prefs(context: Context) {
    private val file = File(context.filesDir, "ajustes.json")

    var effectsOn: Boolean = true
        private set
    var favorites: Set<String> = emptySet()
        private set

    init {
        runCatching {
            if (file.exists()) {
                val o = JSONObject(file.readText())
                effectsOn = o.optBoolean("efectos", true)
                val favs = o.optJSONArray("favoritos") ?: JSONArray()
                favorites = List(favs.length()) { favs.getString(it) }.toSet()
            }
        }
    }

    fun setEffects(on: Boolean) { effectsOn = on; save() }

    fun toggleFavorite(id: String) {
        favorites = if (id in favorites) favorites - id else favorites + id
        save()
    }

    private fun save() {
        val o = JSONObject()
            .put("efectos", effectsOn)
            .put("favoritos", JSONArray(favorites.sorted()))
        runCatching {
            val tmp = File(file.parentFile, "ajustes.json.tmp")
            tmp.writeText(o.toString())
            tmp.renameTo(file)
        }
    }
}
