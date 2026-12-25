package app.aced.core.learning

import java.time.LocalDate
import kotlin.random.Random

internal val TODAY: LocalDate = LocalDate.of(2027, 3, 1)

internal const val MODULE = "b2-first"
internal const val TOPIC = "verb-patterns"

internal fun attempt(
    id: Long,
    correct: Boolean,
    date: LocalDate = TODAY,
    taskId: String = "task-$id",
): Attempt = Attempt(id, date, taskId, MODULE, TOPIC, correct)

/** First attempts at different tasks on one day. */
internal fun firstAttempts(results: List<Boolean>, date: LocalDate = TODAY): List<Attempt> =
    results.mapIndexed { index, correct -> attempt(index + 1L, correct, date) }

internal fun historyOf(
    attempts: List<Attempt>,
    disputes: Map<Long, Dispute> = emptyMap(),
    hiddenTasks: Set<String> = emptySet(),
): TopicHistory {
    val judged = judgeAttempts(attempts, disputes, hiddenTasks)

    return readTopicHistories(judged, MODULE)[TOPIC] ?: TopicHistory(emptyList(), lastCorrect = null)
}

/** Up to 120 answers to 40 tasks. The last one is at most 30 days before [TODAY]. */
internal fun randomAttempts(random: Random): List<Attempt> {
    val count = random.nextInt(0, 121)
    val attempts = mutableListOf<Attempt>()
    var date = TODAY.minusDays(random.nextLong(0, 31))

    for (id in count downTo 1) {
        val taskId = "task-${random.nextInt(40)}"

        attempts += attempt(id.toLong(), random.nextBoolean(), date, taskId)
        date = date.minusDays(random.nextLong(0, 4))
    }

    return attempts.reversed()
}
