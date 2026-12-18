package com.matsukiender.diloya

import com.matsukiender.diloya.data.Categories
import com.matsukiender.diloya.data.Deck
import com.matsukiender.diloya.data.Word
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CategoriesTest {
    private fun deck(id: String, name: String, category: String, vararg words: String) = Deck(
        id = id, name = name, description = "", icon = "", category = category,
        colorA = 0, colorB = 0, words = words.map { Word(it, 1) },
    )

    private val decks = listOf(
        deck("mimica", "Mímica", "mimica", "Nadar"),
        deck("anime", "Anime", "cultura-pop", "Pikachu"),
        deck("animales", "Animales", "clasicos", "León"),
    )

    @Test
    fun everyDeckCategoryHasALabel() {
        assertEquals(setOf("clasicos", "entretenimiento", "cultura-pop", "mimica"), Categories.deckCategoryIds)
        assertEquals("Cultura pop", Categories.label("cultura-pop"))
        assertEquals("Clásicos", Categories.label("clasicos"))
    }

    @Test
    fun searchIgnoresAccentsAndCase() {
        val found = Categories.filter(decks, Categories.ALL, "MIMICA", emptySet())
        assertEquals(listOf("mimica"), found.map { it.id })
        val byWord = Categories.filter(decks, Categories.ALL, "leon", emptySet())
        assertEquals(listOf("animales"), byWord.map { it.id })
    }

    @Test
    fun favoritesGoFirstAndFilter() {
        val all = Categories.filter(decks, Categories.ALL, "", setOf("mimica"))
        assertEquals("mimica", all.first().id)
        val onlyFavs = Categories.filter(decks, Categories.FAVORITES, "", setOf("anime"))
        assertEquals(listOf("anime"), onlyFavs.map { it.id })
        val pop = Categories.filter(decks, "cultura-pop", "", emptySet())
        assertTrue(pop.all { it.category == "cultura-pop" })
    }
}
