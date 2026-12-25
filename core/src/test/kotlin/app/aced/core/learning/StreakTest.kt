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

        assertEquals(1, countStreak(log, DailyGoals(), TODAY))
    }

    @Test
    fun `a goal of 0 is refused, because every day would meet it`() {
        assertFailsWith<IllegalArgumentException> { DailyGoals(mapOf(TODAY to 0)) }
    }

    @Test
    fun `a new goal counts from today, and old days keep the goal that they had`() {
        val higher = DailyGoals(mapOf(TODAY to 30))
        assertEquals(2, streak(0 to 10, 1 to 10, 2 to 10, goals = higher))
        assertEquals(3, streak(0 to 30, 1 to 10, 2 to 10, goals = higher))

        val lower = DailyGoals(mapOf(TODAY to 5))
        assertEquals(1, streak(0 to 5, 1 to 5, 2 to 5, goals = lower))
    }

    @Test
    fun `a goal counts until the day of the next one`() {
        val goals = DailyGoals(mapOf(TODAY.minusDays(3) to 20, TODAY.minusDays(1) to 5))
        val days = (0L..4L).map { goals.goalOf(TODAY.minusDays(it)) }

        assertEquals(listOf(5, 5, 20, 20, 10), days)
        assertEquals(10, DailyGoals().goalOf(TODAY))
    }

    /** Pairs of "days ago" and "number of answers". */
    private fun streak(vararg days: Pair<Long, Int>, goals: DailyGoals = DailyGoals()): Int {
        val log = days.flatMap { (daysAgo, answers) ->
            List(answers) { attempt(1, correct = true, date = TODAY.minusDays(daysAgo)) }
        }

        return countStreak(log, goals, TODAY)
    }

    private infix fun Int.to(answers: Int): Pair<Long, Int> = Pair(toLong(), answers)
}
