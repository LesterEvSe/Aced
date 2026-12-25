package app.aced.data

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import java.time.LocalTime
import java.time.ZoneOffset
import kotlin.system.measureTimeMillis
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

private const val MOST_MILLIS = 10_000

/** The statistics of years of learning, read from the real database. The time is printed. */
@RunWith(RobolectricTestRunner::class)
class BigStatisticsStoreTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val module = AssetModules(context.assets).find("b2-first")!!

    @Test
    fun `50,000 answers are read and counted fast enough`() = runBlocking<Unit> {
        val database = Room.inMemoryDatabaseBuilder(context, AcedDatabase::class.java).build()
        InventedHistory(seed = 1, taskCount = 3_000, answerCount = 50_000, days = 900).save(database)

        val store = LearningStore(database, module) { LAST_DAY.atTime(LocalTime.NOON).atZone(ZoneOffset.UTC) }

        val millis = measureTimeMillis { store.readStatistics() }

        println("Statistics from the database with 50,000 answers: $millis ms")
        assertTrue(millis < MOST_MILLIS)

        database.close()
    }
}
