package com.matsukiender.diloya.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

data class Word(val text: String, val difficulty: Int)

data class Deck(
    val id: String,
    val name: String,
    val description: String,
    val icon: String,
    val category: String,
    val colorA: Long,
    val colorB: Long,
    val words: List<Word>,
)

object DeckParser {
    private val gradient = Regex("""linear-gradient\(135deg,\s*(#[0-9a-fA-F]{6}),\s*(#[0-9a-fA-F]{6})\)""")

    fun parse(json: String): Deck {
        val o = JSONObject(json)
        val bg = o.getString("background")
        val m = gradient.matchEntire(bg.trim())
            ?: error("background con formato distinto: $bg")
        val wordsJson = o.getJSONArray("words")
        val words = List(wordsJson.length()) { i ->
            val w = wordsJson.getJSONObject(i)
            val tags = w.getJSONArray("tags")
            val diff = (0 until tags.length())
                .map { tags.getString(it) }
                .firstOrNull { it.startsWith("difficulty:") }
                ?.removePrefix("difficulty:")?.toIntOrNull()
                ?: error("palabra sin dificultad: ${w.getString("text")}")
            Word(w.getString("text"), diff)
        }
        return Deck(
            id = o.getString("id"),
            name = o.getString("name"),
            description = o.optString("description"),
            icon = o.optString("icon"),
            category = o.getString("category"),
            colorA = hex(m.groupValues[1]),
            colorB = hex(m.groupValues[2]),
            words = words,
        )
    }

    private fun hex(s: String): Long =
        0xFF000000L or s.removePrefix("#").toLong(16)

    fun loadAll(context: Context): List<Deck> {
        val index = JSONArray(
            context.assets.open("index.json").bufferedReader().use { it.readText() }
        )
        return List(index.length()) { i ->
            val id = index.getString(i)
            parse(context.assets.open("$id.json").bufferedReader().use { it.readText() })
        }
    }
}
