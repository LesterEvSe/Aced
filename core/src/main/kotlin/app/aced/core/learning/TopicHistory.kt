package app.aced.core.learning

import java.time.LocalDate

/** Everything that the strength and the grade of one topic need. */
data class TopicHistory(
    /** The results of the rated attempts, the oldest first. */
    val rated: List<Boolean>,
    /** Also from an attempt that is not rated, for example a repetition. */
    val lastCorrect: LocalDate?,
)

/**
 * The history of every topic that has attempts, by the id of the topic.
 * [attempts] are the whole log, because an import can move a task to another topic.
 */
fun readTopicHistories(attempts: List<JudgedAttempt>, module: String): Map<String, TopicHistory> {
    val inModule = attempts.filter { it.attempt.module == module }.groupBy { it.attempt.topic }
    val rated = findRated(attempts).filter { it.attempt.module == module }.groupBy { it.attempt.topic }

    return inModule.mapValues { (topic, inTopic) -> readHistory(rated[topic].orEmpty(), inTopic) }
}

private fun readHistory(rated: List<JudgedAttempt>, all: List<JudgedAttempt>): TopicHistory {
    val correct = all.filter { it.verdict == Verdict.CORRECT }

    return TopicHistory(
        rated = rated.map { it.verdict == Verdict.CORRECT },
        lastCorrect = correct.maxOfOrNull { it.attempt.date },
    )
}
