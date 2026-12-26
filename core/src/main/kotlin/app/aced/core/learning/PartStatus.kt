package app.aced.core.learning

import app.aced.core.content.TopicPart
import java.time.LocalDate

const val ANSWERS_FOR_RESULT = 20

const val ALL_READ = 100

/** What the app shows for a part, see section 7.8 of the plan. */
data class PartStatus(
    val part: TopicPart,
    /** Where the user is in the text, from 0 to 100. */
    val readPercent: Int,
    /** From the last 20 rated attempts, or fewer if the part has fewer tasks. */
    val result: TopicGrade,
    val tasks: Int,
    val unseen: Int,
    /** The user marked the theory as completed, so a session starts with the tasks. */
    val isTheoryDone: Boolean = false,
    /** The user has read it to the end, or has answered a task. The level test does not start a part. */
    val isStarted: Boolean = false,
    /** It was learned, but the last correct answer is too long ago. */
    val isFading: Boolean = false,
    /** It came with an import, and the user has not opened it yet. */
    val isNew: Boolean = false,
) {
    /** Never true while the part is fading, because then it has no grade. */
    val isLearned: Boolean get() = result is TopicGrade.Graded && result.isMastered
}

/** The user is at the end of the theory, or has answered a task outside of the level test. */
internal fun isStarted(part: TopicPart, pool: TaskPool, progress: LearningProgress): Boolean =
    pool.isPractised(part) || progress.readPercentOf(part) == ALL_READ

internal fun readPartStatus(
    part: TopicPart,
    pool: TaskPool,
    progress: LearningProgress,
    today: LocalDate,
): PartStatus {
    val tasks = pool.tasksOf(part)
    val needed = minOf(ANSWERS_FOR_RESULT, tasks.size)
    val history = pool.historyOf(part)
    val readPercent = progress.readPercentOf(part)

    return PartStatus(
        part = part,
        readPercent = readPercent,
        result = gradeLast(needed, history, today),
        tasks = tasks.size,
        unseen = tasks.count(pool::isUnseen),
        isTheoryDone = progress.isTheoryDone(part),
        isStarted = isStarted(part, pool, progress),
        isFading = wasMastered(needed, history, today),
        isNew = part in progress.newContent && readPercent == 0 && !pool.isPractised(part),
    )
}
