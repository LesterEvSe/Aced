package app.aced.core.format

import app.aced.core.content.JsonFields
import app.aced.core.content.Task
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

private const val ACCEPTED = "accepted"

/** The task with more correct answers: those that the user accepted after a dispute. */
fun Task.withUserAnswers(answers: List<String>): Task {
    if (ACCEPTED !in details) return this

    val accepted = JsonFields(details).texts(ACCEPTED).toMutableList()

    for (answer in answers) {
        if (!matchesAny(answer, accepted)) {
            accepted += joinSpaces(answer)
        }
    }

    val json = JsonArray(accepted.map(::JsonPrimitive))

    return copy(details = JsonObject(details + (ACCEPTED to json)))
}
