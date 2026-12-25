package app.aced.core.learning

import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals

private const val DRAWS = 10_000

class WeakTopicsTest {
    private val random = Random(5)

    @Test
    fun `the chance is proportional to 1 - strength`() {
        // The weights are 0.8 and 0.4, so "weak" gets two of three draws.
        val strengths = mapOf("weak" to 0.2, "better" to 0.6)
        val weak = count("weak", strengths)

        assertEquals(2.0 / 3, weak.toDouble() / DRAWS, absoluteTolerance = 0.02)
    }

    @Test
    fun `if every strength is 1, all topics have the same chance`() {
        val first = count("first", mapOf("first" to 1.0, "second" to 1.0))

        assertEquals(1.0 / 2, first.toDouble() / DRAWS, absoluteTolerance = 0.02)
    }

    @Test
    fun `nearly 1 still works`() {
        val strengths = mapOf("first" to 1 - 1e-15, "second" to 1 - 1e-15)
        val first = count("first", strengths)

        assertEquals(1.0 / 2, first.toDouble() / DRAWS, absoluteTolerance = 0.02)
    }

    @Test
    fun `a topic with strength 1 is used only when the others are empty`() {
        val tasks = tasks("known", 5) + tasks("weak", 5)
        val chosen = chooseWeak(10, tasks, mapOf("known" to 1.0, "weak" to 0.5), random)

        assertEquals(List(5) { "weak" } + List(5) { "known" }, chosen.map { it.topic })
    }

    private fun count(topic: String, strengths: Map<String, Double>): Int {
        val drawn = List(DRAWS) { drawTopic(strengths, random) }

        return drawn.count { it == topic }
    }
}
