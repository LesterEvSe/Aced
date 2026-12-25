package app.aced.core.learning

import app.aced.core.content.ExamModule
import app.aced.core.content.Task
import app.aced.core.content.TopicPart
import kotlin.random.Random

private const val ENOUGH_UNSEEN = 10

/** What the choice of tasks must know about a task. */
data class TaskInfo(
    val id: String,
    val module: String,
    val topic: String,
    /** The format, for example "kwt". */
    val type: String,
    /** The section of the theory that proves the answer. It says to which part the task belongs. */
    val source: String,
)

fun Task.toInfo() = TaskInfo(id, module, topic, type, source)

/** The tasks of one exam that may be shown, together with the log. Make a new one after every set. */
class TaskPool(
    val module: ExamModule,
    allTasks: List<TaskInfo>,
    /** The whole log, also with the attempts at hidden tasks. */
    val log: List<Attempt>,
    disputes: Map<Long, Dispute>,
    hiddenTasks: Set<String>,
    /** The parts of the topics that have theory. Every other topic is one part. */
    theoryParts: List<TopicPart> = emptyList(),
) {
    val tasks: List<TaskInfo> = allTasks.filter { it.module == module.id && it.id !in hiddenTasks }

    /** The log without hidden tasks and with the disputes applied. */
    val attempts: List<JudgedAttempt> = judgeAttempts(log, disputes, hiddenTasks)

    /** The place of the last attempt in the log. A bigger number is a newer attempt. */
    private val lastSeen: Map<String, Int> =
        attempts.withIndex().associate { (place, judged) -> judged.attempt.taskId to place }

    private val histories: Map<String, TopicHistory> by lazy { readTopicHistories(attempts, module.id) }

    private val partIndex: PartIndex by lazy { PartIndex(module, theoryParts, tasks, attempts) }

    fun historyOf(topic: String): TopicHistory = histories[topic] ?: TopicHistory.EMPTY

    /** All parts of the exam, in the order of learning. */
    val parts: List<TopicPart> get() = partIndex.parts

    fun partsOf(topic: String): List<TopicPart> = partIndex.partsOf(topic)

    /** Null if the topic has several parts and none of them has the source of the task. */
    fun partOf(task: TaskInfo): TopicPart? = partIndex.partOf(task)

    fun tasksOf(part: TopicPart): List<TaskInfo> = partIndex.tasksOf(part)

    /** From all attempts at the tasks that the part has now, also those from another topic. */
    fun historyOf(part: TopicPart): TopicHistory = partIndex.historyOf(part)

    fun isUnseen(task: TaskInfo): Boolean = task.id !in lastSeen

    fun countUnseen(topic: String): Int = tasks.count { it.topic == topic && isUnseen(it) }

    fun needsNewTasks(topic: String): Boolean = countUnseen(topic) < ENOUGH_UNSEEN

    /** Unseen tasks in a random order, then the others, those seen longest ago first. */
    internal fun unseenFirst(tasks: Collection<TaskInfo>, random: Random): List<TaskInfo> {
        val (unseen, seen) = tasks.partition(::isUnseen)

        return unseen.shuffled(random) + seen.sortedBy { lastSeen.getValue(it.id) }
    }
}
