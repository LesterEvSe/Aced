package app.aced.data

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import app.aced.core.content.ContentReader
import app.aced.core.newtasks.TaskOrder
import java.time.ZonedDateTime
import kotlin.random.Random
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlinx.coroutines.runBlocking
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

private const val TOPIC = "verb-patterns"

@RunWith(RobolectricTestRunner::class)
class NewTaskStoreTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val database = Room.inMemoryDatabaseBuilder(context, AcedDatabase::class.java).build()
    private val modules = AssetModules(context.assets)
    private val module = modules.findFirst()

    private val now = ZonedDateTime.parse("2027-03-01T12:00:00+02:00[Europe/Kyiv]")
    private val learning = LearningStore(database, module) { now }
    private val store = NewTaskStore(database, learning, Random(1))

    @AfterTest
    fun close() = database.close()

    @Test
    fun `without theory there is no order, and the topic is named`() = runBlocking {
        val prepared = store.prepare(listOf(TOPIC), module.types, count = 20)

        assertNull(prepared.order)
        assertEquals(listOf(TOPIC), prepared.withoutTheory.map { it.id })
    }

    @Test
    fun `Auto takes open topics, and only those with theory come into the prompt`() = runBlocking {
        import("sample-theory.json")
        module.topics.forEach { learning.setTopicOpen(it.id, isOpen = it.id in setOf("verb-patterns", "prep-ing")) }
        val topics = store.chooseTopics().map { it.id }
        val prepared = store.prepare(topics, module.types, count = 10)

        assertEquals(listOf("verb-patterns", "prep-ing"), topics)
        assertEquals(listOf("prep-ing"), prepared.withoutTheory.map { it.id })
        assertContains(store.writePrompt(assertNotNull(prepared.order)), "Make 10 tasks. Topics: verb-patterns.")
    }

    @Test
    fun `the prompt names existing sentences of its topics, without hints of a longer text`() = runBlocking {
        import("sample-bank.json")
        val prompt = store.writePrompt(prepareOrder())
        val avoided = prompt.substringAfter("do not repeat these:\n").substringBefore("\n\n").lines()

        val expected = setOf("- We can't afford ____ another car this year.", "- She admitted ____ (break) the window.")
        assertEquals(expected, avoided.toSet())
    }

    @Test
    fun `new tasks are added once and never replace a task with the same id`() = runBlocking {
        import("sample-bank.json")
        val before = database.tasks().find("sample-02")
        val pasted = store.readReply(writeReply("sample-02", "He admitted ____ (hide) it."), prepareOrder()).tasks

        assertEquals(1, store.add(pasted))
        assertEquals(0, store.add(pasted))
        assertEquals(7, database.tasks().count())
        assertEquals(before, database.tasks().find("sample-02"))
        assertEquals("generated", database.tasks().find(pasted.single().task.id)?.origin)
    }

    @Test
    fun `a repeated sentence is not added`() = runBlocking {
        import("sample-bank.json")
        val reply = writeReply("new-1", "I'd rather you [[don't]] tell anyone yet!")
        val pasted = store.readReply(reply, prepareOrder()).tasks

        assertEquals(true, pasted.single().isRepeated)
        assertEquals(0, store.add(pasted))
        assertEquals(6, database.tasks().count())
    }

    private suspend fun prepareOrder(): TaskOrder {
        import("sample-theory.json")

        return assertNotNull(store.prepare(listOf(TOPIC), module.types, count = 20).order)
    }

    private fun writeReply(id: String, prompt: String): String = """
        Here is the file:
        {
          "schema": 1, "bank_id": "x", "module": "b2-first", "made_by": "model", "checked_by": [],
          "exercises": [{
            "id": "$id", "topic": "$TOPIC", "type": "gap", "prompt": "$prompt", "accepted": ["hiding"],
            "rule": "admit + -ing", "source": "example-book:12A", "origin": "generated"
          }]
        }
    """.trimIndent()

    private suspend fun import(name: String) {
        val file = checkNotNull(NewTaskStoreTest::class.java.getResource("/$name")).readBytes()
        Importer(ContentReader(modules), database).import(file)
    }
}
