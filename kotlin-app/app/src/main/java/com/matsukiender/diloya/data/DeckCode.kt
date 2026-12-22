package com.matsukiender.diloya.data

import com.matsukiender.diloya.i18n.t
import org.json.JSONArray
import org.json.JSONObject
import kotlin.random.Random

/**
 * Código de mazo (plan, sección 3.1): el mazo comprimido en un texto corto,
 * con solo lo necesario (nombre, ícono, descripción, colores, palabras con su
 * dificultad y, si se quiere, quién lo comparte). Es el mismo formato para el
 * QR, el archivo .diloya y «Copiar código».
 */
object DeckCode {
    const val PREFIX = "diloya://mazo/"
    /** Hasta aquí el QR se sigue escaneando bien desde otra pantalla. */
    const val QR_MAX = 1400

    private const val VERSION = 1
    private const val MAX_TEXT = 512 * 1024
    private const val MAX_WORDS = 500
    private const val MAX_WORD = 80
    private const val MAX_NAME = 60
    private const val MAX_DESC = 200
    private const val MAX_BY = 30
    private val CODE = Regex("[A-Za-z0-9_-]{12,}")
    private val LINK = Regex("diloya://mazo/([A-Za-z0-9_-]+)")
    private val HEX = Regex("#[0-9a-fA-F]{6}")

    /** Un mazo recibido, todavía sin guardar. */
    data class Received(val deck: Deck, val sharedBy: String?)

    /** Mazo → código (sin el prefijo). */
    fun encode(deck: Deck, sharedBy: String?): String {
        val o = JSONObject()
            .put("v", VERSION)
            .put("n", deck.name)
            .put("c", JSONArray(listOf(DeckParser.hexString(deck.colorA), DeckParser.hexString(deck.colorB))))
            .put("w", JSONArray(deck.words.map { JSONArray().put(it.text).put(it.difficulty) }))
        if (deck.icon.isNotEmpty()) o.put("i", deck.icon)
        if (deck.description.isNotEmpty()) o.put("d", deck.description)
        sharedBy?.trim()?.take(MAX_BY)?.takeIf { it.isNotEmpty() }?.let { o.put("by", it) }
        return Share.compress(o.toString())
    }

    /** Lo que lleva el QR y el archivo: un enlace que solo abre Dilo Ya. */
    fun link(code: String) = PREFIX + code

    /**
     * Lee lo que llegue: el enlace del QR, el código solo, un mensaje de
     * WhatsApp que lo traiga dentro, o el JSON de un mazo (como en la 3.0.0).
     * Nunca truena: lo que no sirve da [DeckValidation.InvalidDeck] con un mensaje claro.
     */
    fun decode(raw: String): Received {
        val text = raw.trim().removePrefix("\uFEFF")
        if (text.isEmpty()) throw invalid()
        if (text.startsWith("{")) {
            if (text.length > MAX_TEXT) throw tooBig()
            val deck = DeckValidation.parse(text)
            return Received(deck.copy(id = newId(deck.name), custom = true), deck.sharedBy)
        }
        val code = LINK.find(text)?.groupValues?.get(1)
            ?: text.takeIf { CODE.matches(it) }
            ?: throw invalid()
        val json = try {
            Share.decompress(code, MAX_TEXT)
        } catch (e: Share.TooBig) {
            throw tooBig()
        } catch (e: Exception) {
            throw damaged()
        }
        val o = try { JSONObject(json) } catch (e: Exception) { throw damaged() }
        return fromPayload(o)
    }

    private fun fromPayload(o: JSONObject): Received {
        if (o.optInt("v", 0) !in 1..VERSION) {
            throw DeckValidation.InvalidDeck(t("Este mazo viene de una versión más nueva de Dilo Ya. Actualiza la app y vuelve a intentarlo.", "This deck comes from a newer Dilo Ya. Update the app and try again."))
        }
        val name = o.optString("n").trim().take(MAX_NAME)
        if (name.isEmpty()) throw damaged()
        val wordsJson = o.optJSONArray("w") ?: throw damaged()
        if (wordsJson.length() > MAX_WORDS) throw tooBig()
        val seen = HashSet<String>()
        val words = (0 until wordsJson.length()).mapNotNull { i ->
            val w = wordsJson.optJSONArray(i) ?: return@mapNotNull null
            val txt = w.optString(0).trim().take(MAX_WORD)
            if (txt.isEmpty() || !seen.add(Categories.normalize(txt))) return@mapNotNull null
            Word(txt, w.optInt(1, 0).coerceIn(0, 2))
        }
        if (words.isEmpty()) throw damaged()
        val colors = o.optJSONArray("c")
        fun color(i: Int, fallback: Long): Long =
            colors?.optString(i)?.takeIf { HEX.matches(it) }?.let { 0xFF000000L or it.removePrefix("#").toLong(16) } ?: fallback
        val deck = Deck(
            id = newId(name),
            name = name,
            description = o.optString("d").trim().take(MAX_DESC),
            icon = o.optString("i").trim().take(8),
            category = "",
            colorA = color(0, 0xFFFF3D7FL),
            colorB = color(1, 0xFFFF9A3DL),
            words = words,
            custom = true,
        )
        val by = o.optString("by").trim().take(MAX_BY).takeIf { it.isNotEmpty() }
        return Received(deck.copy(sharedBy = by), by)
    }

    /** Id nuevo para un mazo propio, como el que da el editor. */
    fun newId(name: String) = "${DeckText.slugify(name).ifEmpty { "mazo" }}-${Random.nextInt(1000, 10000)}"

    /** «Mi mazo» → «Mi mazo (2)», el primero que no esté ocupado. */
    fun copyName(name: String, taken: Collection<String>): String {
        val used = taken.map { Categories.normalize(it) }.toSet()
        var n = 2
        while (Categories.normalize("$name ($n)") in used) n++
        return "$name ($n)"
    }

    /** El mazo propio que se llama igual, si ya hay uno. */
    fun sameName(name: String, decks: List<Deck>): Deck? =
        decks.firstOrNull { it.custom && Categories.normalize(it.name) == Categories.normalize(name) }

    private fun invalid() = DeckValidation.InvalidDeck(t("Esto no es un código de mazo de Dilo Ya. Pídele a quien te lo mandó que lo copie otra vez.", "This isn't a Dilo Ya deck code. Ask whoever sent it to copy it again."))
    private fun damaged() = DeckValidation.InvalidDeck(t("El código del mazo está incompleto o dañado. Pídele que te lo mande otra vez.", "The deck code is incomplete or damaged. Ask them to send it again."))
    private fun tooBig() = DeckValidation.InvalidDeck(t("Ese mazo es demasiado grande para abrirlo.", "That deck is too big to open."))
}
