package app.aced.core.learning

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.ChronoUnit.DAYS
import java.time.temporal.TemporalAdjusters

/** How many different tasks were answered correctly on this day. */
fun countSolved(attempts: List<JudgedAttempt>, date: LocalDate): Int {
    val correct = attempts.filter { it.attempt.date == date && it.verdict == Verdict.CORRECT }

    return correct.distinctBy { it.attempt.taskId }.size
}

/** Solved tasks for every day from Monday to [today], so the list has 1 to 7 numbers. */
fun countSolvedThisWeek(attempts: List<JudgedAttempt>, today: LocalDate): List<Int> {
    val monday = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
    val days = DAYS.between(monday, today)

    return (0..days).map { countSolved(attempts, monday.plusDays(it)) }
}

/**
 * All answers of this day, also wrong and disputed ones and those at hidden tasks.
 * The daily goal counts them, so [log] is the whole log.
 */
fun countAnswers(log: List<Attempt>, date: LocalDate): Int = log.count { it.date == date }

/** The days in a row with enough answers. Today does not break the streak until the day is over. */
fun countStreak(log: List<Attempt>, goal: Int, today: LocalDate): Int {
    require(goal > 0) { "The goal must be at least 1" }

    val answers = log.groupingBy { it.date }.eachCount()
    val isMetToday = answers.getOrDefault(today, 0) >= goal

    var day = if (isMetToday) today else today.minusDays(1)
    var streak = 0

    while (answers.getOrDefault(day, 0) >= goal) {
        streak++
        day = day.minusDays(1)
    }

    return streak
}
