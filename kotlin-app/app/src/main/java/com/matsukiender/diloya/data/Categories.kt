package com.matsukiender.diloya.data

import java.text.Normalizer

/** Categoría de la pantalla de inicio, con su nombre bonito y emoji como la 2.0.0. */
data class Category(val id: String, val label: String, val icon: String)

object Categories {
    const val ALL = "todos"
    const val FAVORITES = "favoritos"

    val list = listOf(
        Category(ALL, "Todos", "✨"),
        Category(FAVORITES, "Favoritos", "⭐"),
        Category("clasicos", "Clásicos", "🧩"),
        Category("entretenimiento", "Entretenimiento", "🎬"),
        Category("cultura-pop", "Cultura pop", "🔥"),
        Category("mimica", "Mímica", "🎭"),
    )

    /** Ids de categoría que puede traer un mazo en su JSON. */
    val deckCategoryIds = list.map { it.id }.filter { it != ALL && it != FAVORITES }.toSet()

    fun label(id: String): String = list.firstOrNull { it.id == id }?.label ?: id

    /** Minúsculas y sin acentos, para buscar «mimica» y encontrar «Mímica». */
    fun normalize(text: String): String =
        Normalizer.normalize(text.lowercase(), Normalizer.Form.NFD)
            .replace(Regex("\\p{Mn}+"), "")
            .trim()

    fun matches(deck: Deck, query: String): Boolean {
        val q = normalize(query)
        if (q.isEmpty()) return true
        if (normalize(deck.name).contains(q) || normalize(deck.description).contains(q)) return true
        return deck.words.any { normalize(it.text).contains(q) }
    }

    /** Filtra por categoría y búsqueda; favoritos primero y luego por nombre. */
    fun filter(decks: List<Deck>, category: String, query: String, favorites: Set<String>): List<Deck> =
        decks.filter { deck ->
            val inCategory = when (category) {
                ALL -> true
                FAVORITES -> deck.id in favorites
                else -> deck.category == category
            }
            inCategory && matches(deck, query)
        }.sortedWith(
            compareByDescending<Deck> { it.id in favorites }
                .thenBy { normalize(it.name) }
        )
}
