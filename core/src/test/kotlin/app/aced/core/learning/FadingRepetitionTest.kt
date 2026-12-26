package app.aced.core.learning

import java.time.LocalDate
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

private const val SEEDS = 50

/** Learned parts that are fading keep 2 of the 5 places of a repetition. */
class FadingRepetitionTest {
    private val topics = listOf(topic("a"))
    private val parts = (1..3).map { part("a", it) }
    private val tasks = parts.flatMap { partTasks("a", it.id.last().digitToInt(), count = 30) }
    private val open = LearningProgress(setOf("a"))

    private val due = answers(partTasks("a", 3, count = 10), correct = 0, TODAY.minusDays(2), firstId = 100)

    @Test
    fun `with 10 due tasks and one fading part it has 3 due tasks and 2 of the fading part`() {
        check(learn(1, daysAgo = 17, firstId = 1) + due, mapOf("a:3" to 3, "a:1" to 2))
    }

    @Test
    fun `without a fading part it has 5 due tasks`() {
        check(learn(1, daysAgo = 16, firstId = 1) + due, mapOf("a:3" to 5))
    }

    @Test
    fun `a part that was never learned takes no place when it fades`() {
        val bad = answers(partTasks("a", 1, count = 20), correct = 10, TODAY.minusDays(60))
        val repeated = (due + bad).sortedBy { it.id }

        // Its own mistakes are due for longer, so they stand first.
        check(repeated, mapOf("a:1" to 5))
    }

    @Test
    fun `two fading parts have one place each`() {
        val log = learn(1, daysAgo = 17, firstId = 1) + learn(2, daysAgo = 30, firstId = 21) + due

        check(log, mapOf("a:3" to 3, "a:1" to 1, "a:2" to 1))
    }

    @Test
    fun `of three fading parts the two without a correct answer for the longest time come`() {
        val log = learn(1, daysAgo = 17, firstId = 1) + learn(2, daysAgo = 30, firstId = 21) +
            learn(3, daysAgo = 40, firstId = 41)
        val pool = pool(topics, tasks, log, parts = parts)

        repeat(SEEDS) { seed ->
            val sources = chooseRepetition(pool, open, TODAY, Random(seed)).map { it.source }

            assertTrue("a:2" in sources && "a:3" in sources)
            assertEquals(5, sources.size)
        }
    }

    private fun check(log: List<Attempt>, expected: Map<String, Int>) {
        val pool = pool(topics, tasks, log, parts = parts)
        assertEquals(5, countRepetition(pool, open, TODAY))

        repeat(SEEDS) { seed ->
            val chosen = chooseRepetition(pool, open, TODAY, Random(seed))

            assertEquals(5, chosen.toSet().size)
            assertEquals(expected, chosen.groupingBy { it.source }.eachCount())
        }
    }

    /** 20 correct answers on one day. */
    private fun learn(part: Int, daysAgo: Long, firstId: Long): List<Attempt> {
        val day: LocalDate = TODAY.minusDays(daysAgo)

        return answers(partTasks("a", part, count = 20), correct = 20, day, firstId)
    }
}
