package app.aced.core.newtasks

/** Sentences of tasks that exist. Capital letters, spaces and punctuation make no difference. */
class KnownSentences(sentences: List<String>) {
    private val keys = sentences.map(::toKey).toMutableSet()

    /** False if the sentence was known before. */
    fun add(sentence: String): Boolean = keys.add(toKey(sentence))

    private fun toKey(sentence: String): String = sentence.lowercase().filter { it.isLetterOrDigit() }
}
