package app.aced.data

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import app.aced.core.content.BadContentException
import app.aced.core.content.ContentReader
import java.io.IOException
import java.time.Instant
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlinx.coroutines.runBlocking
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class PreviousVersionsTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val database = Room.inMemoryDatabaseBuilder(context, AcedDatabase::class.java).build()
    private val importer = Importer(ContentReader(AssetModules(context.assets)), database)

    private var time = Instant.ofEpochSecond(1_800_000_000)
    private val folder = context.filesDir.resolve("versions")
    private val versions = PreviousVersions(folder, ContentSharing(context, database, "b2-first"), now = { time })

    private val tasks = readFile("sample-bank.json")
    private val theory = readFile("sample-theory.json")

    @AfterTest
    fun close() = database.close()

    @Test
    fun `a replaced task and page come back, and later tasks and answers stay`() = runBlocking {
        import(tasks)
        import(theory)
        database.attempts().add(attempt)

        import(tasks.replace("the window.", "the door."))
        import(theory.replace("Some verbs take the -ing form.", "Worse."))
        import(tasks.replace("\"sample-0", "\"later-0"))

        // The newest copy has the worse page, the one before it has the good one.
        val good = versions.readList().last()
        import(versions.read(good).decodeToString())

        val page = assertNotNull(database.theory().find("b2-first", "verb-patterns"))
        assertEquals("She admitted ____ (break) the window.", readPrompt("sample-02"))
        assertContains(page.sections, "Some verbs take the -ing form.")
        assertEquals("She admitted ____ (break) the window.", readPrompt("later-02"))
        assertEquals(listOf("sample-02"), database.attempts().readAll().map { it.taskId })
    }

    @Test
    fun `a copy remembers which tasks were taken out`() = runBlocking {
        import(tasks)
        import(theory.replaceFirst("{", """{ "retired": ["sample-02"],"""))
        import(tasks)

        val (withRetired, withoutRetired) = versions.readList().map { versions.read(it).decodeToString() }

        assertContains(withRetired, "\"retired\":[\"sample-02\"]")
        assertFalse("\"retired\"" in withoutRetired)
    }

    @Test
    fun `the list has the last three different versions`() = runBlocking {
        import(tasks)
        assertEquals(emptyList(), versions.readList())

        for (word in listOf("door", "lamp", "glass", "chair")) {
            import(tasks.replace("the window.", "the $word."))
        }

        val texts = versions.readList().map { versions.read(it).decodeToString() }

        assertEquals(3, texts.size)
        assertContains(texts[0], "the glass.")
        assertContains(texts[1], "the lamp.")
        assertContains(texts[2], "the door.")
        assertEquals(listOf(6 to 0), versions.readList().map { it.tasks to it.pages }.distinct())
    }

    @Test
    fun `the same file again does not push out other versions`() = runBlocking {
        import(tasks)
        import(tasks.replace("the window.", "the door."))

        repeat(5) { import(tasks) }

        val texts = versions.readList().map { versions.read(it).decodeToString() }

        assertEquals(2, texts.size)
        assertContains(texts[0], "the window.")
        assertContains(texts[1], "the door.")
    }

    @Test
    fun `a broken file makes no copy`() = runBlocking {
        import(tasks)

        assertFailsWith<BadContentException> { import("{}") }

        assertEquals(emptyList(), versions.readList())
    }

    @Test
    fun `without a copy nothing is replaced`() = runBlocking {
        import(tasks)
        val worse = tasks.replace("the window.", "the door.").encodeToByteArray()

        assertFailsWith<IOException> { importer.import(worse, beforeSave = { throw IOException("No space") }) }

        assertEquals("She admitted ____ (break) the window.", readPrompt("sample-02"))
    }

    /** Like the screen does it, one minute after the last import. */
    private suspend fun import(text: String) {
        time = time.plusSeconds(60)
        importer.import(text.encodeToByteArray(), beforeSave = versions::keep)
    }

    private suspend fun readPrompt(task: String) = database.tasks().find(task)?.prompt

    private fun readFile(name: String): String = checkNotNull(javaClass.getResource("/$name")).readText()

    private val attempt = AttemptRow(
        time = 1,
        localDate = "2027-01-31",
        taskId = "sample-02",
        module = "b2-first",
        topic = "verb-patterns",
        type = "gap",
        mode = "daily",
        answer = "break",
        correct = false,
        seconds = 5,
    )
}
