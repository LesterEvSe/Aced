package app.aced.core.learning

import java.time.LocalDate

private val STEPS_IN_DAYS = listOf(1L, 3L, 7L, 14L)

private const val MOST_PER_DAY = 30

/** The tasks that the user must repeat, because they were answered wrongly. */
data class Repetition(
    val today: LocalDate,
    /** Task id and the day from which the task is due. */
    val dueDates: Map<String, LocalDate>,
    val doneToday: Int,
) {
    /** The tasks for the rest of today, the oldest due date first. The others stay due. */
    fun tasksForToday(): List<String> {
        val due = dueDates.entries.filter { it.value <= today }.sortedBy { it.value }
        val placesLeft = (MOST_PER_DAY - doneToday).coerceAtLeast(0)

        return due.take(placesLeft).map { it.key }
    }
}

private data class Waiting(val step: Int, val due: LocalDate)

/** [attempts] are the whole log, the oldest first. */
fun readRepetition(attempts: List<JudgedAttempt>, today: LocalDate): Repetition {
    val waiting = mutableMapOf<String, Waiting>()
    var doneToday = 0

    for ((attempt, verdict) in attempts) {
        val task = waiting[attempt.taskId]
        val isDue = task != null && attempt.date >= task.due

        if (isDue && attempt.date == today) {
            doneToday++
        }

        when (verdict) {
            Verdict.WRONG -> waiting[attempt.taskId] = waitAt(step = 0, attempt.date)
            Verdict.CORRECT -> if (task != null && isDue) moveOn(waiting, attempt, task.step + 1)
            Verdict.UNDECIDED -> Unit
        }
    }

    return Repetition(today, waiting.mapValues { it.value.due }, doneToday)
}

/** After the last step the task leaves repetition. */
private fun moveOn(waiting: MutableMap<String, Waiting>, attempt: Attempt, step: Int) {
    if (step < STEPS_IN_DAYS.size) {
        waiting[attempt.taskId] = waitAt(step, attempt.date)
    } else {
        waiting.remove(attempt.taskId)
    }
}

private fun waitAt(step: Int, date: LocalDate) = Waiting(step, date.plusDays(STEPS_IN_DAYS[step]))
