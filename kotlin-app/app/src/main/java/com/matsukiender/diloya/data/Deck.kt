package com.matsukiender.diloya.data

import android.content.Context
import com.matsukiender.diloya.i18n.Lang
import com.matsukiender.diloya.i18n.t
import org.json.JSONArray
import org.json.JSONObject

/** Palabra de un mazo. [tagged] dice si traía la etiqueta difficulty:N. */
/** [image]: archivo WebP opcional en packs/img/<id del mazo>/ (plan, sección 3, desde la 3.1.0). */
/** [tags]: solo en el modo de personajes, lo que tiene en común con otros del tema. */
data class Word(
    val text: String,
    val difficulty: Int,
    val tagged: Boolean = true,
    val image: String? = null,
    val textEn: String? = null,
    val tags: List<String> = emptyList(),
) {
    /** La palabra en el idioma de la app (los mazos propios no traen inglés). */
    val shown: String get() = if (Lang.english) textEn ?: text else text
}

/** Lo que comparten dos personajes, como «Salen en Naruto», en los dos idiomas. */
data class Tag(val es: String, val en: String? = null) {
    val shown: String get() = if (Lang.english) en ?: es else es
}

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
    val nameEn: String? = null,
    val descriptionEn: String? = null,
    /** Mazo recibido: el nombre que puso quien lo compartió (opcional). */
    val sharedBy: String? = null,
    /** Modo de personajes: el texto de cada etiqueta de [Word.tags]. */
    val tagLabels: Map<String, Tag> = emptyMap(),
) {
    /** Nombre y descripción en el idioma de la app. */
    val title: String get() = if (Lang.english) nameEn ?: name else name
    val blurb: String get() = if (Lang.english) descriptionEn ?: description else description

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
                    val image = w.optString("image").takeIf { it.isNotBlank() && !custom }
                    val en = w.optString("en").takeIf { it.isNotBlank() }
                    Word(w.getString("text"), (diff ?: 0).coerceIn(0, 2), tagged = diff != null, image = image, textEn = en)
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
            nameEn = o.optString("name_en").takeIf { it.isNotBlank() },
            descriptionEn = o.optString("description_en").takeIf { it.isNotBlank() },
            sharedBy = o.optString("shared_by").trim().take(30).takeIf { custom && it.isNotEmpty() },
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
        deck.sharedBy?.let { put("shared_by", it) }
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
            throw InvalidDeck(t("El JSON no es válido", "The JSON is not valid"))
        }
        if (o.optString("id").isBlank()) throw InvalidDeck(t("Falta \"id\" (texto)", "Missing \"id\" (text)"))
        if (o.optString("name").isBlank()) throw InvalidDeck(t("Falta \"name\" (texto)", "Missing \"name\" (text)"))
        val words = o.optJSONArray("words")
        if (words == null || words.length() == 0) throw InvalidDeck(t("Falta el arreglo \"words\"", "Missing the \"words\" array"))
        for (i in 0 until words.length()) {
            when (val w = words.get(i)) {
                is String -> Unit
                is JSONObject -> if (w.optString("text").isBlank()) {
                    throw InvalidDeck(t("Cada palabra necesita la propiedad \"text\"", "Each word needs a \"text\" property"))
                }
                else -> throw InvalidDeck(t("Cada palabra debe ser texto o {text, tags?}", "Each word must be text or {text, tags?}"))
            }
        }
        return DeckParser.fromJson(o, custom = true)
    }
}
