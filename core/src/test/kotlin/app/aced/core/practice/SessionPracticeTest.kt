package app.aced.core.practice

import app.aced.core.content.TopicPart
import app.aced.core.content.bankModules
import app.aced.core.learning.Dispute
import app.aced.core.learning.Letter
import app.aced.core.learning.PartKey
import app.aced.core.learning.SessionStep
import app.aced.core.learning.TestKind
import app.aced.core.learning.TopicGrade
import app.aced.core.learning.testOf
import java.io.IOException
import java.time.ZonedDateTime
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.TestTimeSource

private const val FIRST = "verb-patterns"
private const val CLOSED = "causative"

/** The whole way of a learning session: read, practise, repeat. */
class SessionPracticeTest {
    private val module = checkNotNull(bankModules.find("b2-first"))
    private val parts = listOf(part(FIRST, "book:1"), part(FIRST, "book:2"), part(CLOSED, "book:3"))
    private val tasks = parts.flatMap { part ->
        (1..30).map { gapTask("${part.id}-$it", part.topic, part.id) }
    }

    private val store = FakeStore(module, tasks, parts).apply { openTopics = setOf(FIRST) }
    private var now = ZonedDateTime.parse("2027-03-01T12:00:00+02:00[Europe/Kyiv]")

    @Test
    fun `the first session reads the first part and practises it`() {
        val session = start()

        assertEquals(PracticeState.Reading(parts[0], SessionStep.Practise(parts[0], 10)), session.state)

        await { session.startSet() }
        assertEquals(Progress(1, 10), assertIs<PracticeState.Asking>(session.state).progress)
        answerTasks(session, count = 10)

        val done = setDone(session)
        assertEquals(10, done.correct)
        assertEquals(SessionStep.Practise(parts[0], 10), done.step)
        assertNull(done.nextStep)
        assertFalse(done.hasNextSet)
        assertEquals(setOf("book:1"), store.saved.map { it.task.source }.toSet())
        assertEquals(setOf(PracticeMode.DAILY), store.saved.map { it.mode }.toSet())
    }

    @Test
    fun `with 7 correct answers the second session has the second part, with 6 the first one again`() {
        for ((correct, expected) in listOf(7 to parts[1], 6 to parts[0])) {
            val phone = FakeStore(module, tasks, parts).apply { openTopics = setOf(FIRST) }
            val first = start(phone)
            await { first.startSet() }
            answerTasks(first, correct)
            answerTasks(first, 10 - correct, answer = "wrong")

            now = now.plusDays(1)
            val second = start(phone)
            val practice = SessionStep.Practise(expected, 10, fromEarlier = if (expected == parts[1]) 3 else 0)
            assertEquals(PracticeState.Reading(expected, practice), second.state)

            await { second.startSet() }
            answerTasks(second, count = 10)
            val practised = setDone(second)

            assertEquals(practice, practised.step)
            assertEquals(SessionStep.Repeat(5), practised.nextStep)
            assertTrue(practised.hasNextSet)

            await { second.startSet() }
            answerTasks(second, count = 5)
            assertEquals(SessionStep.Repeat(5), setDone(second).step)
            assertFalse(setDone(second).hasNextSet)
        }
    }

    @Test
    fun `a passed test finishes the topic, and the next session opens a closed one`() {
        solveBothParts()

        val test = start()
        answerTasks(test, count = 19)
        assertEquals(emptyList(), store.tests)
        answerTasks(test, count = 1)

        val done = setDone(test)
        assertEquals(TopicGrade.Graded(Letter.A_PLUS, 100), done.test?.grade)
        assertEquals(listOf("Part book:1" to 10, "Part book:2" to 10), done.test?.sections?.map { it.title to it.correct })
        assertEquals(SessionStep.Test(testOf(topicOf(FIRST)), 20), done.step)
        assertEquals(SessionStep.Repeat(5), done.nextStep)
        assertEquals(true, store.tests.single().isPlanned)
        assertEquals(setOf(FIRST), store.openTopics)

        val next = start()
        assertEquals(setOf(FIRST, CLOSED), store.openTopics)
        assertEquals(parts[2], assertIs<PracticeState.Reading>(next.state).part)
    }

    @Test
    fun `a test left before the end has no result, but its answers count`() {
        solveBothParts()
        val answers = store.saved.size

        val left = start()
        answerTasks(left, count = 19)

        assertEquals(emptyList(), store.tests)
        assertEquals(answers + 19, store.saved.size)
        assertEquals(Progress(1, 20), assertIs<PracticeState.Asking>(start().state).progress)
    }

    @Test
    fun `a dispute in the result of a test changes its grade, and the test is saved once`() {
        solveBothParts()
        val test = start()
        answerTasks(test, count = 3, answer = "wrong")
        answerTasks(test, count = 17)

        // 17 of 20 is not an A, 17 of 18 is one.
        assertEquals(85, setDone(test).test?.grade?.percent)
        assertEquals(false, setDone(test).test?.isPassed)

        for (mistake in setDone(test).mistakes.take(2)) {
            await { test.dispute(mistake.attemptId) }
        }

        assertEquals(94, setDone(test).test?.grade?.percent)
        assertEquals(1, store.tests.size)
        assertEquals(parts[2], assertIs<PracticeState.Reading>(start().state).part)
    }

    @Test
    fun `a test by hand that was not passed is not the first of the two tests`() {
        val test = byHand(TestKind.TOPIC, FIRST)
        await { test.startSet() }
        answerTasks(test, count = 20, answer = "wrong")

        assertEquals(false, store.tests.single().isPlanned)
        assertEquals(0, setDone(test).test?.grade?.percent)
        assertFalse(setDone(test).hasNextSet)
        assertEquals(PracticeMode.SERIES, store.saved.first().mode)

        // The topic is taught from its first part, like after any other wrong answers.
        assertEquals(parts[0], assertIs<PracticeState.Reading>(start().state).part)
    }

    @Test
    fun `a test by hand that was passed finishes a topic that was never learned`() {
        val test = byHand(TestKind.TOPIC, FIRST)
        await { test.startSet() }
        answerTasks(test, count = 20)

        assertEquals(parts[2], assertIs<PracticeState.Reading>(start().state).part)
    }

    @Test
    fun `a test of a group can be done at any time and has tasks of all its topics`() {
        val group = topicOf(CLOSED).group
        store.tasks = tasks + (1..30).map { gapTask("other-$it", "passive", "book:4") }

        val test = byHand(TestKind.GROUP, group)
        await { test.startSet() }
        answerTasks(test, count = 30)

        assertEquals(mapOf("passive" to 15, CLOSED to 15), store.saved.groupingBy { it.task.topic }.eachCount())
        assertEquals(listOf("passive", CLOSED), setDone(test).test?.sections?.map { it.topic })
        assertEquals(setOf(FIRST), store.openTopics)
        assertEquals(false, store.tests.single().isPlanned)
    }

    @Test
    fun `a closed app leaves the answers, and the next session starts with a new choice`() {
        val session = start()
        await { session.startSet() }
        answerTasks(session, count = 3)

        val again = start()

        assertEquals(3, store.saved.size)
        assertEquals(parts[0], assertIs<PracticeState.Reading>(again.state).part)

        await { again.startSet() }
        assertEquals(Progress(1, 10), assertIs<PracticeState.Asking>(again.state).progress)
    }

    @Test
    fun `every step can fail and be started again`() {
        store.isBroken = true
        val session = practice(store)
        assertFailsWith<IOException> { await { session.startSet() } }
        assertEquals(PracticeState.Starting, session.state)

        store.isBroken = false
        await { session.startSet() }
        val reading = session.state

        store.isBroken = true
        assertFailsWith<IOException> { await { session.startSet() } }
        assertEquals(reading, session.state)

        store.isBroken = false
        await { session.startSet() }
        assertIs<PracticeState.Asking>(session.state)
    }

    @Test
    fun `a test whose end cannot be saved is not lost`() {
        solveBothParts()
        val session = start()
        answerTasks(session, count = 19)
        await { session.answer("right") }

        store.isBroken = true
        assertFailsWith<IOException> { await { session.next() } }
        assertIs<PracticeState.Answered>(session.state)

        store.isBroken = false
        await { session.next() }
        assertEquals(1, store.tests.size)
    }

    @Test
    fun `a mistake of any step can be disputed, and the session goes on`() {
        solve("book:1", correct = 6)
        now = now.plusDays(1)

        val session = start()
        await { session.startSet() }
        answerTasks(session, count = 1, answer = "wrong")
        answerTasks(session, count = 9)
        dispute(session)

        val practised = setDone(session)
        assertEquals(SessionStep.Practise(parts[0], 10), practised.step)
        assertEquals(SessionStep.Repeat(5), practised.nextStep)
        assertEquals(9, practised.all)

        await { session.startSet() }
        answerTasks(session, count = 1, answer = "wrong")
        answerTasks(session, count = 4)
        dispute(session)

        assertEquals(SessionStep.Repeat(5), setDone(session).step)
        assertEquals(4, setDone(session).all)
        assertEquals(2, store.disputes.size)
    }

    @Test
    fun `a disputed answer is not repeated and does not count for the next part until it is accepted`() {
        val session = start()
        await { session.startSet() }
        answerTasks(session, count = 4, answer = "wrong")
        answerTasks(session, count = 6)

        val mistake = setDone(session).mistakes.first()
        await { session.dispute(mistake.attemptId) }
        now = now.plusDays(1)

        val open = start()
        val asked = store.saved.size
        assertEquals(parts[0], assertIs<PracticeState.Reading>(open.state).part)
        await { open.startSet() }
        answerTasks(open, count = 10)
        await { open.startSet() }
        answerTasks(open, count = 5)
        assertFalse(mistake.taskId in store.saved.drop(asked).map { it.task.id })

        // 6 correct answers are not enough, but the accepted one is the seventh.
        store.saved.subList(asked, store.saved.size).clear()
        store.disputes[mistake.attemptId] = Dispute.ACCEPTED
        val accepted = start()
        assertEquals(parts[1], assertIs<PracticeState.Reading>(accepted.state).part)
    }

    @Test
    fun `without tasks there is nothing to learn, and the user can look again`() {
        store.tasks = emptyList()
        val session = start()
        assertEquals(PracticeState.NoTasks, session.state)

        store.tasks = tasks
        await { session.startSet() }
        assertIs<PracticeState.Reading>(session.state)
    }

    @Test
    fun `if the part has no tasks, the session ends with the reading`() {
        store.tasks = tasks.filter { it.source != "book:1" }
        val session = start()
        val reading = PracticeState.Reading(parts[0], nextStep = null)

        assertEquals(reading, session.state)
        await { session.startSet() }
        assertEquals(reading, session.state)
    }

    @Test
    fun `a series can have only one part`() {
        val request = PracticeRequest.OneTopic(FIRST, parts = setOf("book:2"))
        val series = Practice(request, store, { now }, TestTimeSource(), Random(1))

        await { series.startSet() }
        answerTasks(series, count = 10)

        assertEquals(setOf("book:2"), store.saved.map { it.task.source }.toSet())
        assertEquals(PracticeMode.SERIES, store.saved.first().mode)
    }

    private fun practice(phone: FakeStore) =
        Practice(PracticeRequest.Learning, phone, { now }, TestTimeSource(), Random(1))

    private fun start(phone: FakeStore = store): Practice {
        val session = practice(phone)
        await { session.startSet() }

        return session
    }

    private fun byHand(kind: TestKind, id: String) =
        Practice(PracticeRequest.Test(kind, id), store, { now }, TestTimeSource(), Random(1))

    private fun topicOf(id: String) = module.topics.first { it.id == id }

    /** After it the test of the first topic comes. */
    private fun solveBothParts() {
        store.readPercents[PartKey(FIRST, "book:1")] = 100
        solve("book:1")
        solve("book:2")
    }

    /** One set of a part, chosen by the user. */
    private fun solve(part: String, correct: Int = 10) {
        val request = PracticeRequest.OneTopic(FIRST, parts = setOf(part))
        val series = Practice(request, store, { now }, TestTimeSource(), Random(1))

        await { series.startSet() }
        answerTasks(series, correct)
        answerTasks(series, 10 - correct, answer = "wrong")
    }

    private fun dispute(session: Practice) {
        val mistake = setDone(session).mistakes.single()
        await { session.dispute(mistake.attemptId) }

        assertTrue(setDone(session).mistakes.single().isDisputed)
    }

    private fun setDone(practice: Practice): PracticeState.SetDone = assertIs(practice.state)

    private fun part(topic: String, source: String) =
        TopicPart(topic, id = source, title = "Part $source", sources = listOf(source), words = 600)
}
