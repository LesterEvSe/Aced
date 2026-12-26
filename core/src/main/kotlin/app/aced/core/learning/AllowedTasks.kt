package app.aced.core.learning

import java.time.LocalDate

/** The tasks that a session may give today. */
internal class AllowedTasks(
    /** The tasks to repeat, the oldest due date first. */
    val due: List<TaskInfo>,
    /** All of them, also the due ones. */
    val all: List<TaskInfo>,
) {
    val notDue: Set<TaskInfo> get() = all.toSet() - due.toSet()
}

/** From the open topics. [alsoOpen] is a topic that the session is going to open. */
internal fun findAllowed(
    pool: TaskPool,
    progress: LearningProgress,
    today: LocalDate,
    alsoOpen: String? = null,
): AllowedTasks {
    val topics = pool.module.topics.map { it.id }.filter { it in progress.openTopics || it == alsoOpen }.toSet()
    val tasks = pool.tasks.filter { it.topic in topics }
    val byId = tasks.associateBy { it.id }
    val repetition = readRepetition(pool.attempts, today)

    val repeatable = tasks.filter { it.id in repetition.dueDates && canBeRepeated(it, pool, progress) }
    val ids = repeatable.map { it.id }.toSet()
    val due = repetition.tasksForToday(ids).map(byId::getValue)

    // Without this a task over the limit could come back as a task that was seen long ago.
    val overLimit = repetition.tasksOverLimit(ids)

    return AllowedTasks(due, tasks.filter { it.id !in overLimit })
}

/** A mistake in the level test waits until its part is started, because the user has not learned it yet. */
private fun canBeRepeated(task: TaskInfo, pool: TaskPool, progress: LearningProgress): Boolean {
    val part = pool.partOf(task) ?: return pool.isPractised(task)

    return isStarted(part, pool, progress)
}
