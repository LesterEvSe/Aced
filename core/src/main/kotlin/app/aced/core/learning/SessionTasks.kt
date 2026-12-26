package app.aced.core.learning

import app.aced.core.content.Topic
import app.aced.core.content.TopicPart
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

    is SessionStep.Practise -> choosePractice(step, pool, progress, today, random)

    is SessionStep.Mixed -> chooseMixed(step.topic, pool, random)

    is SessionStep.Weak -> {
        val allowed = findOpenTasks(pool, progress.openTopics, today).allowed
        chooseWeak(step.tasks, allowed, pool, today, random).shuffled(random)
    }
}

private fun choosePractice(
    step: SessionStep.Practise,
    pool: TaskPool,
    progress: LearningProgress,
    today: LocalDate,
    random: Random,
): List<TaskInfo> {
    val series = Series(step.part.topic, type = null, parts = setOf(step.part.id))
    val ofPart = series.chooseSet(pool, random).take(step.tasks - step.fromEarlier)

    val earlier = findEarlierTasks(step.part, pool, progress, today)
    val mixedIn = chooseWeak(step.fromEarlier, earlier, pool, today, random)

    return (ofPart + mixedIn).shuffled(random)
}

/** The tasks of the parts before this one that the user has started. Due tasks wait for the repetition. */
internal fun findEarlierTasks(
    part: TopicPart,
    pool: TaskPool,
    progress: LearningProgress,
    today: LocalDate,
): List<TaskInfo> {
    // A session can open its topic, so the topic counts as open.
    val open = findOpenTasks(pool, progress.openTopics + part.topic, today)
    val notDue = (open.allowed - open.due.toSet()).toSet()

    val before = pool.partsOf(part.topic).takeWhile { it.id != part.id }
    val started = before.map { readPartStatus(it, pool, progress, today) }.filter { it.isStarted || it.isTheoryDone }

    return tasksOf(started, pool, notDue)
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
