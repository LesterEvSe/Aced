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

    /** All correct answers, the main one first. Never show them before the user answers. */
    fun correctAnswers(task: Task): List<String>

    fun isCorrect(task: Task, answer: String): Boolean = matchesAny(answer, correctAnswers(task))

    /** Only for an answer that is not correct. */
    fun explainWrong(task: Task, answer: String, module: ExamModule): WrongReason = WrongReason.NO_MATCH
}

/** A new format is added here. */
private val formats: List<TaskFormat> = listOf(ChoiceFormat, GapFormat, KwtFormat)

fun findFormat(id: String): TaskFormat? = formats.find { it.id == id }
