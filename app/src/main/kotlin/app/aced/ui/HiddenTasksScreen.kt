package app.aced.ui

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import app.aced.AppParts
import app.aced.R

@Composable
fun HiddenTasksScreen(parts: AppParts, navigator: Navigator) {
    val reading = readWhenShown { parts.learning.readHiddenTasks() }
    val tasks = reading.value

    SubScreen(stringResource(R.string.hidden_tasks), navigator) {
        if (reading.isFailed) {
            item { DatabaseProblem(reading::readAgain) }
        }

        if (tasks == null) return@SubScreen

        if (tasks.isEmpty()) {
            item { Message(stringResource(R.string.no_hidden_tasks)) }
        }

        items(tasks, key = { it.taskId }) { task ->
            Card {
                QuestionView(task.question, filled = null, style = Type.wordList, isShort = true)
                OutlineButton(
                    text = stringResource(R.string.show_again),
                    onClick = { reading.change { parts.learning.showTask(task.taskId) } },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}
