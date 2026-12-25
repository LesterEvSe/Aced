package app.aced.core.newtasks

import app.aced.core.content.BadContentException
import app.aced.core.content.ContentReader
import app.aced.core.content.ExamModules
import app.aced.core.content.JsonFields
import app.aced.core.content.Rejected
import app.aced.core.content.TASKS
import app.aced.core.content.THEORY
import app.aced.core.content.Task
import app.aced.core.content.findId
import kotlin.random.Random
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonObject

/** A task from the reply of a language model. It is not in the database yet. */
data class PastedTask(
    /** From 1. The checking prompt uses it instead of the id, so it stays when other tasks are removed. */
    val number: Int,
    val task: Task,
    /** The same sentence exists already, so this task is never added. */
    val isRepeated: Boolean,
)

data class TaskReply(val tasks: List<PastedTask>, val rejected: List<Rejected>)

/**
 * Reads the reply to [writeTaskPrompt]. Every task is checked on its own, like in an import.
 * Throws [BadContentException] if nothing of the reply can be used.
 */
fun readTaskReply(reply: String, order: TaskOrder, existingSentences: List<String>, random: Random): TaskReply {
    val json = findJson(reply, '{') { it is JsonObject && TASKS in it }.jsonObject
    val fields = JsonFields(json)

    // An imported file may have both, but theory comes only from books and never from a model.
    if (fields.has(THEORY)) {
        throw BadContentException("The reply has both tasks and theory. Ask only for tasks")
    }

    val items = fields.list(TASKS)

    // The model may invent an id that exists, and an import would replace that task.
    val newIds = items.map { newTaskId(random) }
    val prepared = items.zip(newIds, ::prepareTask)
    val file = JsonObject(json + (TASKS to JsonArray(prepared)))

    val onlyThisExam = ExamModules { id -> order.module.takeIf { it.id == id } }
    val content = ContentReader(onlyThisExam).read(file.toString().encodeToByteArray())

    // The user knows only the ids that are written in the reply.
    val shownNames = newIds.indices.associate { newIds[it] to (findId(items[it], "id") ?: "#${it + 1}") }
    val broken = content.rejected.map { it.copy(name = shownNames[it.name] ?: it.name) }

    val (allowed, others) = content.tasks.partition { explainNotAllowed(it, order) == null }
    val notAllowed = others.map { Rejected(shownNames.getValue(it.id), explainNotAllowed(it, order).orEmpty()) }

    return TaskReply(markRepeated(allowed, order, existingSentences), broken + notAllowed)
}

private fun newTaskId(random: Random): String = "generated-" + random.nextLong().toULong().toString(radix = 36)

/** Something that is not an object stays as it is, and the import check rejects it. */
private fun prepareTask(item: JsonElement, newId: String): JsonElement {
    val task = item as? JsonObject ?: return item

    val ours = mapOf(
        "id" to JsonPrimitive(newId),
        "origin" to JsonPrimitive("generated"),
    )

    return JsonObject(task - "copied_from" + ours)
}

private fun explainNotAllowed(task: Task, order: TaskOrder): String? = when {
    task.type !in order.types -> "The prompt did not ask for the format \"${task.type}\""
    order.topics.none { it.topic.id == task.topic } -> "The prompt did not ask for the topic \"${task.topic}\""
    !order.allows(task.topic, task.source) -> "The source \"${task.source}\" is not in the prompt for this topic"
    task.textGap != null -> "The prompt did not ask for a task with a longer text"
    else -> null
}

private fun markRepeated(tasks: List<Task>, order: TaskOrder, existingSentences: List<String>): List<PastedTask> {
    // The examples are here for a model that copies them, and for a user who pastes the prompt by mistake.
    val examples = order.guides.values.map { JsonFields(it.example).text("prompt") }
    val known = KnownSentences(existingSentences + examples)

    return tasks.mapIndexed { index, task ->
        val isNew = known.add(task.prompt)

        PastedTask(index + 1, task, isRepeated = !isNew)
    }
}
