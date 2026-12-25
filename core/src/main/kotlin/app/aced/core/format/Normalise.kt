package app.aced.core.format

private val END_MARKS = charArrayOf('.', '!', '?', ' ')

/** The order matters: "won't" must be found before the general "n't". */
private val CONTRACTIONS = listOf(
    Regex("\\bwon't\\b") to "will not",
    Regex("\\bcan't\\b") to "cannot",
    Regex("\\bcan not\\b") to "cannot",
    Regex("\\bshan't\\b") to "shall not",
    Regex("n't\\b") to " not",
    Regex("'re\\b") to " are",
    Regex("'ve\\b") to " have",
    Regex("'ll\\b") to " will",
    Regex("\\bi'm\\b") to "i am",
)

/**
 * Two answers are equal if they are the same after this.
 * 'd and 's stay as they are, because they have two meanings: "I had" or "I would".
 */
internal fun normalise(answer: String): String {
    var text = joinSpaces(straightenApostrophes(answer)).lowercase().trimEnd(*END_MARKS)

    for ((short, full) in CONTRACTIONS) {
        text = text.replace(short, full)
    }

    // "'ll go" is " will go" now.
    return text.trimStart()
}

internal fun matchesAny(answer: String, accepted: List<String>): Boolean {
    val wanted = normalise(answer)

    return accepted.any { normalise(it) == wanted }
}
