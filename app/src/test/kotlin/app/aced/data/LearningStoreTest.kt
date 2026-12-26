package app.aced.data

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import app.aced.core.content.ContentReader
import app.aced.core.format.Question
import app.aced.core.learning.PartKey
import app.aced.core.learning.TopicGrade
import app.aced.core.practice.Practice
import app.aced.core.practice.PracticeRequest
import app.aced.core.practice.PracticeState
import java.time.ZonedDateTime
import kotlin.random.Random
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertTrue
import kotlin.time.TimeSource
import kotlinx.coroutines.runBlocking
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** The real database and the sample files from the guides. */
@RunWith(RobolectricTestRunner::class)
class LearningStoreTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val database = Room.inMemoryDatabaseBuilder(context, AcedDatabase::class.java).build()
    private val modules = AssetModules(context.assets)
    private val module = modules.findFirst()

    private var now = ZonedDateTime.parse("2027-03-01T23:30:00+02:00[Europe/Kyiv]")
    private val store = LearningStore(database, module) { now }

    @AfterTest
    fun close() = database.close()

    @Test
    fun `at the first start the topics of the exam file are open`() = runBlocking {
        assertEquals("b2-first", module.id)
        assertEquals(module.openAtStart.toSet(), store.readOpenTopics())
    }

    @Test
    fun `later the user decides, also if every topic is closed`() = runBlocking {
        store.setTopicOpen("used-to", isOpen = true)
        assertEquals(module.openAtStart.toSet() + "used-to", store.readOpenTopics())

        for (topic in module.topics) {
            store.setTopicOpen(topic.id, isOpen = false)
        }

        assertEquals(emptySet(), store.readOpenTopics())
    }

    @Test
    fun `an update of the app opens and closes nothing`() = runBlocking {
        store.readOpenTopics()

        val newTopic = module.topics.first().copy(id = "new-topic")
        val updated = module.copy(topics = module.topics + newTopic, openAtStart = listOf("new-topic"))
        val afterUpdate = LearningStore(database, updated) { now }

        assertEquals(module.openAtStart.toSet(), afterUpdate.readOpenTopics())
    }

    @Test
    fun `an answer is saved with its date and format`() = runBlocking {
        import("sample-bank.json")
        val taskId = answerKwt("wrong")
        val attempt = database.attempts().readAll().single()

        assertEquals("sample-04", taskId)
        assertEquals("2027-03-01", attempt.localDate)
        assertEquals(now.toInstant().toEpochMilli(), attempt.time)
        assertEquals("prep-ing", attempt.topic)
        assertEquals("kwt", attempt.type)
        assertEquals("series", attempt.mode)
        assertEquals("wrong", attempt.answer)
        assertFalse(attempt.correct)
    }

    @Test
    fun `the overview counts the answers of today`() = runBlocking {
        import("sample-bank.json")
        store.setDailyGoal(1)
        answerKwt("looking forward to seeing")

        val today = store.readOverview()
        val topic = today.topics.first { it.topic.id == "prep-ing" }

        assertEquals(1, today.answersToday)
        assertEquals(1, today.dailyGoal)
        assertEquals(1, today.streak)
        assertEquals(listOf(1), today.solvedThisWeek)
        assertEquals(TopicGrade.NotEnoughAnswers(1), topic.grade)
        assertEquals(0, topic.unseen)

        now = now.plusHours(1)
        val tomorrow = store.readOverview()

        assertEquals(0, tomorrow.answersToday)
        assertEquals(1, tomorrow.streak)
        assertEquals(listOf(1, 0), tomorrow.solvedThisWeek)
    }

    @Test
    fun `an accepted answer is correct, also after a new import`() = runBlocking {
        import("sample-bank.json")
        answerKwt("really looking forward to seeing", isDisputed = true)

        val dispute = store.readOpenDisputes().single()
        assertEquals("really looking forward to seeing", dispute.answer)
        assertEquals(listOf("looking forward to seeing"), dispute.correctAnswers)
        assertEquals("FORWARD", assertIs<Question.KeyWord>(dispute.question).keyWord)
        assertEquals(0, store.readOverview().solvedThisWeek.sum())

        store.acceptDispute(dispute.attemptId)
        import("sample-bank.json")

        assertEquals(emptyList(), store.readOpenDisputes())
        assertEquals(1, store.readOverview().solvedThisWeek.sum())

        answerKwt("Really looking forward to seeing.")
        assertTrue(database.attempts().readAll().last().correct)
        assertFalse(database.attempts().readAll().first().correct)
    }

    @Test
    fun `a rejected answer stays wrong, and a second dispute cannot open it again`() = runBlocking {
        import("sample-bank.json")
        answerKwt("wrong", isDisputed = true)
        val attemptId = store.readOpenDisputes().single().attemptId

        store.rejectDispute(attemptId)
        store.dispute(attemptId)

        assertEquals(emptyList(), store.readOpenDisputes())
        answerKwt("wrong")
        assertFalse(database.attempts().readAll().last().correct)
    }

    @Test
    fun `a hidden task disappears and can come back`() = runBlocking {
        import("sample-bank.json")
        answerKwt("wrong", isDisputed = true)

        store.hideTask("sample-04")
        store.hideTask("sample-04")
        assertEquals("sample-04", store.readHiddenTasks().single().taskId)
        assertFalse(store.readPool().tasks.any { it.id == "sample-04" })
        assertEquals(emptyList(), store.readOpenDisputes())
        assertEquals(1, store.readOverview().answersToday)

        store.showTask("sample-04")
        assertEquals(emptyList(), store.readHiddenTasks())
        assertTrue(store.readPool().tasks.any { it.id == "sample-04" })
        assertEquals(1, store.readOpenDisputes().size)
    }

    @Test
    fun `the daily goal is 10 until the user changes it`() = runBlocking {
        assertEquals(10, store.readDailyGoal())

        store.setDailyGoal(25)
        assertEquals(25, store.readDailyGoal())

        assertFailsWith<IllegalArgumentException> { store.setDailyGoal(0) }
        assertEquals(25, store.readDailyGoal())
    }

    @Test
    fun `a new goal changes today and not yesterday`() = runBlocking {
        import("sample-bank.json")
        store.setDailyGoal(1)
        answerKwt("wrong")

        now = now.plusDays(1)
        store.setDailyGoal(50)
        store.setDailyGoal(40)

        assertEquals(40, store.readDailyGoal())
        assertEquals(1, store.readOverview().streak)
    }

    @Test
    fun `a topic has its theory, or only the places in the books`() = runBlocking {
        val before = store.readTheory("verb-patterns")
        assertEquals(emptyList(), before.sections)
        assertEquals("53", before.places.first().unit)

        import("sample-theory.json")
        assertTrue(store.readTheory("verb-patterns").sections.isNotEmpty())
    }

    @Test
    fun `a topic without theory is one part, and a page has its parts`() = runBlocking {
        assertEquals(0, store.readTheory("verb-patterns").parts.single().minutes)

        import("sample-theory.json")
        val part = store.readTheory("verb-patterns").parts.single()

        assertEquals("example-book:12A", part.id)
        assertEquals(1, part.minutes)
        assertEquals(part, store.readOverview().topics.first().parts.single().part)
    }

    @Test
    fun `a new page changes the parts at once`() = runBlocking {
        import("sample-theory.json")
        assertEquals("Verb + -ing / to", store.readOverview().topics.first().parts.single().part.title)

        val parts = """"parts": [{ "title": "Verbs", "sources": ["example-book:12A"] }], "sections":"""
        val changed = readSample("sample-theory.json").decodeToString().replace("\"sections\":", parts)
        Importer(ContentReader(modules), database).import(changed.encodeToByteArray())

        assertEquals("Verbs", store.readOverview().topics.first().parts.single().part.title)
    }

    @Test
    fun `the last place in a part is saved, also after going back`() = runBlocking {
        for (percent in listOf(30, 100, 50)) {
            store.saveReading("verb-patterns", "example-book:12A", percent)
        }

        store.saveReading("prep-ing", "example-book:12A", 10)

        val percents = store.readProgress().readPercents
        assertEquals(50, percents[PartKey("verb-patterns", "example-book:12A")])
        assertEquals(10, percents[PartKey("prep-ing", "example-book:12A")])
        assertFailsWith<IllegalArgumentException> { store.saveReading("prep-ing", "example-book:12A", 101) }
        Unit
    }

    @Test
    fun `completed theory is remembered until the user takes it back`() = runBlocking {
        val first = PartKey("verb-patterns", "example-book:12A")
        val second = PartKey("verb-patterns", "example-book:p12#2")

        store.setTheoryDone(first.topic, setOf(first.part, second.part), isDone = true)
        store.setTheoryDone("prep-ing", setOf(first.part), isDone = true)
        store.setTheoryDone(first.topic, setOf(first.part), isDone = false)

        assertEquals(setOf(second, PartKey("prep-ing", first.part)), store.readProgress().theoryDone)

        store.setTheoryDone(first.topic, setOf(second.part), isDone = false)
        store.setTheoryDone("prep-ing", setOf(first.part), isDone = false)

        assertEquals(emptySet(), store.readProgress().theoryDone)
    }

    @Test
    fun `an explained format is remembered`() = runBlocking {
        assertEquals(emptySet(), store.readExplainedTypes())

        store.saveExplainedType("kwt")
        store.saveExplainedType("gap")
        store.saveExplainedType("kwt")

        assertEquals(setOf("kwt", "gap"), store.readExplainedTypes())
    }

    @Test
    fun `a learning session goes from the theory to the mixed set in the real database`() = runBlocking {
        import("sample-bank.json")
        import("sample-theory.json")

        val session = Practice(PracticeRequest.Learning, store, { now }, TimeSource.Monotonic, Random(1))
        session.startSet()
        val reading = assertIs<PracticeState.Reading>(session.state)
        assertEquals(store.readOverview().nextSession.part, reading.part)

        store.saveReading(reading.part.topic, reading.part.id, 100)
        session.startSet()
        solveSet(session)

        // The page has one part, so the mixed set comes next, and then another topic.
        val next = Practice(PracticeRequest.Learning, store, { now }, TimeSource.Monotonic, Random(1))
        next.startSet()
        assertEquals(emptySet(), store.readProgress().finishedTopics)
        solveSet(next)

        assertEquals(setOf("verb-patterns"), store.readProgress().finishedTopics)
        assertEquals("prep-ing", store.readOverview().nextSession.topic?.id)
    }

    @Test
    fun `a mistake disputed in the result of a set is in the list of disputes`() = runBlocking {
        import("sample-bank.json")
        val request = PracticeRequest.OneTopic("prep-ing", type = "kwt")
        val practice = Practice(request, store, { now }, TimeSource.Monotonic, Random(1))
        practice.startSet()
        practice.answer("wrong")
        practice.next()

        val mistake = assertIs<PracticeState.SetDone>(practice.state).mistakes.single()
        practice.dispute(mistake.attemptId)
        practice.dispute(mistake.attemptId)

        assertEquals(listOf(mistake.attemptId), store.readOpenDisputes().map { it.attemptId })
        assertFalse(database.attempts().readAll().single().correct)
    }

    private suspend fun solveSet(practice: Practice) {
        while (practice.state !is PracticeState.SetDone) {
            practice.answer("wrong")
            practice.next()
        }
    }

    @Test
    fun `a gap in a text comes back from the database unchanged`() = runBlocking {
        val file = readSample("sample-bank.json")
        val fromFile = ContentReader(modules).read(file).tasks

        import("sample-bank.json")

        assertEquals(6, fromFile.size)
        assertEquals(fromFile, store.readTasks(fromFile.map { it.id }))
    }

    /** Answers the only key word transformation of the sample file. */
    private suspend fun answerKwt(answer: String, isDisputed: Boolean = false): String {
        val request = PracticeRequest.OneTopic("prep-ing", type = "kwt")
        val practice = Practice(request, store, { now }, TimeSource.Monotonic, Random(1))

        practice.startSet()
        practice.answer(answer)

        if (isDisputed) {
            practice.dispute()
        }

        return assertIs<PracticeState.Answered>(practice.state).result.taskId
    }

    private suspend fun import(name: String) {
        Importer(ContentReader(modules), database).import(readSample(name))
    }

    private fun readSample(name: String): ByteArray =
        checkNotNull(LearningStoreTest::class.java.getResource("/$name")).readBytes()
}
