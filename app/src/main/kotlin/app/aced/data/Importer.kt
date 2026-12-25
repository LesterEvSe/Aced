package app.aced.data

import androidx.room.withTransaction
import app.aced.core.content.ContentReader
import app.aced.core.content.FileContent
import app.aced.core.content.Rejected
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class ImportResult(
    val newTasks: Int,
    val updatedTasks: Int,
    val theoryPages: Int,
    val rejected: List<Rejected>,
)

/** Puts the good tasks and theory pages of a file into the database. Attempts are never touched. */
class Importer(private val reader: ContentReader, private val database: AcedDatabase) {
    /**
     * Throws BadContentException if nothing of the file can be used.
     * [beforeSave] runs only for a file that can be used. If it fails, nothing is imported.
     */
    suspend fun import(file: ByteArray, beforeSave: suspend () -> Unit = {}): ImportResult {
        val content = withContext(Dispatchers.Default) { reader.read(file) }
        beforeSave()

        return save(content)
    }

    /** One transaction: if the app is closed in the middle, nothing is imported. */
    private suspend fun save(content: FileContent): ImportResult = database.withTransaction {
        val tasks = database.tasks()
        val countBefore = tasks.count()

        tasks.save(content.tasks.map { it.toRow() })
        database.theory().save(content.pages.map { it.toRow() })

        val newTasks = tasks.count() - countBefore

        ImportResult(
            newTasks = newTasks,
            updatedTasks = content.tasks.size - newTasks,
            theoryPages = content.pages.size,
            rejected = content.rejected,
        )
    }
}
