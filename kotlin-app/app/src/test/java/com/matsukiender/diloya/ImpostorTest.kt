package com.matsukiender.diloya

import com.matsukiender.diloya.data.Deck
import com.matsukiender.diloya.data.Word
import com.matsukiender.diloya.game.ImpostorGame
import com.matsukiender.diloya.game.ImpostorWin
import com.matsukiender.diloya.game.Vote
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

/** El impostor (3.3.0): reparto, votación, intento de robo y puntos. */
class ImpostorTest {
    private fun deck(id: String, n: Int = 12) =
        Deck(id, id, "", "", "x", 0xFF000000L, 0xFFFFFFFFL, List(n) { Word("$id-$it", it % 3) })

    private val five = listOf("Ana", "Beto", "Caro", "Dani", "Eli")

    private fun innocent(g: ImpostorGame) = g.players.indices.first { !g.current.isImpostor(it) }
    private fun impostor(g: ImpostorGame) = g.players.indices.first { g.current.isImpostor(it) }

    @Test fun dealsOneImpostorAndAFullOrder() {
        val g = ImpostorGame(five, listOf(deck("a")), random = Random(1))
        assertEquals(1, g.current.impostors.size)
        assertEquals(five.indices.toSet(), g.current.order.toSet())
        assertEquals(5, g.alive.size)
    }

    @Test fun twoImpostorsOnlyFromSixPlayers() {
        assertEquals(1, ImpostorGame.maxImpostors(5))
        assertEquals(2, ImpostorGame.maxImpostors(6))
        val g = ImpostorGame(five + "Fer", listOf(deck("a")), impostorCount = 2, random = Random(2))
        assertEquals(2, g.current.impostors.size)
    }

    @Test(expected = IllegalArgumentException::class)
    fun needsThreePlayers() { ImpostorGame(listOf("Ana", "Beto"), listOf(deck("a"))) }

    @Test fun catchingTheImpostorThenMissingTheWordGivesTheGroupTheRound() {
        val g = ImpostorGame(five, listOf(deck("a")), random = Random(3))
        val imp = impostor(g)
        assertEquals(Vote.IMPOSTOR, g.eject(imp))
        assertTrue(g.awaitingGuess)
        assertFalse(g.roundOver)
        g.impostorGuess(false)
        assertEquals(ImpostorWin.GROUP, g.current.winner)
        for (p in five.indices) assertEquals(if (p == imp) 0 else 1, g.points(p))
    }

    @Test fun impostorCanStealByGuessingTheWord() {
        val g = ImpostorGame(five, listOf(deck("a")), random = Random(4))
        val imp = impostor(g)
        g.eject(imp)
        g.impostorGuess(true)
        assertEquals(ImpostorWin.STOLEN, g.current.winner)
        assertEquals(2, g.points(imp))
        assertEquals(imp, g.ranking.first())
    }

    @Test fun wrongVotesUntilTwoLeftLetTheImpostorWin() {
        val g = ImpostorGame(listOf("Ana", "Beto", "Caro", "Dani"), listOf(deck("a")), random = Random(5))
        assertEquals(Vote.INNOCENT, g.eject(g.alive.first { !g.current.isImpostor(it) }))
        assertFalse(g.roundOver)
        assertEquals(Vote.INNOCENT, g.eject(g.alive.first { !g.current.isImpostor(it) }))
        assertTrue("quedan 1 contra 1", g.roundOver)
        assertEquals(ImpostorWin.IMPOSTORS, g.current.winner)
    }

    @Test fun withTwoImpostorsCatchingOneKeepsTheRoundGoing() {
        val g = ImpostorGame(five + listOf("Fer", "Gil"), listOf(deck("a")), impostorCount = 2, random = Random(6))
        val imps = g.current.impostors.toList()
        assertEquals(Vote.IMPOSTOR, g.eject(imps[0]))
        assertFalse(g.awaitingGuess)
        assertFalse(g.roundOver)
        assertEquals(Vote.IMPOSTOR, g.eject(imps[1]))
        assertTrue(g.awaitingGuess)
        g.impostorGuess(false)
        assertEquals(ImpostorWin.GROUP, g.current.winner)
    }

    @Test fun wordsDoNotRepeatUntilTheDeckRunsOut() {
        val g = ImpostorGame(five, listOf(deck("a", 10)), random = Random(7))
        val seen = mutableSetOf<String>()
        repeat(10) {
            seen += g.current.word.text
            g.eject(impostor(g)); g.impostorGuess(false); g.next()
        }
        assertEquals(10, seen.size)
        assertEquals(11, g.round)
        assertEquals(10, g.results.size)
    }

    @Test fun surpriseChangesDeckEveryRound() {
        val g = ImpostorGame(five, listOf(deck("a"), deck("b"), deck("c")), surprise = true, random = Random(8))
        var last = g.current.deck.id
        repeat(6) {
            g.eject(impostor(g)); g.impostorGuess(false); g.next()
            assertNotEquals(last, g.current.deck.id)
            last = g.current.deck.id
        }
    }
}
