package app.aced.core.practice

import app.aced.core.content.Task
import app.aced.core.learning.LevelTestStatus
import app.aced.core.learning.SessionStep
import app.aced.core.learning.TaskInfo
import app.aced.core.learning.TestResult

/** What comes next in a practice. */
internal sealed interface Turn {
    /** [done] is the number of tasks that were solved before, in a test that goes on. */
    data class Solve(val tasks: List<Task>, val done: Int = 0) : Turn

    data class Read(val state: PracticeState.Reading) : Turn

    data object Nothing : Turn
}

/** What the end of a set shows besides the score. */
internal data class SetEnd(
    val hasNextSet: Boolean,
    val isSeriesComplete: Boolean = false,
    val offersTheory: Boolean = false,
    val step: SessionStep? = null,
    val nextStep: SessionStep? = null,
    val test: TestResult? = null,
    val levelTest: LevelTestStatus? = null,
)

/** Chooses the sets of one kind of practice. If the store fails, a call can be repeated. */
internal interface PracticeSets {
    val mode: PracticeMode

    suspend fun next(): Turn

    /** Called after the last answer of a set, and again after each dispute in its result. */
    suspend fun finish(tasks: List<Task>, results: List<AnswerResult>): SetEnd
}

/** The tasks in the order in which they were chosen. */
internal suspend fun PracticeStore.readChosen(chosen: List<TaskInfo>): List<Task> {
    if (chosen.isEmpty()) return emptyList()

    val ids = chosen.map { it.id }
    val found = readTasks(ids).associateBy { it.id }

    return ids.mapNotNull { found[it] }
}

internal fun solveOrNothing(tasks: List<Task>, done: Int = 0): Turn =
    if (tasks.isEmpty()) Turn.Nothing else Turn.Solve(tasks, done)
