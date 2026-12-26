package app.aced.core.learning

import java.time.LocalDate

/** One answer from the log, with only the fields that the learning rules use. */
data class Attempt(
    val id: Long,
    /** The date on the phone when the user answered. */
    val date: LocalDate,
    val taskId: String,
    val module: String,
    val topic: String,
    val correct: Boolean,
    /** It counts like every other answer, but it does not start a part. */
    val isLevelTest: Boolean = false,
)
