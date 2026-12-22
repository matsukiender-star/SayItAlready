package com.matsukiender.diloya.game

import com.matsukiender.diloya.data.Word
import kotlin.random.Random

/** Las dos mitades de la pantalla: un jugador en cada una. */
enum class Side { LEFT, RIGHT }

/** Una pareja de personajes y quién la adivinó primero (null = se pasó). */
data class DuelPair(val left: Word, val right: Word, val winner: Side? = null)

/**
 * Modo de personajes (plan, sección 4): dos jugadores adivinan a la vez,
 * cada quien su personaje del mismo tema. Quien da las pistas marca quién
 * adivinó primero; esa persona gana el punto y salen dos personajes nuevos.
 * También se puede pasar la pareja sin punto. Lógica pura, sin interfaz.
 */
class DuelQueue(characters: List<Word>, private val random: Random = Random.Default) {
    private val pool = characters.distinctBy { it.text.lowercase() }
    private val bag = ArrayDeque<Word>()
    private val played = mutableListOf<DuelPair>()

    init { require(pool.size >= 2) { "un tema necesita al menos 2 personajes" } }

    lateinit var current: DuelPair; private set
    var leftScore = 0; private set
    var rightScore = 0; private set
    /** Cuántas parejas han salido, para animar la entrada de cada una. */
    var round = 0; private set
    var finished = false; private set

    init { current = nextPair() }

    /** Saca un personaje; al vaciarse la bolsa la vuelve a llenar revuelta. */
    private fun draw(avoid: Word?): Word {
        if (bag.isEmpty()) bag.addAll(pool.shuffled(random))
        val w = bag.removeFirst()
        if (avoid != null && w == avoid) {
            if (bag.isEmpty()) bag.addAll(pool.shuffled(random))
            val other = bag.removeFirst()
            bag.addLast(w)
            return other
        }
        return w
    }

    private fun nextPair(): DuelPair {
        val left = draw(null)
        return DuelPair(left, draw(left))
    }

    fun guessed(side: Side) {
        if (finished) return
        if (side == Side.LEFT) leftScore++ else rightScore++
        played += current.copy(winner = side)
        current = nextPair(); round++
    }

    fun pass() {
        if (finished) return
        played += current
        current = nextPair(); round++
    }

    fun finish() { finished = true }

    val results: List<DuelPair> get() = played.toList()

    /** Quién va ganando: null si van empatados. */
    val leader: Side? get() = when {
        leftScore > rightScore -> Side.LEFT
        rightScore > leftScore -> Side.RIGHT
        else -> null
    }
}
