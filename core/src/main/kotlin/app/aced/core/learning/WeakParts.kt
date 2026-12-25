package app.aced.core.learning

import java.time.LocalDate
import kotlin.random.Random

/** Tasks that are weak or strong together. [tasks] are in the order in which they should be used. */
internal data class TaskGroup(val tasks: List<TaskInfo>, val strength: Double)

/** Draws a part for every place, so weak parts get more of them. Unseen tasks come first. */
internal fun chooseWeak(
    places: Int,
    tasks: Collection<TaskInfo>,
    pool: TaskPool,
    today: LocalDate,
    random: Random,
): List<TaskInfo> {
    val starts = pool.module.topics.associate { it.id to it.start }

    val byPart = pool.unseenFirst(tasks, random).groupBy { it.topic to pool.partOf(it) }

    val groups = byPart.map { (key, inPart) ->
        val (topic, part) = key

        // A task that belongs to no part is as weak as its topic.
        val history = if (part == null) pool.historyOf(topic) else pool.historyOf(part)

        TaskGroup(inPart, strength(history, starts.getValue(topic), today))
    }

    return drawTasks(places, groups, random)
}

/** Draws a group for every place and takes its next task. */
internal fun drawTasks(places: Int, groups: List<TaskGroup>, random: Random): List<TaskInfo> {
    val left = groups.filter { it.tasks.isNotEmpty() }.map(::GroupQueue).toMutableList()
    val chosen = mutableListOf<TaskInfo>()

    while (chosen.size < places && left.isNotEmpty()) {
        val index = drawGroup(left.map { it.strength }, random)
        val group = left[index]

        chosen += group.tasks.removeFirst()

        if (group.tasks.isEmpty()) {
            left.removeAt(index)
        }
    }

    return chosen
}

private class GroupQueue(group: TaskGroup) {
    val strength = group.strength
    val tasks = ArrayDeque(group.tasks)
}

/** Gives the index of a group. Its chance is proportional to 1 - strength. [strengths] must not be empty. */
internal fun drawGroup(strengths: List<Double>, random: Random): Int {
    val weights = strengths.map { (1 - it).coerceAtLeast(0.0) }
    val sum = weights.sum()

    if (sum == 0.0) return strengths.indices.random(random)

    var point = random.nextDouble() * sum

    for ((index, weight) in weights.withIndex()) {
        if (point < weight) return index

        point -= weight
    }

    // Only a rounding error of the computer can lead here.
    return weights.lastIndex
}
