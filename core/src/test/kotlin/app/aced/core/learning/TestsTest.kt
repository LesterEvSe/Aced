package app.aced.core.learning

import app.aced.core.content.Topic
import java.time.LocalDate
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

private const val SEEDS = 50

/** The tests of topics and groups, section 7.11 of the plan. */
class TestsTest {
    private val topics = listOf(topic("a"), topic("b"), topic("c", group = 2), topic("d", group = 2))
    private val parts = (1..5).map { part("a", it) } + part("b", 1) + part("c", 1) + part("d", 1)
    private val tasks = parts.flatMap { partTasks(it.topic, it.id.last().digitToInt(), count = 40) }
    private val open = LearningProgress(topics.map { it.id }.toSet())

    /** 10 correct answers in every part of the first topic. */
    private val learned = answers(parts.take(5).flatMap { tasksOf(it.id, from = 1, count = 10) }, correct = 50)

    @Test
    fun `a topic test has 20 tasks, spread evenly over the parts, unseen ones first`() {
        val pool = pool(topics, tasks, learned, parts = parts)

        repeat(SEEDS) { seed ->
            val chosen = chooseTest(testOf(topics[0]), pool, open, Random(seed))

            assertEquals(List(5) { 4 }, chosen.groupingBy { it.source }.eachCount().values.toList())
            assertEquals(20, chosen.toSet().size)
            assertTrue(chosen.all(pool::isUnseen))
        }
    }

    @Test
    fun `a group test has 30 tasks and at least 2 of every topic`() {
        val few = tasks.filter { it.topic != "b" } + partTasks("b", 1, count = 2)
        val pool = pool(topics, few, parts = parts)

        repeat(SEEDS) { seed ->
            val chosen = chooseTest(testOf(pool.module.groups[0]), pool, open, Random(seed))

            assertEquals(mapOf("a" to 28, "b" to 2), chosen.groupingBy { it.topic }.eachCount())
        }
    }

    @Test
    fun `with fewer tasks a test has all of them, and with more than 20 parts one of each`() {
        val small = pool(topics, partTasks("a", 1, count = 3) + partTasks("a", 2, count = 1), parts = parts)
        assertEquals(4, chooseTest(testOf(topics[0]), small, open, Random(1)).toSet().size)
        assertEquals(4, countTestTasks(testOf(topics[0]), small))
        assertEquals(0, countTestTasks(testOf(topics[1]), small))

        val manyParts = (1..25).map { part("a", it) }
        val many = pool(topics, (1..25).flatMap { partTasks("a", it, count = 3) }, parts = manyParts)
        val chosen = chooseTest(testOf(topics[0]), many, open, Random(1))
        assertEquals(25, chosen.map { it.source }.toSet().size)
        assertEquals(25, chosen.size)
    }

    @Test
    fun `with 18 of 20 the topic is finished, with 17 its weak parts come again`() {
        val passed = test(mistakes = mapOf("a:2" to 1, "a:4" to 1))
        assertEquals(TopicGrade.Graded(Letter.A, 90), resultOf(passed).grade)
        assertEquals("b", plan(passed).topic?.id)

        val failed = test(mistakes = mapOf("a:2" to 2, "a:4" to 1))
        assertEquals(TopicGrade.Graded(Letter.B, 85), resultOf(failed).grade)
        assertFalse(resultOf(failed).isPassed)
        assertEquals("a:2", plan(failed).part?.id)
        assertEquals(SessionStep.Read(parts[1]), plan(failed).steps.first())
    }

    @Test
    fun `at most the three weakest parts come again, then the second test, then the next topic`() {
        val failed = test(mistakes = mapOf("a:1" to 1, "a:2" to 3, "a:3" to 2, "a:4" to 1, "a:5" to 4))
        assertEquals(listOf("a:2", "a:3", "a:5"), findWeakParts(failed.saved, poolOf(failed)).map { it.id })

        // Every part comes once more, with any result.
        var state = failed

        for (id in listOf("a:2", "a:3", "a:5")) {
            assertEquals(id, plan(state).part?.id)

            state = state.practise(id, count = 6)
            assertEquals(id, plan(state).part?.id)

            state = state.practise(id, count = 1)
        }

        assertEquals(SessionStep.Test(testOf(topics[0]), 20), plan(state).steps.first())

        val second = state.addTest(mistakes = mapOf("a:1" to 4, "a:2" to 4, "a:3" to 4))
        assertFalse(readTestResult(second.saved, poolOf(second)).isPassed)
        assertEquals("b", plan(second).topic?.id)
    }

    @Test
    fun `the second test has other tasks, also if all were seen`() {
        val few = parts.take(5).flatMap { partTasks("a", it.id.last().digitToInt(), count = 10) }
        val asked = parts.take(5).flatMap { tasksOf(it.id, from = 1, count = 4) }
        val log = answers(few, correct = 50) + answers(asked, correct = 0, firstId = 51)
        val later = few - asked.toSet()
        val again = answers(later, correct = later.size, firstId = 71)

        val first = SavedTest(TestKind.TOPIC, "a", TODAY, (51L..70L).toList(), isPlanned = true)
        val pool = pool(topics, few, log + again, parts = parts)

        repeat(SEEDS) { seed ->
            val chosen = chooseTest(testOf(topics[0]), pool, open.copy(tests = listOf(first)), Random(seed))

            assertEquals(20, chosen.toSet().size)
            assertTrue(chosen.none { it in asked })
        }
    }

    @Test
    fun `a test by hand never counts as the first or the second one`() {
        val byHand = test(mistakes = mapOf("a:2" to 3), isPlanned = false)
        assertEquals(SessionStep.Test(testOf(topics[0]), 20), plan(byHand).steps.first())

        val again = byHand.addTest(mistakes = mapOf("a:3" to 3), isPlanned = false)
        assertEquals(SessionStep.Test(testOf(topics[0]), 20), plan(again).steps.first())

        val passed = again.addTest(mistakes = emptyMap(), isPlanned = false)
        assertEquals("b", plan(passed).topic?.id)
    }

    @Test
    fun `after the last topic of a group comes its test once, with any result`() {
        val finished = open.copy(finishedTopics = setOf("a", "b"))
        val session = planSession(pool(topics, tasks, parts = parts), finished, TODAY)

        assertEquals(listOf<SessionStep>(SessionStep.Test(testOf(groupOf(topics[0])), 30)), session.steps)
        assertNull(session.topic)

        val answered = answers(tasks.filter { it.topic == "a" }.take(30), correct = 0)
        val saved = SavedTest(TestKind.GROUP, "group-1", TODAY, answered.map { it.id }, isPlanned = true)
        val after = planSession(pool(topics, tasks, answered, parts = parts), finished.copy(tests = listOf(saved)), TODAY)

        assertEquals("c", after.topic?.id)
    }

    @Test
    fun `a group is complete when all its topics with tasks are finished`() {
        // The path starts with "b", because the level test has moved "a" to the end.
        val level = LevelTest(listOf("a:1-1", "a:2-1"), afterAttempt = 0)
        val log = answers(tasks.filter { it.id in level.tasks }, correct = 2).map { it.copy(isLevelTest = true) }
        val known = open.copy(levelTest = level, finishedTopics = setOf("b"))

        assertEquals("c", planSession(pool(topics, tasks, log, parts = parts), known, TODAY).topic?.id)

        val withoutB = pool(topics, tasks.filter { it.topic != "b" }, parts = parts)
        val onlyA = open.copy(finishedTopics = setOf("a"))

        // One topic is not worth a second test about the same.
        assertEquals("c", planSession(withoutB, onlyA, TODAY).topic?.id)
    }

    @Test
    fun `the result names the correct answers of every part`() {
        val result = resultOf(test(mistakes = mapOf("a:2" to 1, "a:5" to 3)))

        assertEquals(16 to 20, result.correct to result.all)
        assertEquals(listOf(4, 3, 4, 4, 1), result.sections.map { it.correct })
        assertEquals(listOf(4, 4, 4, 4, 4), result.sections.map { it.all })
        assertEquals("Part 2 of a", result.sections[1].title)
    }

    @Test
    fun `disputed and hidden tasks do not count`() {
        val state = test(mistakes = mapOf("a:2" to 4))
        val wrong = state.log.filter { it.id in state.saved.attempts && !it.correct }
        val pool = pool(
            topics = topics,
            tasks = tasks,
            log = state.log,
            disputes = mapOf(wrong[0].id to Dispute.OPEN, wrong[1].id to Dispute.ACCEPTED),
            hiddenTasks = setOf(wrong[2].taskId),
            parts = parts,
        )

        // 20 tasks without the open one and the hidden one, and one mistake is left.
        val result = readTestResult(state.saved, pool)
        assertEquals(17 to 18, result.correct to result.all)

        val nothing = pool(topics, tasks, state.log, hiddenTasks = tasks.map { it.id }.toSet(), parts = parts)
        assertNull(readTestResult(state.saved, nothing).grade)
        assertFalse(readTestResult(state.saved, nothing).isPassed)
    }

    @Test
    fun `the overview has the latest and the best result, and it does not change when the topic fades`() {
        val good = test(mistakes = mapOf("a:2" to 1), isPlanned = false)
        val bad = good.addTest(mistakes = mapOf("a:3" to 4), isPlanned = false)

        val today = overview(bad, TODAY).groups[0].topics[0]
        assertEquals(80, today.tests.latest?.grade?.percent)
        assertEquals(95, today.tests.best?.grade?.percent)
        assertFalse(today.isFading)

        val later = overview(bad, TODAY.plusDays(17)).groups[0].topics[0]
        assertTrue(later.isFading)
        assertEquals(today.tests, later.tests)
    }

    @Test
    fun `a group names the topic that fades from day 17 until its next correct answer`() {
        val four = listOf(topic("a"), topic("b"), topic("c"), topic("d"))
        val recent = answers(tasks.filter { it.topic != "b" }.take(400), correct = 400)
        val old = Attempt(1_000, TODAY.minusDays(17), "b:1-1", MODULE, "b", correct = true)
        val saved = SavedTest(TestKind.GROUP, "group-1", TODAY.minusDays(17), listOf(1_000), isPlanned = true)
        val progress = open.copy(tests = listOf(saved))

        fun group(log: List<Attempt>, day: LocalDate): GroupStatus =
            readOverview(pool(four, tasks, log, parts = parts), progress, DailyGoals(), day).groups.single()

        assertEquals(emptyList(), group(recent + old, TODAY.minusDays(1)).fadingTopics)

        val fading = group(recent + old, TODAY)
        assertEquals(listOf("b"), fading.fadingTopics.map { it.topic.id })

        val wrong = Attempt(1_001, TODAY, "b:1-2", MODULE, "b", correct = false)
        assertEquals(1, group(recent + old + wrong, TODAY).fadingTopics.size)

        val solved = group(recent + old + wrong.copy(correct = true), TODAY)
        assertEquals(emptyList(), solved.fadingTopics)
        assertEquals(fading.tests, solved.tests)
    }

    @Test
    fun `they are saved as text, and a damaged line is left out`() {
        val tests = listOf(
            SavedTest(TestKind.TOPIC, "a", TODAY, listOf(1, 2, 3), isPlanned = true),
            SavedTest(TestKind.GROUP, "group-1", TODAY.plusDays(1), listOf(4), isPlanned = false),
        )
        val text = writeTests(tests)

        assertEquals("topic a 2027-03-01 planned 1,2,3", text.lines().first())
        assertEquals(tests, readTests(text))
        assertEquals(tests, readTests("topic a 2027-03-01 planned \nother a 2027-03-01 planned 1\n$text\nx"))
        assertEquals(emptyList(), readTests("topic a 2027-13-01 planned 1"))
        assertEquals(emptyList(), readTests(null))
    }

    /** The log and the tests of the topic "a" at one moment. */
    private inner class State(val log: List<Attempt>, val tests: List<SavedTest>) {
        val saved get() = tests.last()

        /** Wrong answers at tasks that were not asked yet. */
        fun practise(part: String, count: Int): State {
            val asked = log.map { it.taskId }.toSet()
            val new = tasks.filter { it.source == part && it.id !in asked }.take(count)

            return State(log + answers(new, correct = 0, firstId = log.size + 1L), tests)
        }

        /** 4 tasks of every part. The key of [mistakes] is a part. */
        fun addTest(mistakes: Map<String, Int>, isPlanned: Boolean = true): State {
            val asked = log.map { it.taskId }.toSet()
            val answers = mutableListOf<Attempt>()

            for (part in parts.take(5)) {
                val new = tasks.filter { it.source == part.id && it.id !in asked }.take(4)
                val firstId = log.size + answers.size + 1L

                answers += answers(new, correct = 4 - (mistakes[part.id] ?: 0), firstId = firstId)
            }

            val saved = SavedTest(TestKind.TOPIC, "a", TODAY, answers.map { it.id }, isPlanned)

            return State(log + answers, tests + saved)
        }
    }

    private fun test(mistakes: Map<String, Int>, isPlanned: Boolean = true) =
        State(learned, emptyList()).addTest(mistakes, isPlanned)

    private fun poolOf(state: State) = pool(topics, tasks, state.log, parts = parts)

    private fun resultOf(state: State) = readTestResult(state.saved, poolOf(state))

    private fun plan(state: State) = planSession(poolOf(state), open.copy(tests = state.tests), TODAY)

    private fun overview(state: State, day: LocalDate) =
        readOverview(poolOf(state), open.copy(tests = state.tests), DailyGoals(), day)

    private fun groupOf(topic: Topic) = pool(topics, tasks).module.groups.first { it.id == topic.group }

    private fun tasksOf(part: String, from: Int, count: Int) =
        tasks.filter { it.source == part }.drop(from - 1).take(count)
}
