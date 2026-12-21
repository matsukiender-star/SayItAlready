package com.matsukiender.diloya.data

import com.matsukiender.diloya.i18n.t
import java.text.Collator
import java.text.Normalizer
import java.util.Locale

/** Categoría de los filtros del inicio (js/models/categories.js). */
data class Category(val id: String, private val labelEs: String, val icon: String, private val labelEn: String = labelEs) {
    val label: String get() = t(labelEs, labelEn)
}

object Categories {
    const val ALL = "todos"
    const val FAVORITES = "favoritos"
    const val MINE = "mios"

    val list = listOf(
        Category(ALL, "Todos", "✨", "All"),
        Category(FAVORITES, "Favoritos", "★", "Favorites"),
        Category("clasicos", "Clásicos", "🧩", "Classics"),
        Category("entretenimiento", "Entretenimiento", "🎬", "Entertainment"),
        Category("cultura-pop", "Cultura pop", "🔥", "Pop culture"),
        Category("mimica", "Mímica", "🎭", "Charades"),
        Category(MINE, "Mis mazos", "🛠️", "My decks"),
    )

    fun inCategory(deck: Deck, category: String, favorites: Set<String>): Boolean = when (category) {
        ALL -> true
        FAVORITES -> deck.id in favorites
        MINE -> deck.custom
        else -> deck.category == category
    }

    /** Solo las categorías con mazos, más «Todos» y la elegida (category-chips.js). */
    fun visible(decks: List<Deck>, selected: String, favorites: Set<String>): List<Category> =
        list.filter { c ->
            c.id == ALL || c.id == selected || decks.any { inCategory(it, c.id, favorites) }
        }

    /** normalizeText(): minúsculas y sin acentos. */
    fun normalize(text: String): String =
        Normalizer.normalize(text.lowercase(Locale("es")), Normalizer.Form.NFD)
            .replace(Regex("\\p{Mn}+"), "")
            .trim()

    /** deckMatchesQuery(): busca en nombre, descripción y palabras. */
    fun matches(deck: Deck, query: String): Boolean {
        val q = normalize(query)
        if (q.isEmpty()) return true
        val texts = listOfNotNull(deck.name, deck.description, deck.nameEn, deck.descriptionEn)
        if (texts.any { normalize(it).contains(q) }) return true
        return deck.words.any { w -> normalize(w.text).contains(q) || w.textEn?.let { normalize(it).contains(q) } == true }
    }

    fun filter(decks: List<Deck>, category: String, query: String, favorites: Set<String>): List<Deck> =
        decks.filter { inCategory(it, category, favorites) && matches(it, query) }

    /** sortDecks(): favoritos primero, luego los jugados hace poco y después por nombre. */
    fun sort(decks: List<Deck>, favorites: Set<String>, history: Map<String, Long>): List<Deck> {
        val collator = Collator.getInstance(Locale("es"))
        return decks.sortedWith { a, b ->
            val fav = (b.id in favorites).compareTo(a.id in favorites)
            if (fav != 0) return@sortedWith fav
            val at = history[a.id] ?: 0L
            val bt = history[b.id] ?: 0L
            if (at != bt) return@sortedWith bt.compareTo(at)
            collator.compare(a.title, b.title)
        }
    }
}
