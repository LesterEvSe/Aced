package app.aced.core.learning

import app.aced.core.content.ExamModule
import app.aced.core.content.Topic

internal fun topic(id: String, block: Int = 1, start: Double = 0.0): Topic =
    Topic(id, name = id, block, start, sources = emptyList())

/** Tasks with the ids "<topic>-1", "<topic>-2" and so on. */
internal fun tasks(topic: String, count: Int, type: String = "gap"): List<TaskInfo> =
    (1..count).map { TaskInfo("$topic-$it", MODULE, topic, type) }

internal fun pool(
    topics: List<Topic>,
    tasks: List<TaskInfo>,
    log: List<Attempt> = emptyList(),
    disputes: Map<Long, Dispute> = emptyMap(),
    hiddenTasks: Set<String> = emptySet(),
): TaskPool {
    val module = ExamModule(
        id = MODULE,
        name = "Test",
        books = emptyList(),
        types = listOf("choice", "gap", "kwt"),
        kwtWords = 2..5,
        openAtStart = emptyList(),
        topics = topics,
    )

    return TaskPool(module, tasks, log, disputes, hiddenTasks)
}
