package app.aced.data

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import app.aced.core.content.ContentReader
import java.io.IOException
import java.time.ZonedDateTime
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotNull
import kotlinx.coroutines.runBlocking
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class BankLoaderTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val database = Room.inMemoryDatabaseBuilder(context, AcedDatabase::class.java).build()
    private val modules = AssetModules(context.assets)
    private val importer = Importer(ContentReader(modules), database)

    private val sample = checkNotNull(BankLoaderTest::class.java.getResource("/sample-bank.json")).readText()

    @AfterTest
    fun close() = database.close()

    @Test
    fun `the tasks are imported at the first start and not again`() = runBlocking {
        start(sample)
        assertEquals(6, database.tasks().count())

        // An import by the user stays, because the files of the app did not change.
        importer.import(sample.replace("the window.", "the door.").encodeToByteArray())
        start(sample)

        assertEquals("She admitted ____ (break) the door.", readPrompt())
    }

    @Test
    fun `changed files are imported again after an update`() = runBlocking {
        start(sample)
        start(sample.replace("the window.", "the gate."))

        assertEquals("She admitted ____ (break) the gate.", readPrompt())
        assertEquals(6, database.tasks().count())
    }

    @Test
    fun `a broken file does not stop the others`() = runBlocking {
        start("{", sample)

        assertEquals(6, database.tasks().count())
    }

    @Test
    fun `after an error the same start tries again`() = runBlocking {
        var isBroken = true
        val readFiles = {
            if (isBroken) throw IOException()

            listOf(sample.encodeToByteArray())
        }
        val loader = BankLoader(readFiles, importer, database)

        assertFailsWith<IOException> { loader.load() }
        isBroken = false
        loader.load()

        assertEquals(6, database.tasks().count())
    }

    @Test
    fun `the first overview has the tasks of the app`() = runBlocking {
        val loader = BankLoader({ listOf(sample.encodeToByteArray()) }, importer, database)
        val store = LearningStore(database, modules.findFirst(), loader::load) { ZonedDateTime.now() }

        assertEquals(6, store.readOverview().topics.sumOf { it.unseen })
    }

    @Test
    fun `every task file in the assets can be imported`() = runBlocking {
        val files = modules.readTaskFiles(modules.findFirst().id)
        val results = files.map { importer.import(it) }

        assertEquals(emptyList(), results.flatMap { it.rejected })
    }

    /** A new loader, like after a new start of the app. */
    private suspend fun start(vararg files: String) {
        BankLoader({ files.map { it.encodeToByteArray() } }, importer, database).load()
    }

    private suspend fun readPrompt(): String = assertNotNull(database.tasks().find("sample-02")).prompt
}
