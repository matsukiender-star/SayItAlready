package com.matsukiender.diloya

import com.matsukiender.diloya.data.Characters
import com.matsukiender.diloya.data.Word
import com.matsukiender.diloya.data.Deck
import com.matsukiender.diloya.data.Tag
import com.matsukiender.diloya.game.DuelMatch
import com.matsukiender.diloya.game.Guess
import com.matsukiender.diloya.game.PairPicker
import com.matsukiender.diloya.game.Side
import org.json.JSONArray
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import kotlin.random.Random

/** Modo de personajes (3.3.0): temas de packs/personajes y la lógica de las parejas. */
class DuelTest {
    private fun dir(): File = listOf(File("../../packs/personajes"), File("packs/personajes"), File("../packs/personajes"))
        .firstOrNull { File(it, "index.json").exists() } ?: error("No se encontró packs/personajes/")

    @Test fun themesAreComplete() {
        val d = dir()
        val index = JSONArray(File(d, "index.json").readText())
        val ids = List(index.length()) { index.getString(it) }
        val files = d.listFiles { f -> f.name.endsWith(".json") && f.name != "index.json" }!!.map { it.nameWithoutExtension }
        assertEquals("index.json y archivos", files.sorted(), ids.sorted())
        for (id in ids) {
            val theme = Characters.parse(File(d, "$id.json").readText())
            assertEquals(id, theme.id)
            assertTrue("$id: al menos 24 personajes", theme.words.size >= 24)
            assertTrue("$id: nombre en inglés", theme.nameEn != null && theme.descriptionEn != null)
            assertTrue("$id: cada personaje en inglés", theme.words.all { it.textEn != null })
            assertEquals("$id: sin repetidos", theme.words.size, theme.words.map { it.text.lowercase() }.toSet().size)
            assertEquals("$id: sin repetidos en inglés", theme.words.size, theme.words.map { it.textEn!!.lowercase() }.toSet().size)
            assertTrue("$id: nombres cortos", theme.words.all { it.text.length <= 24 && it.textEn!!.length <= 24 })
            assertNotEquals("$id: dos colores", theme.colorA, theme.colorB)
            assertTrue("$id: cada personaje con etiquetas", theme.words.all { it.tags.isNotEmpty() })
            assertTrue("$id: etiquetas con texto", theme.words.all { w -> w.tags.all { it in theme.tagLabels } })
            for ((tag, label) in theme.tagLabels) {
                assertTrue("$id/$tag: al menos 2 personajes", theme.words.count { tag in it.tags } >= 2)
                assertTrue("$id/$tag: texto en inglés", !label.en.isNullOrBlank())
            }
            for (w in theme.words) {
                assertTrue("$id: ${w.text} tiene con quién hacer pareja", theme.words.any { o -> o != w && o.tags.any { it in w.tags } })
            }
        }
    }

    private fun words(n: Int, tags: (Int) -> List<String> = { emptyList() }) = List(n) { Word("P$it", 0, tags = tags(it)) }

    private fun theme(id: String, words: List<Word>, labels: Map<String, Tag> = emptyMap()) =
        Deck(id, id, "", "", "personajes", 0xFF000000L, 0xFFFFFFFFL, words, tagLabels = labels)

    @Test fun pairsShareSomething() {
        // Pares e impares: cada personaje solo comparte etiqueta con los de su grupo.
        val t = theme("t", words(12) { listOf(if (it % 2 == 0) "par" else "impar") }, mapOf("par" to Tag("Pares", "Even"), "impar" to Tag("Impares", "Odd")))
        val p = PairPicker(t, Random(4))
        repeat(200) {
            val (a, b, common) = p.next()
            assertNotEquals(a, b)
            assertEquals(a.tags, b.tags)
            assertEquals(if (a.tags == listOf("par")) "Pares" else "Impares", common?.es)
        }
    }

    @Test fun everyoneComesUpBeforeRepeating() {
        val t = theme("t", words(30) { listOf("todos") }, mapOf("todos" to Tag("Todos")))
        val p = PairPicker(t, Random(1))
        val seen = mutableSetOf<String>()
        repeat(15) { val (a, b, _) = p.next(); seen += a.text; seen += b.text }
        assertEquals(30, seen.size)
    }

    @Test fun withoutTagsStillTwoDifferent() {
        val p = PairPicker(theme("t", words(2)), Random(2))
        repeat(20) { val (a, b, common) = p.next(); assertNotEquals(a, b); assertNull(common) }
    }

    @Test fun realThemesAlwaysGiveACommonHint() {
        for (id in listOf("anime", "superheroes", "villanos", "caricaturas", "doctores")) {
            val t = Characters.parse(File(dir(), "$id.json").readText())
            val p = PairPicker(t, Random(id.hashCode()))
            repeat(100) {
                val (a, b, common) = p.next()
                assertNotEquals(a, b)
                assertTrue("$id: ${a.text} y ${b.text} comparten algo", common != null)
            }
        }
    }

    @Test fun rightGuessWinsTheRound() {
        val m = DuelMatch(listOf(theme("t", words(10))), random = Random(3))
        assertEquals(1, m.round)
        assertEquals(Guess.RIGHT, m.guess(Side.RIGHT, true))
        assertTrue(m.roundOver)
        assertEquals(Side.RIGHT, m.current.winner)
        assertFalse(m.current.byMisses)
        assertEquals(1, m.rightWins)
        assertFalse(m.finished)
        m.next()
        assertEquals(2, m.round)
        assertFalse(m.roundOver)
    }

    @Test fun twoMissesGiveTheRoundToTheOther() {
        val m = DuelMatch(listOf(theme("t", words(10))), random = Random(5))
        assertEquals(Guess.MISS, m.guess(Side.LEFT, false))
        assertEquals(1, m.attemptsLeft(Side.LEFT))
        assertEquals(2, m.attemptsLeft(Side.RIGHT))
        assertFalse(m.roundOver)
        assertEquals(Guess.OUT, m.guess(Side.LEFT, false))
        assertTrue(m.roundOver)
        assertEquals(Side.RIGHT, m.current.winner)
        assertTrue(m.current.byMisses)
        assertEquals(2, m.current.leftMisses)
    }

    @Test fun bestOfThree() {
        val m = DuelMatch(listOf(theme("t", words(10))), random = Random(6))
        m.guess(Side.LEFT, true); m.next()
        m.guess(Side.RIGHT, true); m.next()
        assertEquals(null, m.leader)
        m.guess(Side.LEFT, true)
        assertTrue(m.finished)
        assertEquals(Side.LEFT, m.leader)
        m.next()
        assertEquals("no hay ronda 4", 3, m.round)
        val r = m.results
        assertEquals(listOf(Side.LEFT, Side.RIGHT, Side.LEFT), r.map { it.winner })
    }

    @Test fun timeUpEndsTheRoundWithoutWinner() {
        val m = DuelMatch(listOf(theme("t", words(10))), random = Random(8))
        m.timeUp()
        assertTrue(m.roundOver)
        assertNull(m.current.winner)
        assertEquals(0, m.leftWins + m.rightWins)
        // Si se acaba el tiempo una y otra vez, la partida termina en 5 rondas.
        repeat(10) { m.next(); m.timeUp() }
        assertTrue(m.finished)
        assertEquals(5, m.round)
    }

    @Test fun surpriseChangesThemeEveryRound() {
        val themes = listOf("a", "b", "c").map { theme(it, words(6)) }
        val m = DuelMatch(themes, surprise = true, random = Random(11))
        var last = m.current.theme.id
        repeat(4) {
            m.timeUp(); if (m.finished) return
            m.next()
            assertNotEquals(last, m.current.theme.id)
            last = m.current.theme.id
        }
    }
}
