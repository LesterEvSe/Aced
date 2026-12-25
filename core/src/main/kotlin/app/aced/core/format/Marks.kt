package app.aced.core.format

import app.aced.core.content.BadContentException

internal const val GAP = "____"

// [[words]], with at least one character that is not a space
private val MISTAKE = Regex("""\[\[[^\[\]]*[^\[\]\s][^\[\]]*]]""")

/** The text has one ____ and nothing else that marks a place. */
internal fun checkOneGap(text: String, field: String) {
    val rest = text.replaceFirst(GAP, "")

    if (rest == text || hasMarks(rest)) {
        throw BadContentException("\"$field\" must have exactly one $GAP")
    }
}

/** The text has one ____ or one [[mistake]]. */
internal fun checkOneGapOrMistake(text: String, field: String) {
    val rest = text.replaceFirst(MISTAKE, "")
    val hasOneMistake = rest != text && !hasMarks(rest)

    if (hasOneMistake) {
        return
    }

    if ("[[" in text || "]]" in text) {
        throw BadContentException("\"$field\" must have exactly one $GAP or one [[...]]")
    }

    checkOneGap(text, field)
}

internal fun checkNoMarks(text: String, field: String) {
    if (hasMarks(text)) {
        throw BadContentException("\"$field\" must not have $GAP or [[...]] here")
    }
}

private fun hasMarks(text: String): Boolean = "_" in text || "[[" in text || "]]" in text
