package app.aced.core.learning

import java.time.LocalDate
import java.time.temporal.ChronoUnit.DAYS
import kotlin.math.pow

// A rated attempt counts half as much after this many newer ones.
private const val HALF_LIFE_IN_ATTEMPTS = 30.0

private const val DAYS_WITHOUT_FORGETTING = 7
private const val HALF_LIFE_IN_DAYS = 60.0

private const val FADING_BELOW = 0.9

/** How well a topic is known now, from 0 to 1. [start] is the starting value of the topic. */
fun strength(history: TopicHistory, start: Double, today: LocalDate): Double {
    val memory = memory(history.lastCorrect, today)

    return accuracy(history.rated, start) * memory
}

/** True if the user has not answered correctly in this topic for too long. */
fun isFading(history: TopicHistory, today: LocalDate): Boolean =
    memory(history.lastCorrect, today) < FADING_BELOW

private fun accuracy(rated: List<Boolean>, start: Double): Double {
    var correctWeight = 0.0
    var allWeight = 0.0

    for ((newer, isCorrect) in rated.asReversed().withIndex()) {
        val weight = 0.5.pow(newer / HALF_LIFE_IN_ATTEMPTS)

        allWeight += weight

        if (isCorrect) {
            correctWeight += weight
        }
    }

    return (correctWeight + start + 1) / (allWeight + 5)
}

private fun memory(lastCorrect: LocalDate?, today: LocalDate): Double {
    if (lastCorrect == null) return 1.0

    val days = DAYS.between(lastCorrect, today)

    if (days <= DAYS_WITHOUT_FORGETTING) return 1.0

    return 0.5.pow((days - DAYS_WITHOUT_FORGETTING) / HALF_LIFE_IN_DAYS)
}
