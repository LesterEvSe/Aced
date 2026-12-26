package app.aced.core.learning

import app.aced.core.content.Topic

/**
 * The topics in the order in which "Start" teaches them, see section 7.10 of the plan.
 * Those that the user knew in the level test come last. They stay, because the answers can be luck.
 */
internal fun findPath(pool: TaskPool, progress: LearningProgress): List<Topic> {
    val test = progress.levelTest ?: return pool.module.topics
    val known = readLevelTestTopics(test, pool).filter { it.isKnown }.map { it.topic }.toSet()
    val (last, first) = pool.module.topics.partition { it in known }

    return first + last
}
