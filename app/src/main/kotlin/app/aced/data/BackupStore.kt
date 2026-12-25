package app.aced.data

import androidx.room.withTransaction
import app.aced.core.backup.BACKUP_TABLES
import app.aced.core.backup.BackupHeader
import app.aced.core.backup.BackupWriter
import app.aced.core.backup.readBackup
import app.aced.core.content.BadContentException
import app.aced.core.content.ExamModules
import java.io.InputStream
import java.io.OutputStream
import java.time.ZonedDateTime
import java.time.temporal.ChronoUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Saves all data in one file and replaces all data by a file, see section 8.3 of the plan. */
class BackupStore(
    private val database: AcedDatabase,
    private val modules: ExamModules,
    private val bank: BankLoader,
    private val now: () -> ZonedDateTime,
) {
    suspend fun countAnswers(): Int = database.attempts().count()

    /** Writes the file and reads it again. A file that could not be restored is never called saved. */
    suspend fun save(openForWriting: () -> OutputStream, openForReading: () -> InputStream): BackupHeader {
        val written = withContext(Dispatchers.IO) {
            openForWriting().use { output -> write(output) }
        }

        if (check(openForReading) != written) {
            throw BadContentException(FILE_CHANGED)
        }

        return written
    }

    /** Reads the whole file and changes nothing. Throws BadContentException if anything in it is wrong. */
    suspend fun check(open: () -> InputStream): BackupHeader =
        withContext(Dispatchers.IO) { readBackup(open, modules) }

    /**
     * Replaces everything in one transaction, also the attempts. [checked] is what [check] gave.
     * The file is checked again while it is read: if anything is wrong, all old data stays.
     */
    suspend fun restore(open: () -> InputStream, checked: BackupHeader) = bank.replaceData {
        database.withTransaction {
            val header = replaceAll(open)

            if (header != checked) {
                throw BadContentException(FILE_CHANGED)
            }
        }
    }

    /** One transaction, so an answer at the same moment is either in all tables or in none. */
    private suspend fun write(output: OutputStream): BackupHeader = database.withTransaction {
        val tables = database.openHelper.writableDatabase
        val writer = BackupWriter(output)

        val header = BackupHeader(
            savedAt = now().toOffsetDateTime().truncatedTo(ChronoUnit.SECONDS),
            counts = BACKUP_TABLES.associate { it.name to tables.countRows(it) },
        )

        writer.start(header)
        BACKUP_TABLES.forEach { table -> tables.readRows(table, writer::add) }
        writer.finish()

        header
    }

    private fun replaceAll(open: () -> InputStream): BackupHeader {
        val tables = database.openHelper.writableDatabase
        BACKUP_TABLES.forEach(tables::deleteRows)

        return RowInserter(tables).use { inserter -> readBackup(open, modules, inserter::add) }
    }

    private companion object {
        const val FILE_CHANGED = "The file changed while it was used. Try again"
    }
}
