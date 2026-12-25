package app.aced.ui

import android.content.Context
import android.os.Looper
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import app.aced.core.content.ContentReader
import app.aced.core.practice.NewAttempt
import app.aced.core.practice.Practice
import app.aced.core.practice.PracticeRequest
import app.aced.core.practice.PracticeState
import app.aced.core.practice.PracticeStore
import app.aced.data.AcedDatabase
import app.aced.data.AssetModules
import app.aced.data.Importer
import app.aced.data.LearningStore
import java.io.IOException
import java.time.ZonedDateTime
import kotlin.random.Random
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue
import kotlin.time.TimeSource
import kotlinx.coroutines.runBlocking
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf

private const val MOST_WAITS = 500

@RunWith(RobolectricTestRunner::class)
class PracticeViewModelTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val database = Room.inMemoryDatabaseBuilder(context, AcedDatabase::class.java).build()
    private val modules = AssetModules(context.assets)
    private val learning = LearningStore(database, modules.findFirst()) { ZonedDateTime.now() }

    private var isBroken = false

    private val store = object : PracticeStore by learning {
        override suspend fun saveAttempt(attempt: NewAttempt): Long {
            if (isBroken) throw IOException("No space")

            return learning.saveAttempt(attempt)
        }
    }

    private val model = PracticeViewModel { request ->
        Practice(request, store, { ZonedDateTime.now() }, TimeSource.Monotonic, Random(1))
    }

    @BeforeTest
    fun import() = runBlocking<Unit> {
        val sample = checkNotNull(javaClass.getResource("/sample-bank.json")).readBytes()

        Importer(ContentReader(modules), database).import(sample)
    }

    @AfterTest
    fun close() = database.close()

    @Test
    fun `the typed answer stays until it is saved`() {
        model.open(session = 1, request = PracticeRequest.OneTopic("prep-ing"))
        waitFor { model.ui.value.state is PracticeState.Asking }

        isBroken = true
        model.draft.setTextAndPlaceCursorAtEnd("my answer")
        model.answer()
        waitFor { model.ui.value.isFailed }

        assertIs<PracticeState.Asking>(model.ui.value.state)
        assertEquals("my answer", model.draft.text.toString())

        isBroken = false
        model.answer()
        waitFor { model.ui.value.state is PracticeState.Answered }

        assertTrue(!model.ui.value.isFailed)
        assertEquals("", model.draft.text.toString())
    }

    @Test
    fun `the same start keeps the practice, another start makes a new one`() {
        model.open(session = 1, request = PracticeRequest.OneTopic("prep-ing"))
        waitFor { model.ui.value.state is PracticeState.Asking }
        model.draft.setTextAndPlaceCursorAtEnd("half")

        model.open(session = 1, request = PracticeRequest.OneTopic("prep-ing"))
        assertEquals("half", model.draft.text.toString())

        model.open(session = 2, request = PracticeRequest.OneTopic("prep-ing"))
        assertEquals("", model.draft.text.toString())
    }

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
