package app.aced.core.content

import kotlinx.serialization.json.JsonArray

/** The "contexts" of a task file: texts with several gaps. */
internal class TaskTexts(contexts: JsonArray) {
    private val items = readEach(contexts, "id", ::readText)
    private val texts = items.good.associateBy { it.id }
    private val reasons = items.rejected.associate { it.name to it.reason }

    /** The gap that a task names, or null if the task has no text. */
    fun findGap(task: JsonFields): TextGap? {
        val hasText = task.has("context_id")

        if (hasText != task.has("gap_no")) {
            throw BadContentException("\"context_id\" and \"gap_no\" must be used together")
        }

        if (!hasText) {
            return null
        }

        val text = find(task.text("context_id"))
        val number = task.number("gap_no")
        val markers = text.text.split("{{$number}}").size - 1

        if (markers != 1) {
            throw BadContentException("The text \"${text.id}\" must have {{$number}} once, but has it $markers times")
        }

        return TextGap(text, number)
    }

    private fun find(id: String): TaskText {
        val reason = reasons[id]

        if (reason != null) {
            throw BadContentException("The text \"$id\" is broken: $reason")
        }

        return texts[id] ?: throw BadContentException("The text \"$id\" is unknown")
    }

    private fun readText(context: JsonFields) = TaskText(
        id = context.id("id"),
        title = context.optionalText("title"),
        text = context.text("text"),
    )
}
