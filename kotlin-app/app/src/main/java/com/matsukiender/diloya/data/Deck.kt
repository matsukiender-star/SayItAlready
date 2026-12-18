package com.matsukiender.diloya.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

/** Palabra de un mazo. [tagged] dice si traía la etiqueta difficulty:N. */
data class Word(val text: String, val difficulty: Int, val tagged: Boolean = true)

data class Deck(
    val id: String,
    val name: String,
    val description: String,
    val icon: String,
    val category: String,
    val colorA: Long,
    val colorB: Long,
    val words: List<Word>,
    val custom: Boolean = false,
) {
    /** hasDifficultyTags() de js/models/deck.js. */
    val hasDifficultyTags: Boolean get() = words.any { it.tagged }
}

/** Colores de --brand-gradient para un mazo sin fondo. */
private const val BRAND_1 = 0xFFFF3D7FL
private const val BRAND_2 = 0xFFFF9A3DL

object DeckParser {
    private val hexColor = Regex("#[0-9a-fA-F]{6}")

    /** Mazo incluido en packs/: todos traen fondo, categoría y dificultad. */
    fun parse(json: String): Deck {
        val deck = fromJson(JSONObject(json), custom = false)
        require(deck.words.all { it.tagged }) { "palabra sin dificultad en ${deck.id}" }
        return deck
    }

    /**
     * Lee un mazo desde su objeto JSON. Las palabras pueden ser texto o
     * {text, tags}; sin etiqueta valen 0 (wordDifficulty de la 2.0.0).
     */
    fun fromJson(o: JSONObject, custom: Boolean): Deck {
        val colors = hexColor.findAll(o.optString("background")).map { hex(it.value) }.toList()
        val wordsJson = o.getJSONArray("words")
        val words = List(wordsJson.length()) { i ->
            when (val w = wordsJson.get(i)) {
                is String -> Word(w, 0, tagged = false)
                is JSONObject -> {
                    val tags = w.optJSONArray("tags") ?: JSONArray()
                    val diff = (0 until tags.length()).map { tags.optString(it) }
                        .firstOrNull { it.startsWith("difficulty:") }
                        ?.removePrefix("difficulty:")?.toIntOrNull()
                    Word(w.getString("text"), (diff ?: 0).coerceIn(0, 2), tagged = diff != null)
                }
                else -> error("Cada palabra debe ser texto o {text, tags?}")
            }
        }
        return Deck(
            id = o.getString("id"),
            name = o.getString("name"),
            description = o.optString("description"),
            icon = o.optString("icon"),
            category = o.optString("category"),
            colorA = colors.getOrElse(0) { BRAND_1 },
            colorB = colors.getOrElse(1) { BRAND_2 },
            words = words,
            custom = custom,
        )
    }

    /** El mazo como JSON, con el mismo formato que guarda la 2.0.0. */
    fun toJson(deck: Deck): JSONObject = JSONObject().apply {
        put("id", deck.id)
        put("name", deck.name)
        if (deck.icon.isNotEmpty()) put("icon", deck.icon)
        if (deck.description.isNotEmpty()) put("description", deck.description)
        if (deck.category.isNotEmpty()) put("category", deck.category)
        put("background", "linear-gradient(135deg, ${hexString(deck.colorA)}, ${hexString(deck.colorB)})")
        put(
            "words",
            JSONArray(deck.words.map { w ->
                JSONObject().put("text", w.text).put("tags", JSONArray(listOf("difficulty:${w.difficulty}")))
            }),
        )
        if (deck.custom) put("custom", true)
    }

    fun hexString(c: Long): String = "#%06x".format(c and 0xFFFFFF)

    private fun hex(s: String): Long = 0xFF000000L or s.removePrefix("#").toLong(16)

    fun loadAll(context: Context): List<Deck> {
        val index = JSONArray(context.assets.open("index.json").bufferedReader().use { it.readText() })
        return List(index.length()) { i ->
            val id = index.getString(i)
            parse(context.assets.open("$id.json").bufferedReader().use { it.readText() })
        }
    }
}

/** Valida un mazo importado como JSON (js/models/deck-validation.js). */
object DeckValidation {
    class InvalidDeck(message: String) : Exception(message)

    fun parse(raw: String): Deck {
        val o = try {
            JSONObject(raw)
        } catch (e: Exception) {
            throw InvalidDeck("El JSON no es válido")
        }
        if (o.optString("id").isBlank()) throw InvalidDeck("Falta \"id\" (texto)")
        if (o.optString("name").isBlank()) throw InvalidDeck("Falta \"name\" (texto)")
        val words = o.optJSONArray("words")
        if (words == null || words.length() == 0) throw InvalidDeck("Falta el arreglo \"words\"")
        for (i in 0 until words.length()) {
            when (val w = words.get(i)) {
                is String -> Unit
                is JSONObject -> if (w.optString("text").isBlank()) {
                    throw InvalidDeck("Cada palabra necesita la propiedad \"text\"")
                }
                else -> throw InvalidDeck("Cada palabra debe ser texto o {text, tags?}")
            }
        }
        return DeckParser.fromJson(o, custom = true)
    }
}
