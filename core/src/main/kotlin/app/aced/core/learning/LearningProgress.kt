package app.aced.core.learning

import app.aced.core.content.TopicPart

/** The id of a part is unique only inside its topic. */
data class PartKey(val topic: String, val part: String)

/** What the user has done and what is not in the log of answers. */
data class LearningProgress(
    val openTopics: Set<String>,
    /** How much of a part was read, from 0 to 100. A part that is not here was never opened. */
    val readPercents: Map<PartKey, Int> = emptyMap(),
    /** The topics whose mixed set is finished. */
    val finishedTopics: Set<String> = emptySet(),
    /** The parts whose theory the user marked as completed. It says nothing about the answers. */
    val theoryDone: Set<PartKey> = emptySet(),
) {
    fun readPercentOf(part: TopicPart): Int = readPercents[PartKey(part.topic, part.id)] ?: 0

    fun isTheoryDone(part: TopicPart): Boolean = PartKey(part.topic, part.id) in theoryDone
}
