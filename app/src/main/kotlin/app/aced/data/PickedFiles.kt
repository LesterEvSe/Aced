package app.aced.data

import android.content.ContentResolver
import android.net.Uri
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.io.InputStream

private const val MAX_BYTES = 20 * 1024 * 1024
private const val PART_BYTES = 64 * 1024

class FileTooBigException : IOException()

/** Reads files that the user chose. They belong to other apps, so any error is possible. */
class PickedFiles(private val resolver: ContentResolver) {
    fun read(file: Uri): ByteArray {
        val input = resolver.openInputStream(file) ?: throw IOException("The other app gave no file")

        return input.use(::readLimited)
    }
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
