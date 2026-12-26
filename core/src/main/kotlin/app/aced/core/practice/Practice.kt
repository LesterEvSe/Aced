package app.aced.core.practice

import app.aced.core.content.Task
import app.aced.core.format.TaskFormat
import app.aced.core.format.findFormat
import java.time.ZonedDateTime
import kotlin.random.Random
import kotlin.time.TimeSource

/**
 * A running learning session, daily session, series or test. After every call the screen shows [state].
 *
 * If the store fails, a function throws and [state] stays the same, so the user can press again.
 * A call that does not fit [state], or that comes while another one is working, does nothing.
 * So a button that is pressed twice is safe. All calls must come from one thread.
 */
class Practice(
    request: PracticeRequest,
    private val store: PracticeStore,
    private val now: () -> ZonedDateTime,
    timeSource: TimeSource,
    random: Random,
) {
    var state: PracticeState = PracticeState.Starting
        private set

    private var tasks: List<Task> = emptyList()
    private var results: List<AnswerResult> = emptyList()

    /** Only in a level test that goes on: its answers from the last time. */
    private var doneBefore = 0

    private val sets: PracticeSets = when (request) {
        is PracticeRequest.Daily -> DailySets(request, store, now, random)
        is PracticeRequest.OneTopic -> SeriesSets(request, store, random)
        PracticeRequest.Learning -> SessionSets(store, now, random)
        PracticeRequest.LevelTest -> LevelTestSets(store, random)
        is PracticeRequest.Test -> TestSets(request, store, now, random)
    }

    private val time = VisibleTime(timeSource)
    private var isWorking = false

    /** The app is on the screen. */
    fun onShow() = time.show()

    /** The app is not on the screen any more. */
    fun onHide() = time.hide()

    /** Starts the first set or step, or the next one after [PracticeState.SetDone] or [PracticeState.Reading]. */
    suspend fun startSet() = once {
        val canStart = when (val current = state) {
            PracticeState.Starting, PracticeState.NoTasks -> true
            is PracticeState.SetDone -> current.hasNextSet
            is PracticeState.Reading -> current.nextStep != null
            is PracticeState.Asking, is PracticeState.Answered -> false
        }

        if (!canStart) return@once

        when (val turn = sets.next()) {
            Turn.Nothing -> state = PracticeState.NoTasks
            is Turn.Read -> state = turn.state
            is Turn.Solve -> {
                tasks = turn.tasks
                doneBefore = turn.done
                results = emptyList()
                ask()
            }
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
            mode = sets.mode,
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

        state = PracticeState.Answered(result, progress(results.size + 1))
        results += result
    }

    /** "My answer is also correct", right after the answer. */
    suspend fun dispute() = once {
        val result = (state as? PracticeState.Answered)?.result ?: return@once

        if (!result.canDispute) return@once

        store.dispute(result.attemptId)
        change(result.markDisputed())
    }

    /**
     * "My answer is also correct" for one of the mistakes in [PracticeState.SetDone].
     * The answer leaves the score, and the end of the set is calculated again without it.
     */
    suspend fun dispute(attemptId: Long) = once {
        if (state !is PracticeState.SetDone) return@once

        val mistake = results.find { it.attemptId == attemptId } ?: return@once

        if (!mistake.canDispute) return@once

        store.dispute(attemptId)

        val changed = results.map { if (it.attemptId == attemptId) it.markDisputed() else it }

        finishSet(changed)
        results = changed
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
            finishSet(results)
        }
    }

    private fun ask() {
        val task = tasks[results.size]
        val question = formatOf(task).question(task, store.module)

        time.restart()
        state = PracticeState.Asking(question, progress(results.size + 1))
    }

    private fun change(result: AnswerResult) {
        results = results.dropLast(1) + result
        state = PracticeState.Answered(result, progress(results.size))
    }

    private suspend fun finishSet(results: List<AnswerResult>) {
        val end = sets.finish(tasks, results)
        val visible = results.filterNot { it.isHidden }
        val counted = visible.filterNot { it.isDisputed }

        state = PracticeState.SetDone(
            correct = counted.count { it.isCorrect },
            all = counted.size,
            mistakes = visible.filterNot { it.isCorrect },
            hasNextSet = end.hasNextSet,
            isSeriesComplete = end.isSeriesComplete,
            offersTheory = end.offersTheory,
            step = end.step,
            nextStep = end.nextStep,
            test = end.test,
            levelTest = end.levelTest,
        )
    }

    private fun progress(number: Int) = Progress(doneBefore + number, doneBefore + tasks.size)

    private fun AnswerResult.markDisputed() = copy(canDispute = false, isDisputed = true)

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
