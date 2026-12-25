package app.aced.data

import androidx.room.ColumnInfo
import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.PrimaryKey

/** A task from a file. An import of the same id replaces the row. */
@Entity(tableName = "tasks")
data class TaskRow(
    @PrimaryKey val id: String,
    val module: String,
    val topic: String,
    val type: String,
    val prompt: String,
    /** Only for a gap in a longer text. */
    @Embedded val textGap: TextGapColumns?,
    val rule: String,
    val source: String,
    val origin: String,
    @ColumnInfo(name = "copied_from") val copiedFrom: String?,
    /** JSON with the fields of this format, so a new format needs no new column. */
    val details: String,
)

data class TextGapColumns(
    @ColumnInfo(name = "context_id") val contextId: String,
    @ColumnInfo(name = "context_title") val title: String?,
    @ColumnInfo(name = "context_text") val text: String,
    @ColumnInfo(name = "gap_no") val number: Int,
)

/** The theory of one topic. A new import replaces the whole page. */
@Entity(tableName = "theory", primaryKeys = ["module", "topic"])
data class TheoryRow(
    val module: String,
    val topic: String,
    /** JSON as in the theory guide. */
    val sections: String,
    /** JSON as in the theory guide. Null if the page has no list of parts. */
    val parts: String?,
)

/**
 * One answer of the user. This table is a log: rows are only added, never changed or deleted.
 * It has no foreign key to the tasks, because the history must stay even if a task is gone.
 */
@Entity(tableName = "attempts")
data class AttemptRow(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    /** Milliseconds since 1970. */
    val time: Long,
    /** The date on the phone at that time, for example 2027-01-31. */
    @ColumnInfo(name = "local_date") val localDate: String,
    @ColumnInfo(name = "task_id") val taskId: String,
    val module: String,
    val topic: String,
    val type: String,
    /** "daily" or "series". */
    val mode: String,
    val answer: String,
    val correct: Boolean,
    val seconds: Int,
)
