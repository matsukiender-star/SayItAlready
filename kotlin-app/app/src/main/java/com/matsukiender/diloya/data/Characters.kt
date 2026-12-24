package com.matsukiender.diloya.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

/**
 * Temas del modo de personajes (plan, sección 4): cada tema es un mazo
 * especial en packs/personajes/, con el nombre de cada personaje en
 * español y en inglés y sus etiquetas («Salen en Naruto», «Son de Marvel»)
 * para armar parejas con algo en común. Se lee como un Deck normal para
 * reusar colores y fondo.
 */
object Characters {
    const val DIR = "personajes"
    const val CATEGORY = "personajes"

    fun parse(json: String): Deck {
        val o = JSONObject(json)
        val chars = o.getJSONArray("characters")
        val words = List(chars.length()) { i ->
            val c = chars.getJSONObject(i)
            val tags = c.optJSONArray("tags")
            Word(
                c.getString("text"), 0,
                textEn = c.optString("en").takeIf { it.isNotBlank() },
                tags = if (tags == null) emptyList() else List(tags.length()) { tags.getString(it) },
            )
        }
        val labels = o.optJSONObject("tags")?.let { t ->
            t.keys().asSequence().associateWith { k ->
                val l = t.getJSONObject(k)
                Tag(l.getString("es"), l.optString("en").takeIf { it.isNotBlank() })
            }
        } ?: emptyMap()
        val colors = Regex("#[0-9a-fA-F]{6}").findAll(o.optString("background"))
            .map { 0xFF000000L or it.value.removePrefix("#").toLong(16) }.toList()
        return Deck(
            id = o.getString("id"),
            name = o.getString("name"),
            description = o.optString("description"),
            icon = o.optString("icon"),
            category = CATEGORY,
            colorA = colors.getOrElse(0) { 0xFFFF3D7FL },
            colorB = colors.getOrElse(1) { 0xFF7C5CFFL },
            words = words,
            nameEn = o.optString("name_en").takeIf { it.isNotBlank() },
            descriptionEn = o.optString("description_en").takeIf { it.isNotBlank() },
            tagLabels = labels,
        )
    }

    fun loadAll(context: Context): List<Deck> {
        val index = JSONArray(context.assets.open("$DIR/index.json").bufferedReader().use { it.readText() })
        return List(index.length()) { i ->
            parse(context.assets.open("$DIR/${index.getString(i)}.json").bufferedReader().use { it.readText() })
        }
    }
}
