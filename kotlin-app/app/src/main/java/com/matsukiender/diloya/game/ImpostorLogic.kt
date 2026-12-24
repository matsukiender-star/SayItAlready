package com.matsukiender.diloya.game

import com.matsukiender.diloya.data.Deck
import com.matsukiender.diloya.data.Word
import kotlin.random.Random

/** Lo que pasó al expulsar a alguien en la votación. */
enum class Vote { INNOCENT, IMPOSTOR }

/** Quién se llevó la ronda. */
enum class ImpostorWin {
    /** Atraparon a todos los impostores. */
    GROUP,
    /** Los impostores quedaron igual o más que los demás. */
    IMPOSTORS,
    /** Atraparon al último impostor, pero adivinó la palabra. */
    STOLEN,
}

/**
 * Una ronda de El impostor: la palabra secreta y de qué mazo salió, quiénes
 * son los impostores (por índice de jugador), en qué orden dan pistas y a
 * quiénes ya expulsaron.
 */
data class ImpostorRound(
    val word: Word,
    val deck: Deck,
    val impostors: Set<Int>,
    /** Orden de las pistas: empieza alguien al azar y sigue en círculo. */
    val order: List<Int>,
    val ejected: List<Int> = emptyList(),
    val winner: ImpostorWin? = null,
) {
    fun isImpostor(player: Int): Boolean = player in impostors
    fun alive(player: Int): Boolean = player !in ejected
}

/**
 * El impostor (3.3.0, elegido por Suki): todos ven la misma palabra menos
 * los impostores, que solo ven el tema. Cada quien da una pista de una
 * palabra; luego votan a quién expulsar. Si expulsan a un inocente, sigue
 * otra vuelta de pistas. Si atrapan al último impostor, este tiene un intento
 * de decir la palabra para robarse la ronda. Los impostores ganan si quedan
 * igual o más que los demás. Puntos: 1 a cada inocente si gana el grupo,
 * 2 a cada impostor si ganan ellos. Lógica pura, sin interfaz.
 */
class ImpostorGame(
    val players: List<String>,
    private val decks: List<Deck>,
    /** Con «Sorpresa», cada ronda sale de un mazo distinto. */
    private val surprise: Boolean = false,
    val impostorCount: Int = 1,
    private val random: Random = Random.Default,
) {
    private val bags = mutableMapOf<String, ArrayDeque<Word>>()
    private var lastDeck: String? = null
    private val points = IntArray(players.size)
    private val played = mutableListOf<ImpostorRound>()

    init {
        require(players.size >= MIN_PLAYERS) { "se necesitan al menos $MIN_PLAYERS jugadores" }
        require(impostorCount in 1..maxImpostors(players.size)) { "demasiados impostores" }
        require(decks.any { it.words.isNotEmpty() }) { "falta un mazo con palabras" }
    }

    lateinit var current: ImpostorRound; private set
    var round = 0; private set

    init { newRound() }

    private fun pickDeck(): Deck {
        val pool = decks.filter { it.words.isNotEmpty() }
        if (!surprise || pool.size == 1) return pool.first()
        return pool.filter { it.id != lastDeck }.random(random)
    }

    private fun draw(deck: Deck): Word {
        val bag = bags.getOrPut(deck.id) { ArrayDeque() }
        if (bag.isEmpty()) bag.addAll(deck.words.distinctBy { it.text.lowercase() }.shuffled(random))
        return bag.removeFirst()
    }

    private fun newRound() {
        val deck = pickDeck()
        lastDeck = deck.id
        val impostors = players.indices.shuffled(random).take(impostorCount).toSet()
        val start = random.nextInt(players.size)
        val order = List(players.size) { (start + it) % players.size }
        current = ImpostorRound(draw(deck), deck, impostors, order)
        round++
    }

    val roundOver: Boolean get() = current.winner != null

    /** Jugadores que siguen en la ronda, en el orden de las pistas. */
    val alive: List<Int> get() = current.order.filter { current.alive(it) }

    /** Impostores que siguen sin ser atrapados. */
    private val impostorsLeft: Int get() = current.impostors.count { current.alive(it) }

    /** Expulsar a [player] por votación. */
    fun eject(player: Int): Vote {
        check(!roundOver) { "la ronda ya terminó" }
        require(current.alive(player)) { "ya lo expulsaron" }
        current = current.copy(ejected = current.ejected + player)
        val vote = if (current.isImpostor(player)) Vote.IMPOSTOR else Vote.INNOCENT
        val innocentsLeft = alive.size - impostorsLeft
        if (impostorsLeft > 0 && impostorsLeft >= innocentsLeft) end(ImpostorWin.IMPOSTORS)
        return vote
    }

    /** Ya atraparon a todos: falta el intento del último impostor de decir la palabra. */
    val awaitingGuess: Boolean get() = !roundOver && impostorsLeft == 0

    /** El último impostor atrapado dijo la palabra; el grupo dice si le atinó. */
    fun impostorGuess(right: Boolean) {
        check(awaitingGuess) { "no toca adivinar" }
        end(if (right) ImpostorWin.STOLEN else ImpostorWin.GROUP)
    }

    private fun end(win: ImpostorWin) {
        current = current.copy(winner = win)
        for (p in players.indices) {
            val impostor = current.isImpostor(p)
            if (win == ImpostorWin.GROUP && !impostor) points[p] += 1
            if (win != ImpostorWin.GROUP && impostor) points[p] += 2
        }
        played += current
    }

    /** Siguiente ronda, con otra palabra y otros impostores. */
    fun next() {
        if (!roundOver) return
        newRound()
    }

    fun points(player: Int): Int = points[player]

    /** Jugadores de más a menos puntos (empates en el orden en que se escribieron). */
    val ranking: List<Int> get() = players.indices.sortedByDescending { points[it] }

    val results: List<ImpostorRound> get() = played.toList()

    companion object {
        const val MIN_PLAYERS = 3
        const val MAX_PLAYERS = 10

        /** 1 impostor hasta 5 jugadores; desde 6 se pueden 2. */
        fun maxImpostors(players: Int): Int = if (players >= 6) 2 else 1
    }
}
