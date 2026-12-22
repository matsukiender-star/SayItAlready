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

/** Tope por imagen de carta: 60 KB (plan, sección 3). */
private const val MAX_IMAGE_BYTES = 60_000L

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
        assertEquals(28, index.length())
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
            // 3.1.0: cada mazo incluido trae su versión en inglés, sin repetidas.
            assertTrue("${deck.id} sin name_en", !deck.nameEn.isNullOrBlank())
            assertTrue("${deck.id} sin description_en", !deck.descriptionEn.isNullOrBlank())
            val seenEn = mutableSetOf<String>()
            for (word in deck.words) {
                assertTrue("${deck.id}: ${word.text} sin inglés", !word.textEn.isNullOrBlank())
                assertTrue("repetida en inglés en ${deck.id}: ${word.textEn}", seenEn.add(word.textEn!!.lowercase()))
            }
            for (level in 0..2) {
                assertTrue("${deck.id} nivel $level",
                    deck.words.count { it.difficulty == level } >= 8)
            }
            totalWords += deck.words.size
        }
        assertTrue(totalWords >= 1600)
    }

    /** Plan, sección 3: imágenes WebP dentro del APK, con tope de peso por imagen. */
    @Test
    fun deckImagesExistAndAreSmall() {
        val dir = packsDir()
        val index = JSONArray(File(dir, "index.json").readText())
        var withImages = 0
        for (i in 0 until index.length()) {
            val id = index.getString(i)
            val deck = DeckParser.parse(File(dir, "$id.json").readText())
            for (word in deck.words) {
                val name = word.image ?: continue
                withImages++
                assertTrue("$id: ${word.text} debe usar .webp", name.endsWith(".webp"))
                assertTrue("$id: nombre de imagen raro $name", Regex("[a-z0-9-]+\\.webp").matches(name))
                val file = File(dir, "img/$id/$name")
                assertTrue("$id: falta ${file.path}", file.exists())
                assertTrue("$id: $name pesa ${file.length()} bytes (máx. $MAX_IMAGE_BYTES)", file.length() <= MAX_IMAGE_BYTES)
                val head = file.readBytes().copyOfRange(0, 12)
                assertEquals("$id: $name no es WebP", "RIFF", String(head, 0, 4))
                assertEquals("$id: $name no es WebP", "WEBP", String(head, 8, 4))
            }
        }
        assertTrue("debe haber al menos un mazo con imágenes", withImages > 0)
        // Ninguna imagen sobrante: cada archivo en img/<mazo>/ lo usa una carta.
        File(dir, "img").listFiles()?.forEach { folder ->
            val deck = DeckParser.parse(File(dir, "${folder.name}.json").readText())
            val used = deck.words.mapNotNull { it.image }.toSet()
            folder.listFiles()?.forEach { f -> assertTrue("${folder.name}: ${f.name} no se usa", f.name in used) }
        }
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
