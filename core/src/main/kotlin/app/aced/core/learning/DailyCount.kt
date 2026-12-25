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

/**
 * The days in a row with enough answers. Every day has the goal that it had then.
 * Today does not break the streak until the day is over.
 */
fun countStreak(log: List<Attempt>, goals: DailyGoals, today: LocalDate): Int {
    val metDays = findMetDays(log, goals)

    var day = if (today in metDays) today else today.minusDays(1)
    var streak = 0

    while (day in metDays) {
        streak++
        day = day.minusDays(1)
    }

    return streak
}

/** The most days in a row that ever met their goal, up to [today]. */
fun countLongestStreak(log: List<Attempt>, goals: DailyGoals, today: LocalDate): Int {
    val metDays = findMetDays(log, goals).filter { it <= today }.sorted()

    var longest = 0
    var streak = 0
    var previous: LocalDate? = null

    for (day in metDays) {
        streak = if (day.minusDays(1) == previous) streak + 1 else 1
        longest = maxOf(longest, streak)
        previous = day
    }

    return longest
}

/** The days whose number of answers reached the goal of that day. */
private fun findMetDays(log: List<Attempt>, goals: DailyGoals): Set<LocalDate> {
    val answers = log.groupingBy { it.date }.eachCount()

    return answers.filter { (day, count) -> count >= goals.goalOf(day) }.keys
}
