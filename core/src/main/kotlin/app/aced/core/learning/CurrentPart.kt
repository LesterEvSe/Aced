package app.aced.core.learning

import app.aced.core.content.Topic
import app.aced.core.content.TopicPart
import java.time.LocalDate

private const val LATEST_ANSWERS = 10
private const val ENOUGH_ANSWERS = 7
private const val ENOUGH_PERCENT = 70
private const val ENOUGH_UNSEEN_TO_STAY = 5

/**
 * The first open topic that is not finished, otherwise the first closed one that has theory.
 * A topic without tasks can never be finished, so it is left out. Null if every topic is finished.
 */
internal fun findCurrentTopic(pool: TaskPool, progress: LearningProgress): Topic? {
    val withTasks = pool.tasks.map { it.topic }.toSet()
    val unfinished = pool.module.topics.filter { it.id in withTasks && it.id !in progress.finishedTopics }

    return unfinished.firstOrNull { it.id in progress.openTopics }
        ?: unfinished.firstOrNull { topic -> pool.partsOf(topic.id).any { it.hasTheory } }
}

/** The part to learn now. Null if it is time for the mixed set of the topic. */
internal fun findPart(
    topic: Topic,
    pool: TaskPool,
    progress: LearningProgress,
    today: LocalDate,
): TopicPart? {
    val parts = pool.partsOf(topic.id).map { readPartStatus(it, pool, progress, today) }
    val next = parts.firstOrNull { needsMorePractice(it, pool) } ?: parts.firstOrNull(::isNew)

    return next?.part
}

/** With nothing to read and nothing to solve there is nothing left to do in a part. */
private fun isNew(status: PartStatus): Boolean =
    !status.isStarted && !(status.isTheoryDone && status.tasks == 0)

/** Without unseen tasks the user goes on, so nobody gets stuck in one part. */
private fun needsMorePractice(status: PartStatus, pool: TaskPool): Boolean {
    val latest = pool.historyOf(status.part).rated.takeLast(LATEST_ANSWERS)
    val isEnough = latest.size >= ENOUGH_ANSWERS && percent(latest.count { it }, latest.size) >= ENOUGH_PERCENT

    return status.isStarted && !isEnough && status.unseen >= ENOUGH_UNSEEN_TO_STAY
}
