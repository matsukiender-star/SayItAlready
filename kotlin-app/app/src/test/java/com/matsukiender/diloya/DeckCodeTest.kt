package com.matsukiender.diloya

import android.graphics.Bitmap
import com.google.zxing.RGBLuminanceSource
import com.matsukiender.diloya.data.Deck
import com.matsukiender.diloya.data.DeckCode
import com.matsukiender.diloya.data.DeckParser
import com.matsukiender.diloya.data.DeckValidation
import com.matsukiender.diloya.data.Share
import com.matsukiender.diloya.data.Word
import com.matsukiender.diloya.share.QrCode
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Código de mazo, QR y archivo .diloya de la 3.2.0 (plan, sección 3.1). */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34])
class DeckCodeTest {
    private fun deck(words: Int = 30) = Deck(
        id = "chistes-de-la-prepa-1234", name = "Chistes de la prepa", description = "Solo los de 6°B entienden",
        icon = "🎒", category = "", colorA = 0xFF7C5CFFL, colorB = 0xFFFF3D7FL,
        words = List(words) { Word("Palabra número ${it + 1} ñandú", it % 3) }, custom = true,
    )

    private fun expectInvalid(text: String) {
        try {
            DeckCode.decode(text)
            throw AssertionError("debió rechazar: ${text.take(40)}")
        } catch (e: DeckValidation.InvalidDeck) {
            assertTrue(e.message!!.isNotBlank())
        }
    }

    @Test fun roundTrip() {
        val d = deck()
        val got = DeckCode.decode(DeckCode.link(DeckCode.encode(d, "Angel")))
        assertEquals(d.name, got.deck.name)
        assertEquals(d.description, got.deck.description)
        assertEquals(d.icon, got.deck.icon)
        assertEquals(d.colorA, got.deck.colorA)
        assertEquals(d.colorB, got.deck.colorB)
        assertEquals(d.words, got.deck.words)
        assertEquals("Angel", got.sharedBy)
        assertEquals("Angel", got.deck.sharedBy)
        assertTrue(got.deck.custom)
        assertNotEquals("el id es nuevo, no el de quien lo mandó", d.id, got.deck.id)
    }

    @Test fun withoutNameAndBareCode() {
        val code = DeckCode.encode(deck(), "   ")
        val got = DeckCode.decode(code)
        assertNull(got.sharedBy)
    }

    @Test fun codeInsideAMessage() {
        val link = DeckCode.link(DeckCode.encode(deck(), null))
        val got = DeckCode.decode("Mira este mazo 👀\n$link\nlo hicimos ayer")
        assertEquals("Chistes de la prepa", got.deck.name)
    }

    @Test fun fileContents() {
        // El archivo .diloya es el enlace y un salto de línea, a veces con BOM.
        val file = "\uFEFF" + DeckCode.link(DeckCode.encode(deck(), "Octa")) + "\n"
        assertEquals("Octa", DeckCode.decode(file).sharedBy)
    }

    @Test fun jsonStillWorks() {
        val json = DeckParser.toJson(deck()).toString(2)
        val got = DeckCode.decode(json)
        assertEquals(30, got.deck.words.size)
    }

    @Test fun badCodesGiveAClearMessage() {
        expectInvalid("")
        expectInvalid("hola")
        expectInvalid("https://example.com")
        expectInvalid("diloya://mazo/AAAAAAAAAAAAAAAA")
        val good = DeckCode.encode(deck(), null)
        expectInvalid(good.substring(0, good.length / 2))
        expectInvalid(Share.compress("{\"v\":1,\"n\":\"\",\"w\":[[\"a\",0]]}"))
        expectInvalid(Share.compress("{\"v\":1,\"n\":\"Vacío\",\"w\":[]}"))
        expectInvalid(Share.compress("{\"v\":99,\"n\":\"Del futuro\",\"w\":[[\"a\",0]]}"))
        expectInvalid(Share.compress("[1,2,3]"))
    }

    @Test fun limits() {
        // Un código que se infla de más (bomba de compresión) no se abre.
        expectInvalid(Share.compress("{\"v\":1,\"n\":\"x\",\"d\":\"" + "a".repeat(2_000_000) + "\",\"w\":[[\"a\",0]]}"))
        // Demasiadas palabras.
        val many = JSONObject().put("v", 1).put("n", "Muchas")
            .put("w", JSONArray(List(600) { JSONArray().put("p$it").put(0) }))
        expectInvalid(Share.compress(many.toString()))
        // Textos largos se recortan, dificultades raras se acomodan y repetidas se quitan.
        val odd = JSONObject().put("v", 1).put("n", "N".repeat(200)).put("by", "B".repeat(99))
            .put("w", JSONArray().put(JSONArray().put("x".repeat(300)).put(7)).put(JSONArray().put("Hola").put(-3)).put(JSONArray().put("hóla").put(1)))
        val got = DeckCode.decode(Share.compress(odd.toString()))
        assertEquals(60, got.deck.name.length)
        assertEquals(30, got.sharedBy!!.length)
        assertEquals(2, got.deck.words.size)
        assertEquals(80, got.deck.words[0].text.length)
        assertEquals(2, got.deck.words[0].difficulty)
        assertEquals(0, got.deck.words[1].difficulty)
    }

    @Test fun aNormalDeckFitsInAQr() {
        val link = DeckCode.link(DeckCode.encode(deck(40), "Angel"))
        assertTrue("40 palabras: ${link.length} caracteres", link.length <= DeckCode.QR_MAX)
    }

    @Test fun qrReadsBack() {
        val link = DeckCode.link(DeckCode.encode(deck(), "Angel"))
        val bmp = QrCode.bitmap(link)
        // Se agranda como en pantalla, para leerlo igual que la cámara.
        val big = Bitmap.createScaledBitmap(bmp, bmp.width * 6, bmp.height * 6, false)
        val px = IntArray(big.width * big.height)
        big.getPixels(px, 0, big.width, 0, 0, big.width, big.height)
        assertEquals(link, QrCode.read(RGBLuminanceSource(big.width, big.height, px)))
    }

    @Test fun copyNames() {
        assertEquals("Mi mazo (2)", DeckCode.copyName("Mi mazo", listOf("Mi mazo")))
        assertEquals("Mi mazo (3)", DeckCode.copyName("Mi mazo", listOf("Mi mazo", "mi mazo (2)")))
        val mine = deck()
        assertEquals(mine, DeckCode.sameName("chistes de la PREPA", listOf(mine)))
        assertNull(DeckCode.sameName("Chistes de la prepa", listOf(mine.copy(custom = false))))
    }

    @Test fun sharedBySurvivesSaving() {
        val d = deck().copy(sharedBy = "Octa")
        assertEquals("Octa", DeckParser.fromJson(DeckParser.toJson(d), custom = true).sharedBy)
    }
}
