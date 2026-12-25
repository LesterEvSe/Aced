package app.aced.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import app.aced.R
import app.aced.core.backup.BackupHeader
import java.time.format.DateTimeFormatter
import java.util.Locale

private val dateFormat = DateTimeFormatter.ofPattern("d MMMM yyyy, HH:mm", Locale.ENGLISH)

/** Saving a backup, the question before a restore, and the result of both. */
@Composable
fun BackupScreen(model: BackupViewModel, navigator: Navigator) {
    val state by model.state.collectAsState()
    val isRestoring = state == BackupState.Restoring

    // Takes the Back button of the phone away for these seconds.
    BackHandler(enabled = isRestoring) {}

    SubScreen(stringResource(R.string.backup), navigator, hasBack = !isRestoring) {
        showState(state, onRestore = model::restore, onClose = navigator::back)
    }
}

private fun LazyListScope.showState(state: BackupState, onRestore: () -> Unit, onClose: () -> Unit) {
    when (state) {
        // For example, the system closed the app while the user looked at the question.
        BackupState.Ready -> item { Text(stringResource(R.string.no_backup_work)) }
        BackupState.Saving -> item { Text(stringResource(R.string.saving_backup)) }
        BackupState.Checking -> item { Text(stringResource(R.string.checking_backup)) }
        BackupState.Restoring -> item { Text(stringResource(R.string.restoring_backup)) }
        is BackupState.Saved -> item { Done(stringResource(R.string.backup_saved), state.header) }
        is BackupState.Restored -> item { Done(stringResource(R.string.backup_restored), state.header) }
        is BackupState.Failed -> item { Failed(state) }
        is BackupState.Confirm -> askBefore(state, onRestore, onClose)
    }
}

private fun LazyListScope.askBefore(state: BackupState.Confirm, onRestore: () -> Unit, onClose: () -> Unit) {
    item {
        Card {
            Heading(stringResource(R.string.replace_question))
            Text(stringResource(R.string.replace_note))
            Text(stringResource(R.string.now_in_app, answers(state.answersNow)))
            Text(stringResource(R.string.in_backup, date(state.header), answers(state.header.answers)))
        }
    }

    item { MainButton(stringResource(R.string.replace_all), onRestore) }
    item { OutlineButton(stringResource(R.string.keep_data), onClose, Modifier.fillMaxWidth()) }
}

@Composable
private fun Done(title: String, header: BackupHeader) {
    Card {
        Heading(title)
        Text(stringResource(R.string.in_backup, date(header), answers(header.answers)))
    }
}

@Composable
private fun Failed(state: BackupState.Failed) {
    val title = stringResource(state.title)
    val message = stringResource(state.message)
    val text = listOfNotNull(title, message, state.reason).joinToString(" ")

    Text(text, color = MaterialTheme.colorScheme.error)
}

@Composable
private fun answers(count: Int): String = pluralStringResource(R.plurals.answers, count, count)

private fun date(header: BackupHeader): String = header.savedAt.format(dateFormat)
