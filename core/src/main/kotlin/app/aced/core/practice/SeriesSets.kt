package app.aced.core.practice

import app.aced.core.content.Task
import app.aced.core.learning.Series
import app.aced.core.learning.toInfo
import kotlin.random.Random

/** A series 10/10 of a topic or of some parts, chosen by the user. */
internal class SeriesSets(
    request: PracticeRequest.OneTopic,
    private val store: PracticeStore,
    private val random: Random,
) : PracticeSets {
    override val mode = PracticeMode.SERIES

    /** As it was before the running set. So the end of the set can be calculated again after a dispute. */
    private var series = Series(request.topic, request.type, request.parts)

    private var afterSet: Series? = null

    override suspend fun next(): Turn {
        val current = afterSet ?: series
        val tasks = store.readChosen(current.chooseSet(store.readPool(), random))

        series = current
        afterSet = null

        return solveOrNothing(tasks)
    }

    override suspend fun finish(tasks: List<Task>, results: List<AnswerResult>): SetEnd {
        val answers = results.map { it.attemptId }.toSet()
        val after = series.afterSet(tasks.map { it.toInfo() }, answers, store.readPool())

        afterSet = after

        return SetEnd(
            hasNextSet = !after.isComplete,
            isSeriesComplete = after.isComplete,
            offersTheory = after.offersTheory,
        )
    }
}
