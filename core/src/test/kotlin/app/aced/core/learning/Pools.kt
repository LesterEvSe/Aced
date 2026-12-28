package app.aced.core.learning

import app.aced.core.content.ExamModule
import app.aced.core.content.Topic
import app.aced.core.content.TopicGroup
import app.aced.core.content.TopicPart
import java.time.LocalDate

/** [group] is the place of its group in the exam. */
internal fun topic(id: String, group: Int = 1, start: Double = 0.0): Topic =
    Topic(id, name = id, group = "group-$group", start, sources = emptyList())

/** Tasks with the ids "<topic>-1", "<topic>-2" and so on. */
internal fun tasks(topic: String, count: Int, type: String = "gap"): List<TaskInfo> =
    (1..count).map { TaskInfo("$topic-$it", MODULE, topic, type, source = "book:1") }

/** The part number [number] of a topic. Its section is "<topic>:<number>", and it takes 5 minutes. */
internal fun part(topic: String, number: Int): TopicPart {
    val source = "$topic:$number"

    return TopicPart(topic, id = source, title = "Part $number of $topic", sources = listOf(source), words = 600)
}

/** Tasks with the ids "<topic>:<number>-1", "<topic>:<number>-2" and so on. */
internal fun partTasks(topic: String, number: Int, count: Int): List<TaskInfo> =
    (1..count).map { TaskInfo("$topic:$number-$it", MODULE, topic, "gap", source = "$topic:$number") }

/** First attempts at the [tasks] on one day. The first [correct] of them are correct. */
internal fun answers(
    tasks: List<TaskInfo>,
    correct: Int,
    date: LocalDate = TODAY,
    firstId: Long = 1,
): List<Attempt> = tasks.mapIndexed { index, task ->
    Attempt(firstId + index, date, task.id, MODULE, task.topic, correct = index < correct)
}

internal fun pool(
    topics: List<Topic>,
    tasks: List<TaskInfo>,
    log: List<Attempt> = emptyList(),
    disputes: Map<Long, Dispute> = emptyMap(),
    hiddenTasks: Set<String> = emptySet(),
    parts: List<TopicPart> = emptyList(),
    retiredTasks: Set<String> = emptySet(),
): TaskPool {
    val module = ExamModule(
        id = MODULE,
        name = "Test",
        books = emptyList(),
        types = listOf("choice", "gap", "kwt"),
        kwtWords = 2..5,
        openAtStart = emptyList(),
        groups = topics.map { it.group }.distinct().map { TopicGroup(it, name = it) },
        topics = topics,
    )

    return TaskPool(module, tasks, log, disputes, hiddenTasks, parts, retiredTasks)
}
