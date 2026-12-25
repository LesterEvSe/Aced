package app.aced.core.learning

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

private const val GOAL = 10

class StreakTest {
    @Test
    fun `without answers there is no streak`() {
        assertEquals(0, streak())
    }

    @Test
    fun `days in a row with enough answers are counted`() {
        assertEquals(3, streak(0 to 10, 1 to 12, 2 to 10))
    }

    @Test
    fun `today does not break the streak until the day is over`() {
        assertEquals(2, streak(0 to 9, 1 to 10, 2 to 10))
        assertEquals(2, streak(1 to 10, 2 to 10))
    }

    @Test
    fun `a day below the goal breaks the streak`() {
        assertEquals(1, streak(0 to 10, 1 to 9, 2 to 10))
        assertEquals(0, streak(1 to 9, 2 to 10))
        assertEquals(0, streak(2 to 10, 3 to 10))
    }

    @Test
    fun `wrong answers count, so a hard day does not break it`() {
        val log = List(GOAL) { attempt(it + 1L, correct = false) }

        assertEquals(1, countStreak(log, GOAL, TODAY))
    }

    @Test
    fun `a goal of 0 is refused, because every day would meet it`() {
        assertFailsWith<IllegalArgumentException> { countStreak(emptyList(), goal = 0, TODAY) }
    }

    /** Pairs of "days ago" and "number of answers". */
    private fun streak(vararg days: Pair<Long, Int>): Int {
        val log = days.flatMap { (daysAgo, answers) ->
            List(answers) { attempt(1, correct = true, date = TODAY.minusDays(daysAgo)) }
        }

        return countStreak(log, GOAL, TODAY)
    }

    private infix fun Int.to(answers: Int): Pair<Long, Int> = Pair(toLong(), answers)
}
