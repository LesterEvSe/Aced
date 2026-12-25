package app.aced.core.learning

import kotlin.random.Random
import kotlin.system.measureTimeMillis
import kotlin.test.Test
import kotlin.test.assertTrue

private const val MOST_MILLIS = 2_000

/** Years of learning. The time is printed into the result of the test. */
class BigStatisticsTest {
    @Test
    fun `50,000 answers are counted fast enough`() {
        val random = Random(1)
        val names = listOf("a", "b", "c", "d", "e")
        val tasks = names.flatMap { tasks(it, 600) }

        val log = List(50_000) { number ->
            val task = tasks.random(random)
            val date = TODAY.minusDays(900 - number * 900L / 50_000)

            attempt(number + 1L, random.nextBoolean(), date, task.id).copy(topic = task.topic)
        }

        val millis = measureTimeMillis {
            readStatistics(pool(names.map { topic(it) }, tasks, log), DailyGoals(), TODAY)
        }

        println("Statistics of 50,000 answers: $millis ms")
        assertTrue(millis < MOST_MILLIS)
    }
}
