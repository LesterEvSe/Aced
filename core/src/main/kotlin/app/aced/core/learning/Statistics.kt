package app.aced.core.learning

import app.aced.core.content.Topic
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.ChronoUnit.DAYS
import java.time.temporal.TemporalAdjusters

const val CALENDAR_WEEKS = 20

const val DAYS_OF_CHANGE = 30

/** What the screen Statistics shows. It is true for one day and one state of the log. */
data class Statistics(
    val hasAnswers: Boolean,
    val streak: Int,
    val longestStreak: Int,
    /** Different tasks that were ever answered correctly. */
    val solvedTasks: Int,
    /** From the Monday of the first week to today. */
    val calendar: List<CalendarDay>,
    /** The started topics, the fading ones first, then in the order of the exam. */
    val topics: List<TopicChange>,
    /** In the order of the exam. */
    val formats: List<FormatResult>,
)

data class CalendarDay(
    val date: LocalDate,
    /** Different tasks answered correctly on this day. */
    val solved: Int,
    /** All answers of this day. */
    val answers: Int,
    /** The daily goal that this day had. */
    val goal: Int,
) {
    val isGoalMet: Boolean get() = answers >= goal
}

data class TopicChange(
    val topic: Topic,
    val grade: TopicGrade,
    val isFading: Boolean,
    val strengthBefore: Int,
    val strengthNow: Int,
)

/** First attempts at tasks of one format in the last days. */
data class FormatResult(val type: String, val correct: Int, val all: Int) {
    /** Null if there was no such attempt. */
    val percent: Int? get() = if (all == 0) null else percent(correct, all)
}

fun readStatistics(pool: TaskPool, goals: DailyGoals, today: LocalDate): Statistics {
    val correct = pool.attempts.filter { it.verdict == Verdict.CORRECT }

    return Statistics(
        hasAnswers = pool.log.isNotEmpty(),
        streak = countStreak(pool.log, goals, today),
        longestStreak = countLongestStreak(pool.log, goals, today),
        solvedTasks = correct.distinctBy { it.attempt.taskId }.size,
        calendar = readCalendar(pool, goals, today),
        topics = readTopicChanges(pool, today),
        formats = readFormatResults(pool, today),
    )
}

private fun readCalendar(pool: TaskPool, goals: DailyGoals, today: LocalDate): List<CalendarDay> {
    val monday = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
    val first = monday.minusWeeks(CALENDAR_WEEKS - 1L)

    // Grouped once, so that a day does not have to search the whole log.
    val judged = pool.attempts.groupBy { it.attempt.date }
    val log = pool.log.groupBy { it.date }

    return (0..DAYS.between(first, today)).map { number ->
        val date = first.plusDays(number)

        CalendarDay(
            date = date,
            solved = countSolved(judged[date].orEmpty(), date),
            answers = countAnswers(log[date].orEmpty(), date),
            goal = goals.goalOf(date),
        )
    }
}

private fun readTopicChanges(pool: TaskPool, today: LocalDate): List<TopicChange> {
    val before = today.minusDays(DAYS_OF_CHANGE.toLong())

    val earlierAttempts = pool.attempts.filter { it.attempt.date <= before }
    val earlier = readTopicHistories(earlierAttempts, pool.module.id)

    val inModule = pool.attempts.filter { it.attempt.module == pool.module.id }
    val started = inModule.map { it.attempt.topic }.toSet()

    val changes = pool.module.topics.filter { it.id in started }.map { topic ->
        val history = pool.historyOf(topic.id)
        val historyBefore = earlier[topic.id] ?: TopicHistory(rated = emptyList(), lastCorrect = null)

        TopicChange(
            topic = topic,
            grade = gradeTopic(history, today),
            isFading = isFading(history, today),
            strengthBefore = strengthPercent(strength(historyBefore, topic.start, before)),
            strengthNow = strengthPercent(strength(history, topic.start, today)),
        )
    }

    return changes.sortedByDescending { it.isFading }
}

private fun readFormatResults(pool: TaskPool, today: LocalDate): List<FormatResult> {
    val before = today.minusDays(DAYS_OF_CHANGE.toLong())

    val firstAttempts = pool.attempts.distinctBy { it.attempt.taskId }
    val recent = firstAttempts.filter { it.attempt.date > before && it.verdict != Verdict.UNDECIDED }

    // A hidden task is not in the pool, and its attempts are left out already.
    val types = pool.tasks.associate { it.id to it.type }
    val byType = recent.groupBy { types[it.attempt.taskId] }

    return pool.module.types.map { type ->
        val ofType = byType[type].orEmpty()

        FormatResult(type, correct = ofType.count { it.verdict == Verdict.CORRECT }, all = ofType.size)
    }
}
