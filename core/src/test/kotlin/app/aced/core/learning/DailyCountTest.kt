package app.aced.core.learning

import java.time.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals

class DailyCountTest {
    @Test
    fun `the same task solved three times in one day is one solved task and three answers`() {
        val log = (1L..3L).map { attempt(it, correct = true, taskId = "same") }

        assertCounts(solved = 1, answers = 3, log)
    }

    @Test
    fun `a wrong answer counts only for the daily goal`() {
        val log = listOf(attempt(1, correct = true), attempt(2, correct = false))

        assertCounts(solved = 1, answers = 2, log)
    }

    @Test
    fun `other days are left out`() {
        val log = listOf(attempt(1, correct = true, TODAY.minusDays(1)))

        assertCounts(solved = 0, answers = 0, log)
        assertCounts(solved = 0, answers = 0, emptyList())
    }

    @Test
    fun `a disputed answer is an answer, and it is solved after it is accepted`() {
        val log = listOf(attempt(1, correct = false))

        assertCounts(solved = 0, answers = 1, log, mapOf(1L to Dispute.OPEN))
        assertCounts(solved = 1, answers = 1, log, mapOf(1L to Dispute.ACCEPTED))
        assertCounts(solved = 0, answers = 1, log, mapOf(1L to Dispute.REJECTED))
    }

    @Test
    fun `an answer at a hidden task counts for the daily goal, but is not solved`() {
        val log = listOf(attempt(1, correct = true))

        assertCounts(solved = 0, answers = 1, log, hiddenTasks = setOf("task-1"))
    }

    @Test
    fun `the week starts on Monday and ends today`() {
        // 4 March 2027 is a Thursday.
        val thursday = LocalDate.of(2027, 3, 4)
        val log = listOf(
            attempt(1, correct = true, date = thursday.minusDays(4)),
            attempt(2, correct = true, date = thursday.minusDays(3)),
            attempt(3, correct = true, date = thursday.minusDays(3)),
            attempt(4, correct = false, date = thursday.minusDays(1)),
            attempt(5, correct = true, date = thursday),
        )
        val judged = judgeAttempts(log, emptyMap(), emptySet())

        assertEquals(listOf(2, 0, 0, 1), countSolvedThisWeek(judged, thursday))
        assertEquals(listOf(2), countSolvedThisWeek(judged, thursday.minusDays(3)))
        assertEquals(7, countSolvedThisWeek(judged, thursday.plusDays(3)).size)
    }

    private fun assertCounts(
        solved: Int,
        answers: Int,
        log: List<Attempt>,
        disputes: Map<Long, Dispute> = emptyMap(),
        hiddenTasks: Set<String> = emptySet(),
    ) {
        val judged = judgeAttempts(log, disputes, hiddenTasks)

        assertEquals(solved, countSolved(judged, TODAY))
        assertEquals(answers, countAnswers(log, TODAY))
    }
}
