package app.aced.data

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey
import app.aced.core.learning.Dispute

/** "My answer is also correct". The attempt itself is never changed. */
@Entity(tableName = "disputes")
data class DisputeRow(
    @PrimaryKey @ColumnInfo(name = "attempt_id") val attemptId: Long,
    /** Saved by its name, so the names in the code must not change. */
    val state: Dispute,
    /** Milliseconds since 1970. */
    val time: Long,
)

/** "This exercise is broken". The task stays in its table, so this can be undone. */
@Entity(tableName = "hidden_tasks")
data class HiddenTaskRow(
    @PrimaryKey @ColumnInfo(name = "task_id") val taskId: String,
    /** Milliseconds since 1970. */
    val time: Long,
)

/** A topic that is closed keeps its row. So no rows at all mean the first start. */
@Entity(tableName = "topic_switches", primaryKeys = ["module", "topic"])
data class TopicSwitchRow(
    val module: String,
    val topic: String,
    @ColumnInfo(name = "is_open") val isOpen: Boolean,
)

@Entity(tableName = "settings")
data class SettingRow(@PrimaryKey val name: String, val value: String)
