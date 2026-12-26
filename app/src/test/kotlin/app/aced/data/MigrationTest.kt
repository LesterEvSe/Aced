package app.aced.data

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.test.core.app.ApplicationProvider
import app.aced.core.backup.BackupRow
import app.aced.core.backup.readBackup
import app.aced.core.backup.tablesOf
import app.aced.core.learning.TopicGrade
import java.io.File
import java.time.LocalTime
import java.time.ZoneOffset
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

private const val NAME = "old.db"

/** Opens a filled database of an older app. Its answers must survive, because they are the history of the user. */
@RunWith(RobolectricTestRunner::class)
class MigrationTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val modules = AssetModules(context.assets)

    /** Everything that stood in a database of version 1. */
    private val rows = readOldRows()

    @Test
    fun `a database of version 1 opens without a loss`() = runBlocking<Unit> {
        makeOldDatabase()
        val database = AcedDatabase.open(context, NAME)

        for (table in tablesOf(1)) {
            val expected = rows.filter { it.table == table }.map { it.values }
            val found = mutableListOf<List<Any?>>()
            database.openHelper.writableDatabase.readRows(table) { found += it.values }

            assertEquals(expected, found, table.name)
        }

        assertEquals(60, database.attempts().count())
        assertEquals(2, database.openHelper.readableDatabase.version)
        database.close()
    }

    @Test
    fun `after the update the old answers count, and the new things can be saved`() = runBlocking<Unit> {
        makeOldDatabase()
        val database = AcedDatabase.open(context, NAME)
        val now = LAST_DAY.atTime(LocalTime.NOON).atZone(ZoneOffset.UTC)
        val store = LearningStore(database, modules.findFirst()) { now }

        val topic = store.readOverview().topics.first { it.topic.id == "verb-patterns" }
        val part = topic.parts.single()
        val answered = rows.count { it.table.name == "attempts" && it.valueOf("topic") == "verb-patterns" }

        // The old page has no parts, so it is one part, and its answers belong to it.
        assertTrue(answered > 0)
        assertTrue(topic.grade is TopicGrade.NotEnoughAnswers)
        assertTrue(part.isStarted)
        assertEquals(0, part.readPercent)
        assertEquals("example-book:12A", part.part.id)

        store.saveReading("verb-patterns", part.part.id, 80)
        database.progress().addMixedSet(MixedSetRow("b2-first", "verb-patterns", time = 1))
        database.close()

        // The next start of the app.
        val again = AcedDatabase.open(context, NAME)
        val progress = LearningStore(again, modules.findFirst()) { now }.readProgress()

        assertEquals(setOf("verb-patterns"), progress.finishedTopics)
        assertEquals(listOf(80), progress.readPercents.values.toList())
        assertEquals(60, again.attempts().count())
        again.close()
    }

    private fun readOldRows(): List<BackupRow> {
        val file = checkNotNull(MigrationTest::class.java.getResource("/backup-version-1.json"))
        val rows = mutableListOf<BackupRow>()
        readBackup({ file.openStream() }, modules, rows::add)

        return rows
    }

    /** Makes the tables as the app of version 1 did. Room saved their structure in app/schemas. */
    private fun makeOldDatabase() {
        val schema = Json.parseToJsonElement(File("schemas/app.aced.data.AcedDatabase/1.json").readText())
        val structure = schema.jsonObject.getValue("database").jsonObject

        val path = context.getDatabasePath(NAME)
        checkNotNull(path.parentFile).mkdirs()
        val old = SQLiteDatabase.openOrCreateDatabase(path, null)

        for (entity in structure.getValue("entities").jsonArray) {
            val name = readText(entity.jsonObject, "tableName")
            old.execSQL(readText(entity.jsonObject, "createSql").replace("\${TABLE_NAME}", name))
        }

        for (query in structure.getValue("setupQueries").jsonArray) {
            old.execSQL(query.jsonPrimitive.content)
        }

        for (row in rows) {
            insert(old, row)
        }

        old.version = 1
        old.close()
    }

    private fun insert(database: SQLiteDatabase, row: BackupRow) {
        val columns = row.table.columns.joinToString { it.name }
        val places = row.table.columns.joinToString { "?" }
        val values = row.values.map { if (it is Boolean) toNumber(it) else it }

        database.execSQL("INSERT INTO ${row.table.name} ($columns) VALUES ($places)", values.toTypedArray())
    }

    private fun toNumber(value: Boolean): Long = if (value) 1 else 0

    private fun readText(json: JsonObject, name: String): String = json.getValue(name).jsonPrimitive.content
}
