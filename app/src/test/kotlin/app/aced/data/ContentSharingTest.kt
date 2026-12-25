package app.aced.data

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import app.aced.core.content.ContentReader
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlinx.coroutines.runBlocking
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class ContentSharingTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val first = openDatabase()
    private val second = openDatabase()

    @AfterTest
    fun close() {
        first.close()
        second.close()
    }

    // One test for everything: FileProvider remembers the folder of the first test, and every test has a new one.
    @Test
    fun `another Aced gets the same tasks and theory, and no answers`() = runBlocking {
        importer(first).import(readFile("sample-bank.json"))
        importer(first).import(readFile("sample-theory.json"))
        first.attempts().add(secretAttempt)

        val oldFile = context.cacheDir.resolve("shared/aced-tasks-2020-01-01.json")
        checkNotNull(oldFile.parentFile).mkdirs()
        oldFile.writeText("old")

        val uri = ContentSharing(context, first, "b2-first").makeFile()
        val file = context.contentResolver.openInputStream(uri)!!.use { it.readBytes() }
        val result = importer(second).import(file)

        assertEquals(ImportResult(newTasks = 6, updatedTasks = 0, theoryPages = 1, rejected = emptyList()), result)
        assertEquals(first.tasks().readAll("b2-first"), second.tasks().readAll("b2-first"))
        assertEquals(first.theory().readAll("b2-first"), second.theory().readAll("b2-first"))
        assertFalse("my secret answer" in file.decodeToString())
        assertFalse(oldFile.exists())
    }

    private fun openDatabase() = Room.inMemoryDatabaseBuilder(context, AcedDatabase::class.java).build()

    private fun importer(database: AcedDatabase) = Importer(ContentReader(AssetModules(context.assets)), database)

    private fun readFile(name: String): ByteArray =
        checkNotNull(javaClass.getResource("/$name")).readBytes()

    private val secretAttempt = AttemptRow(
        time = 1,
        localDate = "2027-01-31",
        taskId = "sample-02",
        module = "b2-first",
        topic = "verb-patterns",
        type = "gap",
        mode = "daily",
        answer = "my secret answer",
        correct = false,
        seconds = 5,
    )
}
