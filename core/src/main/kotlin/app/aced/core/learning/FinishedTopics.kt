package app.aced.core.learning

import app.aced.core.content.Topic
import app.aced.core.content.TopicGroup
import app.aced.core.content.TopicPart

private const val MOST_TOPIC_TESTS = 2
private const val MOST_REPEATED_PARTS = 3

/** After a passed test the topic is finished, and after the second planned one in any case. */
internal fun isFinished(topic: Topic, pool: TaskPool, progress: LearningProgress): Boolean {
    if (topic.id in progress.finishedTopics) return true

    val tests = progress.tests.filter { it.isAbout(testOf(topic)) }

    return tests.count { it.isPlanned } >= MOST_TOPIC_TESTS || tests.any { readTestResult(it, pool).isPassed }
}

/** Every topic that has tasks is finished. The others cannot be learned yet. */
internal fun isFinished(group: TopicGroup, pool: TaskPool, progress: LearningProgress): Boolean {
    val topics = findTopicsWithTasks(group, pool)

    return topics.isNotEmpty() && topics.all { isFinished(it, pool, progress) }
}

/**
 * The first finished group that still needs its test.
 * With only one topic the test would be the same as the one of the topic, so it is left out.
 */
internal fun findGroupToTest(pool: TaskPool, progress: LearningProgress): TopicGroup? =
    pool.module.groups.firstOrNull { group ->
        val isTested = progress.tests.any { it.isPlanned && it.isAbout(testOf(group)) }

        !isTested && findTopicsWithTasks(group, pool).size > 1 && isFinished(group, pool, progress)
    }

/** At most three parts with mistakes in this test, the weakest ones, in the order of learning. */
internal fun findWeakParts(test: SavedTest, pool: TaskPool): List<TopicPart> {
    val withMistakes = readTestResult(test, pool).sections.filter { it.correct < it.all }
    val weakest = withMistakes.sortedBy { it.correct.toDouble() / it.all }.take(MOST_REPEATED_PARTS)

    return withMistakes.filter { it in weakest }.mapNotNull { it.part }
}

internal fun findPlannedTest(topic: Topic, progress: LearningProgress): SavedTest? =
    progress.tests.lastOrNull { it.isPlanned && it.isAbout(testOf(topic)) }

private fun findTopicsWithTasks(group: TopicGroup, pool: TaskPool): List<Topic> {
    val withTasks = pool.tasks.map { it.topic }.toSet()

    return pool.module.topicsOf(group.id).filter { it.id in withTasks }
}
