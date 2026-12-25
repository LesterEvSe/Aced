package app.aced.core.practice

import app.aced.core.content.ExamModule
import app.aced.core.content.Task
import app.aced.core.learning.Attempt
import app.aced.core.learning.Dispute
import app.aced.core.learning.TaskInfo
import app.aced.core.learning.TaskPool
import java.io.IOException
import kotlin.coroutines.Continuation
import kotlin.coroutines.resume
import kotlin.coroutines.suspendCoroutine

/** Keeps everything in memory. It can fail or wait like a real database. */
internal class FakeStore(override val module: ExamModule, var tasks: List<Task>) : PracticeStore {
    val saved = mutableListOf<NewAttempt>()
    val disputes = mutableMapOf<Long, Dispute>()
    val hidden = mutableSetOf<String>()
    var openTopics = tasks.map { it.topic }.toSet()

    var isBroken = false
    var isSlow = false
    private var waiting: Continuation<Unit>? = null

    /** Lets a slow call go on. */
    fun finishWaiting() {
        checkNotNull(waiting).resume(Unit)
        waiting = null
    }

    override suspend fun readPool(): TaskPool = work {
        val infos = tasks.map { TaskInfo(it.id, it.module, it.topic, it.type) }
        val log = saved.mapIndexed { index, new ->
            Attempt(index + 1L, new.time.toLocalDate(), new.task.id, new.task.module, new.task.topic, new.correct)
        }

        TaskPool(module, infos, log, disputes.toMap(), hidden.toSet())
    }

    override suspend fun readOpenTopics(): Set<String> = work { openTopics }

    /** In another order than asked, as a database may do. */
    override suspend fun readTasks(ids: List<String>): List<Task> = work { tasks.filter { it.id in ids } }

    override suspend fun saveAttempt(attempt: NewAttempt): Long = work {
        saved += attempt
        saved.size.toLong()
    }

    override suspend fun dispute(attemptId: Long) = work { disputes[attemptId] = Dispute.OPEN }

    override suspend fun hideTask(taskId: String) = work { hidden += taskId }

    private suspend fun <T> work(action: () -> T): T {
        if (isSlow) {
            suspendCoroutine { waiting = it }
        }

        if (isBroken) throw IOException("No space left")

        return action()
    }
}
