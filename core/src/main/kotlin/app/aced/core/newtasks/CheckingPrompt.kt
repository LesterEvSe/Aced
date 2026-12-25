package app.aced.core.newtasks

import app.aced.core.content.ExamModule
import app.aced.core.content.JsonFields
import app.aced.core.format.findFormat
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

private val START = """
    You are a strict Cambridge examiner solving a test. You do not get the answers, and some tasks may be bad.

    For each task give:
    - "id"
    - "answers": every answer that is fully correct in standard British English, the best one first
    - "doubt": empty, or one sentence on why the task is unclear, has several meanings or is not natural English

    Do not guess what the author wanted. If two answers are correct, list both.
    Reply with one JSON list only.
""".trimIndent()

private val readableJson = Json { prettyPrint = true }

/** Prompt 2 of docs/task-guide.md: another model solves the tasks and does not see the answers. */
fun writeCheckingPrompt(module: ExamModule, tasks: List<PastedTask>): String {
    val types = tasks.map { it.task.type }.distinct()
    val formats = types.map { type -> "In a \"$type\" task:\n${findGuide(type, module).solvingRules}" }

    val hidden = JsonArray(tasks.map { hideAnswer(it, module) })
    val list = readableJson.encodeToString(JsonArray.serializer(), hidden)

    return (listOf(START) + formats + "TASKS\n$list").joinToString("\n\n")
}

/** Only fields that are allowed, so a new field of a format cannot give the answer away. */
private fun hideAnswer(pasted: PastedTask, module: ExamModule): JsonObject {
    val task = pasted.task
    val shown = findGuide(task.type, module).shownFields

    // The id is a number, because a name could tell the topic.
    val common = mapOf(
        "id" to JsonPrimitive(pasted.number.toString()),
        "type" to JsonPrimitive(task.type),
        "prompt" to JsonPrimitive(task.prompt),
    )

    return JsonObject(common + JsonFields(task.details).only(shown))
}

private fun findGuide(type: String, module: ExamModule) = checkNotNull(findFormat(type)).guide(module)
