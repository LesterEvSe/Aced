package app.aced.core.learning

import java.time.LocalDate

/** Everything that the strength and the grade of one topic need. */
data class TopicHistory(
    /** The results of the rated attempts, the oldest first. */
    val rated: List<Boolean>,
    /** Also from an attempt that is not rated, for example a repetition. */
    val lastCorrect: LocalDate?,
)

/** [attempts] are the whole log, because an import can move a task to another topic. */
fun readTopicHistory(attempts: List<JudgedAttempt>, module: String, topic: String): TopicHistory {
    val rated = findRated(attempts).filter { it.attempt.isIn(module, topic) }

    val inTopic = attempts.filter { it.attempt.isIn(module, topic) }
    val correct = inTopic.filter { it.verdict == Verdict.CORRECT }

    return TopicHistory(
        rated = rated.map { it.verdict == Verdict.CORRECT },
        lastCorrect = correct.maxOfOrNull { it.attempt.date },
    )
}

private fun Attempt.isIn(module: String, topic: String): Boolean =
    this.module == module && this.topic == topic
