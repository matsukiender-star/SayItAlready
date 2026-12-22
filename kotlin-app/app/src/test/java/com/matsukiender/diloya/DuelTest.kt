package com.matsukiender.diloya

import com.matsukiender.diloya.data.Characters
import com.matsukiender.diloya.data.Word
import com.matsukiender.diloya.game.DuelQueue
import com.matsukiender.diloya.game.Side
import org.json.JSONArray
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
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
        }
    }

    private fun words(n: Int) = List(n) { Word("P$it", 0) }

    @Test fun pairsAreTwoDifferentCharacters() {
        val q = DuelQueue(words(5), Random(7))
        repeat(200) {
            assertNotEquals(q.current.left, q.current.right)
            if (it % 3 == 0) q.pass() else q.guessed(if (it % 2 == 0) Side.LEFT else Side.RIGHT)
        }
    }

    @Test fun everyoneComesUpBeforeRepeating() {
        val q = DuelQueue(words(30), Random(1))
        val seen = mutableSetOf<String>()
        repeat(15) { seen += q.current.left.text; seen += q.current.right.text; q.pass() }
        assertEquals(30, seen.size)
    }

    @Test fun scoresAndResults() {
        val q = DuelQueue(words(10), Random(3))
        val first = q.current
        q.guessed(Side.LEFT)
        q.guessed(Side.LEFT)
        q.pass()
        q.guessed(Side.RIGHT)
        assertEquals(2, q.leftScore)
        assertEquals(1, q.rightScore)
        assertEquals(4, q.round)
        assertEquals(Side.LEFT, q.leader)
        val r = q.results
        assertEquals(4, r.size)
        assertEquals(first.left, r[0].left)
        assertEquals(Side.LEFT, r[0].winner)
        assertNull(r[2].winner)
        q.finish()
        q.guessed(Side.RIGHT)
        assertEquals("después de terminar no cuenta", 1, q.rightScore)
    }

    @Test fun tie() {
        val q = DuelQueue(words(4), Random(9))
        q.guessed(Side.LEFT); q.guessed(Side.RIGHT)
        assertNull(q.leader)
    }

    @Test fun twoCharactersAreEnough() {
        val q = DuelQueue(words(2), Random(2))
        repeat(20) { assertNotEquals(q.current.left, q.current.right); q.pass() }
    }
}
