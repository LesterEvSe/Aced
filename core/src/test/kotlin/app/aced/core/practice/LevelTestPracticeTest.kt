package app.aced.core.practice

import app.aced.core.content.TopicPart
import app.aced.core.content.bankModules
import app.aced.core.learning.LevelTestState
import java.io.IOException
import java.time.ZonedDateTime
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.time.TestTimeSource

private const val FIRST = "tenses"
private const val SECOND = "passive"

/** The level test from its start to its result, with breaks. */
class LevelTestPracticeTest {
    private val module = checkNotNull(bankModules.find("b2-first"))
    private val parts = listOf(part(FIRST, "book:1"), part(FIRST, "book:2"), part(SECOND, "book:3"))
    private val tasks = parts.flatMap { part ->
        (1..10).map { gapTask("${part.topic}-${part.id.last()}-$it", part.topic, part.id) }
    }

    private val store = FakeStore(module, tasks, parts)
    private val now = ZonedDateTime.parse("2027-03-01T12:00:00+02:00[Europe/Kyiv]")

    @Test
    fun `the user can stop and go on later`() {
        val before = open()
        assertEquals(Progress(1, 4), progressOf(before))
        answerTasks(before, count = 1)

        val after = open(seed = 2)
        assertEquals(Progress(2, 4), progressOf(after))
        answerTasks(after, count = 3)

        val asked = store.saved.map { it.task.id }
        assertEquals(checkNotNull(store.levelTest).tasks, asked)
        assertEquals(listOf(FIRST, FIRST, SECOND, SECOND), store.saved.map { it.task.topic })
        assertEquals(setOf(PracticeMode.LEVEL_TEST), store.saved.map { it.mode }.toSet())

        val result = assertNotNull(assertIs<PracticeState.SetDone>(after.state).levelTest)
        assertEquals(LevelTestState.FINISHED, result.state)
        assertEquals(listOf(true, true), result.topics.map { it.isKnown })
    }

    @Test
    fun `a finished or declined test does not begin again by itself`() {
        answerTasks(open(), count = 4)
        assertEquals(PracticeState.NoTasks, open().state)

        store.levelTest = store.levelTest?.copy(isDeclined = true)
        assertEquals(PracticeState.NoTasks, open().state)
        assertEquals(4, store.saved.size)
    }

    @Test
    fun `a new test has its own answers, and the old ones still start no part`() {
        answerTasks(open(), count = 4)
        store.levelTest = null

        val again = open()
        assertEquals(Progress(1, 4), progressOf(again))
        assertEquals(4, store.levelTest?.afterAttempt)

        val session = Practice(PracticeRequest.Learning, store, { now }, TestTimeSource(), Random(1))
        await { session.startSet() }
        assertEquals(parts[0], assertIs<PracticeState.Reading>(session.state).part)
    }

    @Test
    fun `a task can be hidden, disputed or deleted in the middle, and the test ends`() {
        val test = open()

        await { test.answer("wrong") }
        await { test.hideTask() }
        await { test.next() }
        await { test.answer("wrong") }
        await { test.dispute() }

        // A later file takes one of the tasks that are left away.
        val left = checkNotNull(store.levelTest).tasks.drop(2)
        store.tasks = store.tasks.filter { it.id != left.first() }

        val after = open()
        assertEquals(Progress(2, 2), progressOf(after))
        answerTasks(after, count = 1)

        val result = assertNotNull(assertIs<PracticeState.SetDone>(after.state).levelTest)
        assertEquals(LevelTestState.FINISHED, result.state)
        assertEquals(listOf(0, 1), result.topics.map { it.correct })
    }

    @Test
    fun `a start that fails in the middle does not choose other tasks`() {
        store.isBroken = true
        val test = practice(seed = 1)
        assertFailsWith<IOException> { await { test.startSet() } }
        assertEquals(PracticeState.Starting, test.state)

        store.isBroken = false
        await { test.startSet() }
        val chosen = store.levelTest

        open(seed = 5)
        assertEquals(chosen, store.levelTest)
    }

    @Test
    fun `without tasks nothing is saved`() {
        store.tasks = emptyList()

        assertEquals(PracticeState.NoTasks, open().state)
        assertEquals(null, store.levelTest)
    }

    private fun practice(seed: Int) =
        Practice(PracticeRequest.LevelTest, store, { now }, TestTimeSource(), Random(seed))

    private fun open(seed: Int = 1): Practice {
        val test = practice(seed)
        await { test.startSet() }

        return test
    }

    private fun progressOf(practice: Practice) = assertIs<PracticeState.Asking>(practice.state).progress

    private fun part(topic: String, source: String) =
        TopicPart(topic, id = source, title = "Part $source", sources = listOf(source), words = 600)
}
