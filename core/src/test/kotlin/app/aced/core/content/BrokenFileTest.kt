package app.aced.core.content

import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class BrokenFileTest {
    private val sample = readSample("sample-bank.json")

    @Test
    fun `a file that is not JSON is refused`() {
        for (text in listOf("", "{", "{\"schema\": 1,", "{\"schema\": 1} and more")) {
            assertRefused("The file is not valid JSON", text.encodeToByteArray())
        }
    }

    @Test
    fun `a file cut in the middle is refused`() {
        val text = sample.toString()

        assertRefused("The file is not valid JSON", text.take(text.length / 2).encodeToByteArray())
    }

    @Test
    fun `JSON of another shape is refused`() {
        assertRefused("The file is not a JSON object", "[]".encodeToByteArray())
        assertRefused("The file is not a JSON object", "<html></html>".encodeToByteArray())
        assertRefused("\"schema\" is missing", "{}".encodeToByteArray())
        assertRefused("neither tasks nor theory", "{\"schema\": 1}".encodeToByteArray())
    }

    @Test
    fun `a picture is refused`() {
        val startOfJpeg = byteArrayOf(0xFF.toByte(), 0xD8.toByte(), 0xFF.toByte(), 0xE0.toByte())

        assertRefused("The file is not UTF-8 text", startOfJpeg)
    }

    @Test
    fun `only schema 1 is read`() {
        assertRefused("\"schema\" is not 1", sample.with("schema", json("2")).toString().encodeToByteArray())
        assertRefused("\"schema\" is not", sample.with("schema", json("\"1\"")).toString().encodeToByteArray())
    }

    @Test
    fun `the fields of the file are required`() {
        for (field in listOf("schema", "bank_id", "module", "made_by", "checked_by")) {
            assertRefused("\"$field\" is missing", sample.without(field).toString().encodeToByteArray())
        }
    }

    @Test
    fun `an unknown exam is refused`() {
        val file = sample.with("module", json("\"c1-advanced\""))

        assertRefused("The exam \"c1-advanced\" is unknown", file.toString().encodeToByteArray())
    }

    @Test
    fun `an invisible mark at the start does no harm`() {
        val content = reader.read("\uFEFF$sample".encodeToByteArray())

        assertEquals(6, content.tasks.size)
    }

    private fun assertRefused(reason: String, bytes: ByteArray) {
        val error = assertFailsWith<BadContentException> { reader.read(bytes) }

        assertContains(error.reason, reason)
        assertEquals(1, error.reason.lines().size)
    }
}
