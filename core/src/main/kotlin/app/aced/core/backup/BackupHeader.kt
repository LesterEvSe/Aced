package app.aced.core.backup

import app.aced.core.content.BadContentException
import app.aced.core.content.JsonFields
import java.time.DateTimeException
import java.time.OffsetDateTime
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonObject

/**
 * Increase it when a table, a column or its possible values change. An older app refuses a newer file.
 * Version 3 has the same tables as version 2, but an attempt can have the mode of the level test.
 */
const val BACKUP_VERSION = 3

private const val FILE = "file"
private const val BACKUP = "aced-backup"
private const val START_LENGTH = 100

/** What a backup says about itself. */
data class BackupHeader(
    val savedAt: OffsetDateTime,
    /** The number of rows of every table. With it a cut file cannot look complete. */
    val counts: Map<String, Int>,
    val version: Int = BACKUP_VERSION,
) {
    val answers: Int get() = counts.getValue(ATTEMPTS)
}

/** The first fields must stay the same in every version, so that an old app can recognise a new file. */
internal fun BackupHeader.toJson(): JsonObject = buildJsonObject {
    put(FILE, BACKUP)
    put("version", version)
    put("saved_at", savedAt.toString())
    putJsonObject("counts") {
        counts.forEach { (table, count) -> put(table, count) }
    }
}

internal fun readHeader(json: JsonElement): BackupHeader {
    if (json !is JsonObject || json[FILE] != JsonPrimitive(BACKUP)) {
        throw notABackup()
    }

    val fields = JsonFields(json)
    val version = fields.number("version")

    if (version > BACKUP_VERSION) {
        throw BadContentException("This backup was made by a newer version of Aced. Update the app, then try again.")
    }

    if (version < 1) {
        throw BadContentException("The version $version of this backup is unknown")
    }

    return BackupHeader(readTime(fields.text("saved_at")), readCounts(fields.fields("counts"), version), version)
}

private fun readTime(text: String): OffsetDateTime =
    try {
        OffsetDateTime.parse(text)
    } catch (_: DateTimeException) {
        throw BadContentException("\"saved_at\" is not a date with a time")
    }

private fun readCounts(fields: JsonFields, version: Int): Map<String, Int> =
    tablesOf(version).associate { it.name to fields.number(it.name) }

/** For the import, so that it can say what the file is. It looks only at the start. */
internal fun looksLikeBackup(text: String): Boolean {
    val start = text.take(START_LENGTH)

    return start.trimStart().startsWith("[") && BACKUP in start
}

internal fun notABackup() = BadContentException("This file is not a backup of Aced, or it is damaged")
