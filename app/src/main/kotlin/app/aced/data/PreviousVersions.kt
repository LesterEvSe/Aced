package app.aced.data

import java.io.File
import java.time.Instant
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private const val MOST_VERSIONS = 3

// The time, the number of tasks and of theory pages, so a list of versions reads no file.
private val FILE_NAME = Regex("(\\d+)-(\\d+)-(\\d+)\\.json")

/** All tasks and theory as they were just before an import at this [time]. */
data class PreviousVersion(val file: File, val time: Instant, val tasks: Int, val pages: Int)

/**
 * Keeps copies of the tasks and theory in the [folder], because an import can replace them.
 * A copy is a normal file of Aced, so another import brings it back. It has no answers.
 */
class PreviousVersions(
    private val folder: File,
    private val sharing: ContentSharing,
    private val now: () -> Instant,
) {
    /** The newest one first. */
    suspend fun readList(): List<PreviousVersion> = withContext(Dispatchers.IO) { findAll() }

    suspend fun read(version: PreviousVersion): ByteArray = withContext(Dispatchers.IO) { version.file.readBytes() }

    /** Call it before an import. If the copy cannot be saved, it throws, and nothing should be replaced. */
    suspend fun keep() {
        val content = sharing.readAll()

        if (content.tasks == 0 && content.pages == 0) return

        withContext(Dispatchers.IO) {
            val new = write(content)
            val others = findAll().filter { it.file != new }

            // The same content twice would push out a version that is really different.
            val different = others.filter { it.file.readText() != content.text }
            val kept = different.take(MOST_VERSIONS - 1)

            (others - kept.toSet()).forEach { it.file.delete() }
        }
    }

    /** Under another name until it is complete, so half a file is never in the list. */
    private fun write(content: ContentCopy): File {
        folder.mkdirs()

        val part = File(folder, "part")
        part.writeText(content.text)

        val file = File(folder, "${now().toEpochMilli()}-${content.tasks}-${content.pages}.json")
        check(part.renameTo(file)) { "The copy could not be saved" }

        return file
    }

    private fun findAll(): List<PreviousVersion> =
        folder.listFiles().orEmpty().mapNotNull(::readName).sortedByDescending { it.time }

    private fun readName(file: File): PreviousVersion? {
        val (time, tasks, pages) = FILE_NAME.matchEntire(file.name)?.destructured ?: return null

        return PreviousVersion(file, Instant.ofEpochMilli(time.toLong()), tasks.toInt(), pages.toInt())
    }
}
