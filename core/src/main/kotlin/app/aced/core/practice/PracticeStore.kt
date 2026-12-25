package app.aced.core.practice

import app.aced.core.content.ExamModule
import app.aced.core.content.Task
import app.aced.core.learning.LearningProgress
import app.aced.core.learning.TaskPool
import java.time.ZonedDateTime

/** What a running practice reads and saves. Every function throws an exception if it fails. */
interface PracticeStore {
    val module: ExamModule

    /** The tasks and the log as they are now. */
    suspend fun readPool(): TaskPool

    /** The open topics, how much was read, and the finished topics. */
    suspend fun readProgress(): LearningProgress

    /** In any order, and without the tasks that do not exist. They have the answers that the user accepted. */
    suspend fun readTasks(ids: List<String>): List<Task>

    /** Returns the id of the attempt after it is saved. */
    suspend fun saveAttempt(attempt: NewAttempt): Long

    suspend fun dispute(attemptId: Long)

    suspend fun hideTask(taskId: String)

    /** The learning session has come to a topic that was closed. */
    suspend fun openTopic(topicId: String)

    /** The mixed set of this topic is finished. A second call changes nothing. */
    suspend fun finishTopic(topicId: String)
}

/** The [id] is saved with every attempt, so it must not change. */
enum class PracticeMode(val id: String) {
    /** The app chose the tasks. */
    DAILY("daily"),

    /** The user chose the topic. */
    SERIES("series"),
}

/** One answer that is not in the log yet. */
data class NewAttempt(
    /** Has the date on the phone too. */
    val time: ZonedDateTime,
    val task: Task,
    val mode: PracticeMode,
    /** As the user typed it. */
    val answer: String,
    val correct: Boolean,
    val seconds: Int,
)
