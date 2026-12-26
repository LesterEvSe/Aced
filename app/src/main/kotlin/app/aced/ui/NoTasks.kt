package app.aced.ui

import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import app.aced.AppParts
import app.aced.R
import app.aced.core.practice.PracticeRequest
import kotlinx.coroutines.flow.first

/** Says why there is nothing to practise, and leads to the place where the user can change that. */
@Composable
fun ColumnScope.NoTasks(
    request: PracticeRequest,
    parts: AppParts,
    navigator: Navigator,
    onRetry: () -> Unit,
) {
    val reason = readWhenShown { findReason(request, parts) }

    CloseBar(navigator)

    ScrollingPart {
        if (reason.isFailed) {
            DatabaseProblem(reason::readAgain)
        }

        when (reason.value) {
            null -> Unit

            EmptyReason.NO_TASKS_AT_ALL -> Message(
                text = stringResource(R.string.no_tasks_in_app),
                button = stringResource(R.string.open_settings),
                onClick = { navigator.openTab(Screen.Settings) },
            )

            EmptyReason.NO_OPEN_TOPIC -> Message(
                text = stringResource(R.string.no_open_topic),
                button = stringResource(R.string.open_topics),
                onClick = { navigator.openTab(Screen.Topics) },
            )

            EmptyReason.NO_TASKS_IN_SERIES -> Message(stringResource(R.string.no_tasks_in_series))

            EmptyReason.NO_TASKS_TODAY -> Message(
                text = stringResource(R.string.no_tasks_today),
                button = stringResource(R.string.try_again),
                onClick = onRetry,
            )
        }
    }
}

enum class EmptyReason { NO_TASKS_AT_ALL, NO_OPEN_TOPIC, NO_TASKS_IN_SERIES, NO_TASKS_TODAY }

private suspend fun findReason(request: PracticeRequest, parts: AppParts): EmptyReason {
    val hasTasks = parts.taskCount.first() > 0

    return when {
        !hasTasks -> EmptyReason.NO_TASKS_AT_ALL
        // A learning session opens a closed topic by itself.
        request == PracticeRequest.Learning -> EmptyReason.NO_TASKS_TODAY
        request is PracticeRequest.LevelTest -> EmptyReason.NO_TASKS_TODAY
        request is PracticeRequest.OneTopic || request is PracticeRequest.Test -> EmptyReason.NO_TASKS_IN_SERIES
        parts.learning.readOpenTopics().isEmpty() -> EmptyReason.NO_OPEN_TOPIC
        else -> EmptyReason.NO_TASKS_TODAY
    }
}
