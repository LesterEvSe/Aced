package app.aced.core.practice

import app.aced.core.content.TopicPart
import app.aced.core.content.bankModules
import app.aced.core.learning.Dispute
import app.aced.core.learning.PartKey
import app.aced.core.learning.SessionStep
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
private const val CLOSED = "used-to"

/** The whole way of a learning session: repeat, read, practise. */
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
            answerTasks(second, count = 5)
            val repeated = setDone(second)

            assertEquals(SessionStep.Repeat(5), repeated.step)
            assertEquals(SessionStep.Read(expected), repeated.nextStep)
            assertTrue(repeated.hasNextSet)

            await { second.startSet() }
            assertEquals(expected, assertIs<PracticeState.Reading>(second.state).part)
        }
    }

    @Test
    fun `the mixed set finishes the topic, and the next session opens a closed one`() {
        store.readPercents[PartKey(FIRST, "book:1")] = 100
        solve("book:1")
        solve("book:2")

        val mixed = start()
        answerTasks(mixed, count = 5)
        assertEquals(SessionStep.Mixed(module.topics.first { it.id == FIRST }, 10), setDone(mixed).nextStep)

        await { mixed.startSet() }
        answerTasks(mixed, count = 9)
        assertEquals(emptySet(), store.finishedTopics)
        answerTasks(mixed, count = 1)

        assertEquals(setOf(FIRST), store.finishedTopics)
        assertFalse(setDone(mixed).hasNextSet)
        assertEquals(setOf(FIRST), store.openTopics)

        val next = start()
        assertEquals(setOf(FIRST, CLOSED), store.openTopics)
        answerTasks(next, count = 5)
        assertEquals(SessionStep.Read(parts[2]), setDone(next).nextStep)
    }

    @Test
    fun `a closed app leaves the answers, and the next session starts with a new choice`() {
        val session = start()
        await { session.startSet() }
        answerTasks(session, count = 3)

        val again = start()

        assertEquals(3, store.saved.size)
        assertEquals(Progress(1, 5), assertIs<PracticeState.Asking>(again.state).progress)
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
    fun `a mixed set whose end cannot be saved is not lost`() {
        store.readPercents[PartKey(FIRST, "book:1")] = 100
        solve("book:1")
        solve("book:2")
        val session = start()
        answerTasks(session, count = 5)
        await { session.startSet() }
        answerTasks(session, count = 9)
        await { session.answer("right") }

        store.isBroken = true
        assertFailsWith<IOException> { await { session.next() } }
        assertIs<PracticeState.Answered>(session.state)

        store.isBroken = false
        await { session.next() }
        assertEquals(setOf(FIRST), store.finishedTopics)
    }

    @Test
    fun `a mistake of any step can be disputed, and the session goes on`() {
        solve("book:1", correct = 6)
        now = now.plusDays(1)

        val session = start()
        answerTasks(session, count = 1, answer = "wrong")
        answerTasks(session, count = 4)
        dispute(session)

        val repeated = setDone(session)
        assertEquals(SessionStep.Repeat(5), repeated.step)
        assertEquals(SessionStep.Read(parts[0]), repeated.nextStep)
        assertEquals(4, repeated.all)

        await { session.startSet() }
        await { session.startSet() }
        answerTasks(session, count = 1, answer = "wrong")
        answerTasks(session, count = 9)
        dispute(session)

        assertEquals(SessionStep.Practise(parts[0], 10), setDone(session).step)
        assertEquals(9, setDone(session).all)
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
        answerTasks(open, count = 5)
        assertFalse(mistake.taskId in store.saved.drop(asked).map { it.task.id })

        // 6 correct answers are not enough, but the accepted one is the seventh.
        store.saved.subList(asked, store.saved.size).clear()
        store.disputes[mistake.attemptId] = Dispute.ACCEPTED
        val accepted = start()
        answerTasks(accepted, count = 5)
        assertEquals(SessionStep.Read(parts[1]), setDone(accepted).nextStep)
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
