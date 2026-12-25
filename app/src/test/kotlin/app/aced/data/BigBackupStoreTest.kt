package app.aced.data

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import app.aced.core.content.ContentReader
import java.io.File
import java.time.ZonedDateTime
import kotlin.system.measureTimeMillis
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlinx.coroutines.runBlocking
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

private const val SECOND = 1_000L
private const val MOST_SECONDS = 60

/** Years of learning. The size and the times are printed into the result of the test. */
@RunWith(RobolectricTestRunner::class)
class BigBackupStoreTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val modules = AssetModules(context.assets)
    private val file = File.createTempFile("aced", ".json")

    @Test
    fun `50,000 answers can be saved and restored`() = runBlocking<Unit> {
        val old = open("old.db")
        val new = open("new.db")
        InventedHistory(seed = 1, taskCount = 3_000, answerCount = 50_000, days = 900).save(old)

        val saving = measureTimeMillis {
            makeStore(old).save({ file.outputStream() }, { file.inputStream() })
        }
        val restoring = measureTimeMillis {
            val header = makeStore(new).check { file.inputStream() }
            makeStore(new).restore({ file.inputStream() }, header)
        }

        println("Big backup: ${file.length()} bytes, saved in $saving ms, restored in $restoring ms")
        assertEquals(old.readEverything(), new.readEverything())
        assertTrue(saving + restoring < MOST_SECONDS * SECOND)

        old.close()
        new.close()
        file.delete()
    }

    private fun open(name: String) = Room.databaseBuilder(context, AcedDatabase::class.java, name).build()

    private fun makeStore(database: AcedDatabase): BackupStore {
        val bank = BankLoader({ emptyList() }, Importer(ContentReader(modules), database), database)

        return BackupStore(database, modules, bank) { ZonedDateTime.now() }
    }
}
