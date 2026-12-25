package app.aced.core.practice

import app.aced.core.content.Task
import app.aced.core.learning.chooseDailySet
import java.time.ZonedDateTime
import kotlin.random.Random

/** Only tasks, chosen by the app: one set, or one after another. */
internal class DailySets(
    private val request: PracticeRequest.Daily,
    private val store: PracticeStore,
    private val now: () -> ZonedDateTime,
    private val random: Random,
) : PracticeSets {
    override val mode = PracticeMode.DAILY

    override suspend fun next(): Turn {
        val pool = store.readPool()
        val openTopics = store.readProgress().openTopics
        val today = now().toLocalDate()
        val chosen = chooseDailySet(request.size, openTopics, pool, today, random)

        return solveOrNothing(store.readChosen(chosen))
    }

    override suspend fun finish(tasks: List<Task>, results: List<AnswerResult>) = SetEnd(request.isEndless)
}
