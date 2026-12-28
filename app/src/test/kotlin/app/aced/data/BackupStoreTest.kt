package app.aced.data

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import app.aced.core.backup.BackupHeader
import app.aced.core.content.BadContentException
import app.aced.core.content.ContentReader
import app.aced.core.learning.LevelTest
import app.aced.core.learning.LevelTestState
import app.aced.core.learning.SavedTest
import app.aced.core.learning.TestKind
import app.aced.core.learning.TopicGrade
import app.aced.core.learning.readRepetition
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FilterInputStream
import java.io.IOException
import java.io.InputStream
import java.time.ZonedDateTime
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class BackupStoreTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val modules = AssetModules(context.assets)
    private val module = modules.findFirst()
    private val now = ZonedDateTime.parse("2027-03-01T23:30:00.123+02:00[Europe/Kyiv]")

    /** The files of the app. A test can change them, like an update. */
    private var bankFiles = listOf(readSample())

    private val old = Phone("old.db")
    private val new = Phone("new.db")

    @AfterTest
    fun close() {
        old.database.close()
        new.database.close()
    }

    @Test
    fun `a restore into an empty app gives the same data and the same results`() = runBlocking<Unit> {
        old.fill(seed = 1)
        val before = old.learning.readOverview()
        val file = old.save()

        new.restore(file)
        val after = new.learning.readOverview()

        assertEquals(old.database.readEverything(), new.database.readEverything())
        assertEquals(before, after)
        assertEquals(readDueDates(old), readDueDates(new))
        assertEquals(old.learning.readOpenDisputes(), new.learning.readOpenDisputes())

        // The history is long enough to say something.
        assertTrue(before.streak > 1)
        assertTrue(before.topics.any { it.grade is TopicGrade.Graded })
        assertTrue(readDueDates(old).isNotEmpty())
        assertEquals(listOf("task-5"), new.learning.readHiddenTasks().map { it.taskId })
    }

    @Test
    fun `the header has the time without parts of a second and the number of answers`() = runBlocking<Unit> {
        old.fill(seed = 1)
        val file = old.save()
        val header = old.backups.check { file.inputStream() }

        assertEquals("2027-03-01T23:30+02:00", header.savedAt.toString())
        assertEquals(600, header.answers)
        assertEquals(600, old.backups.countAnswers())
    }

    @Test
    fun `a restore replaces all old data`() = runBlocking<Unit> {
        old.fill(seed = 1)
        new.fill(seed = 2, taskCount = 90, answerCount = 700)
        new.database.decisions().saveSetting(SettingRow("only-here", "x"))
        assertNotEquals(old.database.readEverything(), new.database.readEverything())

        new.restore(old.save())

        assertEquals(old.database.readEverything(), new.database.readEverything())
    }

    @Test
    fun `an empty app can be saved and restored`() = runBlocking<Unit> {
        new.fill(seed = 2)
        new.restore(old.save())

        assertEquals(old.database.readEverything(), new.database.readEverything())
        assertEquals(module.openAtStart.toSet(), new.learning.readOpenTopics())
    }

    @Test
    fun `new answers after a restore get a new id`() = runBlocking<Unit> {
        old.fill(seed = 1)
        new.restore(old.save())

        val last = new.database.attempts().readAll().last()
        val id = new.database.attempts().add(last.copy(id = 0))

        assertEquals(last.id + 1, id)
    }

    @Test
    fun `the number of tasks on the screen changes after a restore`() = runBlocking<Unit> {
        old.fill(seed = 1)
        assertEquals(0, new.database.tasks().watchCount().first())

        new.restore(old.save())

        assertEquals(300, new.database.tasks().watchCount().first { it > 0 })
    }

    @Test
    fun `a bad file changes nothing`() = runBlocking<Unit> {
        old.fill(seed = 1)
        new.fill(seed = 2)
        val good = old.save()
        val text = good.decodeToString()
        val checked = old.backups.check { good.inputStream() }
        val before = new.database.readEverything()

        val badFiles = mapOf(
            "empty" to "",
            "cut in the middle" to text.take(text.length / 2),
            "without the end" to text.trimEnd().dropLast(1),
            "without the last row" to text.lines().dropLast(3).joinToString("\n") { it.removeSuffix(",") + "," } + "{}]",
            "another file" to readSample().decodeToString(),
            "newer" to text.replaceFirst("\"version\":3", "\"version\":4"),
            "unknown task" to text.replace("\"task_id\":\"task-7\"", "\"task_id\":\"task-x\""),
            "goal of 0" to text.replace("\"goal\":6", "\"goal\":0"),
            "missing field" to text.replaceFirst("\"seconds\":", "\"second\":"),
            "a row twice" to text.replaceFirst("\"id\":2,", "\"id\":1,"),
        )

        for ((name, bad) in badFiles) {
            val open = { bad.byteInputStream() }

            assertFailsWith<BadContentException>(name) { new.backups.check(open) }
            assertFailsWith<BadContentException>(name) { new.backups.restore(open, checked) }
            assertEquals(before, new.database.readEverything(), name)
        }
    }

    @Test
    fun `an old backup without parts gives the same answers and a usable start`() = runBlocking<Unit> {
        val file = checkNotNull(BackupStoreTest::class.java.getResource("/backup-version-1.json")).readBytes()
        new.fill(seed = 2)

        new.restore(file)
        assertEquals(60, new.database.attempts().count())
        assertEquals(24, new.database.tasks().count())

        val overview = new.learning.readOverview()
        assertEquals(setOf("verb-patterns", "prep-ing"), new.learning.readOpenTopics())

        // Nothing is read or finished, and every page is one part.
        assertEquals(emptyMap(), new.learning.readProgress().readPercents)
        assertEquals(emptySet(), new.learning.readProgress().finishedTopics)
        assertEquals(setOf(1), overview.topics.map { it.parts.size }.toSet())
        // The first topic with tasks on the path.
        assertEquals("used-to", overview.nextSession.topic?.id)

        // Saved again, it is a file of the new version.
        old.restore(new.save())
        assertEquals(new.database.readEverything(), old.database.readEverything())
    }

    @Test
    fun `tests, the level test and the marks come back with a backup`() = runBlocking<Unit> {
        old.fill(seed = 1)
        val task = checkNotNull(old.database.tasks().find("task-1"))
        val attempts = old.database.attempts().readAll().filter { it.topic == "verb-patterns" }.take(20)
        val test = SavedTest(TestKind.TOPIC, "verb-patterns", LAST_DAY, attempts.map { it.id }, isPlanned = true)

        old.learning.saveTest(test)
        old.learning.saveLevelTest(LevelTest(listOf(task.id, "task-2"), afterAttempt = 600))
        old.database.attempts().add(attempts.first().copy(id = 0, taskId = task.id, mode = "level_test"))
        old.database.decisions().saveSetting(SettingRow("new_content:b2-first", "prep-ing"))
        old.database.decisions().saveSetting(SettingRow("retired_tasks:b2-first", "task-3"))
        val before = old.learning.readOverview()

        new.restore(old.save())

        assertEquals(before, new.learning.readOverview())
        assertEquals(1, before.levelTest.answered)
        assertEquals(listOf(test), new.learning.readProgress().tests)
        assertEquals(setOf("prep-ing"), new.learning.readProgress().newContent.topics)
        assertFalse(new.learning.readPool().tasks.any { it.id == "task-3" })
    }

    @Test
    fun `an old backup has no tests, and the next import marks only what it did not have`() = runBlocking<Unit> {
        val file = checkNotNull(BackupStoreTest::class.java.getResource("/backup-version-1.json")).readBytes()
        new.restore(file)

        new.import(readSample())
        val overview = new.learning.readOverview()

        assertEquals(LevelTestState.NOT_STARTED, overview.levelTest.state)
        assertTrue(overview.topics.all { it.tests.latest == null })
        assertEquals(listOf("wish-unreal"), overview.topics.filter { it.isNew }.map { it.topic.id })
    }

    @Test
    fun `an unreadable file changes nothing`() = runBlocking<Unit> {
        old.fill(seed = 1)
        new.fill(seed = 2)
        val file = old.save()
        val checked = old.backups.check { file.inputStream() }
        val before = new.database.readEverything()

        val open = { WatchedInput(file.inputStream(), file.size * 9L / 10) { throw IOException() } }

        assertFailsWith<IOException> { new.backups.restore(open, checked) }
        assertEquals(before, new.database.readEverything())
    }

    @Test
    fun `another file than the checked one changes nothing`() = runBlocking<Unit> {
        old.fill(seed = 1)
        new.fill(seed = 2, answerCount = 500)
        val oldFile = old.save()
        val newFile = new.save()
        val checked = new.backups.check { newFile.inputStream() }
        val before = new.database.readEverything()

        val error = assertFailsWith<BadContentException> {
            new.backups.restore({ oldFile.inputStream() }, checked)
        }

        assertContains(error.reason, "changed")
        assertEquals(before, new.database.readEverything())
    }

    /** The copy of the files is what stays on the disk if the phone goes off at this moment. */
    @Test
    fun `an app closed in the middle of a restore has all its old data`() = runBlocking<Unit> {
        old.fill(seed = 1)
        new.fill(seed = 2)
        val file = old.save()
        val checked = old.backups.check { file.inputStream() }
        val before = new.database.readEverything()

        var opened = 0
        var insideTransaction = false

        val open = {
            opened++

            // The second time the rows are saved, and only the last ones are missing.
            if (opened == 2) {
                WatchedInput(file.inputStream(), file.size - 100L) {
                    insideTransaction = new.database.inTransaction()
                    copyDatabase("new.db", "closed.db")
                }
            } else {
                file.inputStream()
            }
        }

        new.backups.restore(open, checked)
        val closed = Phone("closed.db")

        assertTrue(insideTransaction)
        assertEquals(before, closed.database.readEverything())
        assertEquals(old.database.readEverything(), new.database.readEverything())

        closed.database.close()
    }

    @Test
    fun `an app closed while it saves leaves a file that is refused`() = runBlocking<Unit> {
        old.fill(seed = 1)
        val file = old.save()

        for (parts in 1..20) {
            val cut = file.copyOf(file.size * parts / 21)

            assertFailsWith<BadContentException> { new.backups.check { cut.inputStream() } }
        }
    }

    @Test
    fun `a file that cannot be read again is not called saved`() = runBlocking<Unit> {
        old.fill(seed = 1)
        val other = new.save()

        assertFailsWith<BadContentException> {
            old.backups.save({ ByteArrayOutputStream() }, { other.inputStream() })
        }
    }

    @Test
    fun `an old backup gets the tasks of the updated app`() = runBlocking<Unit> {
        old.learning.readPool()
        val file = old.save()

        bankFiles = listOf(readSample("the window.", "the gate."))
        new.learning.readPool()
        assertContains(new.readPrompt(), "the gate.")

        new.restore(file)
        assertContains(new.readPrompt(), "the window.")

        // The same start of the app, without closing it.
        new.learning.readPool()
        assertContains(new.readPrompt(), "the gate.")
        assertEquals(6, new.database.tasks().count())
    }

    @Test
    fun `a task that the user changed stays after a restore`() = runBlocking<Unit> {
        old.learning.readPool()
        old.import(readSample("the window.", "the door."))

        new.learning.readPool()
        new.restore(old.save())
        new.learning.readPool()

        assertContains(new.readPrompt(), "the door.")
    }

    private suspend fun readDueDates(phone: Phone) =
        readRepetition(phone.learning.readPool().attempts, LAST_DAY).dueDates

    private fun copyDatabase(from: String, to: String) {
        for (ending in listOf("", "-wal", "-shm", "-journal")) {
            val source = File(context.getDatabasePath(from).path + ending)

            if (source.exists()) {
                source.copyTo(File(context.getDatabasePath(to).path + ending))
            }
        }
    }

    private fun readSample(old: String = "", new: String = ""): ByteArray {
        val text = checkNotNull(BackupStoreTest::class.java.getResource("/sample-bank.json")).readText()

        return text.replace(old, new).encodeToByteArray()
    }

    /** One installed app with its own database file. */
    private inner class Phone(name: String) {
        val database = AcedDatabase.open(context, name)
        private val importer = Importer(ContentReader(modules), database)
        private val bank = BankLoader({ bankFiles }, importer, database)
        val learning = LearningStore(database, module, bank::load) { now }
        val backups = BackupStore(database, modules, bank) { now }

        suspend fun fill(seed: Int, taskCount: Int = 300, answerCount: Int = 600) =
            InventedHistory(seed, taskCount, answerCount, days = 40).save(database)

        suspend fun import(file: ByteArray) = importer.import(file)

        suspend fun readPrompt(): String = checkNotNull(database.tasks().find("sample-02")).prompt

        suspend fun save(): ByteArray {
            val output = ByteArrayOutputStream()
            backups.save({ output }, { output.toByteArray().inputStream() })

            return output.toByteArray()
        }

        suspend fun restore(file: ByteArray) {
            val header: BackupHeader = backups.check { file.inputStream() }
            backups.restore({ file.inputStream() }, header)
        }
    }
}

/** Calls [action] once, when [place] bytes are read. */
private class WatchedInput(input: InputStream, private val place: Long, private val action: () -> Unit) :
    FilterInputStream(input) {
    private var count = 0L
    private var isDone = false

    override fun read(part: ByteArray, offset: Int, length: Int): Int {
        if (count >= place && !isDone) {
            isDone = true
            action()
        }

        // Small parts, so that the place is met well.
        val read = super.read(part, offset, minOf(length, 64))
        count += read

        return read
    }
}
