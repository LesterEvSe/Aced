package app.aced.core.practice

import app.aced.core.content.ExamModule
import app.aced.core.content.Task
import app.aced.core.content.TopicPart
import app.aced.core.learning.Attempt
import app.aced.core.learning.Dispute
import app.aced.core.learning.LearningProgress
import app.aced.core.learning.PartKey
import app.aced.core.learning.TaskPool
import app.aced.core.learning.toInfo
import java.io.IOException
import kotlin.coroutines.Continuation
import kotlin.coroutines.resume
import kotlin.coroutines.suspendCoroutine

/** Keeps everything in memory. It can fail or wait like a real database. */
internal class FakeStore(
    override val module: ExamModule,
    var tasks: List<Task>,
    private val parts: List<TopicPart> = emptyList(),
) : PracticeStore {
    val saved = mutableListOf<NewAttempt>()
    val disputes = mutableMapOf<Long, Dispute>()
    var disputeCalls = 0
    val hidden = mutableSetOf<String>()
    var openTopics = tasks.map { it.topic }.toSet()
    val finishedTopics = mutableSetOf<String>()
    val readPercents = mutableMapOf<PartKey, Int>()

    var isBroken = false
    var isSlow = false
    private var waiting: Continuation<Unit>? = null

    /** Lets a slow call go on. */
    fun finishWaiting() {
        checkNotNull(waiting).resume(Unit)
        waiting = null
    }

    override suspend fun readPool(): TaskPool = work {
        val infos = tasks.map { it.toInfo() }
        val log = saved.mapIndexed { index, new ->
            Attempt(index + 1L, new.time.toLocalDate(), new.task.id, new.task.module, new.task.topic, new.correct)
        }

        TaskPool(module, infos, log, disputes.toMap(), hidden.toSet(), parts)
    }

    override suspend fun readProgress(): LearningProgress = work {
        LearningProgress(openTopics, readPercents.toMap(), finishedTopics.toSet())
    }

    /** In another order than asked, as a database may do. */
    override suspend fun readTasks(ids: List<String>): List<Task> = work { tasks.filter { it.id in ids } }

    override suspend fun saveAttempt(attempt: NewAttempt): Long = work {
        saved += attempt
        saved.size.toLong()
    }

    override suspend fun dispute(attemptId: Long) = work {
        disputeCalls++
        disputes[attemptId] = Dispute.OPEN
    }

    override suspend fun hideTask(taskId: String) = work { hidden += taskId }

    override suspend fun openTopic(topicId: String) = work { openTopics += topicId }

    override suspend fun finishTopic(topicId: String) = work { finishedTopics += topicId }

    private suspend fun <T> work(action: () -> T): T {
        if (isSlow) {
            suspendCoroutine { waiting = it }
        }

        if (isBroken) throw IOException("No space left")

        return action()
    }
}
