package app.aced.core.learning

import java.time.LocalDate

/** Everything that the strength and the grade of one topic or one part need. */
data class TopicHistory(
    /** The results of the rated attempts, the oldest first. */
    val rated: List<Boolean>,
    /** Also from an attempt that is not rated, for example a repetition. */
    val lastCorrect: LocalDate?,
) {
    companion object {
        val EMPTY = TopicHistory(rated = emptyList(), lastCorrect = null)
    }
}

/**
 * The history of every topic that has attempts, by the id of the topic.
 * [attempts] are the whole log, because an import can move a task to another topic.
 */
fun readTopicHistories(attempts: List<JudgedAttempt>, module: String): Map<String, TopicHistory> =
    readHistories(attempts) { attempt -> attempt.topic.takeIf { attempt.module == module } }

/** [findGroup] says to which history an attempt belongs, or null if to none. */
internal fun <K : Any> readHistories(
    attempts: List<JudgedAttempt>,
    findGroup: (Attempt) -> K?,
): Map<K, TopicHistory> {
    val all = groupAttempts(attempts, findGroup)
    val rated = groupAttempts(findRated(attempts), findGroup)

    return all.mapValues { (group, inGroup) -> readHistory(rated[group].orEmpty(), inGroup) }
}

private fun <K : Any> groupAttempts(
    attempts: List<JudgedAttempt>,
    findGroup: (Attempt) -> K?,
): Map<K, List<JudgedAttempt>> {
    val groups = mutableMapOf<K, MutableList<JudgedAttempt>>()

    for (judged in attempts) {
        val group = findGroup(judged.attempt) ?: continue

        groups.getOrPut(group) { mutableListOf() } += judged
    }

    return groups
}

private fun readHistory(rated: List<JudgedAttempt>, all: List<JudgedAttempt>): TopicHistory {
    val correct = all.filter { it.verdict == Verdict.CORRECT }

    return TopicHistory(
        rated = rated.map { it.verdict == Verdict.CORRECT },
        lastCorrect = correct.maxOfOrNull { it.attempt.date },
    )
}
