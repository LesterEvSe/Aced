package app.aced.data

import androidx.room.withTransaction
import app.aced.core.content.ExamModule
import app.aced.core.content.Task
import app.aced.core.content.findPlace
import app.aced.core.content.partWithoutTheory
import app.aced.core.format.findFormat
import app.aced.core.format.withUserAnswers
import app.aced.core.learning.ALL_READ
import app.aced.core.learning.DailyGoals
import app.aced.core.learning.Dispute
import app.aced.core.learning.LearningProgress
import app.aced.core.learning.LevelTest
import app.aced.core.learning.Overview
import app.aced.core.learning.PartKey
import app.aced.core.learning.SavedTest
import app.aced.core.learning.Statistics
import app.aced.core.learning.TaskPool
import app.aced.core.learning.TopicsAndParts
import app.aced.core.learning.readOverview
import app.aced.core.learning.readStatistics
import app.aced.core.practice.NewAttempt
import app.aced.core.practice.PracticeStore
import java.time.LocalDate
import java.time.ZonedDateTime
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private const val EXPLAINED_TYPES = "explained_types"
private const val SEPARATOR = ","

/**
 * Everything that the screens read and change, except the import and a running practice.
 * Nothing here watches the database: a screen reads again when it is shown and after a change.
 */
class LearningStore(
    private val database: AcedDatabase,
    override val module: ExamModule,
    /** Called before the tasks are read, so the first screen already has the tasks of the app. */
    private val loadBank: suspend () -> Unit = {},
    private val now: () -> ZonedDateTime,
) : PracticeStore {
    private val decisions = database.decisions()
    private val progress = database.progress()
    private val saved = SavedProgress(decisions, module.id)
    private val newContent = NewContent(database)
    private val retiredTasks = RetiredTasks(decisions)
    private val partsCache = PartsCache(module)

    /** For Today, Topics and the parts of a topic. It is true only for today, so read it again when the app is shown. */
    suspend fun readOverview(): Overview {
        val pool = readPool()
        val progress = readProgress()
        val goals = readGoals()
        val today = now().toLocalDate()

        return withContext(Dispatchers.Default) { readOverview(pool, progress, goals, today) }
    }

    /** Like the overview, true only for today. */
    suspend fun readStatistics(): Statistics {
        val pool = readPool()
        val goals = readGoals()
        val today = now().toLocalDate()

        return withContext(Dispatchers.Default) { readStatistics(pool, goals, today) }
    }

    suspend fun readTheory(topicId: String): TopicTheory {
        val topic = module.topics.first { it.id == topicId }
        val page = database.theory().find(module.id, topicId)

        return TopicTheory(
            topic = topic,
            sections = page?.readSections().orEmpty(),
            parts = page?.readParts(topic.name) ?: listOf(partWithoutTheory(topic)),
            places = topic.sources.map(module::findPlace),
        )
    }

    /**
     * Where the user is in the text of a part, from 0 to 100. It goes down when the user goes back.
     * At 100 the part counts as started.
     */
    suspend fun saveReading(topicId: String, partId: String, percent: Int) {
        require(percent in 0..ALL_READ) { "The percentage must be from 0 to $ALL_READ" }

        progress.saveReading(ReadingRow(module.id, topicId, partId, percent))
    }

    /** The formats that were explained to the user already, for example "kwt". */
    suspend fun readExplainedTypes(): Set<String> {
        val saved = decisions.readSetting(EXPLAINED_TYPES).orEmpty()

        return saved.split(SEPARATOR).filter { it.isNotEmpty() }.toSet()
    }

    suspend fun saveExplainedType(type: String) = database.withTransaction {
        val types = readExplainedTypes() + type

        decisions.saveSetting(SettingRow(EXPLAINED_TYPES, types.joinToString(SEPARATOR)))
    }

    /** The user marks the theory of these parts as completed, or takes the mark back. */
    suspend fun setTheoryDone(topicId: String, partIds: Set<String>, isDone: Boolean) = database.withTransaction {
        val changed = partIds.map { PartKey(topicId, it) }.toSet()
        val before = saved.readTheoryDone()

        saved.saveTheoryDone(if (isDone) before + changed else before - changed)
    }

    /** The user has opened the list of parts of a topic, or some of its parts. Their mark "New" goes away. */
    suspend fun markOpened(topicId: String, partIds: Set<String> = emptySet()) = database.withTransaction {
        val parts = partIds.map { PartKey(topicId, it) }.toSet()

        newContent.removeMarks(module.id, TopicsAndParts(setOf(topicId), parts))
    }

    /** Today does not offer the level test any more. Its answers until now still count. */
    suspend fun declineLevelTest() = database.withTransaction {
        val test = saved.readLevelTest() ?: LevelTest.DECLINED_AT_ONCE

        saved.saveLevelTest(test.copy(isDeclined = true))
    }

    /** The next level test starts from the beginning. The old answers stay in the log, but not in its result. */
    suspend fun restartLevelTest() = saved.removeLevelTest()

    suspend fun setTopicOpen(topicId: String, isOpen: Boolean) = database.withTransaction {
        openTopicsAtFirstStart()
        decisions.saveSwitches(listOf(TopicSwitchRow(module.id, topicId, isOpen)))
    }

    /** The goal of today. */
    suspend fun readDailyGoal(): Int = readGoals().goalOf(now().toLocalDate())

    /** Counts from today. Old days keep the goal that they had. */
    suspend fun setDailyGoal(goal: Int) {
        require(goal > 0) { "The goal must be at least 1" }

        val today = now().toLocalDate()
        decisions.saveDailyGoal(DailyGoalRow(today.toString(), goal))
    }

    /** The disputes that the user has not decided yet, the oldest first. */
    suspend fun readOpenDisputes(): List<OpenDispute> = database.withTransaction {
        val attempts = decisions.readOpenDisputes()
        val tasks = findTasks(attempts.map { it.taskId })

        attempts.mapNotNull { attempt -> tasks[attempt.taskId]?.let { showDispute(attempt, it) } }
    }

    /** The attempt counts as correct, and the answer is correct from now on. */
    suspend fun acceptDispute(attemptId: Long) = decisions.decideDispute(attemptId, Dispute.ACCEPTED)

    /** The attempt counts as wrong. */
    suspend fun rejectDispute(attemptId: Long) = decisions.decideDispute(attemptId, Dispute.REJECTED)

    /** The newest first. */
    suspend fun readHiddenTasks(): List<HiddenTask> = database.withTransaction {
        val hidden = decisions.readHiddenTasks().map { it.taskId }
        val tasks = findTasks(hidden)

        hidden.mapNotNull { id -> tasks[id]?.let(::showHidden) }
    }

    /** Undoes [hideTask]. The attempts at the task count again. */
    suspend fun showTask(taskId: String) = decisions.showTask(taskId)

    override suspend fun readPool(): TaskPool {
        loadBank()

        val tasks = database.tasks().readInfos(module.id)
        val rows = database.attempts().readAll()
        val disputes = decisions.readDisputes().associate { it.attemptId to it.state }
        val hidden = decisions.readHiddenTasks().map { it.taskId }.toSet()
        val retired = retiredTasks.read(module.id)
        val theory = database.theory().readAll(module.id)

        // A long log is also turned into attempts outside the main thread.
        return withContext(Dispatchers.Default) {
            val log = rows.map { it.toAttempt() }

            TaskPool(module, tasks, log, disputes, hidden, partsCache.readParts(theory), retired)
        }
    }

    suspend fun readOpenTopics(): Set<String> = database.withTransaction {
        openTopicsAtFirstStart()

        val open = decisions.readSwitches(module.id).filter { it.isOpen }
        open.map { it.topic }.toSet()
    }

    override suspend fun readProgress(): LearningProgress = database.withTransaction {
        val reading = progress.readReading(module.id)

        LearningProgress(
            openTopics = readOpenTopics(),
            readPercents = reading.associate { PartKey(it.topic, it.part) to it.percent },
            finishedTopics = progress.readFinishedTopics(module.id).toSet(),
            theoryDone = saved.readTheoryDone(),
            levelTest = saved.readLevelTest(),
            tests = saved.readTests(),
            newContent = newContent.read(module.id),
        )
    }

    override suspend fun openTopic(topicId: String) = setTopicOpen(topicId, isOpen = true)

    override suspend fun saveTest(test: SavedTest) = database.withTransaction { saved.addTest(test) }

    override suspend fun saveLevelTest(test: LevelTest) = saved.saveLevelTest(test)

    override suspend fun readTasks(ids: List<String>): List<Task> = database.withTransaction {
        val accepted = decisions.readAcceptedAnswers(ids).groupBy({ it.taskId }, { it.answer })
        val tasks = findTasks(ids).values

        tasks.map { it.withUserAnswers(accepted[it.id].orEmpty()) }
    }

    override suspend fun saveAttempt(attempt: NewAttempt): Long = database.attempts().add(attempt.toRow())

    override suspend fun dispute(attemptId: Long) =
        decisions.addDispute(DisputeRow(attemptId, Dispute.OPEN, currentMillis()))

    override suspend fun hideTask(taskId: String) = decisions.hideTask(HiddenTaskRow(taskId, currentMillis()))

    /** Later the user decides, so topics that come with an update of the app stay closed. */
    private suspend fun openTopicsAtFirstStart() {
        if (decisions.readSwitches(module.id).isNotEmpty()) return

        val switches = module.topics.map { TopicSwitchRow(module.id, it.id, it.id in module.openAtStart) }
        decisions.saveSwitches(switches)
    }

    private suspend fun readGoals(): DailyGoals {
        val rows = decisions.readDailyGoals()

        return DailyGoals(rows.associate { LocalDate.parse(it.fromDate) to it.goal })
    }

    private suspend fun findTasks(ids: List<String>): Map<String, Task> {
        val rows = ids.distinct().mapNotNull { database.tasks().find(it) }

        return rows.map { it.toTask() }.associateBy { it.id }
    }

    private fun showDispute(attempt: AttemptRow, task: Task): OpenDispute {
        val format = checkNotNull(findFormat(task.type))

        return OpenDispute(
            attemptId = attempt.id,
            question = format.question(task, module),
            answer = attempt.answer,
            correctAnswers = format.correctAnswers(task),
            rule = task.rule,
        )
    }

    private fun showHidden(task: Task): HiddenTask {
        val format = checkNotNull(findFormat(task.type))

        return HiddenTask(task.id, format.question(task, module))
    }

    private fun currentMillis(): Long = now().toInstant().toEpochMilli()
}
