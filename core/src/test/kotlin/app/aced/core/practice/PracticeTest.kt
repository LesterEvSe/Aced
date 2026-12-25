package app.aced.core.practice

import app.aced.core.content.Task
import app.aced.core.content.bankModules
import app.aced.core.content.json
import app.aced.core.format.Question
import app.aced.core.format.WrongReason
import app.aced.core.learning.Dispute
import java.io.IOException
import java.time.LocalDate
import java.time.ZonedDateTime
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlin.time.TestTimeSource
import kotlinx.serialization.json.jsonObject

private const val TOPIC = "verb-patterns"

class PracticeTest {
    private val module = checkNotNull(bankModules.find("b2-first"))
    private val tasks = (1..12).map { gapTask("task-$it") }
    private val store = FakeStore(module, tasks)

    private var now = ZonedDateTime.parse("2027-03-01T12:00:00+02:00[Europe/Kyiv]")
    private val timeSource = TestTimeSource()

    private val daily = newPractice(PracticeRequest.Daily(size = 10))
    private val series = newPractice(PracticeRequest.OneTopic(TOPIC))

    @Test
    fun `a set shows a question, the result and the next question`() {
        await { daily.startSet() }
        assertEquals(Progress(1, 10), asking(daily).progress)

        await { daily.answer("right") }
        val answered = answered(daily)
        assertTrue(answered.result.isCorrect)
        assertEquals(listOf("right"), answered.result.correctAnswers)
        assertEquals("murphy5:53A", answered.result.source)
        assertEquals(TOPIC, answered.result.topic)
        assertEquals(Progress(1, 10), answered.progress)

        await { daily.next() }
        assertEquals(Progress(2, 10), asking(daily).progress)
    }

    @Test
    fun `the attempt has everything that the log needs`() {
        daily.onShow()
        await { daily.startSet() }
        timeSource += 12.seconds
        await { daily.answer(" Wrong one") }

        val attempt = store.saved.single()

        assertEquals(now, attempt.time)
        assertEquals(answered(daily).result.taskId, attempt.task.id)
        assertEquals(PracticeMode.DAILY, attempt.mode)
        assertEquals(" Wrong one", attempt.answer)
        assertEquals(12, attempt.seconds)
        assertFalse(attempt.correct)

        await { series.startSet() }
        await { series.answer("right") }
        assertEquals(PracticeMode.SERIES, store.saved.last().mode)
        assertTrue(store.saved.last().correct)
    }

    @Test
    fun `there is no result until the attempt is saved`() {
        await { daily.startSet() }
        store.isSlow = true

        val call = start { daily.answer("right") }
        assertIs<PracticeState.Asking>(daily.state)
        assertEquals(0, store.saved.size)

        store.finishWaiting()
        call()
        assertEquals(1, store.saved.size)
        assertIs<PracticeState.Answered>(daily.state)
    }

    @Test
    fun `if saving fails there is no result, and the user can press again`() {
        await { daily.startSet() }
        val before = daily.state

        store.isBroken = true
        assertFailsWith<IOException> { await { daily.answer("right") } }
        assertEquals(before, daily.state)

        store.isBroken = false
        await { daily.answer("right") }
        assertIs<PracticeState.Answered>(daily.state)
        assertEquals(1, store.saved.size)
    }

    @Test
    fun `pressing the button twice saves one attempt`() {
        await { daily.startSet() }
        store.isSlow = true

        val first = start { daily.answer("right") }
        await { daily.answer("right") }
        store.finishWaiting()
        first()

        store.isSlow = false
        await { daily.answer("right") }

        assertEquals(1, store.saved.size)
    }

    @Test
    fun `pressing Next twice skips no task`() {
        await { daily.startSet() }
        await { daily.answer("right") }
        await { daily.next() }
        await { daily.next() }

        assertEquals(Progress(2, 10), asking(daily).progress)
    }

    @Test
    fun `an empty answer is not saved`() {
        await { daily.startSet() }
        await { daily.answer("  ") }

        assertIs<PracticeState.Asking>(daily.state)
        assertEquals(0, store.saved.size)
    }

    @Test
    fun `if the app is closed in the middle of a set, the answers stay`() {
        await { daily.startSet() }
        answerTasks(daily, count = 4)

        val answeredTasks = store.saved.map { it.task.id }.toSet()
        val afterRestart = newPractice(PracticeRequest.Daily(size = 10))
        await { afterRestart.startSet() }

        assertEquals(4, store.saved.size)
        assertEquals(Progress(1, 10), asking(afterRestart).progress)

        // The other 8 tasks are unseen, so only 2 of the 10 come again.
        answerTasks(afterRestart, count = 10)
        val again = store.saved.drop(4).filter { it.task.id in answeredTasks }
        assertEquals(2, again.size)
    }

    @Test
    fun `a daily set ends with the score and the mistakes`() {
        await { daily.startSet() }
        await { daily.answer("wrong") }
        await { daily.next() }
        answerTasks(daily, count = 9)

        val done = setDone(daily)

        assertEquals(9, done.correct)
        assertEquals(10, done.all)
        assertEquals("the rule", done.mistakes.single().rule)
        assertFalse(done.hasNextSet)

        await { daily.startSet() }
        assertEquals(done, daily.state)
    }

    @Test
    fun `no limit is one set of 10 after another`() {
        val endless = newPractice(PracticeRequest.Daily(size = 10, isEndless = true))

        repeat(3) {
            await { endless.startSet() }
            assertEquals(Progress(1, 10), asking(endless).progress)

            answerTasks(endless, count = 10)
            assertTrue(setDone(endless).hasNextSet)
        }
    }

    @Test
    fun `without tasks or open topics there is nothing to practise`() {
        store.openTopics = emptySet()
        await { daily.startSet() }
        assertEquals(PracticeState.NoTasks, daily.state)

        val otherFormat = newPractice(PracticeRequest.OneTopic(TOPIC, type = "kwt"))
        await { otherFormat.startSet() }
        assertEquals(PracticeState.NoTasks, otherFormat.state)
    }

    @Test
    fun `if the tasks cannot be read, the user can try again`() {
        store.isBroken = true
        assertFailsWith<IOException> { await { daily.startSet() } }
        assertEquals(PracticeState.Starting, daily.state)

        store.isBroken = false
        await { daily.startSet() }
        assertIs<PracticeState.Asking>(daily.state)
    }

    @Test
    fun `a wrong answer in a series comes again in the next set`() {
        await { series.startSet() }
        await { series.answer("wrong") }
        val wrongTask = answered(series).result.taskId
        await { series.next() }
        answerTasks(series, count = 9)

        assertTrue(setDone(series).hasNextSet)
        assertFalse(setDone(series).isSeriesComplete)

        await { series.startSet() }
        await { series.answer("right") }
        assertEquals(wrongTask, answered(series).result.taskId)
        await { series.next() }
        answerTasks(series, count = 9)

        assertTrue(setDone(series).isSeriesComplete)
        assertFalse(setDone(series).hasNextSet)
    }

    @Test
    fun `the theory is offered after the third unsuccessful set`() {
        val offers = List(3) {
            await { series.startSet() }
            answerTasks(series, count = 10, answer = "wrong")
            setDone(series).offersTheory
        }

        assertEquals(listOf(false, false, true), offers)
    }

    @Test
    fun `if the end of a set in a series cannot be read, the mistakes are counted once`() {
        repeat(2) {
            await { series.startSet() }
            answerTasks(series, count = 10, answer = "wrong")
        }

        await { series.startSet() }
        answerTasks(series, count = 9, answer = "wrong")
        await { series.answer("right") }

        store.isBroken = true
        assertFailsWith<IOException> { await { series.next() } }
        assertIs<PracticeState.Answered>(series.state)

        store.isBroken = false
        await { series.next() }
        assertTrue(setDone(series).offersTheory)
    }

    @Test
    fun `a wrong answer can be disputed once`() {
        await { daily.startSet() }
        await { daily.answer("wrong") }
        assertTrue(answered(daily).result.canDispute)

        await { daily.dispute() }
        await { daily.dispute() }

        assertEquals(mapOf(1L to Dispute.OPEN), store.disputes)
        assertTrue(answered(daily).result.isDisputed)
        assertFalse(answered(daily).result.canDispute)
    }

    @Test
    fun `a correct answer and a choice cannot be disputed`() {
        await { daily.startSet() }
        await { daily.answer("right") }
        await { daily.dispute() }

        val choice = newPractice(PracticeRequest.OneTopic(TOPIC, type = "choice"))
        store.tasks = listOf(choiceTask)
        await { choice.startSet() }
        assertEquals(listOf("right", "wrong"), assertIs<Question.Choice>(asking(choice).question).options)

        await { choice.answer("wrong") }
        await { choice.dispute() }

        assertFalse(answered(choice).result.isCorrect)
        assertEquals(emptyMap(), store.disputes)
    }

    @Test
    fun `a broken task leaves the score of the set`() {
        await { daily.startSet() }
        await { daily.answer("wrong") }
        await { daily.hideTask() }
        assertTrue(answered(daily).result.isHidden)

        await { daily.next() }
        answerTasks(daily, count = 9)

        assertEquals(9, setDone(daily).correct)
        assertEquals(9, setDone(daily).all)
        assertEquals(1, store.hidden.size)
    }

    @Test
    fun `if a dispute cannot be saved, it can be pressed again`() {
        await { daily.startSet() }
        await { daily.answer("wrong") }

        store.isBroken = true
        assertFailsWith<IOException> { await { daily.dispute() } }
        assertFailsWith<IOException> { await { daily.hideTask() } }

        assertTrue(answered(daily).result.canDispute)
        assertFalse(answered(daily).result.isHidden)
    }

    @Test
    fun `a wrong key word transformation says why`() {
        store.tasks = listOf(kwtTask)
        await { daily.startSet() }
        await { daily.answer("excited to be seeing") }

        assertEquals(WrongReason.KEY_WORD_MISSING, answered(daily).result.wrongReason)
    }

    @Test
    fun `time counts only while the app is visible, for every task again`() {
        await { daily.startSet() }
        timeSource += 100.seconds
        daily.onShow()
        timeSource += 5.seconds
        daily.onHide()
        timeSource += 100.seconds
        daily.onShow()
        daily.onShow()
        timeSource += 2.seconds
        await { daily.answer("right") }

        timeSource += 50.seconds
        await { daily.next() }
        timeSource += 3.seconds
        await { daily.answer("right") }

        assertEquals(listOf(7, 3), store.saved.map { it.seconds })
    }

    @Test
    fun `at most 300 seconds are counted`() {
        daily.onShow()
        await { daily.startSet() }
        timeSource += 20.minutes
        await { daily.answer("right") }

        assertEquals(300, store.saved.single().seconds)
    }

    @Test
    fun `an answer after midnight belongs to the new day`() {
        now = ZonedDateTime.parse("2027-03-01T23:59:00+02:00[Europe/Kyiv]")
        await { daily.startSet() }
        now = now.plusMinutes(2)
        await { daily.answer("right") }

        assertEquals(LocalDate.of(2027, 3, 2), store.saved.single().time.toLocalDate())
    }

    private fun newPractice(request: PracticeRequest) =
        Practice(request, store, { now }, timeSource, Random(1))

    /** Answers tasks and presses Next after each. */
    private fun answerTasks(practice: Practice, count: Int, answer: String = "right") = repeat(count) {
        await { practice.answer(answer) }
        await { practice.next() }
    }

    private fun asking(practice: Practice): PracticeState.Asking = assertIs(practice.state)

    private fun answered(practice: Practice): PracticeState.Answered = assertIs(practice.state)

    private fun setDone(practice: Practice): PracticeState.SetDone = assertIs(practice.state)
}

private val choiceTask = task(
    id = "choice-1",
    type = "choice",
    details = """{"options": ["right", "wrong"], "answer": "right"}""",
)

private val kwtTask = task(
    id = "kwt-1",
    type = "kwt",
    details = """{"keyword": "FORWARD", "gap": "I am ____ you.", "accepted": ["looking forward to seeing"]}""",
)

private fun gapTask(id: String) = task(id, "gap", """{"accepted": ["right"]}""")

private fun task(id: String, type: String, details: String) = Task(
    id = id,
    module = "b2-first",
    topic = TOPIC,
    type = type,
    prompt = if (type == "kwt") "I am excited." else "This is ____.",
    textGap = null,
    rule = "the rule",
    source = "murphy5:53A",
    origin = "manual",
    copiedFrom = null,
    details = json(details).jsonObject,
)
