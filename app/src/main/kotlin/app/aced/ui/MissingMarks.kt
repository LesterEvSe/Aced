package app.aced.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import app.aced.R
import app.aced.core.learning.TopicStatus

/** True if a file has brought theory for this topic. */
val TopicStatus.hasTheory: Boolean get() = parts.any { it.part.hasTheory }

val TopicStatus.hasTasks: Boolean get() = parts.any { it.tasks > 0 }

/** What this topic lacks: theory, tasks or both. Put it in a row. */
@Composable
fun MissingMarks(status: TopicStatus) {
    if (!status.hasTheory) {
        AttentionMark(stringResource(R.string.needs_theory))
    }

    if (status.needsNewTasks) {
        AttentionMark(stringResource(R.string.needs_tasks))
    }
}
