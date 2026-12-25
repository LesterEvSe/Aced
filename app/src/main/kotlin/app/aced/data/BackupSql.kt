package app.aced.data

import android.database.Cursor
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteStatement
import app.aced.core.backup.BackupColumn
import app.aced.core.backup.BackupRow
import app.aced.core.backup.BackupTable
import app.aced.core.backup.ColumnType
import java.io.Closeable

// All names come from BACKUP_TABLES and never from a file.

internal fun SupportSQLiteDatabase.countRows(table: BackupTable): Int =
    query("SELECT COUNT(*) FROM ${table.name}").use { cursor ->
        cursor.moveToFirst()
        cursor.getInt(0)
    }

/** Gives the rows one after another, in the order in which they were added. */
internal fun SupportSQLiteDatabase.readRows(table: BackupTable, onRow: (BackupRow) -> Unit) {
    val columns = table.columns.joinToString { it.name }

    query("SELECT $columns FROM ${table.name} ORDER BY rowid").use { cursor ->
        while (cursor.moveToNext()) {
            val values = table.columns.mapIndexed { index, column -> cursor.readValue(index, column) }
            onRow(BackupRow(table, values))
        }
    }
}

private fun Cursor.readValue(index: Int, column: BackupColumn): Any? {
    if (isNull(index)) return null

    return when (column.type) {
        ColumnType.TEXT -> getString(index)
        ColumnType.NUMBER, ColumnType.LONG_NUMBER -> getLong(index)
        ColumnType.YES_NO -> getLong(index) != 0L
    }
}

internal fun SupportSQLiteDatabase.deleteRows(table: BackupTable) = execSQL("DELETE FROM ${table.name}")

/** Adds rows. It fails if a key exists already. */
internal class RowInserter(private val database: SupportSQLiteDatabase) : Closeable {
    private val statements = mutableMapOf<String, SupportSQLiteStatement>()

    fun add(row: BackupRow) {
        val statement = statements.getOrPut(row.table.name) { prepare(row.table) }

        row.values.forEachIndexed { index, value -> statement.bindValue(index + 1, value) }
        statement.executeInsert()
    }

    override fun close() = statements.values.forEach { it.close() }

    private fun prepare(table: BackupTable): SupportSQLiteStatement {
        val columns = table.columns.joinToString { it.name }
        val places = table.columns.joinToString { "?" }

        return database.compileStatement("INSERT INTO ${table.name} ($columns) VALUES ($places)")
    }
}

private fun SupportSQLiteStatement.bindValue(place: Int, value: Any?) = when (value) {
    null -> bindNull(place)
    is String -> bindString(place, value)
    is Long -> bindLong(place, value)
    is Boolean -> bindLong(place, if (value) 1 else 0)
    else -> error("A row cannot have a ${value.javaClass.name}")
}
