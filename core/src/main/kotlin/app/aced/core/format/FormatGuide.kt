package app.aced.core.format

import kotlinx.serialization.json.JsonObject

/** What a language model must know about a format to write or to solve its tasks. */
class FormatGuide(
    /** How a task is written, see docs/task-guide.md. */
    val makingRules: String,
    /** What an answer to a task looks like. */
    val solvingRules: String,
    /** The fields of this format that a solver may see. "prompt" is always shown. */
    val shownFields: Set<String>,
    /** A correct task. The fields that depend on the topic are missing. */
    val example: JsonObject,
)
