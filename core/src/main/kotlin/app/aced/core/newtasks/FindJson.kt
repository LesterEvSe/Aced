package app.aced.core.newtasks

import app.aced.core.content.BadContentException
import app.aced.core.content.parseJson
import kotlinx.serialization.json.JsonElement

/**
 * Finds the JSON in the reply of a language model and ignores everything around it.
 * It begins with [start] and is the last one that [isWanted], because a model may write a draft first.
 */
internal fun findJson(text: String, start: Char, isWanted: (JsonElement) -> Boolean): JsonElement {
    var found: JsonElement? = null
    var firstMistake: BadContentException? = null
    var position = text.indexOf(start)

    while (position >= 0) {
        val end = findEnd(text, position)
        var next = position + 1

        try {
            val json = end?.let { parseJson(text.substring(position, it + 1)) }

            if (json != null && isWanted(json)) {
                found = json
                next = end + 1
            }
        } catch (mistake: BadContentException) {
            firstMistake = firstMistake ?: mistake
        }

        position = text.indexOf(start, next)
    }

    return found
        ?: throw firstMistake
        ?: BadContentException("There is no complete answer in this text. Copy the whole reply of the model")
}

/** The place of the bracket that closes the one at [start], or null if the text is cut off. */
private fun findEnd(text: String, start: Int): Int? {
    var depth = 0
    var isInString = false
    var position = start

    while (position < text.length) {
        val char = text[position]

        when {
            isInString && char == '\\' -> position++
            char == '"' -> isInString = !isInString
            isInString -> Unit
            char == '{' || char == '[' -> depth++
            char == '}' || char == ']' -> depth--
        }

        if (depth == 0) {
            return position
        }

        position++
    }

    return null
}
