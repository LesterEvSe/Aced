package app.aced.core.content

import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

/** A task or theory page that was not imported. [name] is its id, or its place in the file, for example "#3". */
data class Rejected(val name: String, val reason: String)

internal class ReadItems<T>(val good: List<T>, val rejected: List<Rejected>)

/** Reads every item on its own, so that a broken one does not stop the others. */
internal fun <T> readEach(items: JsonArray, idField: String, read: (JsonFields) -> T): ReadItems<T> {
    val repeatedIds = findRepeated(items, idField)
    val good = mutableListOf<T>()
    val rejected = mutableListOf<Rejected>()

    for ((index, item) in items.withIndex()) {
        val id = findId(item, idField)

        try {
            // Nobody can know which of them is meant, so none of them is imported.
            if (id in repeatedIds) {
                throw BadContentException("\"$idField\" repeats in this file")
            }

            good += read(JsonFields(asObject(item, "This")))
        } catch (error: BadContentException) {
            rejected += Rejected(id ?: "#${index + 1}", error.reason)
        }
    }

    return ReadItems(good, rejected)
}

private fun findRepeated(items: JsonArray, idField: String): Set<String> {
    val ids = items.mapNotNull { findId(it, idField) }
    val counts = ids.groupingBy { it }.eachCount()

    return counts.filterValues { it > 1 }.keys
}

internal fun findId(item: JsonElement, idField: String): String? {
    val id = (item as? JsonObject)?.get(idField) as? JsonPrimitive

    return id?.takeIf { it.isString && it.content.isNotBlank() }?.content
}
