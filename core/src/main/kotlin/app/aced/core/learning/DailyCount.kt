package app.aced.core.learning

import java.time.LocalDate

/** How many different tasks were answered correctly on this day. */
fun countSolved(attempts: List<JudgedAttempt>, date: LocalDate): Int {
    val correct = attempts.filter { it.attempt.date == date && it.verdict == Verdict.CORRECT }

    return correct.distinctBy { it.attempt.taskId }.size
}

/** All answers of this day, also wrong and disputed ones. The daily goal counts them. */
fun countAnswers(attempts: List<JudgedAttempt>, date: LocalDate): Int =
    attempts.count { it.attempt.date == date }
