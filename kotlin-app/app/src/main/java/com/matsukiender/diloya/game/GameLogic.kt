package com.matsukiender.diloya.game

import com.matsukiender.diloya.i18n.t
import com.matsukiender.diloya.data.Word
import kotlin.random.Random

enum class Answer { CORRECT, SKIPPED }

/** Una palabra jugada: { word, difficulty, result } de la 2.0.0. */
data class PlayedWord(val word: String, val difficulty: Int, val answer: Answer)

/**
 * js/models/word-queue.js: palabras de la ronda hasta la dificultad elegida
 * (0 fácil, 1 normal, 2 difícil), revueltas y con ajuste adaptativo:
 * si se pasó la última, la siguiente intenta ser más fácil; si se
 * acertaron las dos últimas, la siguiente intenta ser más difícil.
 */
class WordQueue(words: List<Word>, private val maxDifficulty: Int, random: Random = Random.Default, shuffle: Boolean = true) {
    private val words: MutableList<Word> = words.filter { it.difficulty <= maxDifficulty }
        .let { if (shuffle) it.shuffled(random) else it }.toMutableList()
    private var index = 0
    private val played = mutableListOf<PlayedWord>()

    val done: Boolean get() = index >= words.size
    val current: String? get() = currentWord?.text
    val currentWord: Word? get() = if (done) null else words[index]
    val results: List<PlayedWord> get() = played.toList()
    val correctCount: Int get() = played.count { it.answer == Answer.CORRECT }

    fun answer(result: Answer) {
        if (done) return
        val w = words[index]
        played += PlayedWord(w.shown, w.difficulty, result)
        advance()
    }

    /** Cierra la ronda: la palabra en pantalla cuenta como pasada. */
    fun finish() { if (!done) answer(Answer.SKIPPED) }

    private fun preferredDirection(): Int {
        val last = played.lastOrNull()
        val prev = played.getOrNull(played.size - 2)
        if (last?.answer == Answer.SKIPPED) return -1
        if (last?.answer == Answer.CORRECT && prev?.answer == Answer.CORRECT) return 1
        return 0
    }

    private fun advance() {
        val dir = preferredDirection()
        val next = index + 1
        if (dir != 0 && next < words.size) {
            val cur = words[index].difficulty
            val target = (cur + dir).coerceIn(0, maxDifficulty)
            var found = -1
            for (i in next until words.size) if (words[i].difficulty == target) { found = i; break }
            if (found > next) {
                val tmp = words[next]; words[next] = words[found]; words[found] = tmp
            }
        }
        index = next
    }
}

/** js/models/verdict.js: mensaje del resumen según la puntuación. */
fun verdict(correct: Int, total: Int): Pair<String, String> {
    if (correct == 0) return "😅" to t("¡Calentando motores!", "Just warming up!")
    val ratio = if (total > 0) correct.toFloat() / total else 0f
    return when {
        correct >= 15 || (correct >= 10 && ratio >= 0.8f) -> "🏆" to t("¡Eres una leyenda!", "You're a legend!")
        correct >= 10 -> "🔥" to t("¡Estás que ardes!", "You're on fire!")
        correct >= 6 -> "🎉" to t("¡Muy bien jugado!", "Well played!")
        correct >= 3 -> "👏" to t("¡Nada mal!", "Not bad!")
        else -> "💪" to t("¡La próxima es la buena!", "Next one's the one!")
    }
}
