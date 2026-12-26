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
    pool: TaskPool,
    progress: LearningProgress,
    today: LocalDate,
    random: Random,
): List<TaskInfo> {
    val open = findAllowed(pool, progress, today)
    val chosen = mutableSetOf<TaskInfo>()

    chosen += open.due.take((size * REPETITION_SHARE).roundToInt())
    chosen += findNew(open.all, pool).shuffled(random).take((size * NEW_SHARE).roundToInt())
    chosen += chooseWeak(size - chosen.size, open.all - chosen, pool, today, random)

    return chosen.shuffled(random)
}

/** The unseen tasks of the last group that has any. */
private fun findNew(tasks: List<TaskInfo>, pool: TaskPool): List<TaskInfo> {
    val groups = pool.module.topics.associate { it.id to it.group }
    val unseen = tasks.filter(pool::isUnseen)

    val withUnseen = unseen.map { groups.getValue(it.topic) }.toSet()
    val last = pool.module.groups.lastOrNull { it.id in withUnseen }

    return unseen.filter { groups.getValue(it.topic) == last?.id }
}
