package com.matsukiender.diloya.game

import com.matsukiender.diloya.data.Deck
import com.matsukiender.diloya.data.Word
import kotlin.random.Random

enum class Phase { HOME, COUNTDOWN, PLAYING, SUMMARY }
enum class Answer { CORRECT, PASS }

data class PlayedWord(val word: Word, val answer: Answer)

/** Cola con dificultad adaptativa: pasar baja el reto, dos aciertos seguidos lo suben. */
class WordQueue(deck: Deck, startDifficulty: Int, random: Random = Random.Default) {
    private val pools: Map<Int, MutableList<Word>> = deck.words
        .groupBy { it.difficulty }
        .mapValues { it.value.shuffled(random).toMutableList() }
    var difficulty: Int = startDifficulty.coerceIn(0, 2)
        private set
    private var streak = 0

    fun next(): Word? {
        for (d in listOf(difficulty, difficulty - 1, difficulty + 1, 0, 1, 2)) {
            val pool = pools[d] ?: continue
            if (pool.isNotEmpty()) return pool.removeAt(pool.lastIndex)
        }
        return null
    }

    fun onAnswer(answer: Answer) {
        when (answer) {
            Answer.PASS -> { streak = 0; difficulty = (difficulty - 1).coerceAtLeast(0) }
            Answer.CORRECT -> {
                streak++
                if (streak >= 2) { difficulty = (difficulty + 1).coerceAtMost(2); streak = 0 }
            }
        }
    }
}

class Round(deck: Deck, startDifficulty: Int, val durationSeconds: Int = 60) {
    private val queue = WordQueue(deck, startDifficulty)
    var current: Word? = queue.next()
        private set
    val played = mutableListOf<PlayedWord>()
    val score: Int get() = played.count { it.answer == Answer.CORRECT }
    var finished = current == null
        private set
    var endedByWords = finished
        private set

    fun answer(answer: Answer) {
        if (finished) return
        val word = current ?: return
        played += PlayedWord(word, answer)
        queue.onAnswer(answer)
        current = queue.next()
        if (current == null) { finished = true; endedByWords = true }
    }

    fun timeUp() {
        if (!finished) { finished = true; endedByWords = false }
    }
}
