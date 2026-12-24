package app.aced.core.format

import app.aced.core.content.BadContentException
import app.aced.core.content.ExamModule
import app.aced.core.content.Task

/** One kind of task, for example "gap". */
interface TaskFormat {
    /** The value of "type" in a task file. */
    val id: String

    /** The fields of a task file that only this format uses. They are kept in [Task.details]. */
    val fields: Set<String>

    /** Throws [BadContentException] with the reason if the task breaks the rules of this format. */
    fun check(task: Task, module: ExamModule)
}

/** A new format is added here. */
private val formats: List<TaskFormat> = listOf(ChoiceFormat, GapFormat, KwtFormat)

fun findFormat(id: String): TaskFormat? = formats.find { it.id == id }
