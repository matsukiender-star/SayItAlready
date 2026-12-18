package com.matsukiender.diloya

import com.matsukiender.diloya.data.DeckParser
import com.matsukiender.diloya.game.Answer
import com.matsukiender.diloya.game.WordQueue
import com.matsukiender.diloya.data.Word
import com.matsukiender.diloya.sensor.TiltAction
import com.matsukiender.diloya.sensor.TiltDetector
import org.json.JSONArray
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class DeckTest {
    private fun packsDir(): File {
        val fromProperty = System.getProperty("packs.dir")
        val candidates = listOfNotNull(
            fromProperty?.let { File(it) },
            File("../../packs"),
            File("packs"),
            File("../packs"),
        )
        return candidates.firstOrNull { File(it, "index.json").exists() }
            ?: error("No se encontró packs/; pasa -Dpacks.dir")
    }

    @Test
    fun allDecksAreValid() {
        val dir = packsDir()
        val index = JSONArray(File(dir, "index.json").readText())
        assertEquals(27, index.length())
        val categories = setOf("clasicos", "entretenimiento", "cultura-pop", "mimica")
        var totalWords = 0
        for (i in 0 until index.length()) {
            val id = index.getString(i)
            val deck = DeckParser.parse(File(dir, "$id.json").readText())
            assertEquals(id, deck.id)
            assertTrue(deck.category in categories)
            assertTrue("${deck.id} tiene ${deck.words.size} palabras", deck.words.size >= 20)
            val seen = mutableSetOf<String>()
            for (word in deck.words) {
                assertTrue(word.difficulty in 0..2)
                assertTrue("duplicada en ${deck.id}: ${word.text}",
                    seen.add(word.text.lowercase()))
            }
            for (level in 0..2) {
                assertTrue("${deck.id} nivel $level",
                    deck.words.count { it.difficulty == level } >= 8)
            }
            totalWords += deck.words.size
        }
        assertTrue(totalWords >= 1600)
    }

    @Test
    fun tiltNeedsNeutralAndCooldown() {
        val detector = TiltDetector(thresholdDegrees = 30.0)
        detector.calibrate(90.0)
        assertEquals(TiltAction.CORRECT, detector.onAngle(50.0, 0))
        // Sin volver a la zona neutral no repite.
        assertEquals(null, detector.onAngle(50.0, 1000))
        assertEquals(null, detector.onAngle(90.0, 1100))
        // Zona neutral sí, pero la espera de 600 ms ya pasó.
        assertEquals(TiltAction.PASS, detector.onAngle(130.0, 1200))
        detector.calibrate(200.0)
        assertEquals(115.0, detector.center, 0.001)
    }

    @Test
    fun queueUsesMaxDifficultyAndAdapts() {
        val dir = packsDir()
        val deck = DeckParser.parse(File(dir, "animales.json").readText())
        val easy = WordQueue(deck.words, 0)
        var guard = 0
        while (!easy.done && guard++ < 500) easy.answer(Answer.CORRECT)
        assertTrue(easy.results.all { it.difficulty == 0 })
        assertEquals(deck.words.count { it.difficulty == 0 }, easy.correctCount)

        // Tras pasar una palabra, la siguiente intenta ser más fácil.
        val words = listOf(Word("a", 1), Word("b", 2), Word("c", 0))
        val q = WordQueue(words, 2, shuffle = false)
        q.answer(Answer.SKIPPED)
        assertEquals("c", q.current)
    }
}
