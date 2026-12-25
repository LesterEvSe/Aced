package app.aced.core.learning

import java.time.LocalDate
import java.util.Locale
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

private const val SEED = 7
private const val HISTORIES = 1000

// The last digits of a decimal number are not exact.
private const val ROUNDING_ERROR = 1e-12

class StrengthTest {
    private val tenCorrect = List(10) { true }

    @Test
    fun `without attempts only the starting value counts`() {
        assertStrength("0.20", emptyList())
        assertStrength("0.50", emptyList(), start = 1.5)
    }

    @Test
    fun `10 correct today`() {
        assertStrength("0.71", firstAttempts(tenCorrect))
    }

    @Test
    fun `correct and wrong in turn today`() {
        val results = List(10) { index -> index % 2 == 0 }

        assertStrength("0.39", firstAttempts(results))
    }

    @Test
    fun `10 correct, the last one 7 days ago`() {
        assertStrength("0.71", firstAttempts(tenCorrect, TODAY.minusDays(7)))
    }

    @Test
    fun `10 correct, the last one 37 days ago`() {
        assertStrength("0.51", firstAttempts(tenCorrect, TODAY.minusDays(37)))
    }

    @Test
    fun `10 correct, the last one 67 days ago`() {
        assertStrength("0.36", firstAttempts(tenCorrect, TODAY.minusDays(67)))
    }

    @Test
    fun `a topic fades from day 17 without a correct answer`() {
        val attempts = listOf(attempt(1, correct = true))

        assertFalse(isFading(historyOf(attempts), TODAY.plusDays(16)))
        assertTrue(isFading(historyOf(attempts), TODAY.plusDays(17)))
    }

    @Test
    fun `a repetition that is not rated keeps the topic in memory`() {
        val first = attempt(1, correct = true, taskId = "same")
        val repetition = attempt(2, correct = true, TODAY.plusDays(13), "same")
        val history = historyOf(listOf(first, repetition))

        assertEquals(1, history.rated.size)
        assertFalse(isFading(history, TODAY.plusDays(29)))
    }

    @Test
    fun `an open dispute does not change the strength`() {
        val before = firstAttempts(tenCorrect)
        val disputed = attempt(11, correct = false)

        val expected = strength(historyOf(before), 0.0, TODAY)
        val actual = strength(historyOf(before + disputed, mapOf(11L to Dispute.OPEN)), 0.0, TODAY)

        assertEquals(expected, actual)
    }

    @Test
    fun `an accepted dispute counts as a correct answer`() {
        val before = firstAttempts(tenCorrect)
        val correct = attempt(11, correct = true)
        val disputed = attempt(11, correct = false)

        val expected = strength(historyOf(before + correct), 0.0, TODAY)
        val actual = strength(historyOf(before + disputed, mapOf(11L to Dispute.ACCEPTED)), 0.0, TODAY)

        assertEquals(expected, actual)
    }

    @Test
    fun `a correct answer never lowers the strength and a wrong one never raises it`() {
        val random = Random(SEED)

        repeat(HISTORIES) {
            val attempts = randomAttempts(random)
            val start = random.nextDouble(0.0, 1.5)
            val taskId = "task-${random.nextInt(60)}"

            val now = strength(historyOf(attempts), start, TODAY)
            val afterCorrect = attempts + attempt(1000, correct = true, taskId = taskId)
            val afterWrong = attempts + attempt(1000, correct = false, taskId = taskId)

            assertTrue(strength(historyOf(afterCorrect), start, TODAY) >= now - ROUNDING_ERROR)
            assertTrue(strength(historyOf(afterWrong), start, TODAY) <= now + ROUNDING_ERROR)
        }
    }

    @Test
    fun `a day without practice never raises the strength`() {
        val random = Random(SEED)

        repeat(HISTORIES) {
            val history = historyOf(randomAttempts(random))
            val now = strength(history, 0.0, TODAY)
            val tomorrow = strength(history, 0.0, TODAY.plusDays(1))

            assertTrue(tomorrow <= now)
        }
    }

    private fun assertStrength(
        expected: String,
        attempts: List<Attempt>,
        start: Double = 0.0,
        today: LocalDate = TODAY,
    ) {
        val value = strength(historyOf(attempts), start, today)

        assertEquals(expected, String.format(Locale.ROOT, "%.2f", value))
    }
}
