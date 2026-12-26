package app.aced.core.learning

import app.aced.core.content.Topic
import app.aced.core.content.TopicPart
import java.time.LocalDate

// The strength is a decimal number, so 0.29 * 100 can be a little less than 29.
private const val ROUNDING_ERROR = 1e-9

/** What the screens Today, Topics and Parts show. It is true for one day and one state of the log. */
data class Overview(
    val answersToday: Int,
    val dailyGoal: Int,
    val streak: Int,
    /** From Monday to today. */
    val solvedThisWeek: List<Int>,
    /** In the order of the exam. */
    val topics: List<TopicStatus>,
    /** What the main button on Today would start now. */
    val nextSession: LearningSession,
) {
    /** Null if no topic is open. */
    val weakestOpen: TopicStatus? get() = topics.filter { it.isOpen }.minByOrNull { it.strength }

    fun isTheoryDone(part: TopicPart): Boolean =
        topics.flatMap { it.parts }.any { it.part.topic == part.topic && it.part.id == part.id && it.isTheoryDone }
}

data class TopicStatus(
    val topic: Topic,
    val isOpen: Boolean,
    val strength: Double,
    val grade: TopicGrade,
    /** Also true for a topic that has no grade yet. */
    val isFading: Boolean,
    val unseen: Int,
    val needsNewTasks: Boolean,
    /** In the order of learning. There is always at least one. */
    val parts: List<PartStatus>,
) {
    val learnedParts: Int get() = parts.count { it.isLearned }

    val strengthPercent: Int get() = strengthPercent(strength)
}

/** Rounded down, like every percentage in the app. */
internal fun strengthPercent(strength: Double): Int = (strength * 100 + ROUNDING_ERROR).toInt()

fun readOverview(pool: TaskPool, progress: LearningProgress, goals: DailyGoals, today: LocalDate) = Overview(
    answersToday = countAnswers(pool.log, today),
    dailyGoal = goals.goalOf(today),
    streak = countStreak(pool.log, goals, today),
    solvedThisWeek = countSolvedThisWeek(pool.attempts, today),
    topics = pool.module.topics.map { topic -> readStatus(topic, pool, progress, today) },
    nextSession = planSession(pool, progress, today),
)

private fun readStatus(topic: Topic, pool: TaskPool, progress: LearningProgress, today: LocalDate): TopicStatus {
    val history = pool.historyOf(topic.id)

    return TopicStatus(
        topic = topic,
        isOpen = topic.id in progress.openTopics,
        strength = strength(history, topic.start, today),
        grade = gradeTopic(history, today),
        isFading = isFading(history, today),
        unseen = pool.countUnseen(topic.id),
        needsNewTasks = pool.needsNewTasks(topic.id),
        parts = pool.partsOf(topic.id).map { readPartStatus(it, pool, progress, today) },
    )
}
