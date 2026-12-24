package app.aced.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts.OpenDocument
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import app.aced.R
import app.aced.data.ImportResult

// Other apps give JSON files different types, so the content decides and not the type.
private const val ANY_FILE = "*/*"

/** The only screen until step 5: the number of tasks and the import. */
@Composable
fun ImportScreen(model: ImportViewModel) {
    val taskCount by model.taskCount.collectAsState(initial = null)
    val state by model.state.collectAsState()

    val chooseFile = rememberLauncherForActivityResult(OpenDocument()) { file ->
        file?.let(model::import)
    }

    Scaffold(Modifier.fillMaxSize()) { bars ->
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = 20.dp,
                end = 20.dp,
                top = bars.calculateTopPadding() + 24.dp,
                bottom = bars.calculateBottomPadding() + 24.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            item { Text(stringResource(R.string.app_name), style = MaterialTheme.typography.headlineMedium) }

            item { TaskCount(taskCount) }

            item {
                ImportButton(
                    isWorking = state == ImportState.Working,
                    onClick = { chooseFile.launch(arrayOf(ANY_FILE)) },
                )
            }

            showState(state)
        }
    }
}

/** The number is unknown until the database is open. */
@Composable
private fun TaskCount(count: Int?) {
    val text = count?.let { pluralStringResource(R.plurals.tasks_in_app, it, it) }

    Text(text.orEmpty())
}

@Composable
private fun ImportButton(isWorking: Boolean, onClick: () -> Unit) {
    val text = if (isWorking) R.string.importing else R.string.import_file

    Button(
        onClick = onClick,
        enabled = !isWorking,
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp),
    ) {
        Text(stringResource(text))
    }
}

private fun LazyListScope.showState(state: ImportState) {
    when (state) {
        ImportState.Ready, ImportState.Working -> Unit
        is ImportState.Done -> showResult(state.result)
        is ImportState.BadFile -> item { NothingImported(state.reason) }
        is ImportState.Failed -> item { NothingImported(stringResource(state.message)) }
    }
}

private fun LazyListScope.showResult(result: ImportResult) {
    item { Text(stringResource(R.string.new_tasks, result.newTasks)) }
    item { Text(stringResource(R.string.updated_tasks, result.updatedTasks)) }
    item { Text(stringResource(R.string.theory_pages, result.theoryPages)) }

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
