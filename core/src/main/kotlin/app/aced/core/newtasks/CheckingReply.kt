package app.aced.core.newtasks

import app.aced.core.format.findFormat
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray

/** What the other model says about one task. */
data class TaskCheck(
    /** False if it gave no answer to this task. */
    val isSolved: Boolean,
    /** Its answers that the task does not accept. */
    val otherAnswers: List<String>,
    /** Why the task is unclear, or null. */
    val doubt: String?,
) {
    /** The two models do not fully agree, so the user must decide about the task. */
    val isMarked: Boolean get() = !isSolved || otherAnswers.isNotEmpty() || doubt != null
}

/**
 * Reads the reply to [writeCheckingPrompt]. The result has every one of [tasks] by its number.
 * Throws BadContentException if there is no list of answers in the reply.
 */
fun readCheckingReply(reply: String, tasks: List<PastedTask>): Map<Int, TaskCheck> {
    val list = findJson(reply, '[', ::isAnswerList).jsonArray
    val solutions = list.filterIsInstance<JsonObject>().groupBy(::readNumber)

    return tasks.associate { it.number to compare(it, solutions[it.number].orEmpty()) }
}

private fun isAnswerList(json: JsonElement): Boolean =
    json is JsonArray && json.any { it is JsonObject && "answers" in it }

/** The model may write the number as text or as a number. */
private fun readNumber(solution: JsonObject): Int? {
    val id = solution["id"] as? JsonPrimitive

    return id?.contentOrNull?.trim()?.toIntOrNull()
}

/** Normally there is one solution. If the model wrote several, all of them count. */
private fun compare(pasted: PastedTask, solutions: List<JsonObject>): TaskCheck {
    val format = checkNotNull(findFormat(pasted.task.type))
    val answers = solutions.flatMap(::readAnswers)
    val doubts = solutions.mapNotNull(::readDoubt)

    return TaskCheck(
        isSolved = answers.isNotEmpty(),
        otherAnswers = answers.filterNot { format.isCorrect(pasted.task, it) },
        doubt = doubts.joinToString(" ").ifEmpty { null },
    )
}

private fun readAnswers(solution: JsonObject): List<String> {
    val answers = solution["answers"] as? JsonArray ?: return emptyList()
    val texts = answers.filterIsInstance<JsonPrimitive>().mapNotNull { it.contentOrNull?.trim() }

    return texts.filter { it.isNotEmpty() }
}

/** An unexpected value is also a doubt: it is better to ask the user once too often. */
private fun readDoubt(solution: JsonObject): String? {
    val doubt = when (val value = solution["doubt"]) {
        null, JsonNull -> ""
        is JsonPrimitive -> value.content
        else -> value.toString()
    }

    return doubt.trim().ifEmpty { null }
}
