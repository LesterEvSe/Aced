package app.aced.core.learning

import java.time.LocalDate
import kotlin.random.Random

private const val REPETITION_PLACES = 5
private const val FADING_PLACES = 2

/** The number of tasks that [chooseRepetition] gives. */
internal fun countRepetition(pool: TaskPool, progress: LearningProgress, today: LocalDate): Int {
    val allowed = findAllowed(pool, progress, today)
    val started = findStartedTasks(allowed, pool, progress)

    return minOf(REPETITION_PLACES, (allowed.due + started).toSet().size)
}

/**
 * A few tasks of learned parts that are fading, then the due ones, then tasks of the started parts.
 * A part that is learned and not fading gets a place only if nothing else is left.
 */
internal fun chooseRepetition(
    pool: TaskPool,
    progress: LearningProgress,
    today: LocalDate,
    random: Random,
): List<TaskInfo> {
    val allowed = findAllowed(pool, progress, today)
    val started = findStartedTasks(allowed, pool, progress)

    val parts = started.mapNotNull(pool::partOf).toSet().map { readPartStatus(it, pool, progress, today) }
    val learnedParts = parts.filter { it.isLearned }.map { it.part }.toSet()
    val fadingParts = parts.filter { it.isFading }.map { it.part }.toSet()

    val fading = started.filter { pool.partOf(it) in fadingParts }
    val (learned, others) = started.partition { pool.partOf(it) in learnedParts }

    val chosen = chooseFading(fading, pool, random).toMutableSet()
    chosen += (allowed.due - chosen).take(REPETITION_PLACES - chosen.size)

    for (tasks in listOf(others, learned)) {
        chosen += chooseWeak(REPETITION_PLACES - chosen.size, tasks - chosen, pool, today, random)
    }

    return chosen.shuffled(random)
}

/** The part without a correct answer for the longest time comes first. Every part gives a task in turn. */
private fun chooseFading(tasks: List<TaskInfo>, pool: TaskPool, random: Random): List<TaskInfo> {
    val byPart = pool.unseenFirst(tasks, random).groupBy { checkNotNull(pool.partOf(it)) }
    val oldestFirst = byPart.keys.sortedBy { pool.historyOf(it).lastCorrect }

    return takeInTurn(FADING_PLACES, oldestFirst.map(byPart::getValue))
}

private fun findStartedTasks(allowed: AllowedTasks, pool: TaskPool, progress: LearningProgress): List<TaskInfo> {
    val started = pool.parts.filter { isStarted(it, pool, progress) }.toSet()

    return allowed.all.filter { pool.partOf(it) in started }
}
