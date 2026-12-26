package app.aced.core.practice

import app.aced.core.content.Task
import app.aced.core.learning.SessionStep
import app.aced.core.learning.chooseStepTasks
import app.aced.core.learning.planSession
import java.time.ZonedDateTime
import kotlin.random.Random

/**
 * The steps of a learning session, one after another. The plan is made once, at the start.
 * The tasks of a step are chosen when it begins, so they know the answers of the steps before.
 */
internal class SessionSets(
    private val store: PracticeStore,
    private val now: () -> ZonedDateTime,
    private val random: Random,
) : PracticeSets {
    // The app decides, as in a daily session.
    override val mode = PracticeMode.DAILY

    private var steps: List<SessionStep> = emptyList()

    /** The place of the running step in [steps]. */
    private var place = -1

    override suspend fun next(): Turn {
        val planned = steps.ifEmpty { plan() }

        for (index in place + 1..planned.lastIndex) {
            val turn = prepare(planned[index], after = planned.getOrNull(index + 1))

            // All tasks of a step can be hidden in the meantime.
            if (turn == Turn.Nothing) continue

            steps = planned
            place = index

            return turn
        }

        // The user can look again, and then the session starts with a new plan.
        steps = emptyList()
        place = -1

        return Turn.Nothing
    }

    override suspend fun finish(tasks: List<Task>, results: List<AnswerResult>): SetEnd {
        val step = steps[place]
        val next = steps.getOrNull(place + 1)

        val test = if (step is SessionStep.Test) {
            store.finishTest(step.subject, results, isPlanned = true, now().toLocalDate())
        } else {
            null
        }

        return SetEnd(hasNextSet = next != null, step = step, nextStep = next, test = test)
    }

    private suspend fun plan(): List<SessionStep> {
        val session = planSession(store.readPool(), store.readProgress(), now().toLocalDate())
        val topic = session.topic

        if (topic != null && session.opensTopic) {
            store.openTopic(topic.id)
        }

        return session.steps
    }

    private suspend fun prepare(step: SessionStep, after: SessionStep?): Turn {
        if (step is SessionStep.Read) {
            return Turn.Read(PracticeState.Reading(step.part, after))
        }

        val chosen = chooseStepTasks(step, store.readPool(), store.readProgress(), now().toLocalDate(), random)

        return solveOrNothing(store.readChosen(chosen))
    }
}
