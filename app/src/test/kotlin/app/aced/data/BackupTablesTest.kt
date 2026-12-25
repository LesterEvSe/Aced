package app.aced.data

import android.content.Context
import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.test.core.app.ApplicationProvider
import app.aced.core.backup.BACKUP_TABLES
import app.aced.core.backup.BackupColumn
import app.aced.core.backup.ColumnType
import app.aced.core.learning.Dispute
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** Fails if the database has something that the backup would forget. */
@RunWith(RobolectricTestRunner::class)
class BackupTablesTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val database = Room.inMemoryDatabaseBuilder(context, AcedDatabase::class.java).build()
    private val tables: SupportSQLiteDatabase = database.openHelper.writableDatabase

    // Android, SQLite and Room make these for themselves.
    private val ownTables = setOf("android_metadata", "sqlite_sequence", "room_master_table")

    @AfterTest
    fun close() = database.close()

    @Test
    fun `the backup has every table`() {
        val names = readTexts("SELECT name FROM sqlite_master WHERE type = 'table'")

        assertEquals(names.toSet() - ownTables, BACKUP_TABLES.map { it.name }.toSet())
    }

    @Test
    fun `the backup has every column with its type`() {
        for (table in BACKUP_TABLES) {
            val expected = readTexts("SELECT name || ' ' || type || ' ' || \"notnull\" FROM pragma_table_info('${table.name}')")

            assertEquals(expected.toSet(), table.columns.map(::describe).toSet(), table.name)
        }
    }

    @Test
    fun `the keys are the same`() {
        for (table in BACKUP_TABLES) {
            val expected = readTexts("SELECT name FROM pragma_table_info('${table.name}') WHERE pk > 0 ORDER BY pk")

            assertEquals(expected, table.key, table.name)
        }
    }

    /** They are saved as text, so another name would make old backups unreadable. */
    @Test
    fun `the names of the disputes stay`() {
        assertEquals(listOf("OPEN", "ACCEPTED", "REJECTED"), Dispute.entries.map { it.name })
    }

    private fun describe(column: BackupColumn): String {
        val type = if (column.type == ColumnType.TEXT) "TEXT" else "INTEGER"
        val notNull = if (column.isOptional) 0 else 1

        return "${column.name} $type $notNull"
    }

    private fun readTexts(sql: String): List<String> {
        val texts = mutableListOf<String>()

        tables.query(sql).use { cursor ->
            while (cursor.moveToNext()) {
                texts += cursor.getString(0)
            }
        }

        return texts
    }
}
