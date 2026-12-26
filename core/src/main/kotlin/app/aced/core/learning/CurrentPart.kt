package app.aced.core.learning

import app.aced.core.content.Topic
import app.aced.core.content.TopicPart
import java.time.LocalDate

private const val LATEST_ANSWERS = 10
private const val ENOUGH_ANSWERS = 7
private const val ENOUGH_PERCENT = 70
private const val ENOUGH_UNSEEN_TO_STAY = 5

/**
 * The first topic on the path that is not finished, open or not.
 * A topic without tasks can never be finished, so it is left out. Null if every topic is finished.
 */
internal fun findCurrentTopic(pool: TaskPool, progress: LearningProgress): Topic? {
    val withTasks = pool.tasks.map { it.topic }.toSet()

    return findPath(pool, progress).firstOrNull { it.id in withTasks && !isFinished(it, pool, progress) }
}

/** The part to learn now. Null if it is time for the test of the topic. */
internal fun findPart(
    topic: Topic,
    pool: TaskPool,
    progress: LearningProgress,
    today: LocalDate,
): TopicPart? {
    val parts = pool.partsOf(topic.id).map { readPartStatus(it, pool, progress, today) }
    val failedTest = findPlannedTest(topic, progress)

    val again = if (failedTest == null) {
        parts.firstOrNull { needsMorePractice(it, pool) }?.part
    } else {
        findWeakParts(failedTest, pool).firstOrNull { !isRepeated(it, failedTest, pool) }
    }

    return again ?: parts.firstOrNull(::isUnread)?.part
}

/** The user has practised this part once more after the test, with any result. */
private fun isRepeated(part: TopicPart, test: SavedTest, pool: TaskPool): Boolean {
    val answers = pool.countPractice(part, afterAttempt = test.attempts.max())

    return answers >= minOf(ENOUGH_ANSWERS, pool.tasksOf(part).size)
}

/** With nothing to read and nothing to solve there is nothing left to do in a part. */
private fun isUnread(status: PartStatus): Boolean =
    !status.isStarted && !(status.isTheoryDone && status.tasks == 0)

/** Without unseen tasks the user goes on, so nobody gets stuck in one part. */
private fun needsMorePractice(status: PartStatus, pool: TaskPool): Boolean {
    val latest = pool.historyOf(status.part).rated.takeLast(LATEST_ANSWERS)
    val isEnough = latest.size >= ENOUGH_ANSWERS && percent(latest.count { it }, latest.size) >= ENOUGH_PERCENT

    return status.isStarted && !isEnough && status.unseen >= ENOUGH_UNSEEN_TO_STAY
}
