package app.aced.core.learning

import app.aced.core.format.findFormat
import kotlin.random.Random

/** Two tasks of every topic, in the order of the exam. */
internal fun chooseLevelTest(pool: TaskPool, random: Random): List<TaskInfo> {
    val byTopic = pool.tasks.groupBy { it.topic }

    return pool.module.topics.flatMap { topic -> chooseForTopic(byTopic[topic.id].orEmpty(), pool, random) }
}

/** The number of tasks that [chooseLevelTest] gives. */
internal fun countLevelTasks(pool: TaskPool): Int {
    val byTopic = pool.tasks.groupBy { it.topic }

    return pool.module.topics.sumOf { topic -> minOf(LEVEL_TASKS_PER_TOPIC, byTopic[topic.id].orEmpty().size) }
}

/** From two different parts if possible. */
private fun chooseForTopic(tasks: List<TaskInfo>, pool: TaskPool, random: Random): List<TaskInfo> {
    val ordered = orderForTest(tasks, pool, random)
    val first = ordered.firstOrNull() ?: return emptyList()

    val others = ordered - first
    val fromOtherPart = others.firstOrNull { pool.partOf(it) != pool.partOf(first) }
    val second = fromOtherPart ?: others.firstOrNull()

    return listOfNotNull(first, second)
}

/** Unseen tasks first. Among them those that cannot be guessed. */
private fun orderForTest(tasks: List<TaskInfo>, pool: TaskPool, random: Random): List<TaskInfo> {
    val (unseen, seen) = pool.unseenFirst(tasks, random).partition(pool::isUnseen)

    return unseen.sortedBy(::canBeGuessed) + seen.sortedBy(::canBeGuessed)
}

private fun canBeGuessed(task: TaskInfo): Boolean = findFormat(task.type)?.canBeGuessed == true
