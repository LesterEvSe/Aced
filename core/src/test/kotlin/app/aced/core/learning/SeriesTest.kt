package app.aced.core.learning

import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class SeriesTest {
    private val topics = listOf(topic("a"), topic("b"))
    private val random = Random(3)
    private val series = Series("a", type = null)

    @Test
    fun `a set has 10 tasks of the topic, unseen first, then seen longest ago`() {
        val log = (1L..12L).map { attempt(it, correct = true, taskId = "a-$it") }
        val pool = pool(topics, tasks("a", 15) + tasks("b", 20), log)

        val ids = series.chooseSet(pool, random).map { it.id }

        assertEquals(setOf("a-13", "a-14", "a-15"), ids.take(3).toSet())
        assertEquals((1..7).map { "a-$it" }, ids.drop(3))
    }

    @Test
    fun `a series with the format kwt has only kwt tasks`() {
        val kwt = (1..4).map { TaskInfo("kwt-$it", MODULE, "a", "kwt", "book:1") }
        val pool = pool(topics, tasks("a", 20) + kwt)

        assertEquals(kwt.toSet(), series.copy(type = "kwt").chooseSet(pool, random).toSet())
        assertEquals(emptyList(), series.copy(type = "choice").chooseSet(pool, random))
    }

    @Test
    fun `with fewer than 10 tasks all of them are used`() {
        assertEquals(4, series.chooseSet(pool(topics, tasks("a", 4)), random).size)
        assertEquals(emptyList(), series.chooseSet(pool(topics, emptyList()), random))
    }

    @Test
    fun `ten correct answers complete the series`() {
        val after = answer(tasks("a", 10), wrong = emptySet())

        assertTrue(after.isComplete)
        assertEquals(0, after.failedSets)
    }

    @Test
    fun `the next set starts with the mistakes and is filled with unseen tasks`() {
        val set = tasks("a", 10)
        val log = answers(set, wrong = setOf("a-3", "a-8"))
        val pool = pool(topics, tasks("a", 15), log)

        val after = series.afterSet(set, log.ids(), pool)
        val ids = after.chooseSet(pool, random).map { it.id }

        assertFalse(after.isComplete)
        assertEquals(listOf("a-3", "a-8"), ids.take(2))
        assertEquals((11..15).map { "a-$it" }.toSet(), ids.subList(2, 7).toSet())
        assertEquals(listOf("a-1", "a-2", "a-4"), ids.drop(7))
    }

    @Test
    fun `the theory is offered after three unsuccessful sets in a row`() {
        val set = tasks("a", 10)
        val first = answer(set, wrong = setOf("a-1"))
        val second = answer(set, wrong = setOf("a-2"), before = first)
        val third = answer(set, wrong = setOf("a-3"), before = second)

        assertFalse(second.offersTheory)
        assertTrue(third.offersTheory)
        assertFalse(answer(set, wrong = emptySet(), before = third).offersTheory)
    }

    @Test
    fun `a set that was not finished does not complete the series`() {
        val set = tasks("a", 10)
        val log = answers(set.take(9), wrong = emptySet())

        val after = series.afterSet(set, log.ids(), pool(topics, set, log))

        assertFalse(after.isComplete)
        assertEquals(setOf("a-10"), after.mistakes)
    }

    @Test
    fun `older correct answers do not count for a set`() {
        val set = tasks("a", 1)
        val old = attempt(1, correct = true, TODAY.minusDays(1), "a-1")
        val now = attempt(2, correct = false, TODAY, "a-1")

        val after = series.afterSet(set, setOf(2L), pool(topics, set, listOf(old, now)))

        assertEquals(setOf("a-1"), after.mistakes)
    }

    @Test
    fun `a disputed answer is not a mistake, and only a rejected one comes again`() {
        val set = tasks("a", 10)
        val log = answers(set, wrong = setOf("a-1", "a-2"))

        fun after(dispute: Dispute) = series.afterSet(set, log.ids(), pool(topics, set, log, mapOf(1L to dispute)))

        assertEquals(setOf("a-2"), after(Dispute.OPEN).mistakes)
        assertEquals(setOf("a-2"), after(Dispute.ACCEPTED).mistakes)
        assertEquals(setOf("a-1", "a-2"), after(Dispute.REJECTED).mistakes)
    }

    @Test
    fun `if all other answers are correct, a disputed one does not stop the series`() {
        val set = tasks("a", 10)
        val log = answers(set, wrong = setOf("a-1"))
        val pool = pool(topics, set, log, mapOf(1L to Dispute.OPEN))

        assertTrue(series.afterSet(set, log.ids(), pool).isComplete)
    }

    @Test
    fun `a set with only disputed answers is neither complete nor failed`() {
        val set = tasks("a", 1)
        val log = answers(set, wrong = setOf("a-1"))
        val pool = pool(topics, set, log, mapOf(1L to Dispute.OPEN))
        val before = series.copy(mistakes = setOf("a-1", "a-7"), failedSets = 1)

        assertEquals(series.copy(mistakes = setOf("a-7"), failedSets = 1), before.afterSet(set, log.ids(), pool))
    }

    @Test
    fun `a series can have one part, several parts or the whole topic`() {
        val parts = (1..3).map { part("a", it) }
        val lost = TaskInfo("lost", MODULE, "a", "gap", source = "a:9")
        val tasks = (1..3).flatMap { partTasks("a", it, count = 3) } + lost
        val pool = pool(topics, tasks, parts = parts)

        fun choose(vararg ids: String) = series.copy(parts = ids.toSet()).chooseSet(pool, random).toSet()

        assertEquals(partTasks("a", 2, count = 3).toSet(), choose("a:2"))
        assertEquals((partTasks("a", 1, count = 3) + partTasks("a", 3, count = 3)).toSet(), choose("a:1", "a:3"))
        assertEquals(tasks.toSet(), choose())
        assertEquals(emptySet(), choose("a:8"))
    }

    @Test
    fun `a task hidden during the set does not count and does not come back`() {
        val set = tasks("a", 10)
        val log = answers(set, wrong = setOf("a-1", "a-2"))

        val oneHidden = pool(topics, set, log, hiddenTasks = setOf("a-1"))
        val bothHidden = pool(topics, set, log, hiddenTasks = setOf("a-1", "a-2"))
        val after = series.afterSet(set, log.ids(), oneHidden)

        assertEquals(setOf("a-2"), after.mistakes)
        assertEquals(emptyList(), after.chooseSet(bothHidden, random).filter { it.id in setOf("a-1", "a-2") })
        assertTrue(series.afterSet(set, log.ids(), bothHidden).isComplete)
    }

    @Test
    fun `a set without tasks changes nothing`() {
        val set = tasks("a", 1)
        val log = answers(set, wrong = setOf("a-1"))
        val hidden = pool(topics, set, log, hiddenTasks = setOf("a-1"))

        assertEquals(series, series.afterSet(emptyList(), emptySet(), pool(topics, emptyList())))
        assertEquals(series, series.afterSet(set, log.ids(), hidden))
    }

    private fun answer(set: List<TaskInfo>, wrong: Set<String>, before: Series = series): Series {
        val log = answers(set, wrong)

        return before.afterSet(set, log.ids(), pool(topics, set, log))
    }

    private fun answers(set: List<TaskInfo>, wrong: Set<String>): List<Attempt> =
        set.mapIndexed { index, task -> attempt(index + 1L, task.id !in wrong, taskId = task.id) }

    private fun List<Attempt>.ids(): Set<Long> = map { it.id }.toSet()
}
