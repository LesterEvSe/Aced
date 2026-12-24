package app.aced.data

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import app.aced.core.content.BadContentException
import app.aced.core.content.ContentReader
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlinx.coroutines.runBlocking
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class ImporterTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val database = Room.inMemoryDatabaseBuilder(context, AcedDatabase::class.java).build()

    // The real exams from the assets of the app.
    private val importer = Importer(ContentReader(AssetModules(context.assets)), database)

    private val tasksFile = readSample("sample-bank.json")
    private val theoryFile = readSample("sample-theory.json")

    @AfterTest
    fun close() = database.close()

    @Test
    fun `the sample tasks are saved`() = runBlocking {
        val result = import(tasksFile)
        val kwt = assertNotNull(database.tasks().find("sample-04"))
        val gapInText = assertNotNull(database.tasks().find("sample-06"))

        assertEquals(ImportResult(newTasks = 6, updatedTasks = 0, theoryPages = 0, rejected = emptyList()), result)
        assertEquals(6, database.tasks().count())
        assertContains(kwt.details, "\"accepted\":[\"looking forward to seeing\"]")
        assertNull(kwt.textGap)
        assertEquals(2, gapInText.textGap?.number)
    }

    @Test
    fun `the same file twice makes no duplicates and keeps the attempts`() = runBlocking {
        import(tasksFile)
        database.attempts().add(attempt("sample-02"))
        val attemptsBefore = database.attempts().readAll()

        val result = import(tasksFile)

        assertEquals(0, result.newTasks)
        assertEquals(6, result.updatedTasks)
        assertEquals(6, database.tasks().count())
        assertEquals(1, attemptsBefore.size)
        assertEquals(attemptsBefore, database.attempts().readAll())
    }

    @Test
    fun `a changed task is updated and keeps its attempts`() = runBlocking {
        import(tasksFile)
        database.attempts().add(attempt("sample-02"))

        import(tasksFile.replace("the window.", "the door."))

        assertEquals("She admitted ____ (break) the door.", database.tasks().find("sample-02")?.prompt)
        assertEquals("sample-02", database.attempts().readAll().single().taskId)
    }

    @Test
    fun `a theory page replaces the old one`() = runBlocking {
        val first = import(theoryFile)
        import(theoryFile.replace("Verb + -ing", "A new title"))
        val page = assertNotNull(database.theory().find("b2-first", "verb-patterns"))

        assertEquals(1, first.theoryPages)
        assertContains(page.sections, "A new title")
    }

    @Test
    fun `a rejected page does not replace the old one`() = runBlocking {
        import(theoryFile)
        val result = import(theoryFile.replace("\"wrong\"", "\"poem\""))
        val page = assertNotNull(database.theory().find("b2-first", "verb-patterns"))

        assertEquals("verb-patterns", result.rejected.single().name)
        assertContains(page.sections, "\"wrong\"")
    }

    @Test
    fun `nothing is saved from a broken file`(): Unit = runBlocking {
        assertFailsWith<BadContentException> { import(tasksFile.dropLast(20)) }
        assertFailsWith<BadContentException> { import(tasksFile.replace("b2-first", "c1-advanced")) }

        assertEquals(0, database.tasks().count())
    }

    private suspend fun import(text: String): ImportResult = importer.import(text.encodeToByteArray())

    private fun readSample(name: String): String =
        checkNotNull(ImporterTest::class.java.getResource("/$name")).readText()

    private fun attempt(taskId: String) = AttemptRow(
        time = 1_800_000_000_000,
        localDate = "2027-01-15",
        taskId = taskId,
        module = "b2-first",
        topic = "verb-patterns",
        type = "gap",
        mode = "daily",
        answer = "breaking",
        correct = true,
        seconds = 12,
    )
}
