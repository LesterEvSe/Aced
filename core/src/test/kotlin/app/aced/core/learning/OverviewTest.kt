package app.aced.core.learning

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class OverviewTest {
    private val topics = listOf(topic("a", start = 1.5), topic("b", block = 2), topic("c", block = 3))

    @Test
    fun `at the start every topic has its starting strength and no answers`() {
        val overview = read(pool(topics, tasks("a", 12) + tasks("b", 3)), open = setOf("a", "b"))
        val (first, second, third) = overview.topics

        assertEquals(listOf(50, 20, 20), overview.topics.map { it.strengthPercent })
        assertEquals(listOf(true, true, false), overview.topics.map { it.isOpen })
        assertEquals(listOf(12, 3, 0), overview.topics.map { it.unseen })
        assertFalse(first.needsNewTasks)
        assertTrue(second.needsNewTasks)
        assertEquals(TopicGrade.NotEnoughAnswers(0), third.grade)
        assertFalse(third.isFading)
    }

    @Test
    fun `the weakest topic is an open one`() {
        val pool = pool(topics, emptyList())

        assertEquals("b", read(pool, open = setOf("a", "b")).weakestOpen?.topic?.id)
        assertEquals("a", read(pool, open = setOf("a")).weakestOpen?.topic?.id)
        assertNull(read(pool, open = emptySet()).weakestOpen)
    }

    @Test
    fun `a topic without a grade can be fading`() {
        val old = attempt(1, correct = true, TODAY.minusDays(17), "a-1").copy(topic = "a")
        val first = read(pool(topics, tasks("a", 1), listOf(old)), open = emptySet()).topics.first()

        assertTrue(first.isFading)
        assertEquals(TopicGrade.NotEnoughAnswers(1), first.grade)
    }

    @Test
    fun `answers at a hidden task stay in the goal and the streak, but leave the topic`() {
        val log = listOf(
            attempt(1, correct = true, TODAY.minusDays(1), "a-1").copy(topic = "a"),
            attempt(2, correct = true, TODAY, "a-1").copy(topic = "a"),
        )
        val pool = pool(topics, tasks("a", 1), log, hiddenTasks = setOf("a-1"))
        val overview = readOverview(pool, LearningProgress(setOf("a")), DailyGoals(mapOf(TODAY.minusDays(1) to 1)), TODAY)

        assertEquals(1, overview.answersToday)
        assertEquals(2, overview.streak)
        assertEquals(0, overview.solvedThisWeek.sum())
        assertEquals(TopicGrade.NotEnoughAnswers(0), overview.topics.first().grade)
        assertEquals(50, overview.topics.first().strengthPercent)
    }

    @Test
    fun `the strength is rounded down without losing a point`() {
        val status = read(pool(topics, emptyList()), open = emptySet()).topics.first()

        assertEquals(29, status.copy(strength = 0.29).strengthPercent)
        assertEquals(71, status.copy(strength = 0.7149).strengthPercent)
        assertEquals(31, status.copy(strength = 0.319).strengthPercent)
    }

    private fun read(pool: TaskPool, open: Set<String>) =
        readOverview(pool, LearningProgress(open), DailyGoals(), TODAY)
}
