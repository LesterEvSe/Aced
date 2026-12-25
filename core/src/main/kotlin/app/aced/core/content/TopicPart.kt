package app.aced.core.content

// Slow reading, because the text must be remembered. A part of 600 words takes 5 minutes.
private const val WORDS_PER_MINUTE = 120

/** A piece of a topic that is learned in one sitting, see section 7.8 of the plan. */
data class TopicPart(
    val topic: String,
    /** The first source of the part. It is unique only inside its topic. */
    val id: String,
    val title: String,
    /** The sections of this part. Empty if the topic has no theory. */
    val sources: List<String>,
    /** All words of the theory, also "In simple words". */
    val words: Int,
) {
    val hasTheory: Boolean get() = sources.isNotEmpty()

    /** Rounded up. It is 0 if there is nothing to read. */
    val minutes: Int get() = (words + WORDS_PER_MINUTE - 1) / WORDS_PER_MINUTE

    /** The sections of this part, in the order of the page. */
    fun findSections(page: List<TheorySection>): List<TheorySection> = page.filter { it.source in sources }
}

/** A topic without theory is one part, and all its tasks belong to it. */
fun partWithoutTheory(topic: Topic) =
    TopicPart(topic.id, id = topic.id, title = topic.name, sources = emptyList(), words = 0)
