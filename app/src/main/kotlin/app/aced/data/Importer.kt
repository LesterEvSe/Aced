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
    val retiredTasks: Int = 0,
)

/** Puts the good tasks and theory pages of a file into the database. Attempts are never touched. */
class Importer(private val reader: ContentReader, private val database: AcedDatabase) {
    private val newContent = NewContent(database)
    private val retiredTasks = RetiredTasks(database.decisions())

    /**
     * Throws BadContentException if nothing of the file can be used.
     * [beforeSave] runs only for a file that can be used. If it fails, nothing is imported.
     * With [hasMarks] the topics and parts that were never in the app get the mark "New".
     */
    suspend fun import(
        file: ByteArray,
        hasMarks: Boolean = true,
        beforeSave: suspend () -> Unit = {},
    ): ImportResult {
        val content = withContext(Dispatchers.Default) { reader.read(file) }
        beforeSave()

        return save(content, hasMarks)
    }

    /** One transaction: if the app is closed in the middle, nothing is imported. */
    private suspend fun save(content: FileContent, hasMarks: Boolean): ImportResult = database.withTransaction {
        val tasks = database.tasks()
        val countBefore = tasks.count()

        newContent.addImported(content, hasMarks)
        retiredTasks.addImported(content)

        tasks.save(content.tasks.map { it.toRow() })
        database.theory().save(content.pages.map { it.toRow() })

        val newTasks = tasks.count() - countBefore

        ImportResult(
            newTasks = newTasks,
            updatedTasks = content.tasks.size - newTasks,
            theoryPages = content.pages.size,
            rejected = content.rejected,
            retiredTasks = content.retired.size,
        )
    }
}
