package com.matsukiender.diloya.game

import com.matsukiender.diloya.data.Deck
import com.matsukiender.diloya.data.Tag
import com.matsukiender.diloya.data.Word
import kotlin.random.Random

/** Los dos jugadores: el primero arriba y el segundo abajo en la pantalla. */
enum class Side {
    LEFT, RIGHT;

    val other: Side get() = if (this == LEFT) RIGHT else LEFT
}

/**
 * Una ronda: el personaje secreto de cada jugador, lo que tienen en común
 * ([common], null si el tema no trae etiquetas), quién ganó (null = se
 * acabó el tiempo) y cuántas veces falló cada quien.
 */
data class DuelPair(
    val left: Word,
    val right: Word,
    val theme: Deck,
    val common: Tag? = null,
    val winner: Side? = null,
    val leftMisses: Int = 0,
    val rightMisses: Int = 0,
    /** Ganó porque al otro se le acabaron los intentos, no porque adivinó. */
    val byMisses: Boolean = false,
) {
    fun of(side: Side): Word = if (side == Side.LEFT) left else right
    fun misses(side: Side): Int = if (side == Side.LEFT) leftMisses else rightMisses
}

/** Lo que pasó al decir «¡Ya sé!». */
enum class Guess { RIGHT, MISS, OUT }

/**
 * Saca parejas de un tema: dos personajes distintos que comparten al menos
 * una etiqueta, sin repetir hasta que salgan todos.
 */
class PairPicker(private val theme: Deck, private val random: Random = Random.Default) {
    private val pool = theme.words.distinctBy { it.text.lowercase() }
    private val bag = mutableListOf<Word>()

    init { require(pool.size >= 2) { "un tema necesita al menos 2 personajes" } }

    private fun refill() {
        bag.addAll(pool.filter { it !in bag }.shuffled(random))
    }

    fun next(): Triple<Word, Word, Tag?> {
        if (bag.size < 2) refill()
        val left = bag.removeAt(0)
        val shared = pool.filter { it != left && it.tags.any { t -> t in left.tags } }
        val right = shared.filter { it in bag }.ifEmpty { shared }.ifEmpty { pool - left }.random(random)
        bag.remove(right)
        val common = left.tags.filter { it in right.tags }.randomOrNull(random)?.let { theme.tagLabels[it] }
        return Triple(left, right, common)
    }
}

/**
 * Modo de personajes (3.3.0, replanteado con Suki): cada jugador tiene un
 * personaje secreto y se hacen preguntas hasta adivinar el del otro. Quien
 * cree saber dice «¡Ya sé!» y el otro confirma. Cada quien tiene [attempts]
 * intentos por ronda; si se le acaban, gana el otro. Gana la partida quien
 * llegue primero a la mitad de [bestOf] más una. Con [surprise], cada ronda
 * sale de un tema distinto. Lógica pura, sin interfaz.
 */
class DuelMatch(
    private val themes: List<Deck>,
    private val surprise: Boolean = false,
    private val random: Random = Random.Default,
    val bestOf: Int = 3,
    val attempts: Int = 2,
) {
    private val pickers = mutableMapOf<String, PairPicker>()
    private val played = mutableListOf<DuelPair>()
    private var lastTheme: String? = null

    init { require(themes.isNotEmpty()) { "falta un tema" } }

    lateinit var current: DuelPair; private set
    var leftWins = 0; private set
    var rightWins = 0; private set
    /** Ronda actual, desde 1. */
    var round = 0; private set
    var roundOver = false; private set
    var finished = false; private set

    /** Rondas que hay que ganar para llevarse la partida. */
    val needed: Int get() = bestOf / 2 + 1

    /** Si se acaba el tiempo varias veces, la partida tampoco sigue sin fin. */
    private val maxRounds: Int get() = bestOf + 2

    init { newRound() }

    private fun pickTheme(): Deck {
        if (!surprise || themes.size == 1) return themes.first()
        return themes.filter { it.id != lastTheme }.random(random)
    }

    private fun newRound() {
        val theme = pickTheme()
        lastTheme = theme.id
        val (l, r, common) = pickers.getOrPut(theme.id) { PairPicker(theme, random) }.next()
        current = DuelPair(l, r, theme, common)
        round++
        roundOver = false
    }

    fun attemptsLeft(side: Side): Int = attempts - current.misses(side)

    fun wins(side: Side): Int = if (side == Side.LEFT) leftWins else rightWins

    /** [side] dijo «¡Ya sé!» y el otro confirmó si le atinó. */
    fun guess(side: Side, right: Boolean): Guess {
        check(!roundOver && !finished) { "la ronda ya terminó" }
        if (right) {
            win(side, byMisses = false)
            return Guess.RIGHT
        }
        current = if (side == Side.LEFT) current.copy(leftMisses = current.leftMisses + 1)
        else current.copy(rightMisses = current.rightMisses + 1)
        if (attemptsLeft(side) > 0) return Guess.MISS
        win(side.other, byMisses = true)
        return Guess.OUT
    }

    private fun win(side: Side, byMisses: Boolean) {
        if (side == Side.LEFT) leftWins++ else rightWins++
        current = current.copy(winner = side, byMisses = byMisses)
        endRound()
    }

    /** Se acabó el tiempo: nadie gana la ronda. */
    fun timeUp() {
        if (roundOver || finished) return
        endRound()
    }

    private fun endRound() {
        roundOver = true
        played += current
        if (leftWins >= needed || rightWins >= needed || round >= maxRounds) finished = true
    }

    /** Siguiente ronda con otra pareja; no hace nada si la partida ya terminó. */
    fun next() {
        if (!roundOver || finished) return
        newRound()
    }

    /** Terminar antes desde la pausa: la ronda que iba no cuenta. */
    fun finish() { finished = true }

    val results: List<DuelPair> get() = played.toList()

    /** Quién va ganando: null si van empatados. */
    val leader: Side? get() = when {
        leftWins > rightWins -> Side.LEFT
        rightWins > leftWins -> Side.RIGHT
        else -> null
    }
}
