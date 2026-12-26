package app.aced.data

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import app.aced.core.content.ContentReader
import app.aced.core.learning.PartKey
import app.aced.core.learning.TopicsAndParts
import java.time.ZonedDateTime
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.runBlocking
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

private const val MODULE = "b2-first"

/** The mark "New" after imports in the real database. All text is invented. */
@RunWith(RobolectricTestRunner::class)
class NewContentTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val database = Room.inMemoryDatabaseBuilder(context, AcedDatabase::class.java).build()
    private val modules = AssetModules(context.assets)
    private val importer = Importer(ContentReader(modules), database)
    private val store = LearningStore(database, modules.findFirst()) { ZonedDateTime.now() }

    private val nothing = TopicsAndParts()

    @AfterTest
    fun close() = database.close()

    @Test
    fun `the first import marks nothing, a second one marks what was not there`() = runBlocking {
        import(page("articles", "book:1", "book:2"))
        assertEquals(nothing, readMarks())

        import(page("articles", "book:1", "book:2", "book:3"), page("passive", "book:1"))

        val parts = setOf(PartKey("articles", "book:3"), PartKey("passive", "book:1"))
        assertEquals(TopicsAndParts(setOf("passive"), parts), readMarks())

        // The same file again changes nothing.
        import(page("articles", "book:1", "book:2", "book:3"), page("passive", "book:1"))
        assertEquals(parts, readMarks().parts)
    }

    @Test
    fun `an app from before the marks knows everything that it has`() = runBlocking {
        import(page("articles", "book:1"))
        database.openHelper.writableDatabase.execSQL("DELETE FROM settings")

        import(page("articles", "book:1", "book:2"))

        assertEquals(TopicsAndParts(parts = setOf(PartKey("articles", "book:2"))), readMarks())
    }

    @Test
    fun `an opened topic or part has no mark any more`() = runBlocking {
        import(page("articles", "book:1"))
        import(page("passive", "book:1", "book:2"))

        store.markOpened("passive")
        assertEquals(emptySet(), readMarks().topics)
        assertEquals(2, readMarks().parts.size)

        store.markOpened("passive", setOf("book:1"))
        assertEquals(setOf(PartKey("passive", "book:2")), readMarks().parts)

        // It stays opened after another import.
        import(page("passive", "book:1", "book:2"))
        assertEquals(setOf(PartKey("passive", "book:2")), readMarks().parts)
    }

    @Test
    fun `reading a part is enough to take its mark away on the screen`() = runBlocking {
        import(page("articles", "book:1"))
        import(page("passive", "book:1", "book:2"))
        store.saveReading("passive", "book:1", 5)

        val topic = store.readOverview().topics.first { it.topic.id == "passive" }

        assertEquals(false, topic.isNew)
        assertEquals(listOf(false, true), topic.parts.map { it.isNew })
    }

    @Test
    fun `a version that is brought back marks nothing, and what it replaced is not new later`() = runBlocking {
        import(page("articles", "book:1"))
        import(page("articles", "book:7", "book:8"))
        store.markOpened("articles", setOf("book:7", "book:8"))

        importer.import(file(page("articles", "book:1")), hasMarks = false)
        assertEquals(nothing, readMarks())

        import(page("articles", "book:7", "book:8"))
        assertEquals(nothing, readMarks())
    }

    @Test
    fun `the tasks of the app mark nothing at the first start, but after an update they do`() = runBlocking {
        val sample = checkNotNull(javaClass.getResource("/sample-bank.json")).readText()
        val moved = sample.replace("\"prep-ing\"", "\"articles\"").replace("\"sample-", "\"later-")

        BankLoader({ listOf(sample.encodeToByteArray()) }, importer, database).load()
        assertEquals(nothing, readMarks())

        BankLoader({ listOf(sample, moved).map { it.encodeToByteArray() } }, importer, database).load()
        assertEquals(setOf("articles"), readMarks().topics)
    }

    private suspend fun readMarks(): TopicsAndParts = store.readProgress().newContent

    private suspend fun import(vararg pages: String) = importer.import(file(*pages))

    private fun file(vararg pages: String): ByteArray {
        val theory = pages.joinToString()

        return """{"schema": 1, "module": "$MODULE", "theory": [$theory]}""".encodeToByteArray()
    }

    /** A page with one part for every source. */
    private fun page(topic: String, vararg sources: String): String {
        val sections = sources.joinToString { source ->
            """{"title": "T", "source": "$source", "page": 1, "blocks": [{"kind": "text", "text": "Invented."}]}"""
        }
        val parts = sources.joinToString { """{"title": "Part $it", "sources": ["$it"]}""" }

        return """{"topic": "$topic", "sections": [$sections], "parts": [$parts]}"""
    }
}
