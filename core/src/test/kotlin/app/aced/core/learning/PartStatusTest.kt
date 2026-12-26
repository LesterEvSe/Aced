package app.aced.core.learning

import java.time.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class PartStatusTest {
    private val topics = listOf(topic("a"), topic("b"))
    private val parts = listOf(part("a", 1), part("a", 2))
    private val big = partTasks("a", 1, count = 40)
    private val small = partTasks("a", 2, count = 12)

    @Test
    fun `a part with 40 tasks is learned with 18 of 20 correct answers`() {
        assertEquals(TopicGrade.Graded(Letter.A, 90), read(big, answered = 20, correct = 18).result)
        assertTrue(read(big, answered = 20, correct = 18).isLearned)

        assertFalse(read(big, answered = 20, correct = 17).isLearned)
        assertFalse(read(big, answered = 19, correct = 19).isLearned)
        assertEquals(TopicGrade.NotEnoughAnswers(19, needed = 20), read(big, answered = 19, correct = 19).result)
    }

    @Test
    fun `a part with 12 tasks is learned with 11 of 12 correct answers`() {
        assertTrue(read(small, answered = 12, correct = 11).isLearned)
        assertFalse(read(small, answered = 12, correct = 10).isLearned)
        assertEquals(TopicGrade.NotEnoughAnswers(11, needed = 12), read(small, answered = 11, correct = 11).result)
    }

    @Test
    fun `after 17 days without a correct answer it is not learned until the next correct one`() {
        val learned = answers(big.take(20), correct = 18, date = TODAY.minusDays(17))

        assertTrue(read(learned, TODAY.minusDays(1)).isLearned)
        assertFalse(read(learned, TODAY).isLearned)
        assertEquals(TopicGrade.Fading, read(learned, TODAY).result)

        val wrong = attempt(21, correct = false, TODAY, "a:1-21")
        val correct = attempt(22, correct = true, TODAY, "a:1-22")

        assertFalse(read(learned + wrong, TODAY).isLearned)
        assertTrue(read(learned + correct, TODAY).isLearned)
    }

    @Test
    fun `only the last 20 rated answers count`() {
        val wrong = answers(big.take(20), correct = 0, date = TODAY.minusDays(3))
        val correct = answers(big.drop(20), correct = 20, firstId = 21)

        assertTrue(read(wrong + correct, TODAY).isLearned)

        // The next day they are not rated again.
        val again = answers(big.take(20), correct = 20, date = TODAY.minusDays(2), firstId = 21)
        assertFalse(read(wrong + again, TODAY).isLearned)
    }

    @Test
    fun `a part is started when it was read to the end or a task was answered`() {
        assertFalse(read(emptyList(), TODAY).isStarted)
        assertFalse(read(emptyList(), TODAY, readPercent = 99).isStarted)
        assertTrue(read(emptyList(), TODAY, readPercent = 100).isStarted)
        assertTrue(read(answers(big.take(1), correct = 0), TODAY).isStarted)
    }

    @Test
    fun `an answer in the level test does not start a part, but a later one does`() {
        val tested = answers(big.take(2), correct = 1).map { it.copy(isLevelTest = true) }

        assertFalse(read(tested, TODAY).isStarted)
        assertTrue(read(tested, TODAY, readPercent = 100).isStarted)
        assertTrue(read(tested + attempt(3, correct = false, taskId = "a:1-1"), TODAY).isStarted)

        // It is an answer like every other one.
        assertEquals(TopicGrade.NotEnoughAnswers(2, needed = 20), read(tested, TODAY).result)
        assertEquals(38, read(tested, TODAY).unseen)
    }

    @Test
    fun `a new part loses its mark when it is read or practised, but not by the level test`() {
        val new = TopicsAndParts(topics = setOf("a"), parts = setOf(PartKey("a", "a:1")))
        val tested = answers(big.take(1), correct = 1).map { it.copy(isLevelTest = true) }
        val practised = answers(big.take(1), correct = 1)

        fun marks(log: List<Attempt>, percent: Int): List<Boolean> {
            val pool = pool(topics, big + small, log, parts = parts)
            val progress = LearningProgress(emptySet(), mapOf(PartKey("a", "a:1") to percent), newContent = new)
            val topic = readOverview(pool, progress, DailyGoals(), TODAY).topics.first()

            return listOf(topic.isNew) + topic.parts.map { it.isNew }
        }

        assertEquals(listOf(true, true, false), marks(emptyList(), percent = 0))
        assertEquals(listOf(true, true, false), marks(tested, percent = 0))
        assertEquals(listOf(false, false, false), marks(practised, percent = 0))
        assertEquals(listOf(false, false, false), marks(emptyList(), percent = 10))
    }

    @Test
    fun `without tasks a part is never learned`() {
        val pool = pool(topics, emptyList(), parts = parts)
        val status = readPartStatus(parts[0], pool, LearningProgress(emptySet()), TODAY)

        assertEquals(TopicGrade.NotEnoughAnswers(0, needed = 0), status.result)
        assertFalse(status.isLearned)
    }

    @Test
    fun `an answer counts for the part and the topic that the task has now`() {
        // The task moved from the topic "b", and the last one was deleted.
        val log = listOf(
            attempt(1, correct = true, taskId = "a:1-1").copy(topic = "b"),
            attempt(2, correct = true, taskId = "gone").copy(topic = "a"),
        )
        val pool = pool(topics, big + small, log, parts = parts)

        assertEquals(listOf(true), pool.historyOf(parts[0]).rated)
        assertEquals(emptyList(), pool.historyOf(parts[1]).rated)
        assertEquals(emptyList(), pool.historyOf(pool.partsOf("b").single()).rated)
        assertEquals(listOf(true), pool.historyOf("b").rated)
    }

    @Test
    fun `two topics with the same source keep their tasks`() {
        val shared = listOf("a", "b").map { part(it, 1).copy(id = "book:1", sources = listOf("book:1")) }
        val second = listOf("a", "b").map { part(it, 2) }
        val tasks = tasks("a", 2) + tasks("b", 3)
        val pool = pool(topics, tasks, parts = shared + second)

        assertEquals(listOf(2, 3), shared.map { pool.tasksOf(it).size })
    }

    @Test
    fun `a topic without parts is one part with all its tasks`() {
        val pool = pool(topics, big + tasks("b", 7), parts = parts)
        val whole = pool.partsOf("b").single()

        assertEquals("b", whole.title)
        assertEquals(7, pool.tasksOf(whole).size)
        assertEquals(listOf("a:1", "a:2", "b"), pool.parts.map { it.id })
    }

    @Test
    fun `the only part of a page has all tasks, also those with an unknown source`() {
        val pool = pool(topics, big + small, parts = listOf(part("a", 1)))

        assertEquals(52, pool.tasksOf(part("a", 1)).size)
    }

    @Test
    fun `the overview shows the parts of every topic`() {
        val log = answers(small, correct = 12)
        val pool = pool(topics, big + small, log, parts = parts)
        val progress = LearningProgress(setOf("a"), mapOf(PartKey("a", "a:1") to 40))
        val topic = readOverview(pool, progress, DailyGoals(), TODAY).topics.first()

        assertEquals(1, topic.learnedParts)
        assertEquals(listOf(40, 0), topic.parts.map { it.readPercent })
        assertEquals(listOf(40, 12), topic.parts.map { it.tasks })
        assertEquals(listOf(40, 0), topic.parts.map { it.unseen })
        assertEquals(listOf(5, 5), topic.parts.map { it.part.minutes })
    }

    private fun read(tasks: List<TaskInfo>, answered: Int, correct: Int): PartStatus {
        val part = parts.first { it.id == tasks.first().source }
        val pool = pool(topics, big + small, answers(tasks.take(answered), correct), parts = parts)

        return readPartStatus(part, pool, LearningProgress(emptySet()), TODAY)
    }

    /** The first part after these answers. */
    private fun read(log: List<Attempt>, day: LocalDate, readPercent: Int = 0): PartStatus {
        val pool = pool(topics, big + small, log, parts = parts)
        val progress = LearningProgress(emptySet(), mapOf(PartKey("a", "a:1") to readPercent))

        return readPartStatus(parts[0], pool, progress, day)
    }
}
