package app.aced.core.content

import kotlinx.serialization.json.JsonObject

/** One task that follows the task guide. */
data class Task(
    val id: String,
    val module: String,
    val topic: String,
    val type: String,
    val prompt: String,
    /** Only for a gap in a longer text. */
    val textGap: TextGap?,
    val rule: String,
    val source: String,
    val origin: String,
    val copiedFrom: String?,
    /** The fields that only this format has, for example "accepted". They are written as in the file. */
    val details: JsonObject,
)

/** A marker {{n}} in a text. Every task has its own copy of the text, so it never depends on another file. */
data class TextGap(val text: TaskText, val number: Int)

data class TaskText(val id: String, val title: String?, val text: String)
