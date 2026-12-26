package app.aced.core.learning

import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

private const val SEEDS = 50

class LevelTestTest {
    private val topics = listOf(topic("a"), topic("b"), topic("empty"), topic("c", group = 2))
    private val parts = listOf(part("a", 1), part("a", 2), part("b", 1), part("c", 1))
    private val tasks = parts.flatMap { partTasks(it.topic, it.id.last().digitToInt(), count = 30) }

    private val test = LevelTest(listOf("a:1-1", "a:2-1", "b:1-1", "b:1-2", "c:1-1", "c:1-2"), afterAttempt = 0)

    @Test
    fun `it has 2 tasks of every topic with tasks, from two parts, in the order of the path`() {
        repeat(SEEDS) { seed ->
            val chosen = chooseLevelTest(pool(topics, tasks, parts = parts), Random(seed))

            assertEquals(listOf("a", "a", "b", "b", "c", "c"), chosen.map { it.topic })
            assertEquals(setOf("a:1", "a:2"), chosen.take(2).map { it.source }.toSet())
            assertEquals(6, chosen.toSet().size)
        }
    }

    @Test
    fun `unseen tasks come first, and among them those that cannot be guessed`() {
        val gaps = tasks("a", 4)
        val choices = (5..20).map { TaskInfo("a-$it", MODULE, "a", "choice", "book:1") }
        val seenGaps = answers(gaps.take(3), correct = 3)

        repeat(SEEDS) { seed ->
            val fresh = chooseLevelTest(pool(topics, gaps + choices), Random(seed))
            assertTrue(fresh.all { it.type == "gap" })

            // Only one gap is unseen, so a choice takes the second place.
            val later = chooseLevelTest(pool(topics, gaps + choices, seenGaps), Random(seed))
            assertEquals("a-4", later[0].id)
            assertEquals("choice", later[1].type)
        }
    }

    @Test
    fun `a topic with one task has one place and is never known`() {
        val pool = pool(topics, tasks("a", 1), level(1 to true).map { it.copy(taskId = "a-1") })
        val chosen = chooseLevelTest(pool, Random(1))
        val topic = readLevelTestTopics(LevelTest(listOf("a-1"), 0), pool).single()

        assertEquals(1, chosen.size)
        assertEquals(1, countLevelTasks(pool))
        assertEquals(1, topic.correct)
        assertFalse(topic.isKnown)
    }

    @Test
    fun `without a test the path is the order of the exam`() {
        assertEquals(listOf("a", "b", "empty", "c"), path(emptyList(), test = null))
    }

    @Test
    fun `known topics go to the end, the others keep their order`() {
        val aAndB = level(1 to true, 2 to true, 3 to true, 4 to false)
        assertEquals(listOf("b", "empty", "c", "a"), path(aAndB))

        val both = level(1 to true, 2 to true, 3 to true, 4 to true)
        assertEquals(listOf("empty", "c", "a", "b"), path(both))

        // The mark to stop does not take the results away.
        assertEquals(listOf("empty", "c", "a", "b"), path(both, test.copy(isDeclined = true)))
    }

    @Test
    fun `a topic that came later stays in its place`() {
        val more = topics.take(1) + topic("later") + topics.drop(1)
        val pool = pool(more, tasks + tasks("later", 5), level(1 to true, 2 to true), parts = parts)
        val order = findPath(pool, LearningProgress(emptySet(), levelTest = test)).map { it.id }

        assertEquals(listOf("later", "b", "empty", "c", "a"), order)
    }

    @Test
    fun `a dispute counts only after the user has accepted it`() {
        val log = level(1 to true, 2 to false)

        assertEquals("a", path(log).first())
        assertEquals("a", path(log, disputes = mapOf(2L to Dispute.OPEN)).first())
        assertEquals("a", path(log, disputes = mapOf(2L to Dispute.ACCEPTED)).last())
    }

    @Test
    fun `the state says how far the test is`() {
        assertEquals(LevelTestStatus(LevelTestState.NOT_STARTED, 0, 6, emptyList()), status(emptyList(), test = null))
        assertTrue(status(emptyList(), test = null).isOffered)

        val running = status(level(1 to true, 2 to false))
        assertEquals(LevelTestState.RUNNING, running.state)
        assertEquals(2 to 6, running.answered to running.all)
        assertTrue(running.isOffered)
        assertEquals(listOf(1, 0, 0), running.topics.map { it.correct })

        val declined = status(level(1 to true), test.copy(isDeclined = true))
        assertEquals(LevelTestState.DECLINED, declined.state)
        assertFalse(declined.isOffered)

        val all = level(1 to true, 2 to false, 3 to true, 4 to true, 5 to false, 6 to false)
        assertEquals(LevelTestState.FINISHED, status(all).state)
        assertFalse(status(all).isOffered)

        assertEquals(LevelTestState.DECLINED, status(emptyList(), LevelTest.DECLINED_AT_ONCE).state)
    }

    @Test
    fun `without tasks the test is not offered`() {
        assertFalse(readLevelTestStatus(null, pool(topics, emptyList())).isOffered)
    }

    @Test
    fun `hidden and deleted tasks leave a running test, so it can be finished`() {
        val log = level(1 to true, 2 to true, 3 to true, 4 to true)
        val pool = pool(topics, tasks.filter { it.id != "c:1-1" }, log, hiddenTasks = setOf("c:1-2"), parts = parts)
        val status = readLevelTestStatus(test, pool)

        assertEquals(LevelTestState.FINISHED, status.state)
        assertEquals(4 to 4, status.answered to status.all)
        assertEquals(emptyList(), findLevelTasksLeft(test, pool))
    }

    @Test
    fun `answers outside of the test and of an earlier test do not count`() {
        val daily = answers(tasks.take(1), correct = 1)
        assertEquals(0, status(daily).answered)

        val old = level(1 to true, 2 to true)
        assertEquals(0, status(old, test.copy(afterAttempt = 2)).answered)
        assertEquals("a", path(old, test.copy(afterAttempt = 2)).first())
    }

    @Test
    fun `a mistake in the test is repeated only after its part was started`() {
        val wrong = level(1 to false, 3 to false).map { it.copy(date = TODAY.minusDays(5)) }
        val open = LearningProgress(setOf("a", "b"), levelTest = test)

        val before = pool(topics, tasks, wrong, parts = parts)
        assertEquals(emptyList(), findAllowed(before, open, TODAY).due)
        assertFalse(planSession(before, open, TODAY).steps.any { it is SessionStep.Repeat })

        val read = open.copy(readPercents = mapOf(PartKey("a", "a:1") to 100))
        assertEquals(listOf("a:1-1"), findAllowed(before, read, TODAY).due.map { it.id })

        val practised = pool(topics, tasks, wrong + answer(9, "b:1-9"), parts = parts)
        assertEquals(listOf("b:1-1"), findAllowed(practised, open, TODAY).due.map { it.id })
    }

    @Test
    fun `after the test a session begins with the first part of a topic`() {
        val log = level(1 to false, 2 to true, 3 to true, 4 to false, 5 to false, 6 to true)
        val pool = pool(topics, tasks, log, parts = parts)
        val session = planSession(pool, LearningProgress(setOf("a"), levelTest = test), TODAY)

        assertEquals(listOf(SessionStep.Read(parts[0]), SessionStep.Practise(parts[0], 10)), session.steps)
    }

    @Test
    fun `a topic that only the test has asked does not fade`() {
        val long = TODAY.minusDays(60)
        val tested = level(1 to true, 2 to true).map { it.copy(date = long) }

        assertFalse(overview(tested).topics.first().isFading)
        assertTrue(overview(tested + answer(9, "a:1-9").copy(date = long)).topics.first().isFading)
    }

    @Test
    fun `it is saved as text, and a damaged text is no test`() {
        for (saved in listOf(test, test.copy(isDeclined = true), LevelTest.DECLINED_AT_ONCE)) {
            assertEquals(saved, readLevelTest(saved.toText()))
        }

        for (damaged in listOf(null, "", "\n", "started", "started x", "other 5")) {
            assertNull(readLevelTest(damaged))
        }
    }

    /** Answers to the tasks of the test, by their place in it. */
    private fun level(vararg results: Pair<Int, Boolean>): List<Attempt> = results.map { (number, isCorrect) ->
        answer(number.toLong(), test.tasks[number - 1]).copy(correct = isCorrect, isLevelTest = true)
    }

    private fun answer(id: Long, task: String) =
        Attempt(id, TODAY, task, MODULE, topic = task.substringBefore(':'), correct = true)

    private fun path(
        log: List<Attempt>,
        test: LevelTest? = this.test,
        disputes: Map<Long, Dispute> = emptyMap(),
    ): List<String> {
        val pool = pool(topics, tasks, log, disputes, parts = parts)

        return findPath(pool, LearningProgress(emptySet(), levelTest = test)).map { it.id }
    }

    private fun status(log: List<Attempt>, test: LevelTest? = this.test): LevelTestStatus =
        readLevelTestStatus(test, pool(topics, tasks, log, parts = parts))

    private fun overview(log: List<Attempt>): Overview {
        val progress = LearningProgress(emptySet(), levelTest = test)

        return readOverview(pool(topics, tasks, log, parts = parts), progress, DailyGoals(), TODAY)
    }
}
