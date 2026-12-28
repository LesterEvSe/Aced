package app.aced.data

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import app.aced.core.content.ContentReader
import app.aced.core.format.Question
import app.aced.core.learning.LevelTestState
import app.aced.core.learning.PartKey
import app.aced.core.learning.SavedTest
import app.aced.core.learning.TestKind
import app.aced.core.learning.TopicGrade
import app.aced.core.practice.Practice
import app.aced.core.practice.PracticeRequest
import app.aced.core.practice.PracticeState
import java.time.LocalDate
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
    fun `a file takes a task out and keeps its answers, and a later file brings it back`() = runBlocking {
        import("sample-bank.json")
        answerKwt("looking forward to seeing")
        val before = store.readOverview()

        val file = readSample("sample-theory.json").decodeToString()
        val retiring = file.replaceFirst("{", """{ "retired": ["sample-04"],""")
        val result = Importer(ContentReader(modules), database).import(retiring.encodeToByteArray())

        assertEquals(1, result.retiredTasks)
        assertFalse(store.readPool().tasks.any { it.id == "sample-04" })
        assertEquals(before.answersToday, store.readOverview().answersToday)
        assertEquals(before.solvedThisWeek, store.readOverview().solvedThisWeek)

        // Another file without the task changes nothing.
        import("sample-theory.json")
        assertFalse(store.readPool().tasks.any { it.id == "sample-04" })

        import("sample-bank.json")
        assertTrue(store.readPool().tasks.any { it.id == "sample-04" })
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
        assertEquals(part, readTopic("verb-patterns").parts.single().part)
    }

    @Test
    fun `a new page changes the parts at once`() = runBlocking {
        import("sample-theory.json")
        assertEquals("Verb + -ing / to", readTopic("verb-patterns").parts.single().part.title)

        val parts = """"parts": [{ "title": "Verbs", "sources": ["example-book:12A"] }], "sections":"""
        val changed = readSample("sample-theory.json").decodeToString().replace("\"sections\":", parts)
        Importer(ContentReader(modules), database).import(changed.encodeToByteArray())

        assertEquals("Verbs", readTopic("verb-patterns").parts.single().part.title)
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
    fun `a topic goes from its theory over two tests to the next topic in the real database`() = runBlocking {
        import("sample-bank.json")
        import("sample-theory.json")

        val session = startSession()
        val reading = assertIs<PracticeState.Reading>(session.state)
        assertEquals(store.readOverview().nextSession.part, reading.part)
        assertEquals("verb-patterns", reading.part.topic)

        store.saveReading(reading.part.topic, reading.part.id, 100)
        session.startSet()
        solveSet(session)

        // The page has one part, so the test comes next. It is not passed, so the part comes once more.
        solveSet(startSession())
        assertEquals(1, store.readProgress().tests.size)
        assertEquals(0, readTopic("verb-patterns").tests.latest?.grade?.percent)

        val again = startSession()
        assertEquals(reading.part, assertIs<PracticeState.Reading>(again.state).part)
        again.startSet()
        solveSet(again)

        // After the second test the next topic comes with any result.
        solveSet(startSession())
        assertTrue(readTopic("verb-patterns").isFinished)
        assertEquals("prep-ing", store.readOverview().nextSession.topic?.id)
    }

    @Test
    fun `the level test is saved, declined and started again`() = runBlocking {
        import("sample-bank.json")
        assertEquals(LevelTestState.NOT_STARTED, readLevelTest().state)

        val test = startPractice(PracticeRequest.LevelTest)
        test.answer("wrong")
        assertEquals("level_test", database.attempts().readAll().single().mode)
        assertEquals(LevelTestState.RUNNING, readLevelTest().state)
        assertEquals(1, readLevelTest().answered)
        assertFalse(store.readOverview().topics.any { topic -> topic.parts.any { it.isStarted } })

        store.declineLevelTest()
        assertEquals(LevelTestState.DECLINED, readLevelTest().state)
        assertEquals(1, readLevelTest().answered)

        store.restartLevelTest()
        assertEquals(LevelTestState.NOT_STARTED, readLevelTest().state)
        startPractice(PracticeRequest.LevelTest)
        assertEquals(LevelTestState.RUNNING, readLevelTest().state)
        assertEquals(0, readLevelTest().answered)
        assertEquals(1, database.attempts().count())
    }

    @Test
    fun `a level test can be declined before it starts`() = runBlocking {
        import("sample-bank.json")

        store.declineLevelTest()

        assertFalse(readLevelTest().isOffered)
        assertEquals(LevelTestState.DECLINED, readLevelTest().state)
    }

    @Test
    fun `a test is saved once`() = runBlocking {
        val test = SavedTest(TestKind.TOPIC, "prep-ing", LocalDate.parse("2027-03-01"), listOf(1, 2), isPlanned = true)

        store.saveTest(test)
        store.saveTest(test.copy(date = test.date.plusDays(1)))
        store.saveTest(test.copy(attempts = listOf(3, 4)))

        assertEquals(listOf(test, test.copy(attempts = listOf(3, 4))), store.readProgress().tests)
    }

    /** What version 0.2.0 leaves on the phone of a user in the middle of a topic. */
    @Test
    fun `an update keeps the switches, the reading, the marks and the finished topics`() = runBlocking {
        import("sample-bank.json")
        import("sample-theory.json")
        val switches = module.topics.map { TopicSwitchRow("b2-first", it.id, it.id in setOf("verb-patterns", "linkers")) }
        val part = "example-book:12A"

        database.decisions().saveSwitches(switches)
        database.decisions().saveSetting(SettingRow("theory_done:b2-first", "verb-patterns $part\nprep-ing x:1"))
        database.progress().saveReading(ReadingRow("b2-first", "verb-patterns", part, 60))
        database.progress().addMixedSet(MixedSetRow("b2-first", "prep-ing", 1))

        val progress = store.readProgress()
        assertEquals(setOf("verb-patterns", "linkers"), progress.openTopics)
        assertEquals(60, progress.readPercents[PartKey("verb-patterns", part)])
        assertEquals(setOf(PartKey("verb-patterns", part), PartKey("prep-ing", "x:1")), progress.theoryDone)
        assertEquals(setOf("prep-ing"), progress.finishedTopics)
        assertEquals(null, progress.levelTest)
        assertTrue(readTopic("prep-ing").isFinished)
        assertTrue(readTopic("verb-patterns").parts.single().isTheoryDone)
        assertFalse(store.readOverview().topics.any { topic -> topic.isNew || topic.parts.any { it.isNew } })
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

    private suspend fun startPractice(request: PracticeRequest): Practice {
        val practice = Practice(request, store, { now }, TimeSource.Monotonic, Random(1))
        practice.startSet()

        return practice
    }

    private suspend fun startSession() = startPractice(PracticeRequest.Learning)

    private suspend fun readTopic(id: String) = store.readOverview().topics.first { it.topic.id == id }

    private suspend fun readLevelTest() = store.readOverview().levelTest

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
