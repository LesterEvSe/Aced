package app.aced.core.newtasks

import app.aced.core.learning.DailyGoals
import app.aced.core.learning.LearningProgress
import app.aced.core.learning.TODAY
import app.aced.core.learning.TaskInfo
import app.aced.core.learning.pool
import app.aced.core.learning.readOverview
import app.aced.core.learning.tasks
import app.aced.core.learning.topic
import kotlin.test.Test
import kotlin.test.assertEquals

class AutoTopicsTest {
    private val topics = listOf(
        topic("strong", start = 3.0),
        topic("weak", start = 0.0),
        topic("middle", start = 1.0),
        topic("good", start = 2.0),
    )
    private val all = topics.map { it.id }.toSet()

    @Test
    fun `the weakest open topics that need tasks are chosen, at most three`() {
        assertEquals(listOf("weak", "middle", "good"), choose(open = all))
        assertEquals(listOf("middle", "strong"), choose(open = setOf("strong", "middle")))
    }

    @Test
    fun `a topic with 10 unseen tasks needs no new ones`() {
        assertEquals(listOf("middle", "good", "strong"), choose(all, tasks("weak", 10)))
        assertEquals(listOf("weak", "middle", "good"), choose(all, tasks("weak", 9)))
    }

    @Test
    fun `if no topic needs tasks, the weakest open one is chosen`() {
        val enough = topics.flatMap { tasks(it.id, 10) }

        assertEquals(listOf("weak"), choose(all, enough))
        assertEquals(listOf("good"), choose(setOf("strong", "good"), enough))
    }

    @Test
    fun `without an open topic nothing is chosen`() {
        assertEquals(emptyList(), choose(open = emptySet()))
    }

    private fun choose(open: Set<String>, tasks: List<TaskInfo> = emptyList()): List<String> {
        val overview = readOverview(pool(topics, tasks), LearningProgress(open), DailyGoals(), TODAY)

        return chooseAutoTopics(overview).map { it.id }
    }
}
