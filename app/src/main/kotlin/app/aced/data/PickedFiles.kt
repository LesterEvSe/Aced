package app.aced.data

import android.content.ContentResolver
import android.net.Uri
import android.provider.DocumentsContract
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream

private const val MAX_BYTES = 20 * 1024 * 1024
private const val PART_BYTES = 64 * 1024

class FileTooBigException : IOException()

/** Reads files that the user chose. They belong to other apps, so any error is possible. */
class PickedFiles(private val resolver: ContentResolver) {
    fun read(file: Uri): ByteArray {
        return openForReading(file).use(::readLimited)
    }

    /** Without a limit, so the caller must not keep the whole file in memory. */
    fun openForReading(file: Uri): InputStream = resolver.openInputStream(file) ?: throw noFile()

    /** A file that exists is emptied first, otherwise its old end could stay. */
    fun openForWriting(file: Uri): OutputStream = resolver.openOutputStream(file, "wt") ?: throw noFile()

    /** For a file of this app that is not complete. */
    fun delete(file: Uri) {
        DocumentsContract.deleteDocument(resolver, file)
    }

    private fun noFile() = IOException("The other app gave no file")
}

/** Stops at the limit, because the user can choose a film by mistake and it does not fit into memory. */
internal fun readLimited(input: InputStream, limit: Int = MAX_BYTES): ByteArray {
    val output = ByteArrayOutputStream()
    val part = ByteArray(PART_BYTES)

    while (true) {
        val count = input.read(part)

        if (count == -1) {
            return output.toByteArray()
        }

        output.write(part, 0, count)

        if (output.size() > limit) {
            throw FileTooBigException()
        }
    }
}
