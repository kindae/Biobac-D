package com.kindae.biobacd.data

/** Correction d'un QCM : une question est juste si les cases cochées sont exactement les bonnes. */
object Quiz {
    fun isCorrect(question: Question, selected: BooleanArray): Boolean =
        question.options.indices.all { question.options[it].correct == selected.getOrElse(it) { false } }

    fun score(questions: List<Question>, selected: List<BooleanArray>): Int =
        questions.indices.count { isCorrect(questions[it], selected[it]) }

    /** Note sur 20, arrondie au demi-point. */
    fun noteOn20(score: Int, total: Int): Double =
        if (total == 0) 0.0 else Math.round(score * 40.0 / total) / 2.0
}
