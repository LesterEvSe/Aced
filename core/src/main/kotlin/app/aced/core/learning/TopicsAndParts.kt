package app.aced.core.learning

import app.aced.core.content.TopicPart

private const val SEPARATOR = ' '

/** The id of a part is unique only inside its topic. */
data class PartKey(val topic: String, val part: String)

internal val TopicPart.key: PartKey get() = PartKey(topic, id)

/** Whole topics and single parts, for example what is new in the app. */
data class TopicsAndParts(
    val topics: Set<String> = emptySet(),
    val parts: Set<PartKey> = emptySet(),
) {
    val isEmpty: Boolean get() = topics.isEmpty() && parts.isEmpty()

    operator fun contains(part: TopicPart): Boolean = part.key in parts

    operator fun plus(other: TopicsAndParts) = TopicsAndParts(topics + other.topics, parts + other.parts)

    operator fun minus(other: TopicsAndParts) = TopicsAndParts(topics - other.topics, parts - other.parts)

    /** A line for each: the topic, and for a part also a space and its id. */
    fun toText(): String {
        val ofParts = parts.map { "${it.topic}$SEPARATOR${it.part}" }

        return (topics + ofParts).joinToString("\n")
    }
}

/** An empty line is left out, so a missing or damaged text never stops the app. */
fun readTopicsAndParts(text: String?): TopicsAndParts {
    val lines = text.orEmpty().lines().filter { it.isNotBlank() }
    val (ofParts, topics) = lines.partition { SEPARATOR in it }
    val parts = ofParts.map { PartKey(it.substringBefore(SEPARATOR), it.substringAfter(SEPARATOR)) }

    return TopicsAndParts(topics.toSet(), parts.toSet())
}
