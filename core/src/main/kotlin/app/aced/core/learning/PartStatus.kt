package app.aced.core.learning

import app.aced.core.content.TopicPart
import java.time.LocalDate

const val ANSWERS_FOR_RESULT = 20

const val ALL_READ = 100

/** What the app shows for a part, see section 7.8 of the plan. */
data class PartStatus(
    val part: TopicPart,
    /** From 0 to 100. It never goes down. */
    val readPercent: Int,
    /** From the last 20 rated attempts, or fewer if the part has fewer tasks. */
    val result: TopicGrade,
    val tasks: Int,
    val unseen: Int,
) {
    /** Never true while the part is fading, because then it has no grade. */
    val isLearned: Boolean get() = result is TopicGrade.Graded && result.isMastered

    /** The theory was read to the end, or a task was answered. */
    val isStarted: Boolean get() = readPercent == ALL_READ || unseen < tasks
}

internal fun readPartStatus(
    part: TopicPart,
    pool: TaskPool,
    progress: LearningProgress,
    today: LocalDate,
): PartStatus {
    val tasks = pool.tasksOf(part)
    val needed = minOf(ANSWERS_FOR_RESULT, tasks.size)

    return PartStatus(
        part = part,
        readPercent = progress.readPercentOf(part),
        result = gradeLast(needed, pool.historyOf(part), today),
        tasks = tasks.size,
        unseen = tasks.count(pool::isUnseen),
    )
}
