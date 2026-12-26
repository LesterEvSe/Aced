package app.aced.core.practice

import app.aced.core.content.Task
import app.aced.core.learning.LevelTest
import app.aced.core.learning.TaskPool
import app.aced.core.learning.chooseLevelTest
import app.aced.core.learning.findLevelTasksLeft
import app.aced.core.learning.readLevelTestStatus
import kotlin.random.Random

/** One set with all tasks of the level test that are not answered yet. */
internal class LevelTestSets(
    private val store: PracticeStore,
    private val random: Random,
) : PracticeSets {
    override val mode = PracticeMode.LEVEL_TEST

    override suspend fun next(): Turn {
        val pool = store.readPool()
        val test = store.readProgress().levelTest ?: start(pool)

        if (test.isDeclined) return Turn.Nothing

        val left = findLevelTasksLeft(test, pool)
        val answered = readLevelTestStatus(test, pool).answered

        return solveOrNothing(store.readChosen(left), done = answered)
    }

    override suspend fun finish(tasks: List<Task>, results: List<AnswerResult>): SetEnd {
        val status = readLevelTestStatus(store.readProgress().levelTest, store.readPool())

        return SetEnd(hasNextSet = false, levelTest = status)
    }

    /** Saved before the first answer, so the user can stop at any time. */
    private suspend fun start(pool: TaskPool): LevelTest {
        val tasks = chooseLevelTest(pool, random).map { it.id }
        val test = LevelTest(tasks, afterAttempt = pool.log.lastOrNull()?.id ?: 0)

        if (tasks.isNotEmpty()) {
            store.saveLevelTest(test)
        }

        return test
    }
}
