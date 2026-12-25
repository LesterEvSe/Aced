package app.aced.core.backup

import app.aced.core.content.bankModules
import app.aced.core.content.json
import app.aced.core.content.readSample
import app.aced.core.content.with
import java.io.ByteArrayOutputStream
import java.time.OffsetDateTime
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject

val savedAt: OffsetDateTime = OffsetDateTime.parse("2027-03-01T23:30:00+02:00")

const val DETAILS = "{\"accepted\":[\"hiding\"]}"

const val PARTS = "[{\"title\":\"Verbs\",\"sources\":[\"example-book:12A\"]}]"

/** Has everything that can be changed by mistake: quotes, a line break, two alphabets, a picture letter. */
const val ODD_ANSWER = " \"hid\\ing\"\n\tхованка 🙂 \u0001 "

private val sections: String = readSample("sample-theory.json")
    .getValue("theory").jsonArray[0].jsonObject
    .getValue("sections").toString()

/** At least one row of every table, with invented sentences. */
val sampleRows: List<BackupRow> = listOf(
    row("tasks", "t-1", "b2-first", "verb-patterns", "gap", "He denied ____ (hide) it.", null, null, null, null,
        "deny + -ing", "murphy5:53A", "generated", null, DETAILS),
    row("tasks", "t-2", "b2-first", "verb-patterns", "gap", "(hide)", "text-1", "A key", "He denied {{1}} it.", 1L,
        "deny + -ing", "murphy5:53A", "book", "murphy5:53.1", DETAILS),
    row("theory", "b2-first", "verb-patterns", sections, PARTS),
    row("attempts", 3L, 1_800_000_000_123, "2027-01-15", "t-1", "b2-first", "verb-patterns", "gap", "daily",
        ODD_ANSWER, false, 12L),
    row("attempts", 7L, 1_800_000_099_999, "2027-01-16", "t-2", "b2-first", "verb-patterns", "gap", "series",
        "hiding", true, 0L),
    row("disputes", 3L, "ACCEPTED", 1_800_000_000_500),
    row("hidden_tasks", "t-2", 1_800_000_100_000),
    row("topic_switches", "b2-first", "verb-patterns", true),
    row("topic_switches", "b2-first", "used-to", false),
    row("daily_goals", "2027-01-15", 25L),
    row("settings", "bank_version", "abc"),
    row("reading", "b2-first", "verb-patterns", "example-book:12A", 60L),
    row("mixed_sets", "b2-first", "verb-patterns", 1_800_000_200_000),
)

fun row(table: String, vararg values: Any?) = BackupRow(BACKUP_TABLES.first { it.name == table }, values.toList())

fun countRows(rows: List<BackupRow>): Map<String, Int> =
    BACKUP_TABLES.associate { table -> table.name to rows.count { it.table == table } }

fun writeBackup(rows: List<BackupRow>): ByteArray {
    val output = ByteArrayOutputStream()
    val writer = BackupWriter(output)

    writer.start(BackupHeader(savedAt, countRows(rows)))
    rows.forEach(writer::add)
    writer.finish()

    return output.toByteArray()
}

fun readRows(file: ByteArray): List<BackupRow> {
    val rows = mutableListOf<BackupRow>()
    readBackup({ file.inputStream() }, bankModules, rows::add)

    return rows
}

/** The parts of the sample file: the header, then the rows. */
fun sampleParts(): List<JsonObject> = json(writeBackup(sampleRows).decodeToString()).jsonArray.map { it.jsonObject }

/** The sample file with one change in the row [index] of a table. */
fun changeRow(table: String, index: Int = 0, change: (JsonObject) -> JsonObject): ByteArray {
    val parts = sampleParts().toMutableList()
    val places = parts.indices.filter { parts[it][TABLE] == json("\"$table\"") }
    val place = places[index]

    parts[place] = change(parts[place])

    return parts.toString().encodeToByteArray()
}

fun changeValue(table: String, column: String, value: String, index: Int = 0): ByteArray =
    changeRow(table, index) { it.with(column, json(value)) }

fun changeHeader(name: String, value: JsonElement): ByteArray {
    val parts = sampleParts()

    return (listOf(parts.first().with(name, value)) + parts.drop(1)).toString().encodeToByteArray()
}
