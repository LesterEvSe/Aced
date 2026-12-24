package app.aced.data

import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertFailsWith

class PickedFilesTest {
    private val bytes = ByteArray(200_000) { it.toByte() }

    @Test
    fun `a file up to the limit is read completely`() {
        assertContentEquals(bytes, readLimited(bytes.inputStream(), limit = bytes.size))
    }

    @Test
    fun `a bigger file is refused`() {
        assertFailsWith<FileTooBigException> { readLimited(bytes.inputStream(), limit = bytes.size - 1) }
    }
}
