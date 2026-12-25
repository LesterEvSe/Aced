package app.aced.data

import androidx.room.Entity

/** How much of a part of the theory was read. */
@Entity(tableName = "reading", primaryKeys = ["module", "topic", "part"])
data class ReadingRow(
    val module: String,
    val topic: String,
    /** The first source of the part. */
    val part: String,
    /** From 0 to 100. It never goes down. */
    val percent: Int,
)

/** A topic with a row here is finished: its mixed set was solved to the end. */
@Entity(tableName = "mixed_sets", primaryKeys = ["module", "topic"])
data class MixedSetRow(
    val module: String,
    val topic: String,
    /** Milliseconds since 1970. */
    val time: Long,
)
