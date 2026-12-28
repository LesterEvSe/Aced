package app.aced.core.learning

import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class TaskPoolTest {
    private val topics = listOf(topic("a"))

    @Test
    fun `a topic needs new tasks when it has fewer than 10 unseen ones`() {
        val answer = attempt(1, correct = true, taskId = "a-1")

        assertFalse(pool(topics, tasks("a", 10)).needsNewTasks("a"))
        assertTrue(pool(topics, tasks("a", 10), listOf(answer)).needsNewTasks("a"))
        assertTrue(pool(topics, emptyList()).needsNewTasks("a"))
    }

    @Test
    fun `a hidden task is not unseen, it is gone`() {
        val answer = attempt(1, correct = false, taskId = "a-1")
        val pool = pool(topics, tasks("a", 3), listOf(answer), hiddenTasks = setOf("a-1"))

        assertEquals(listOf("a-2", "a-3"), pool.tasks.map { it.id })
        assertEquals(2, pool.countUnseen("a"))
    }

    @Test
    fun `a retired task is gone, and its answers still count`() {
        val log = answers(tasks("a", 2), correct = 1)
        val pool = pool(topics, tasks("a", 3), log, retiredTasks = setOf("a-1", "a-2"))
        val before = pool(topics, tasks("a", 3), log)

        assertEquals(listOf("a-3"), pool.tasks.map { it.id })
        assertEquals(before.historyOf("a"), pool.historyOf("a"))

        val gaps = readStatistics(pool, DailyGoals(), TODAY).formats.first { it.type == "gap" }
        assertEquals(1, gaps.correct)
        assertEquals(2, gaps.all)
    }

    @Test
    fun `a wrong answer to a retired task is not repeated`() {
        val log = answers(tasks("a", 1), correct = 0)
        val pool = pool(topics, tasks("a", 12), log, retiredTasks = setOf("a-1"))
        val progress = LearningProgress(openTopics = setOf("a"))

        val set = chooseDailySet(10, pool, progress, TODAY.plusDays(1), Random(1))

        assertEquals(10, set.size)
        assertFalse(set.any { it.id == "a-1" })
    }

    @Test
    fun `an open dispute makes a task seen`() {
        val answer = attempt(1, correct = false, taskId = "a-1")
        val pool = pool(topics, tasks("a", 3), listOf(answer), mapOf(1L to Dispute.OPEN))

        assertEquals(2, pool.countUnseen("a"))
    }

    @Test
    fun `tasks of another exam are left out`() {
        val other = TaskInfo("other-1", "other", "a", "gap", "book:1")

        assertEquals(tasks("a", 2), pool(topics, tasks("a", 2) + other).tasks)
    }
}
