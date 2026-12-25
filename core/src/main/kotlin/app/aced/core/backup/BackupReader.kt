package app.aced.core.backup

import app.aced.core.content.BadContentException
import app.aced.core.content.ExamModules
import app.aced.core.content.findId
import java.io.InputStream
import java.io.InputStreamReader
import java.nio.charset.CharacterCodingException
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.DecodeSequenceMode
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.decodeToSequence

private const val PART_CHARS = 16 * 1024

/**
 * Reads and checks a backup row by row. [open] is called twice, because the text is checked first.
 * The rows of an older backup have only the columns that existed then.
 *
 * A mistake can be in the last line. So [onRow] may get good rows before this function throws
 * [BadContentException], and the caller must be able to undo everything.
 */
fun readBackup(open: () -> InputStream, modules: ExamModules, onRow: (BackupRow) -> Unit = {}): BackupHeader {
    open().use(::checkText)

    return open().use { readParts(it, modules, onRow) }
}

/** The JSON library replaces broken characters without an error, and an answer would be changed. */
private fun checkText(input: InputStream) {
    val reader = InputStreamReader(input, Charsets.UTF_8.newDecoder())
    val part = CharArray(PART_CHARS)

    try {
        while (reader.read(part) != -1) {
            // Only the errors are interesting.
        }
    } catch (_: CharacterCodingException) {
        throw notABackup()
    }
}

private fun readParts(input: InputStream, modules: ExamModules, onRow: (BackupRow) -> Unit): BackupHeader {
    val parts = FileParts(input)
    val header = readHeader(parts.next() ?: throw notABackup())
    val tables = tablesOf(header.version)
    val check = BackupCheck(tables, modules)

    while (true) {
        val part = parts.next() ?: break
        val row = readRow(part, tables, check.count + 1)

        check.add(row)
        onRow(row)
    }

    check.finish(header)

    return header
}

private fun readRow(part: JsonElement, tables: List<BackupTable>, number: Int): BackupRow {
    val name = findId(part, TABLE)
    val table = tables.find { it.name == name }

    if (table == null || part !is JsonObject) {
        throw BadContentException("Row $number belongs to no known table")
    }

    return nameRow(number, table) { readRow(table, part) }
}

/** The outer list of the file. Only one part of it is in memory. */
@OptIn(ExperimentalSerializationApi::class)
private class FileParts(input: InputStream) {
    private val parts by lazy {
        Json.decodeToSequence(input, JsonElement.serializer(), DecodeSequenceMode.ARRAY_WRAPPED).iterator()
    }
    private var isStarted = false

    /** Gives null at the end of the list. */
    fun next(): JsonElement? {
        val part = try {
            if (parts.hasNext()) parts.next() else null
        } catch (_: SerializationException) {
            // The message is left out, because it repeats the text of the file.
            throw if (isStarted) BadContentException("The backup is damaged or was cut off") else notABackup()
        }

        isStarted = true

        return part
    }
}
