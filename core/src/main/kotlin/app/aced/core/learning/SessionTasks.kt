package app.aced.core.learning

import app.aced.core.content.Topic
import java.time.LocalDate
import kotlin.random.Random

/** Chooses the tasks of one step of a learning session. Reading has none. */
fun chooseStepTasks(
    step: SessionStep,
    pool: TaskPool,
    progress: LearningProgress,
    today: LocalDate,
    random: Random,
): List<TaskInfo> = when (step) {
    is SessionStep.Read -> emptyList()

    is SessionStep.Repeat -> chooseRepetition(pool, progress, today, random)

    is SessionStep.Practise -> {
        val series = Series(step.part.topic, type = null, parts = setOf(step.part.id))
        series.chooseSet(pool, random)
    }

    is SessionStep.Mixed -> chooseMixed(step.topic, pool, random)

    is SessionStep.Weak -> {
        val allowed = findOpenTasks(pool, progress.openTopics, today).allowed
        chooseWeak(step.tasks, allowed, pool, today, random).shuffled(random)
    }
}

/** The number of tasks that [chooseRepetition] gives. */
internal fun countRepetition(pool: TaskPool, progress: LearningProgress, today: LocalDate): Int {
    val open = findOpenTasks(pool, progress.openTopics, today)
    val (learned, others) = findStartedTasks(open, pool, progress, today)

    return minOf(REPETITION_PLACES, open.due.size + learned.size + others.size)
}

/** Due tasks, then tasks of the started parts. A learned part gets a place only if nothing else is left. */
private fun chooseRepetition(
    pool: TaskPool,
    progress: LearningProgress,
    today: LocalDate,
    random: Random,
): List<TaskInfo> {
    val open = findOpenTasks(pool, progress.openTopics, today)
    val (learned, others) = findStartedTasks(open, pool, progress, today)
    val chosen = open.due.take(REPETITION_PLACES).toMutableList()

    for (tasks in listOf(others, learned)) {
        chosen += chooseWeak(REPETITION_PLACES - chosen.size, tasks, pool, today, random)
    }

    return chosen.shuffled(random)
}

/** The tasks of the learned parts and those of the other started parts, without the due ones. */
private fun findStartedTasks(
    open: OpenTasks,
    pool: TaskPool,
    progress: LearningProgress,
    today: LocalDate,
): Pair<List<TaskInfo>, List<TaskInfo>> {
    val notDue = (open.allowed - open.due.toSet()).toSet()
    val started = pool.parts.map { readPartStatus(it, pool, progress, today) }.filter { it.isStarted }

    val (learned, others) = started.partition { it.isLearned }

    return tasksOf(learned, pool, notDue) to tasksOf(others, pool, notDue)
}

private fun tasksOf(parts: List<PartStatus>, pool: TaskPool, allowed: Set<TaskInfo>): List<TaskInfo> {
    val tasks = parts.flatMap { pool.tasksOf(it.part) }

    return tasks.filter { it in allowed }
}

/** Every part gives a task in turn, so all of them come as equally as possible. */
private fun chooseMixed(topic: Topic, pool: TaskPool, random: Random): List<TaskInfo> {
    val inTopic = pool.tasks.filter { it.topic == topic.id }
    val byPart = pool.unseenFirst(inTopic, random).groupBy(pool::partOf)
    val left = byPart.values.shuffled(random).map(::ArrayDeque)
    val chosen = mutableListOf<TaskInfo>()

    while (chosen.size < SET_SIZE && left.any { it.isNotEmpty() }) {
        chosen += left.mapNotNull { it.removeFirstOrNull() }
    }

    return chosen.take(SET_SIZE).shuffled(random)
}
