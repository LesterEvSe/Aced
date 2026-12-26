package app.aced.core.learning

import app.aced.core.content.TopicPart
import java.time.LocalDate
import kotlin.random.Random

/** Chooses the tasks of one step of a learning session. Reading has none. */
fun chooseStepTasks(
    step: SessionStep,
    pool: TaskPool,
    progress: LearningProgress,
    today: LocalDate,
    random: Random,
): List<TaskInfo> = when (step) {
    is SessionStep.Read -> emptyList()

    is SessionStep.Repeat -> chooseRepetition(pool, progress, today, random)

    is SessionStep.Practise -> choosePractice(step, pool, progress, today, random)

    is SessionStep.Test -> chooseTest(step.subject, pool, progress, random)

    is SessionStep.Weak -> {
        val allowed = findAllowed(pool, progress, today).all
        chooseWeak(step.tasks, allowed, pool, today, random).shuffled(random)
    }
}

private fun choosePractice(
    step: SessionStep.Practise,
    pool: TaskPool,
    progress: LearningProgress,
    today: LocalDate,
    random: Random,
): List<TaskInfo> {
    val series = Series(step.part.topic, type = null, parts = setOf(step.part.id))
    val ofPart = series.chooseSet(pool, random).take(step.tasks - step.fromEarlier)

    val earlier = findEarlierTasks(step.part, pool, progress, today)
    val mixedIn = chooseWeak(step.fromEarlier, earlier, pool, today, random)

    return (ofPart + mixedIn).shuffled(random)
}

/** The tasks of the parts before this one that the user has started. Due tasks wait for the repetition. */
internal fun findEarlierTasks(
    part: TopicPart,
    pool: TaskPool,
    progress: LearningProgress,
    today: LocalDate,
): List<TaskInfo> {
    // A session can open its topic, so the topic counts as open.
    val notDue = findAllowed(pool, progress, today, alsoOpen = part.topic).notDue

    val before = pool.partsOf(part.topic).takeWhile { it.id != part.id }
    val started = before.filter { isStarted(it, pool, progress) || progress.isTheoryDone(it) }.toSet()

    return notDue.filter { pool.partOf(it) in started }
}
