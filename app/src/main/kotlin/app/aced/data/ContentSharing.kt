package app.aced.data

import android.content.Context
import android.net.Uri
import androidx.core.content.FileProvider
import androidx.room.withTransaction
import app.aced.core.content.writeContent
import java.io.File
import java.time.LocalDate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** The text of a file with [tasks] tasks and [pages] theory pages. */
data class ContentCopy(val text: String, val tasks: Int, val pages: Int)

/** Makes a file with all tasks and theory of an exam for another Aced. The answers of the user are not in it. */
class ContentSharing(
    private val context: Context,
    private val database: AcedDatabase,
    private val module: String,
) {
    suspend fun makeFile(): Uri = withContext(Dispatchers.IO) {
        val folder = File(context.cacheDir, "shared")

        // The last file is not needed any more.
        folder.deleteRecursively()
        folder.mkdirs()

        val file = File(folder, "aced-tasks-${LocalDate.now()}.json")
        file.writeText(readAll().text)

        FileProvider.getUriForFile(context, "${context.packageName}.files", file)
    }

    /** One transaction, so an import at the same moment is in the file as a whole or not at all. */
    suspend fun readAll(): ContentCopy {
        val (tasks, pages, retired) = database.withTransaction {
            Triple(
                database.tasks().readAll(module),
                database.theory().readAll(module),
                RetiredTasks(database.decisions()).read(module),
            )
        }

        return withContext(Dispatchers.Default) {
            val text = writeContent(module, tasks.map { it.toTask() }, pages.map { it.toPage() }, retired)

            ContentCopy(text, tasks.size, pages.size)
        }
    }
}
