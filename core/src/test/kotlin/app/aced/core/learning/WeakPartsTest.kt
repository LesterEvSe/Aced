package app.aced.core.learning

import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

private const val DRAWS = 10_000

class WeakPartsTest {
    private val random = Random(5)

    @Test
    fun `the chance is proportional to 1 - strength`() {
        // The weights are 0.8 and 0.4, so "weak" gets two of three draws.
        val weak = countFirst(listOf(0.2, 0.6))

        assertEquals(2.0 / 3, weak.toDouble() / DRAWS, absoluteTolerance = 0.02)
    }

    @Test
    fun `if every strength is 1, all parts have the same chance`() {
        val first = countFirst(listOf(1.0, 1.0))

        assertEquals(1.0 / 2, first.toDouble() / DRAWS, absoluteTolerance = 0.02)
    }

    @Test
    fun `nearly 1 still works`() {
        val first = countFirst(listOf(1 - 1e-15, 1 - 1e-15))

        assertEquals(1.0 / 2, first.toDouble() / DRAWS, absoluteTolerance = 0.02)
    }

    @Test
    fun `a part with strength 1 is used only when the others are empty`() {
        val groups = listOf(TaskGroup(tasks("known", 5), 1.0), TaskGroup(tasks("weak", 5), 0.5))
        val chosen = drawTasks(10, groups, random)

        assertEquals(List(5) { "weak" } + List(5) { "known" }, chosen.map { it.topic })
    }

    @Test
    fun `the weak part of a topic gets more places than its strong part`() {
        val strong = partTasks("a", 1, count = 60)
        val weak = partTasks("a", 2, count = 60)
        val log = answers(strong.take(20), correct = 20) + answers(weak.take(20), correct = 0, firstId = 21)
        val pool = pool(listOf(topic("a")), strong + weak, log, parts = listOf(part("a", 1), part("a", 2)))

        // 20 correct answers in a row give a strength of 81%, and 20 wrong ones 5%.
        val chosen = List(200) { seed -> chooseWeak(6, pool.tasks, pool, TODAY, Random(seed)) }.flatten()
        val share = chosen.count { it in weak }.toDouble() / chosen.size

        assertEquals(0.95 / (0.95 + 0.19), share, absoluteTolerance = 0.03)
        assertTrue(chosen.all(pool::isUnseen))
    }

    @Test
    fun `a task whose section is gone can still be chosen`() {
        val lost = TaskInfo("lost", MODULE, "a", "gap", source = "a:9")
        val parts = listOf(part("a", 1), part("a", 2))
        val pool = pool(listOf(topic("a")), partTasks("a", 1, count = 3) + lost, parts = parts)

        assertEquals(pool.tasks.toSet(), chooseWeak(10, pool.tasks, pool, TODAY, random).toSet())
    }

    private fun countFirst(strengths: List<Double>): Int = List(DRAWS) { drawGroup(strengths, random) }.count { it == 0 }
}
