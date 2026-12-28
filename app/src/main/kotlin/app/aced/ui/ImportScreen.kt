package app.aced.ui

import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.res.stringResource
import app.aced.R
import app.aced.data.ImportResult

/** What happened with a file, from the file picker or from another app. */
@Composable
fun ImportScreen(model: ImportViewModel, navigator: Navigator) {
    val state by model.state.collectAsState()

    SubScreen(stringResource(R.string.import_title), navigator) {
        showState(state, onToday = { navigator.openTab(Screen.Today) })
    }
}

private fun LazyListScope.showState(state: ImportState, onToday: () -> Unit) {
    when (state) {
        // For example, the system closed the app while the file was read.
        ImportState.Ready -> item { Text(stringResource(R.string.no_import)) }
        ImportState.Working -> item { Text(stringResource(R.string.importing)) }
        is ImportState.Done -> showResult(state.result, onToday)
        is ImportState.BadFile -> item { NothingImported(state.reason) }
        is ImportState.Failed -> item { NothingImported(stringResource(state.message)) }
    }
}

private fun LazyListScope.showResult(result: ImportResult, onToday: () -> Unit) {
    item { Text(stringResource(R.string.new_tasks, result.newTasks)) }
    item { Text(stringResource(R.string.updated_tasks, result.updatedTasks)) }
    item { Text(stringResource(R.string.theory_pages, result.theoryPages)) }

    if (result.retiredTasks > 0) {
        item { Text(stringResource(R.string.retired_tasks, result.retiredTasks)) }
    }

    val isImported = result.newTasks + result.updatedTasks + result.theoryPages > 0

    if (isImported) {
        item { MainButton(stringResource(R.string.go_to_today), onClick = onToday) }
    }

    if (result.rejected.isEmpty()) {
        return
    }

    item {
        Text(
            text = stringResource(R.string.rejected_items, result.rejected.size),
            color = MaterialTheme.colorScheme.error,
        )
    }

    items(result.rejected) { rejected ->
        Text("${rejected.name}: ${rejected.reason}", color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun NothingImported(reason: String) {
    val title = stringResource(R.string.nothing_imported)

    Text("$title. $reason", color = MaterialTheme.colorScheme.error)
}
