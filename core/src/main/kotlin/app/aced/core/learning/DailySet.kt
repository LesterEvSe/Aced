package app.aced.core.learning

import app.aced.core.content.Topic
import java.time.LocalDate
import kotlin.math.roundToInt
import kotlin.random.Random

private const val REPETITION_SHARE = 0.2
private const val NEW_SHARE = 0.2

/**
 * Chooses the tasks of a daily session: some to repeat, some new, and the others from weak topics.
 * The set is shorter than [size], or even empty, if the open topics have too few tasks.
 */
fun chooseDailySet(
    size: Int,
    openTopics: Set<String>,
    pool: TaskPool,
    today: LocalDate,
    random: Random,
): List<TaskInfo> {
    val topics = pool.module.topics.filter { it.id in openTopics }
    val topicIds = topics.map { it.id }.toSet()
    val tasks = pool.tasks.filter { it.topic in topicIds }.associateBy { it.id }

    val repetition = readRepetition(pool.attempts, today)
    val due = repetition.tasksForToday(tasks.keys).map(tasks::getValue)

    // Without this a task over the limit could come back as a task that was seen long ago.
    val overLimit = repetition.tasksOverLimit(tasks.keys)
    val allowed = tasks.values.filter { it.id !in overLimit }

    val chosen = mutableSetOf<TaskInfo>()
    chosen += due.take((size * REPETITION_SHARE).roundToInt())
    chosen += findNew(allowed, topics, pool).shuffled(random).take((size * NEW_SHARE).roundToInt())

    val strengths = topics.associate { topic -> topic.id to strengthOf(topic, pool, today) }
    val others = pool.unseenFirst(allowed - chosen, random)
    chosen += chooseWeak(size - chosen.size, others, strengths, random)

    return chosen.shuffled(random)
}

/** The unseen tasks of the highest block that has any. */
private fun findNew(tasks: List<TaskInfo>, topics: List<Topic>, pool: TaskPool): List<TaskInfo> {
    val blocks = topics.associate { it.id to it.block }
    val unseen = tasks.filter(pool::isUnseen)
    val highest = unseen.maxOfOrNull { blocks.getValue(it.topic) }

    return unseen.filter { blocks.getValue(it.topic) == highest }
}

private fun strengthOf(topic: Topic, pool: TaskPool, today: LocalDate): Double {
    val history = readTopicHistory(pool.attempts, pool.module.id, topic.id)

    return strength(history, topic.start, today)
}
