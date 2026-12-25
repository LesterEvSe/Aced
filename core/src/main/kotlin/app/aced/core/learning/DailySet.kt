package app.aced.core.learning

import java.time.LocalDate
import kotlin.math.roundToInt
import kotlin.random.Random

private const val REPETITION_SHARE = 0.2
private const val NEW_SHARE = 0.2

/**
 * Chooses the tasks of a daily session: some to repeat, some new, and the others from weak parts.
 * The set is shorter than [size], or even empty, if the open topics have too few tasks.
 */
fun chooseDailySet(
    size: Int,
    openTopics: Set<String>,
    pool: TaskPool,
    today: LocalDate,
    random: Random,
): List<TaskInfo> {
    val open = findOpenTasks(pool, openTopics, today)
    val chosen = mutableSetOf<TaskInfo>()

    chosen += open.due.take((size * REPETITION_SHARE).roundToInt())
    chosen += findNew(open.allowed, pool).shuffled(random).take((size * NEW_SHARE).roundToInt())
    chosen += chooseWeak(size - chosen.size, open.allowed - chosen, pool, today, random)

    return chosen.shuffled(random)
}

/** The unseen tasks of the highest block that has any. */
private fun findNew(tasks: List<TaskInfo>, pool: TaskPool): List<TaskInfo> {
    val blocks = pool.module.topics.associate { it.id to it.block }
    val unseen = tasks.filter(pool::isUnseen)
    val highest = unseen.maxOfOrNull { blocks.getValue(it.topic) }

    return unseen.filter { blocks.getValue(it.topic) == highest }
}
