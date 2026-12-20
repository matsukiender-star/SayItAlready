package com.matsukiender.diloya

import com.matsukiender.diloya.data.Categories
import com.matsukiender.diloya.data.Deck
import com.matsukiender.diloya.data.Word
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CategoriesTest {
    private fun deck(id: String, name: String, category: String, vararg words: String, custom: Boolean = false) = Deck(
        id = id, name = name, description = "", icon = "", category = category,
        colorA = 0, colorB = 0, words = words.map { Word(it, 1) }, custom = custom,
    )

    private val decks = listOf(
        deck("mimica", "Mímica", "mimica", "Nadar"),
        deck("anime", "Anime", "cultura-pop", "Pikachu"),
        deck("animales", "Animales", "clasicos", "León"),
    )

    @Test
    fun chipsOnlyShowCategoriesWithDecks() {
        val ids = Categories.visible(decks, Categories.ALL, emptySet()).map { it.id }
        assertEquals(listOf("todos", "clasicos", "cultura-pop", "mimica"), ids)
        val withFav = Categories.visible(decks, Categories.ALL, setOf("anime")).map { it.id }
        assertTrue("favoritos" in withFav)
        val mine = Categories.visible(decks + deck("x", "X", "", "a", custom = true), Categories.ALL, emptySet()).map { it.id }
        assertTrue("mios" in mine)
    }

    @Test
    fun searchIgnoresAccentsAndCase() {
        val found = Categories.filter(decks, Categories.ALL, "MIMICA", emptySet())
        assertEquals(listOf("mimica"), found.map { it.id })
        val byWord = Categories.filter(decks, Categories.ALL, "leon", emptySet())
        assertEquals(listOf("animales"), byWord.map { it.id })
    }

    @Test
    fun sortPutsFavoritesThenRecentThenName() {
        val sorted = Categories.sort(decks, setOf("mimica"), mapOf("anime" to 5L))
        assertEquals(listOf("mimica", "anime", "animales"), sorted.map { it.id })
        val onlyFavs = Categories.filter(decks, Categories.FAVORITES, "", setOf("anime"))
        assertEquals(listOf("anime"), onlyFavs.map { it.id })
    }
}
