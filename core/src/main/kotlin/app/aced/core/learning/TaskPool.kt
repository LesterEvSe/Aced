package app.aced.core.learning

import app.aced.core.content.ExamModule
import kotlin.random.Random

private const val ENOUGH_UNSEEN = 10

/** What the choice of tasks must know about a task. */
data class TaskInfo(
    val id: String,
    val module: String,
    val topic: String,
    /** The format, for example "kwt". */
    val type: String,
)

/** The tasks of one exam that may be shown, together with the log. Make a new one after every set. */
class TaskPool(
    val module: ExamModule,
    allTasks: List<TaskInfo>,
    /** The whole log, also with the attempts at hidden tasks. */
    val log: List<Attempt>,
    disputes: Map<Long, Dispute>,
    hiddenTasks: Set<String>,
) {
    val tasks: List<TaskInfo> = allTasks.filter { it.module == module.id && it.id !in hiddenTasks }

    /** The log without hidden tasks and with the disputes applied. */
    val attempts: List<JudgedAttempt> = judgeAttempts(log, disputes, hiddenTasks)

    /** The place of the last attempt in the log. A bigger number is a newer attempt. */
    private val lastSeen: Map<String, Int> =
        attempts.withIndex().associate { (place, judged) -> judged.attempt.taskId to place }

    private val histories: Map<String, TopicHistory> by lazy { readTopicHistories(attempts, module.id) }

    fun historyOf(topic: String): TopicHistory =
        histories[topic] ?: TopicHistory(rated = emptyList(), lastCorrect = null)

    fun isUnseen(task: TaskInfo): Boolean = task.id !in lastSeen

    fun countUnseen(topic: String): Int = tasks.count { it.topic == topic && isUnseen(it) }

    fun needsNewTasks(topic: String): Boolean = countUnseen(topic) < ENOUGH_UNSEEN

    /** Unseen tasks in a random order, then the others, those seen longest ago first. */
    internal fun unseenFirst(tasks: List<TaskInfo>, random: Random): List<TaskInfo> {
        val (unseen, seen) = tasks.partition(::isUnseen)

        return unseen.shuffled(random) + seen.sortedBy { lastSeen.getValue(it.id) }
    }
}
