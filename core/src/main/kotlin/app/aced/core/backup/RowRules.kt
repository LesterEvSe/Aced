package app.aced.core.backup

import app.aced.core.content.BadContentException
import app.aced.core.content.ExamModule
import app.aced.core.content.ExamModules
import app.aced.core.content.Task
import app.aced.core.content.TaskText
import app.aced.core.content.TextGap
import app.aced.core.content.asObject
import app.aced.core.content.parseJson
import app.aced.core.content.readSections
import app.aced.core.content.readTopicParts
import app.aced.core.format.findFormat
import app.aced.core.learning.ALL_READ
import app.aced.core.learning.Dispute
import app.aced.core.practice.PracticeMode
import java.time.DateTimeException
import java.time.LocalDate
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement

private const val DATE_LENGTH = "2027-01-31".length

/**
 * What the app needs from the values of a row, so that no screen can fail after a restore.
 *
 * The rules of the import are not repeated here: if they become stricter one day,
 * an old backup with an old task must still be accepted.
 */
internal class RowRules(private val modules: ExamModules) {
    private val foundModules = mutableMapOf<String, ExamModule>()

    fun check(row: BackupRow) {
        when (row.table.name) {
            "tasks" -> checkTask(row)
            "theory" -> checkTheory(row)
            ATTEMPTS -> checkAttempt(row)
            "disputes" -> checkDispute(row)
            "hidden_tasks" -> checkAtLeast(row, "time", 0)
            "daily_goals" -> checkGoal(row)
            "reading" -> checkPercent(row)
            "mixed_sets" -> checkAtLeast(row, "time", 0)
        }
    }

    /** The task can be shown, and it has a correct answer. */
    private fun checkTask(row: BackupRow) {
        val type = row.text("type")
        val format = findFormat(type) ?: throw BadContentException("The format \"$type\" is unknown")
        val module = findModule(row.text("module"))
        val task = readTask(row)

        format.question(task, module)
        format.correctAnswers(task)
    }

    private fun checkTheory(row: BackupRow) {
        findModule(row.text("module"))

        val sections = readJson(row, "sections") as? JsonArray
            ?: throw BadContentException("\"sections\" is not a list")

        val topic = row.text("topic")
        readTopicParts(topic, name = topic, readSections(sections), readParts(row))
    }

    private fun findModule(id: String): ExamModule = foundModules.getOrPut(id) {
        modules.find(id) ?: throw BadContentException("The exam \"$id\" is unknown")
    }
}

/** Null if the page has no parts, as in every backup of version 1. */
private fun readParts(row: BackupRow): JsonArray? {
    if (!row.has("parts") || row.valueOf("parts") == null) return null

    return readJson(row, "parts") as? JsonArray ?: throw BadContentException("\"parts\" is not a list")
}

private fun readTask(row: BackupRow) = Task(
    id = row.text("id"),
    module = row.text("module"),
    topic = row.text("topic"),
    type = row.text("type"),
    prompt = row.text("prompt"),
    textGap = readTextGap(row),
    rule = row.text("rule"),
    source = row.text("source"),
    origin = row.text("origin"),
    copiedFrom = row.valueOf("copied_from") as String?,
    details = asObject(readJson(row, "details"), "\"details\""),
)

private fun readTextGap(row: BackupRow): TextGap? {
    val columns = listOf("context_id", "context_text", "gap_no")
    val missing = columns.filter { row.valueOf(it) == null }

    if (missing.size == columns.size && row.valueOf("context_title") == null) return null

    if (missing.isNotEmpty()) {
        throw BadContentException("\"${missing.first()}\" is missing")
    }

    val text = TaskText(row.text("context_id"), row.valueOf("context_title") as String?, row.text("context_text"))

    return TextGap(text, row.number("gap_no").toInt())
}

/** A column with JSON inside its text. */
private fun readJson(row: BackupRow, column: String): JsonElement =
    try {
        parseJson(row.text(column))
    } catch (_: BadContentException) {
        throw BadContentException("\"$column\" is not valid JSON")
    }

private fun checkAttempt(row: BackupRow) {
    val mode = row.text("mode")

    if (PracticeMode.entries.none { it.id == mode }) {
        throw BadContentException("The mode \"$mode\" is unknown")
    }

    // After the highest id the database could not save another answer.
    if (row.number("id") == Long.MAX_VALUE) {
        throw BadContentException("\"id\" is too big")
    }

    checkAtLeast(row, "id", 1)
    checkAtLeast(row, "time", 0)
    checkAtLeast(row, "seconds", 0)
    checkDate(row, "local_date")
}

private fun checkDispute(row: BackupRow) {
    val state = row.text("state")

    if (Dispute.entries.none { it.name == state }) {
        throw BadContentException("The state \"$state\" is unknown")
    }

    checkAtLeast(row, "time", 0)
}

private fun checkGoal(row: BackupRow) {
    checkDate(row, "from_date")
    checkAtLeast(row, "goal", 1)
}

private fun checkPercent(row: BackupRow) {
    checkAtLeast(row, "percent", 0)

    if (row.number("percent") > ALL_READ) {
        throw BadContentException("\"percent\" must be at most $ALL_READ")
    }
}

private fun checkAtLeast(row: BackupRow, column: String, lowest: Long) {
    if (row.number(column) < lowest) {
        throw BadContentException("\"$column\" must be at least $lowest")
    }
}

private fun checkDate(row: BackupRow, column: String) {
    val text = row.text(column)

    if (text.length != DATE_LENGTH || !isDate(text)) {
        throw BadContentException("\"$column\" is not a date like 2027-01-31")
    }
}

private fun isDate(text: String): Boolean =
    try {
        LocalDate.parse(text)
        true
    } catch (_: DateTimeException) {
        false
    }
