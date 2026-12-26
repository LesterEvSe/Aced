package app.aced.core.learning

import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

private const val SEEDS = 50

class LearningSessionTest {
    private val topics = listOf(topic("a"), topic("b"), topic("c"), topic("d"))
    private val parts = listOf(part("a", 1), part("a", 2), part("b", 1), part("c", 1), part("d", 1))
    private val tasks = parts.flatMap { partTasks(it.topic, it.id.last().digitToInt(), count = 30) }
    private val open = LearningProgress(setOf("a", "c"))
    private val yesterday = TODAY.minusDays(1)

    @Test
    fun `the first session has no repetition, then the first part and 10 tasks of it`() {
        val session = plan(emptyList(), open)

        assertEquals(listOf(SessionStep.Read(parts[0]), SessionStep.Practise(parts[0], 10)), session.steps)
        assertEquals("a", session.topic?.id)
        assertEquals(parts[0], session.part)
        assertFalse(session.opensTopic)

        val chosen = choose(session.steps[1], emptyList(), open)
        assertEquals(10, chosen.toSet().size)
        assertTrue(chosen.all { it.source == "a:1" })
    }

    @Test
    fun `with 7 correct answers the next part comes, with 6 the same one again`() {
        val first = partTasks("a", 1, count = 10)

        assertEquals("a:2", plan(answers(first, correct = 7, yesterday), open).part?.id)
        assertEquals("a:1", plan(answers(first, correct = 6, yesterday), open).part?.id)
    }

    @Test
    fun `a part without 5 unseen tasks does not come again`() {
        val answered = partTasks("a", 1, count = 25)

        assertEquals("a:1", plan(answers(answered, correct = 0), open).part?.id)
        assertEquals("a:2", plan(answers(partTasks("a", 1, count = 26), correct = 0), open).part?.id)
    }

    @Test
    fun `a part that was only read is practised next, before a new one`() {
        val progress = open.copy(readPercents = mapOf(PartKey("a", "a:1") to 100))
        val session = plan(emptyList(), progress)

        assertEquals("a:1", session.part?.id)
        assertEquals(listOf(SessionStep.Read(parts[0]), SessionStep.Practise(parts[0], 10), SessionStep.Repeat(5)), session.steps)
    }

    @Test
    fun `a part with completed theory is practised at once, also after bad answers`() {
        val completed = open.copy(theoryDone = setOf(PartKey("a", "a:1")))
        val practice = SessionStep.Practise(parts[0], 10)

        assertEquals(listOf<SessionStep>(practice), plan(emptyList(), completed).steps)

        val badly = answers(partTasks("a", 1, count = 10), correct = 2, yesterday)
        assertEquals(practice, plan(badly, completed).steps.first())
        assertFalse(plan(badly, completed).steps.any { it is SessionStep.Read })
    }

    @Test
    fun `a part with completed theory does not jump over the parts before it`() {
        val completed = open.copy(theoryDone = setOf(PartKey("a", "a:2")))

        assertEquals("a:1", plan(emptyList(), completed).part?.id)
        assertEquals(SessionStep.Read(parts[0]), plan(emptyList(), completed).steps.first())
    }

    @Test
    fun `a part with completed theory and without tasks is left out`() {
        val pool = pool(topics, partTasks("a", 2, count = 20), parts = parts)
        val completed = open.copy(theoryDone = setOf(PartKey("a", "a:1")))

        assertEquals("a:2", planSession(pool, completed, TODAY).part?.id)
    }

    @Test
    fun `scrolling to the end does not leave the theory out`() {
        val read = open.copy(readPercents = mapOf(PartKey("a", "a:1") to 100))

        assertEquals(SessionStep.Read(parts[0]), plan(emptyList(), read).steps.first())
    }

    @Test
    fun `a new part starts with its theory also when the topic has an A`() {
        val long = partTasks("a", 1, count = 60)
        val log = answers(long.take(50), correct = 50, yesterday)
        val session = planSession(pool(topics, long + partTasks("a", 2, count = 30), log, parts = parts), open, TODAY)

        assertEquals(listOf(SessionStep.Read(parts[1]), SessionStep.Practise(parts[1], 10, 3)), session.steps.take(2))
    }

    @Test
    fun `3 of the 10 tasks come from earlier parts that the user has started`() {
        val log = answers(partTasks("a", 1, count = 10), correct = 10, yesterday)
        val practice = plan(log, open).steps[1]

        assertEquals(SessionStep.Practise(parts[1], tasks = 10, fromEarlier = 3), practice)

        repeat(SEEDS) { seed ->
            val chosen = choose(practice, log, open, Random(seed))

            assertEquals(10, chosen.toSet().size)
            assertEquals(mapOf("a:1" to 3, "a:2" to 7), chosen.groupingBy { it.source }.eachCount())
        }
    }

    @Test
    fun `earlier tasks that are due wait for the repetition`() {
        val answered = partTasks("a", 1, count = 10)
        val log = answers(answered, correct = 8, TODAY.minusDays(10))
        val pool = pool(topics, answered + partTasks("a", 2, count = 30), log, parts = parts)
        val session = planSession(pool, open, TODAY)
        val chosen = chooseStepTasks(session.steps[1], pool, open, TODAY, Random(1))

        val due = answered.takeLast(2).map { it.id }.toSet()
        assertFalse(chosen.any { it.id in due })
        assertEquals(3, chosen.count { it.source == "a:1" })
    }

    @Test
    fun `7 answers in a part are enough if 5 of them are correct`() {
        val first = partTasks("a", 1, count = 7)

        assertEquals("a:2", plan(answers(first, correct = 5, yesterday), open).part?.id)
        assertEquals("a:1", plan(answers(first, correct = 4, yesterday), open).part?.id)
        assertEquals("a:1", plan(answers(first.take(6), correct = 6, yesterday), open).part?.id)
    }

    @Test
    fun `after the last part comes the test of the topic`() {
        val log = finishParts("a:1", "a:2")
        val session = plan(log, open)

        assertEquals(listOf(SessionStep.Test(testOf(topics[0]), 20), SessionStep.Repeat(5)), session.steps)
        assertNull(session.part)

        repeat(SEEDS) { seed ->
            val chosen = choose(session.steps[0], log, open, Random(seed))

            assertEquals(20, chosen.toSet().size)
            assertEquals(mapOf("a:1" to 10, "a:2" to 10), chosen.groupingBy { it.source }.eachCount())
        }
    }

    @Test
    fun `after a finished topic comes the next one on the path, open or closed`() {
        val log = finishParts("a:1", "a:2")
        val afterFirst = plan(log, open.copy(finishedTopics = setOf("a")))

        assertEquals("b:1", afterFirst.part?.id)
        assertTrue(afterFirst.opensTopic)

        val afterSecond = plan(log, open.copy(finishedTopics = setOf("a", "b")))

        assertEquals("c:1", afterSecond.part?.id)
        assertFalse(afterSecond.opensTopic)
    }

    @Test
    fun `a topic without theory keeps its place on the path, and one without tasks is left out`() {
        val done = open.copy(finishedTopics = setOf("a"))
        val withoutTheory = pool(topics, tasks, parts = parts.filter { it.topic != "b" })
        val withoutTasks = pool(topics, tasks.filter { it.topic != "b" }, parts = parts)

        assertEquals("b", planSession(withoutTheory, done, TODAY).topic?.id)
        assertEquals("c", planSession(withoutTasks, done, TODAY).topic?.id)
    }

    @Test
    fun `an open topic without theory has only practice, and one without tasks is left out`() {
        val pool = pool(topics, tasks, parts = parts.filter { it.topic != "a" })
        val session = planSession(pool, open, TODAY)

        assertEquals(listOf("a"), listOfNotNull(session.part?.id))
        assertTrue(session.steps.single() is SessionStep.Practise)

        val withoutTasks = pool(topics, tasks.filter { it.topic != "a" }, parts = parts)
        assertEquals("b", planSession(withoutTasks, open, TODAY).topic?.id)
    }

    @Test
    fun `a part without tasks is only read`() {
        val pool = pool(topics, partTasks("a", 2, count = 20), parts = parts)

        assertEquals(listOf<SessionStep>(SessionStep.Read(parts[0])), planSession(pool, open, TODAY).steps)

        val read = open.copy(readPercents = mapOf(PartKey("a", "a:1") to 100))
        assertEquals("a:2", planSession(pool, read, TODAY).part?.id)
    }

    @Test
    fun `when every topic is finished a session has 15 tasks`() {
        val groupTest = SavedTest(TestKind.GROUP, "group-1", TODAY, attempts = listOf(1), isPlanned = true)
        val done = open.copy(finishedTopics = setOf("a", "b", "c", "d"), tests = listOf(groupTest))
        val log = finishParts("a:1", "a:2", "c:1")
        val session = plan(log, done)

        assertNull(session.topic)
        assertEquals(listOf(SessionStep.Weak(10), SessionStep.Repeat(5)), session.steps)

        val chosen = choose(session.steps[0], log, done)
        assertEquals(10, chosen.toSet().size)
        assertTrue(chosen.all { it.topic in done.openTopics })

        assertEquals(listOf<SessionStep>(SessionStep.Weak(15)), plan(emptyList(), done).steps)
    }

    @Test
    fun `without tasks a session has no steps`() {
        assertEquals(emptyList(), planSession(pool(topics, emptyList(), parts = parts), open, TODAY).steps)
        assertEquals(emptyList(), planSession(pool(topics, emptyList()), open, TODAY).steps)
    }

    @Test
    fun `due tasks are repeated first, at most 5`() {
        val wrong = partTasks("a", 1, count = 7)
        val log = wrong.mapIndexed { index, task ->
            attempt(index + 1L, correct = false, TODAY.minusDays(20L - index), task.id).copy(topic = "a")
        }

        repeat(SEEDS) { seed ->
            val chosen = choose(SessionStep.Repeat(5), log, open, Random(seed))

            assertEquals(wrong.take(5).toSet(), chosen.toSet())
        }
    }

    @Test
    fun `the other places go to started parts, unseen tasks first`() {
        val log = listOf(
            attempt(1, correct = false, TODAY.minusDays(3), "a:1-1"),
            attempt(2, correct = true, TODAY.minusDays(3), "a:1-2"),
        )

        repeat(SEEDS) { seed ->
            val chosen = choose(SessionStep.Repeat(5), log, open, Random(seed)).map { it.id }

            assertEquals(5, chosen.toSet().size)
            assertTrue("a:1-1" in chosen)
            assertFalse("a:1-2" in chosen)
            assertTrue(chosen.all { it.startsWith("a:1") })
        }
    }

    @Test
    fun `a learned part gets a place only if nothing else is left`() {
        val learned = answers(partTasks("a", 1, count = 20), correct = 20)
        val weak = answers(partTasks("a", 2, count = 1), correct = 1, firstId = 21)

        repeat(SEEDS) { seed ->
            val both = choose(SessionStep.Repeat(5), learned + weak, open, Random(seed))
            assertTrue(both.all { it.source == "a:2" })

            val alone = choose(SessionStep.Repeat(5), learned, open, Random(seed))
            assertEquals(5, alone.size)
            assertTrue(alone.all { it.source == "a:1" })
        }

        // The other part has only 2 tasks, so 3 places are left.
        val few = pool(topics, partTasks("a", 1, count = 30) + partTasks("a", 2, count = 2), learned + weak, parts = parts)
        val chosen = chooseStepTasks(SessionStep.Repeat(5), few, open, TODAY, Random(1))

        assertEquals(mapOf("a:2" to 2, "a:1" to 3), chosen.groupingBy { it.source }.eachCount())
    }

    @Test
    fun `tasks of a closed topic and tasks over the limit of the day are not repeated`() {
        val closed = answers(partTasks("b", 1, count = 10), correct = 5, yesterday)
        assertFalse(plan(closed, open).steps.any { it is SessionStep.Repeat })

        // 30 repetitions are done today, and one more task is due.
        val wrong = partTasks("a", 1, count = 30) + partTasks("a", 2, count = 1)
        val before = answers(wrong, correct = 0, yesterday)
        val done = answers(wrong.take(30), correct = 30, firstId = 32)

        repeat(SEEDS) { seed ->
            assertFalse(choose(SessionStep.Repeat(5), before + done, open, Random(seed)).any { it.id == "a:2-1" })
        }
    }

    @Test
    fun `the number of repeated tasks in the plan is right`() {
        val pool = pool(topics, partTasks("a", 1, count = 3), answers(partTasks("a", 1, count = 1), 1), parts = parts)
        val step = planSession(pool, open, TODAY).steps.last()

        assertEquals(SessionStep.Repeat(3), step)
        assertEquals(3, chooseStepTasks(step, pool, open, TODAY, Random(1)).size)
    }

    /** 10 correct answers today in each of these parts. */
    private fun finishParts(vararg ids: String): List<Attempt> {
        val answered = ids.flatMap { id -> tasks.filter { it.source == id }.take(10) }

        return answers(answered, correct = answered.size)
    }

    private fun plan(log: List<Attempt>, progress: LearningProgress): LearningSession =
        planSession(pool(topics, tasks, log, parts = parts), progress, TODAY)

    private fun choose(
        step: SessionStep,
        log: List<Attempt>,
        progress: LearningProgress,
        random: Random = Random(1),
    ): List<TaskInfo> = chooseStepTasks(step, pool(topics, tasks, log, parts = parts), progress, TODAY, random)
}
