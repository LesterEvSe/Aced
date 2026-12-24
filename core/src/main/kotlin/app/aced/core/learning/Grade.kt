package app.aced.core.learning

import java.time.LocalDate

const val ANSWERS_FOR_GRADE = 50

/** ECTS grades, the best first. A+ is not one of them, it marks the goal of the user. */
enum class Letter(val text: String, val fromPercent: Int) {
    A_PLUS("A+", 96),
    A("A", 90),
    B("B", 82),
    C("C", 74),
    D("D", 64),
    E("E", 60),
    FX("FX", 35),
    F("F", 0),
}

/** What the app shows for a topic. */
sealed interface TopicGrade {
    data class NotEnoughAnswers(val answers: Int) : TopicGrade

    /** There is a grade, but the user has not practised for too long. */
    data object Fading : TopicGrade

    data class Graded(val letter: Letter, val percent: Int) : TopicGrade {
        val isMastered: Boolean get() = percent >= Letter.A.fromPercent
    }
}

fun gradeTopic(history: TopicHistory, today: LocalDate): TopicGrade {
    if (history.rated.size < ANSWERS_FOR_GRADE) {
        return TopicGrade.NotEnoughAnswers(history.rated.size)
    }

    if (isFading(history, today)) {
        return TopicGrade.Fading
    }

    val latest = history.rated.takeLast(ANSWERS_FOR_GRADE)
    val percent = percent(latest.count { it }, latest.size)
    val letter = Letter.entries.first { percent >= it.fromPercent }

    return TopicGrade.Graded(letter, percent)
}

/** Rounded down, and calculated from whole numbers, so that no point is lost. */
fun percent(correct: Int, all: Int): Int = 100 * correct / all
