package app.aced.core.learning

import app.aced.core.content.Topic
import app.aced.core.content.TopicPart
import java.time.LocalDate

internal const val REPETITION_PLACES = 5
internal const val EARLIER_PLACES = 3
private const val WEAK_SESSION_SIZE = 15

/** One piece of a learning session. The numbers are how many tasks it will have. */
sealed interface SessionStep {
    /** Due tasks, and tasks from parts that the user has started. */
    data class Repeat(val tasks: Int) : SessionStep

    data class Read(val part: TopicPart) : SessionStep

    /** Some of the [tasks] are from earlier parts of the topic, so that the user has to choose between the rules. */
    data class Practise(val part: TopicPart, val tasks: Int, val fromEarlier: Int = 0) : SessionStep

    /** Tasks from all parts of a topic. After it the topic is finished. */
    data class Mixed(val topic: Topic, val tasks: Int) : SessionStep

    /** Every topic is finished, so there is nothing new to read. */
    data class Weak(val tasks: Int) : SessionStep
}

/** What the main button on Today starts, see section 7.9 of the plan. */
data class LearningSession(
    /** The current topic. Null if every topic is finished. */
    val topic: Topic?,
    /** The topic is still closed, and the session will open it. */
    val opensTopic: Boolean,
    /** Empty only if there are no tasks. */
    val steps: List<SessionStep>,
) {
    /** The part of this session. Null for a mixed set and if every topic is finished. */
    val part: TopicPart?
        get() = steps.firstNotNullOfOrNull { step ->
            when (step) {
                is SessionStep.Read -> step.part
                is SessionStep.Practise -> step.part
                else -> null
            }
        }
}

/** The same log and the same day always give the same plan. Only the tasks are drawn later. */
fun planSession(pool: TaskPool, progress: LearningProgress, today: LocalDate): LearningSession {
    val current = findCurrentTopic(pool, progress)
    val repeated = countRepetition(pool, progress, today)
    val steps = mutableListOf<SessionStep>()

    steps += if (current == null) {
        planWeak(repeated, pool, progress, today)
    } else {
        planTopic(current, pool, progress, today)
    }

    // At the end, so that a new part starts with its theory.
    if (repeated > 0) {
        steps += SessionStep.Repeat(repeated)
    }

    val opensTopic = current != null && current.id !in progress.openTopics

    return LearningSession(current, opensTopic, steps)
}

private fun planTopic(
    topic: Topic,
    pool: TaskPool,
    progress: LearningProgress,
    today: LocalDate,
): List<SessionStep> {
    val part = findPart(topic, pool, progress, today)

    if (part == null) {
        val tasks = minOf(SET_SIZE, pool.tasks.count { it.topic == topic.id })
        return listOf(SessionStep.Mixed(topic, tasks))
    }

    val steps = mutableListOf<SessionStep>()
    val fromEarlier = minOf(EARLIER_PLACES, findEarlierTasks(part, pool, progress, today).size)
    val ofPart = minOf(SET_SIZE - fromEarlier, pool.tasksOf(part).size)

    // A learned part does not come here, so only the mark of the user leaves the theory out.
    if (part.hasTheory && !progress.isTheoryDone(part)) {
        steps += SessionStep.Read(part)
    }

    if (ofPart > 0) {
        steps += SessionStep.Practise(part, ofPart + fromEarlier, fromEarlier)
    }

    return steps
}

/** Together with the repetition it has 15 tasks. */
private fun planWeak(
    repeated: Int,
    pool: TaskPool,
    progress: LearningProgress,
    today: LocalDate,
): List<SessionStep> {
    val available = findOpenTasks(pool, progress.openTopics, today).allowed.size
    val places = minOf(WEAK_SESSION_SIZE, available) - repeated

    return if (places > 0) listOf(SessionStep.Weak(places)) else emptyList()
}
