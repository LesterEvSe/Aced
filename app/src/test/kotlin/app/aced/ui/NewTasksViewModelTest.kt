package app.aced.ui

import android.content.Context
import android.os.Looper
import androidx.lifecycle.SavedStateHandle
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import app.aced.core.content.ContentReader
import app.aced.data.AcedDatabase
import app.aced.data.AssetModules
import app.aced.data.Importer
import app.aced.data.LearningStore
import app.aced.data.NewTaskStore
import java.time.ZonedDateTime
import kotlin.random.Random
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlinx.coroutines.runBlocking
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf

private const val MOST_WAITS = 500

// The sentence of the second one is in the sample file already.
private const val NEW_SENTENCE = "He admitted ____ (hide) it."
private const val OTHER_SENTENCE = "They admitted ____ (copy) the key."
private const val OLD_SENTENCE = "I'd rather you [[don't]] tell anyone yet!"

@RunWith(RobolectricTestRunner::class)
class NewTasksViewModelTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val database = Room.inMemoryDatabaseBuilder(context, AcedDatabase::class.java).build()
    private val modules = AssetModules(context.assets)
    private val module = modules.findFirst()
    private val learning = LearningStore(database, module) { ZonedDateTime.now() }
    private val store = NewTaskStore(database, learning, Random(1))

    private val handle = SavedStateHandle()
    private var copied = ""

    @BeforeTest
    fun import() = runBlocking<Unit> {
        for (name in listOf("sample-theory.json", "sample-bank.json")) {
            val file = checkNotNull(javaClass.getResource("/$name")).readBytes()

            Importer(ContentReader(modules), database).import(file)
        }

        // The mode "Auto" takes only open topics.
        module.topics.forEach { learning.setTopicOpen(it.id, isOpen = it.id in setOf("verb-patterns", "prep-ing")) }
    }

    @AfterTest
    fun close() = database.close()

    @Test
    fun `a pasted reply shows its tasks, and a repeated one is never added`() {
        val model = createModel()
        pasteReply(model)

        val tasks = assertNotNull(model.ui.value.reply).tasks
        assertEquals(listOf(false, true, false), tasks.map { it.isRepeated })
        assertEquals(listOf(1, 3), model.ui.value.chosenTasks.map { it.number })

        // Switching it on and off again does not make it addable.
        model.switchTask(2)
        model.switchTask(2)
        model.add()
        waitFor { model.ui.value.notice is Notice.Added }

        assertEquals(Notice.Added(2), model.ui.value.notice)
        assertNull(model.ui.value.reply)
        assertEquals(8, runBlocking { database.tasks().count() })
    }

    @Test
    fun `tasks that the check marks are switched off, and can be switched on`() {
        val model = createModel()
        pasteReply(model)

        model.copyCheckPrompt()
        waitFor { model.ui.value.notice == Notice.CheckCopied }
        assertContains(copied, "hide")

        model.pasteCheck("""[{"id": 1, "answers": ["hiding"]}, {"id": 3, "answers": ["to copy"]}]""")
        waitFor { model.ui.value.checks.isNotEmpty() && !model.ui.value.isBusy }

        assertEquals(setOf(3), model.ui.value.off)

        model.switchTask(3)
        assertEquals(listOf(1, 3), model.ui.value.chosenTasks.map { it.number })
    }

    @Test
    fun `everything is there again after the end of the process`() {
        val first = createModel()
        first.setAuto(false)
        first.switchTopic("verb-patterns")
        first.switchType("kwt")
        first.setCount(30)
        first.copyPrompt()
        waitFor { first.ui.value.notice is Notice.PromptCopied }
        pasteReply(first)
        first.pasteCheck("""[{"id": 1, "answers": ["hiding"]}, {"id": 3, "answers": ["copying"], "doubt": "Odd."}]""")
        waitFor { first.ui.value.checks.isNotEmpty() && !first.ui.value.isBusy }
        first.switchTask(1)

        val second = createModel()
        waitFor { second.ui.value.reply != null && !second.ui.value.isBusy }

        val ui = second.ui.value
        assertEquals(false, ui.isAuto)
        assertEquals(setOf("verb-patterns"), ui.topics)
        assertEquals(setOf("choice", "gap"), ui.types)
        assertEquals(30, ui.count)
        assertEquals(setOf(1, 3), ui.off)
        assertEquals("Odd.", ui.checks[3]?.doubt)
        assertEquals(3, ui.reply?.tasks?.size)
    }

    @Test
    fun `a text that is no reply shows the reason`() {
        val model = createModel()

        model.pasteReply(null)
        assertIs<Notice.EmptyClipboard>(model.ui.value.notice)

        model.pasteReply("Sorry, I cannot do that.")
        waitFor { model.ui.value.notice is Notice.BadReply }
        assertNull(model.ui.value.reply)
    }

    private fun createModel() =
        NewTasksViewModel(store, module.types, copy = { copied = it }, handle = handle)

    private fun pasteReply(model: NewTasksViewModel) {
        val tasks = listOf(NEW_SENTENCE, OLD_SENTENCE, OTHER_SENTENCE)
        val answers = listOf("hiding", "hiding", "copying")

        val items = tasks.indices.joinToString(",") { writeTask("new-$it", tasks[it], answers[it]) }
        val header = """"schema": 1, "bank_id": "x", "module": "b2-first", "made_by": "model", "checked_by": []"""
        val reply = """{$header, "exercises": [$items]}"""

        model.pasteReply(reply)
        waitFor { model.ui.value.reply != null && !model.ui.value.isBusy }
    }

    private fun writeTask(id: String, prompt: String, answer: String): String =
        """{"id": "$id", "topic": "verb-patterns", "type": "gap", "prompt": "$prompt", "accepted": ["$answer"],
            "rule": "admit + -ing", "source": "example-book:12A", "origin": "generated"}"""

    /** The database answers on another thread, and the result comes back through the main looper. */
    private fun waitFor(isDone: () -> Boolean) {
        repeat(MOST_WAITS) {
            shadowOf(Looper.getMainLooper()).idle()

            if (isDone()) return

            Thread.sleep(10)
        }

        error("It took too long")
    }
}
