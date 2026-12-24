package app.aced.core.content

import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.intOrNull

/** Reads the fields of one JSON object. If a field is wrong, the exception names it. */
class JsonFields(private val json: JsonObject) {
    fun has(name: String): Boolean = find(name) != null

    fun text(name: String): String = optionalText(name) ?: throw missing(name)

    fun optionalText(name: String): String? {
        val value = find(name) ?: return null

        return readText(name, value)
    }

    fun number(name: String): Int {
        val value = required(name) as? JsonPrimitive
        val isText = value == null || value.isString

        return value?.intOrNull?.takeUnless { isText }
            ?: throw BadContentException("\"$name\" is not a whole number")
    }

    fun decimal(name: String): Double {
        val value = required(name) as? JsonPrimitive
        val isText = value == null || value.isString

        return value?.doubleOrNull?.takeUnless { isText }
            ?: throw BadContentException("\"$name\" is not a number")
    }

    fun list(name: String): JsonArray =
        required(name) as? JsonArray ?: throw BadContentException("\"$name\" is not a list")

    fun optionalList(name: String): JsonArray = if (has(name)) list(name) else JsonArray(emptyList())

    /** A list with at least one text in it. */
    fun texts(name: String): List<String> {
        val texts = list(name).map { readText(name, it) }

        if (texts.isEmpty()) {
            throw BadContentException("\"$name\" is empty")
        }

        return texts
    }

    fun fields(name: String): JsonFields = JsonFields(asObject(required(name), "\"$name\""))

    /** A new object with only these fields. */
    fun only(names: Set<String>): JsonObject = JsonObject(json.filterKeys { it in names })

    private fun required(name: String): JsonElement = find(name) ?: throw missing(name)

    private fun find(name: String): JsonElement? = json[name].takeUnless { it is JsonNull }

    private fun readText(name: String, value: JsonElement): String {
        if (value !is JsonPrimitive || !value.isString) {
            throw BadContentException("\"$name\" is not text")
        }

        if (value.content.isBlank()) {
            throw BadContentException("\"$name\" is empty")
        }

        return value.content
    }

    private fun missing(name: String) = BadContentException("\"$name\" is missing")
}

internal fun asObject(json: JsonElement, name: String): JsonObject =
    json as? JsonObject ?: throw BadContentException("$name is not a JSON object")
