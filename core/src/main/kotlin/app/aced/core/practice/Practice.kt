package app.aced.core.practice

import app.aced.core.content.Task
import app.aced.core.format.TaskFormat
import app.aced.core.format.findFormat
import app.aced.core.learning.Series
import app.aced.core.learning.TaskInfo
import app.aced.core.learning.TaskPool
import app.aced.core.learning.chooseDailySet
import java.time.ZonedDateTime
import kotlin.random.Random
import kotlin.time.TimeSource

/**
 * A running daily session or series. After every call the screen shows [state].
 *
 * If the store fails, a function throws and [state] stays the same, so the user can press again.
 * A call that does not fit [state], or that comes while another one is working, does nothing.
 * So a button that is pressed twice is safe. All calls must come from one thread.
 */
class Practice(
    private val request: PracticeRequest,
    private val store: PracticeStore,
    private val now: () -> ZonedDateTime,
    timeSource: TimeSource,
    private val random: Random,
) {
    var state: PracticeState = PracticeState.Starting
        private set

    private var tasks: List<Task> = emptyList()
    private var results: List<AnswerResult> = emptyList()
    private var series = (request as? PracticeRequest.OneTopic)?.let { Series(it.topic, it.type) }

    private val time = VisibleTime(timeSource)
    private var isWorking = false

    /** The app is on the screen. */
    fun onShow() = time.show()

    /** The app is not on the screen any more. */
    fun onHide() = time.hide()

    /** Starts the first set, or the next one after [PracticeState.SetDone]. */
    suspend fun startSet() = once {
        val canStart = when (val current = state) {
            PracticeState.Starting, PracticeState.NoTasks -> true
            is PracticeState.SetDone -> current.hasNextSet
            is PracticeState.Asking, is PracticeState.Answered -> false
        }

        if (!canStart) return@once

        tasks = chooseTasks()
        results = emptyList()

        if (tasks.isEmpty()) {
            state = PracticeState.NoTasks
        } else {
            ask()
        }
    }

    /** Saves the attempt, and only then shows the result. An empty answer does nothing. */
    suspend fun answer(text: String) = once {
        if (state !is PracticeState.Asking || text.isBlank()) return@once

        val task = tasks[results.size]
        val format = formatOf(task)
        val isCorrect = format.isCorrect(task, text)

        val attempt = NewAttempt(
            time = now(),
            task = task,
            mode = if (series == null) PracticeMode.DAILY else PracticeMode.SERIES,
            answer = text,
            correct = isCorrect,
            seconds = time.seconds(),
        )
        val attemptId = store.saveAttempt(attempt)

        val result = AnswerResult(
            attemptId = attemptId,
            taskId = task.id,
            question = format.question(task, store.module),
            answer = text,
            wrongReason = if (isCorrect) null else format.explainWrong(task, text, store.module),
            correctAnswers = format.correctAnswers(task),
            rule = task.rule,
            topic = task.topic,
            source = task.source,
            canDispute = !isCorrect && format.canDispute,
        )

        state = PracticeState.Answered(result, Progress(results.size + 1, tasks.size))
        results += result
    }

    /** "My answer is also correct". */
    suspend fun dispute() = once {
        val result = (state as? PracticeState.Answered)?.result ?: return@once

        if (!result.canDispute) return@once

        store.dispute(result.attemptId)
        change(result.copy(canDispute = false, isDisputed = true))
    }

    /** "This exercise is broken". */
    suspend fun hideTask() = once {
        val result = (state as? PracticeState.Answered)?.result ?: return@once

        if (result.isHidden) return@once

        store.hideTask(result.taskId)
        change(result.copy(canDispute = false, isHidden = true))
    }

    /** Shows the next task, or the result of the set after the last one. */
    suspend fun next() = once {
        if (state !is PracticeState.Answered) return@once

        if (results.size < tasks.size) {
            ask()
        } else {
            finishSet()
        }
    }

    private suspend fun chooseTasks(): List<Task> {
        val pool = store.readPool()
        val chosen = chooseSet(pool).map { it.id }
        val found = store.readTasks(chosen).associateBy { it.id }

        return chosen.mapNotNull { found[it] }
    }

    private suspend fun chooseSet(pool: TaskPool): List<TaskInfo> = when (request) {
        is PracticeRequest.OneTopic -> checkNotNull(series).chooseSet(pool, random)
        is PracticeRequest.Daily -> {
            val today = now().toLocalDate()

            chooseDailySet(request.size, store.readOpenTopics(), pool, today, random)
        }
    }

    private fun ask() {
        val task = tasks[results.size]
        val question = formatOf(task).question(task, store.module)

        time.restart()
        state = PracticeState.Asking(question, Progress(results.size + 1, tasks.size))
    }

    private fun change(result: AnswerResult) {
        results = results.dropLast(1) + result
        state = PracticeState.Answered(result, Progress(results.size, tasks.size))
    }

    private suspend fun finishSet() {
        val after = series?.let { finishSeriesSet(it) }
        val counted = results.filterNot { it.isHidden }
        val mistakes = counted.filterNot { it.isCorrect }
        val isEndless = request is PracticeRequest.Daily && request.isEndless

        series = after
        state = PracticeState.SetDone(
            correct = counted.size - mistakes.size,
            all = counted.size,
            mistakes = mistakes,
            hasNextSet = if (after == null) isEndless else !after.isComplete,
            isSeriesComplete = after?.isComplete ?: false,
            offersTheory = after?.offersTheory ?: false,
        )
    }

    private suspend fun finishSeriesSet(before: Series): Series {
        val set = tasks.map { TaskInfo(it.id, it.module, it.topic, it.type) }
        val answers = results.map { it.attemptId }.toSet()

        return before.afterSet(set, answers, store.readPool())
    }

    private fun formatOf(task: Task): TaskFormat = checkNotNull(findFormat(task.type))

    private suspend inline fun once(action: () -> Unit) {
        if (isWorking) return

        isWorking = true

        try {
            action()
        } finally {
            isWorking = false
        }
    }
}
