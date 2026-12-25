package app.aced.data

import androidx.room.withTransaction
import app.aced.core.content.Topic
import app.aced.core.newtasks.KnownSentences
import app.aced.core.newtasks.MOST_SENTENCES_TO_AVOID
import app.aced.core.newtasks.PastedTask
import app.aced.core.newtasks.TaskCheck
import app.aced.core.newtasks.TaskOrder
import app.aced.core.newtasks.TaskReply
import app.aced.core.newtasks.TopicText
import app.aced.core.newtasks.chooseAutoTopics
import app.aced.core.newtasks.readCheckingReply
import app.aced.core.newtasks.readTaskReply
import app.aced.core.newtasks.writeCheckingPrompt
import app.aced.core.newtasks.writeTaskPrompt
import kotlin.random.Random
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class PreparedOrder(
    /** Null if no chosen topic has theory. */
    val order: TaskOrder?,
    /** Chosen topics that are not in the order, because their theory must be imported first. */
    val withoutTheory: List<Topic>,
)

/**
 * Everything for the screen "New tasks", see section 4.4 of the plan. Only [add] changes something.
 * The prompts have text of the books: put them on the clipboard and never into a log.
 */
class NewTaskStore(
    private val database: AcedDatabase,
    private val learning: LearningStore,
    private val random: Random,
) {
    private val module = learning.module

    /** For the mode "Auto". Its formats are all of the exam. Empty if no topic is open. */
    suspend fun chooseTopics(): List<Topic> = chooseAutoTopics(learning.readOverview())

    suspend fun prepare(topicIds: List<String>, types: List<String>, count: Int): PreparedOrder {
        val theory = topicIds.map { learning.readTheory(it) }
        val (ready, missing) = theory.partition { it.sections.isNotEmpty() }

        val texts = ready.map { TopicText(it.topic, it.sections) }
        val order = if (texts.isEmpty()) null else TaskOrder(module, texts, types, count)

        return PreparedOrder(order, missing.map { it.topic })
    }

    /** Names other existing sentences every time, because there can be more than fit into a prompt. */
    suspend fun writePrompt(order: TaskOrder): String {
        val topics = order.topics.map { it.topic.id }
        val sentences = database.tasks().readSentences(module.id).filter { it.topic in topics }
        val toAvoid = sentences.shuffled(random).take(MOST_SENTENCES_TO_AVOID)

        return writeTaskPrompt(order, toAvoid.map { it.text })
    }

    /** Throws BadContentException if nothing of the reply can be used. */
    suspend fun readReply(reply: String, order: TaskOrder): TaskReply {
        val existing = readExistingSentences()

        return withContext(Dispatchers.Default) { readTaskReply(reply, order, existing, random) }
    }

    fun writeCheckPrompt(tasks: List<PastedTask>): String = writeCheckingPrompt(module, tasks)

    /** The key is the number of the task. Throws BadContentException if there are no answers in the reply. */
    suspend fun readCheck(reply: String, tasks: List<PastedTask>): Map<Int, TaskCheck> =
        withContext(Dispatchers.Default) { readCheckingReply(reply, tasks) }

    /** Gives the number of added tasks. A sentence that exists is left out, so a second tap adds nothing. */
    suspend fun add(tasks: List<PastedTask>): Int = database.withTransaction {
        val known = KnownSentences(readExistingSentences())
        val new = tasks.filter { !it.isRepeated && known.add(it.task.prompt) }

        database.tasks().add(new.map { it.task.toRow() })

        new.size
    }

    private suspend fun readExistingSentences(): List<String> =
        database.tasks().readSentences(module.id).map { it.text }
}
