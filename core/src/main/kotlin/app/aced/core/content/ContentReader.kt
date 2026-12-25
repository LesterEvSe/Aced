package app.aced.core.content

import app.aced.core.backup.looksLikeBackup
import java.nio.ByteBuffer
import java.nio.charset.CharacterCodingException
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement

private const val SCHEMA = 1

/** What can be imported from a file, and what cannot. */
data class FileContent(
    val tasks: List<Task> = emptyList(),
    val pages: List<TheoryPage> = emptyList(),
    val rejected: List<Rejected> = emptyList(),
)

/** Reads a file with tasks or theory. It recognises them by the content, not by the name. */
class ContentReader(private val modules: ExamModules) {
    /** Throws [BadContentException] if nothing of the file can be used. */
    fun read(bytes: ByteArray): FileContent {
        val file = readFile(bytes)
        val hasTasks = file.has("exercises")
        val hasTheory = file.has("theory")

        if (hasTasks && hasTheory) {
            throw BadContentException("The file has both tasks and theory")
        }

        if (!hasTasks && !hasTheory) {
            throw BadContentException("The file has neither tasks nor theory")
        }

        val moduleId = file.id("module")
        val module = modules.find(moduleId) ?: throw BadContentException("The exam \"$moduleId\" is unknown")

        return if (hasTasks) readTasks(file, module) else readTheory(file, module)
    }
}

/** The outer object of any file of Aced. */
internal fun readFile(bytes: ByteArray): JsonFields {
    val text = decodeText(bytes)

    if (looksLikeBackup(text)) {
        throw BadContentException("This is a backup. Use \"Restore backup\" in Settings")
    }

    val json = parseJson(text)
    val file = JsonFields(asObject(json, "The file"))

    if (file.number("schema") != SCHEMA) {
        throw BadContentException("\"schema\" is not $SCHEMA")
    }

    return file
}

private fun decodeText(bytes: ByteArray): String {
    val text = try {
        Charsets.UTF_8.newDecoder().decode(ByteBuffer.wrap(bytes)).toString()
    } catch (_: CharacterCodingException) {
        throw BadContentException("The file is not UTF-8 text")
    }

    // Some editors on Windows put this invisible mark at the start.
    return text.removePrefix("\uFEFF")
}

internal fun parseJson(text: String): JsonElement =
    try {
        Json.parseToJsonElement(text)
    } catch (error: SerializationException) {
        // The other lines of the message repeat the text of the file.
        val place = error.message.orEmpty().lineSequence().first()
        throw BadContentException("The file is not valid JSON. $place")
    }
