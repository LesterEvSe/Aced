package app.aced.core.backup

enum class ColumnType { TEXT, NUMBER, LONG_NUMBER, YES_NO }

/** A column has the same name in the database and in the file. */
data class BackupColumn(
    val name: String,
    val type: ColumnType,
    /** The value may be null. The column itself must always be in the file. */
    val isOptional: Boolean = false,
    val mayBeBlank: Boolean = false,
    /** The table that must have a row with this value as its key. */
    val pointsTo: String? = null,
)

data class BackupTable(val name: String, val key: List<String>, val columns: List<BackupColumn>)

/** The table with one row for every answer of the user. */
const val ATTEMPTS = "attempts"

/**
 * Everything that a backup has. If the database gets a new table or column, add it here and
 * increase [BACKUP_VERSION]. BackupTablesTest fails until this is done.
 */
val BACKUP_TABLES: List<BackupTable> = listOf(
    BackupTable(
        name = "tasks",
        key = listOf("id"),
        columns = listOf(
            text("id"),
            text("module"),
            text("topic"),
            text("type"),
            text("prompt"),
            text("context_id", isOptional = true),
            text("context_title", isOptional = true),
            text("context_text", isOptional = true),
            number("gap_no", isOptional = true),
            text("rule"),
            text("source"),
            text("origin"),
            text("copied_from", isOptional = true),
            text("details"),
        ),
    ),
    BackupTable(
        name = "theory",
        key = listOf("module", "topic"),
        columns = listOf(text("module"), text("topic"), text("sections")),
    ),
    BackupTable(
        name = ATTEMPTS,
        key = listOf("id"),
        columns = listOf(
            longNumber("id"),
            longNumber("time"),
            text("local_date"),
            text("task_id", pointsTo = "tasks"),
            text("module"),
            text("topic"),
            text("type"),
            text("mode"),
            text("answer"),
            yesNo("correct"),
            number("seconds"),
        ),
    ),
    BackupTable(
        name = "disputes",
        key = listOf("attempt_id"),
        columns = listOf(longNumber("attempt_id", pointsTo = ATTEMPTS), text("state"), longNumber("time")),
    ),
    BackupTable(
        name = "hidden_tasks",
        key = listOf("task_id"),
        columns = listOf(text("task_id", pointsTo = "tasks"), longNumber("time")),
    ),
    BackupTable(
        name = "topic_switches",
        key = listOf("module", "topic"),
        columns = listOf(text("module"), text("topic"), yesNo("is_open")),
    ),
    BackupTable(
        name = "daily_goals",
        key = listOf("from_date"),
        columns = listOf(text("from_date"), number("goal")),
    ),
    BackupTable(
        name = "settings",
        key = listOf("name"),
        columns = listOf(text("name"), BackupColumn("value", ColumnType.TEXT, mayBeBlank = true)),
    ),
)

private fun text(name: String, isOptional: Boolean = false, pointsTo: String? = null) =
    BackupColumn(name, ColumnType.TEXT, isOptional = isOptional, pointsTo = pointsTo)

private fun number(name: String, isOptional: Boolean = false) =
    BackupColumn(name, ColumnType.NUMBER, isOptional = isOptional)

private fun longNumber(name: String, pointsTo: String? = null) =
    BackupColumn(name, ColumnType.LONG_NUMBER, pointsTo = pointsTo)

private fun yesNo(name: String) = BackupColumn(name, ColumnType.YES_NO)
