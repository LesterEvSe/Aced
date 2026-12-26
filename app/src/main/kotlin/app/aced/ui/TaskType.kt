package app.aced.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import app.aced.R
import app.aced.core.format.Question

/** What the screens say about one format of tasks. */
data class TaskType(
    /** The id of the format, as in a task file. */
    val id: String,
    val name: Int,
    val guide: List<GuideBlock>,
)

/** A new format is added here. */
private val taskTypes = listOf(
    TaskType("choice", R.string.type_choice, choiceGuide),
    TaskType("gap", R.string.type_gap, gapGuide),
    TaskType("kwt", R.string.type_kwt, keyWordGuide),
)

fun findTaskType(id: String): TaskType? = taskTypes.find { it.id == id }

/** The id of the format of a task, as in a task file. */
val Question.formatId: String
    get() = when (this) {
        is Question.Choice -> "choice"
        is Question.Gap -> "gap"
        is Question.KeyWord -> "kwt"
    }

/** The name of a format. Null stands for any format. */
@Composable
fun typeName(type: String?): String {
    if (type == null) return stringResource(R.string.type_any)

    val known = findTaskType(type) ?: return type

    return stringResource(known.name)
}
