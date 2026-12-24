package app.aced.core.format

private val SPACES = Regex("[\\s\\u00A0]+")
private val CONTRACTED_ENDINGS = listOf("n't", "'re", "'ve", "'ll", "'d", "'m")

// After any other word, 's is a possessive: "Jim's room".
private val WORDS_BEFORE_IS = setOf(
    "he", "she", "it",
    "that", "there", "here", "what", "who", "where", "how", "let",
)

/** Counts words as in the exam: "didn't" is two words, but "can't" is one, because it means "cannot". */
internal fun countWords(text: String): Int = splitWords(text).sumOf(::countParts)

/** True if [text] has [word] unchanged. "Haven't" does not have the word "have". */
internal fun hasWord(text: String, word: String): Boolean = splitWords(word).single() in splitWords(text)

/** Words in lower case, without punctuation around them and with straight apostrophes. */
internal fun splitWords(text: String): List<String> {
    val parts = text.replace('’', '\'').lowercase().split(SPACES)
    val words = parts.map { part -> part.trim { !it.isLetterOrDigit() } }

    return words.filter { it.isNotEmpty() }
}

private fun countParts(word: String): Int {
    val isContraction = CONTRACTED_ENDINGS.any { word.endsWith(it) }
    val isShortIs = word.endsWith("'s") && word.removeSuffix("'s") in WORDS_BEFORE_IS

    return when {
        word == "can't" -> 1
        isContraction || isShortIs -> 2
        else -> 1
    }
}
