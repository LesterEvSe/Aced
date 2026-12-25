package app.aced.core.learning

import java.time.LocalDate

/** The tasks of the open topics that may be given today. */
internal class OpenTasks(
    /** The tasks to repeat, the oldest due date first. */
    val due: List<TaskInfo>,
    /** All of them, also the due ones. */
    val allowed: List<TaskInfo>,
)

internal fun findOpenTasks(pool: TaskPool, openTopics: Set<String>, today: LocalDate): OpenTasks {
    val topics = pool.module.topics.map { it.id }.filter { it in openTopics }.toSet()
    val tasks = pool.tasks.filter { it.topic in topics }.associateBy { it.id }

    val repetition = readRepetition(pool.attempts, today)
    val due = repetition.tasksForToday(tasks.keys).map(tasks::getValue)

    // Without this a task over the limit could come back as a task that was seen long ago.
    val overLimit = repetition.tasksOverLimit(tasks.keys)
    val allowed = tasks.values.filter { it.id !in overLimit }

    return OpenTasks(due, allowed)
}
