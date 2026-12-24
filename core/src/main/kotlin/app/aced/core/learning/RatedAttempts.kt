package app.aced.core.learning

import java.time.LocalDate
import java.time.temporal.ChronoUnit.DAYS

private const val DAYS_TO_FORGET = 14

/**
 * The attempts that change the accuracy of a topic: the first one at a task,
 * and later ones after a pause that is long enough to forget the answer.
 */
internal fun findRated(attempts: List<JudgedAttempt>): List<JudgedAttempt> {
    val lastDates = mutableMapOf<String, LocalDate>()
    val rated = mutableListOf<JudgedAttempt>()

    for (judged in attempts) {
        val attempt = judged.attempt
        val previous = lastDates.put(attempt.taskId, attempt.date)
        val isRated = previous == null || DAYS.between(previous, attempt.date) >= DAYS_TO_FORGET

        // An undecided attempt still counts as the previous one, because the user saw the answer.
        if (isRated && judged.verdict != Verdict.UNDECIDED) {
            rated += judged
        }
    }

    return rated
}
