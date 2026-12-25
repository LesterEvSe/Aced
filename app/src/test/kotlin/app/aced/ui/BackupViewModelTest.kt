package app.aced.ui

import android.content.Context
import android.net.Uri
import android.os.Looper
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import app.aced.R
import app.aced.core.content.ContentReader
import app.aced.data.AcedDatabase
import app.aced.data.AssetModules
import app.aced.data.BackupStore
import app.aced.data.BankLoader
import app.aced.data.Importer
import app.aced.data.InventedHistory
import app.aced.data.PickedFiles
import app.aced.data.readEverything
import java.io.File
import java.time.ZonedDateTime
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.fail
import kotlinx.coroutines.runBlocking
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf

private const val MOST_WAITS = 1_000

@RunWith(RobolectricTestRunner::class)
class BackupViewModelTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val database = Room.inMemoryDatabaseBuilder(context, AcedDatabase::class.java).build()
    private val modules = AssetModules(context.assets)
    private val bank = BankLoader({ emptyList() }, Importer(ContentReader(modules), database), database)
    private val backups = BackupStore(database, modules, bank) { ZonedDateTime.now() }
    private val model = BackupViewModel(PickedFiles(context.contentResolver), backups)

    private val file = File(context.filesDir, "backup.json")
    private val uri = Uri.fromFile(file)

    @AfterTest
    fun close() = database.close()

    @Test
    fun `saved data comes back only after the user agrees`() = runBlocking<Unit> {
        InventedHistory(seed = 1, taskCount = 30, answerCount = 100, days = 5).save(database)
        val saved = database.readEverything()

        model.save(uri)
        assertEquals(100, assertIs<BackupState.Saved>(waitForResult()).header.answers)

        val attempts = database.attempts()
        attempts.add(attempts.readAll().last().copy(id = 0))
        val changed = database.readEverything()

        model.check(uri)
        val question = assertIs<BackupState.Confirm>(waitForResult())
        assertEquals(101, question.answersNow)
        assertEquals(100, question.header.answers)
        assertEquals(changed, database.readEverything())

        model.restore()
        assertIs<BackupState.Restored>(waitForResult())
        assertEquals(saved, database.readEverything())
    }

    @Test
    fun `a longer file at the same place is overwritten completely`() {
        file.writeText("x".repeat(100_000))
        model.save(uri)

        assertIs<BackupState.Saved>(waitForResult())
    }

    @Test
    fun `a bad file gives a reason and no question`() {
        file.writeText("{\"schema\": 1}")
        model.check(uri)

        val failed = assertIs<BackupState.Failed>(waitForResult())
        assertEquals(R.string.nothing_restored, failed.title)
        assertContains(assertNotNull(failed.reason), "not a backup")

        // Without a question there is nothing to agree to.
        model.restore()
        assertEquals(failed, model.state.value)
    }

    @Test
    fun `a missing file or place gives a message`() {
        model.check(uri)
        assertNull(assertIs<BackupState.Failed>(waitForResult()).reason)

        model.save(Uri.fromFile(File(context.filesDir, "missing/backup.json")))
        assertEquals(R.string.backup_not_saved, assertIs<BackupState.Failed>(waitForResult()).title)
    }

    private fun waitForResult(): BackupState {
        repeat(MOST_WAITS) {
            shadowOf(Looper.getMainLooper()).idle()

            when (val state = model.state.value) {
                BackupState.Saving, BackupState.Checking, BackupState.Restoring -> Thread.sleep(10)
                else -> return state
            }
        }

        fail("It did not finish")
    }
}
