package app.aced.core.learning

import app.aced.core.content.TopicPart

/** What the user has done and decided, and what is not in the log of answers. */
data class LearningProgress(
    val openTopics: Set<String>,
    /** How much of a part was read, from 0 to 100. A part that is not here was never opened. */
    val readPercents: Map<PartKey, Int> = emptyMap(),
    /** The topics that were finished with a mixed set, before there were tests with grades. */
    val finishedTopics: Set<String> = emptySet(),
    /** The parts whose theory the user marked as completed. It says nothing about the answers. */
    val theoryDone: Set<PartKey> = emptySet(),
    /** Null if it was never started or declined. */
    val levelTest: LevelTest? = null,
    /** The tests of topics and groups that were solved to the end, the oldest first. */
    val tests: List<SavedTest> = emptyList(),
    /** What came with an import and was not opened yet. */
    val newContent: TopicsAndParts = TopicsAndParts(),
) {
    fun readPercentOf(part: TopicPart): Int = readPercents[part.key] ?: 0

    fun isTheoryDone(part: TopicPart): Boolean = part.key in theoryDone
}
