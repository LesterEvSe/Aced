package app.aced.core.content

import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

/** Writes one file that [ContentReader] reads again without a loss. All items belong to this [module]. */
fun writeContent(
    module: String,
    tasks: List<Task>,
    pages: List<TheoryPage>,
    retired: Set<String> = emptySet(),
): String {
    val file = buildJsonObject {
        put("schema", SCHEMA)
        put("module", module)

        if (pages.isNotEmpty()) {
            put(THEORY, JsonArray(pages.map(::writePage)))
        }

        if (tasks.isNotEmpty()) {
            val textIds = nameTexts(tasks)

            put("bank_id", "shared")
            put("made_by", "Shared from Aced")
            put("checked_by", JsonArray(emptyList()))
            put("contexts", JsonArray(textIds.map { (text, id) -> writeText(text, id) }))
            put(TASKS, JsonArray(tasks.map { writeTask(it, textIds) }))
        }

        if (retired.isNotEmpty()) {
            put(RETIRED, JsonArray(retired.sorted().map(::JsonPrimitive)))
        }
    }

    return file.toString()
}

/** Tasks from two files can have different texts with one id. In one file every text needs its own id. */
private fun nameTexts(tasks: List<Task>): Map<TaskText, String> {
    val texts = tasks.mapNotNull { it.textGap?.text }.distinct()
    val used = texts.map { it.id }.toMutableSet()
    val named = mutableSetOf<String>()

    return texts.associateWith { text ->
        if (named.add(text.id)) {
            text.id
        } else {
            generateSequence(2) { it + 1 }.map { "${text.id}-$it" }.first(used::add)
        }
    }
}

private fun writePage(page: TheoryPage) = buildJsonObject {
    put("topic", page.topic)
    page.parts?.let { put("parts", it) }
    put("sections", page.sections)
}

private fun writeText(text: TaskText, id: String) = buildJsonObject {
    put("id", id)
    text.title?.let { put("title", it) }
    put("text", text.text)
}

private fun writeTask(task: Task, textIds: Map<TaskText, String>): JsonObject = buildJsonObject {
    put("id", task.id)
    put("topic", task.topic)
    put("type", task.type)

    task.textGap?.let { gap ->
        put("context_id", textIds.getValue(gap.text))
        put("gap_no", gap.number)
    }

    put("prompt", task.prompt)
    task.details.forEach { (name, value) -> put(name, value) }
    put("rule", task.rule)
    put("source", task.source)
    put("origin", task.origin)
    task.copiedFrom?.let { put("copied_from", it) }
}
