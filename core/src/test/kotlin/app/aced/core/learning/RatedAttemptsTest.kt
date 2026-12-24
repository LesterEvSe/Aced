package app.aced.core.learning

import kotlin.test.Test
import kotlin.test.assertEquals

class RatedAttemptsTest {
    private val first = attempt(1, correct = false, taskId = "same")

    @Test
    fun `a second attempt on the next day is not rated`() {
        val second = attempt(2, correct = true, TODAY.plusDays(1), "same")

        assertEquals(listOf(false), historyOf(listOf(first, second)).rated)
    }

    @Test
    fun `a second attempt 14 days later is rated`() {
        val tooEarly = attempt(2, correct = true, TODAY.plusDays(13), "same")
        val inTime = attempt(2, correct = true, TODAY.plusDays(14), "same")

        assertEquals(listOf(false), historyOf(listOf(first, tooEarly)).rated)
        assertEquals(listOf(false, true), historyOf(listOf(first, inTime)).rated)
    }

    @Test
    fun `the days are counted from the previous attempt and not from the first one`() {
        val second = attempt(2, correct = true, TODAY.plusDays(10), "same")
        val third = attempt(3, correct = true, TODAY.plusDays(20), "same")

        assertEquals(listOf(false), historyOf(listOf(first, second, third)).rated)
    }

    @Test
    fun `an open dispute is left out and a decided one counts`() {
        val attempts = listOf(first)

        assertEquals(emptyList(), historyOf(attempts, mapOf(1L to Dispute.OPEN)).rated)
        assertEquals(listOf(true), historyOf(attempts, mapOf(1L to Dispute.ACCEPTED)).rated)
        assertEquals(listOf(false), historyOf(attempts, mapOf(1L to Dispute.REJECTED)).rated)
    }

    @Test
    fun `an answer soon after an open dispute is not rated`() {
        val second = attempt(2, correct = true, TODAY.plusDays(1), "same")

        assertEquals(emptyList(), historyOf(listOf(first, second), mapOf(1L to Dispute.OPEN)).rated)
    }

    @Test
    fun `the attempts at a hidden task are left out`() {
        val history = historyOf(listOf(attempt(1, correct = true)), hiddenTasks = setOf("task-1"))

        assertEquals(TopicHistory(emptyList(), lastCorrect = null), history)
    }

    @Test
    fun `other topics and exams are left out`() {
        val otherTopic = attempt(1, correct = true).copy(topic = "used-to")
        val otherModule = attempt(2, correct = true).copy(module = "other")

        assertEquals(TopicHistory(emptyList(), lastCorrect = null), historyOf(listOf(otherTopic, otherModule)))
    }

    @Test
    fun `a task that moved to another topic is not new`() {
        val before = first.copy(topic = "used-to")
        val after = attempt(2, correct = true, TODAY.plusDays(1), "same")

        assertEquals(emptyList(), historyOf(listOf(before, after)).rated)
    }
}
