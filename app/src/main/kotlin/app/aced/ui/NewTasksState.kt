package app.aced.ui

import app.aced.core.newtasks.DEFAULT_TASK_COUNT
import app.aced.core.newtasks.PastedTask
import app.aced.core.newtasks.TaskCheck
import app.aced.core.newtasks.TaskReply

/** What the screen "New tasks" shows. */
data class NewTasksUi(
    val isAuto: Boolean = true,
    /** Only for "My choice". */
    val topics: Set<String> = emptySet(),
    /** Only for "My choice". */
    val types: Set<String> = emptySet(),
    val count: Int = DEFAULT_TASK_COUNT,
    val isBusy: Boolean = false,
    /** The tasks of the pasted reply, or null before a reply is pasted. */
    val reply: TaskReply? = null,
    /** What the other model says, by the number of the task. */
    val checks: Map<Int, TaskCheck> = emptyMap(),
    /** The numbers of the tasks that the user or the check switched off. */
    val off: Set<Int> = emptySet(),
    val notice: Notice? = null,
) {
    val canCopyPrompt: Boolean get() = isAuto || (topics.isNotEmpty() && types.isNotEmpty())

    /** A repeated task is never added, so it needs no check. */
    val newTasks: List<PastedTask> get() = reply?.tasks.orEmpty().filterNot { it.isRepeated }

    /** The tasks that "Add" takes. */
    val chosenTasks: List<PastedTask> get() = newTasks.filterNot { it.number in off }
}

/** The button below which a message stands. */
enum class Spot { PROMPT, REPLY, CHECK }

/** The result of the last press. */
sealed class Notice(val spot: Spot) {
    data class PromptCopied(val withoutTheory: List<String>) : Notice(Spot.PROMPT)
    data class NoTheory(val topics: List<String>, val at: Spot) : Notice(at)
    data class NoOpenTopic(val at: Spot) : Notice(at)
    data class EmptyClipboard(val at: Spot) : Notice(at)
    data class TooLong(val at: Spot) : Notice(at)

    /** Nothing of the reply can be used. The reason comes from :core. */
    data class BadReply(val reason: String, val at: Spot) : Notice(at)

    data object CheckCopied : Notice(Spot.CHECK)
    data class Added(val count: Int) : Notice(Spot.REPLY)
    data class Failed(val at: Spot) : Notice(at)
}
