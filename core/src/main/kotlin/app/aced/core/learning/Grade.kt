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

/** What the app shows for a topic, and also as the result of a part. */
sealed interface TopicGrade {
    /** For example "31 of 50 answers". */
    data class NotEnoughAnswers(val answers: Int, val needed: Int = ANSWERS_FOR_GRADE) : TopicGrade

    /** There is a grade, but the user has not practised for too long. */
    data object Fading : TopicGrade

    data class Graded(val letter: Letter, val percent: Int) : TopicGrade {
        val isMastered: Boolean get() = percent >= Letter.A.fromPercent
    }
}

fun gradeTopic(history: TopicHistory, today: LocalDate): TopicGrade =
    gradeLast(ANSWERS_FOR_GRADE, history, today)

/** The grade from the last rated attempts. There must be [count] of them. */
internal fun gradeLast(count: Int, history: TopicHistory, today: LocalDate): TopicGrade {
    val grade = gradeWithoutFading(count, history)

    return if (grade is TopicGrade.Graded && isFading(history, today)) TopicGrade.Fading else grade
}

/** The last [count] rated attempts were good enough, but the last correct answer is too long ago. */
internal fun wasMastered(count: Int, history: TopicHistory, today: LocalDate): Boolean {
    val grade = gradeWithoutFading(count, history)

    return grade is TopicGrade.Graded && grade.isMastered && isFading(history, today)
}

private fun gradeWithoutFading(count: Int, history: TopicHistory): TopicGrade {
    if (count == 0 || history.rated.size < count) {
        return TopicGrade.NotEnoughAnswers(history.rated.size, needed = count)
    }

    val latest = history.rated.takeLast(count)

    return gradeOf(latest.count { it }, latest.size)
}

/** [all] must not be 0. */
internal fun gradeOf(correct: Int, all: Int): TopicGrade.Graded {
    val percent = percent(correct, all)
    val letter = Letter.entries.first { percent >= it.fromPercent }

    return TopicGrade.Graded(letter, percent)
}

/** Rounded down, and calculated from whole numbers, so that no point is lost. */
fun percent(correct: Int, all: Int): Int = 100 * correct / all
