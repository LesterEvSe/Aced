package app.aced.ui

import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.aced.R
import app.aced.core.backup.BackupHeader
import app.aced.core.content.BadContentException
import app.aced.data.BackupStore
import app.aced.data.PickedFiles
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

sealed interface BackupState {
    data object Ready : BackupState
    data object Saving : BackupState
    data object Checking : BackupState
    /** The screen cannot be left now, so no other screen can show or save something of the old data. */
    data object Restoring : BackupState

    data class Saved(val header: BackupHeader) : BackupState
    /** The file is good. Nothing is changed until the user agrees. */
    data class Confirm(val file: Uri, val header: BackupHeader, val answersNow: Int) : BackupState
    data class Restored(val header: BackupHeader) : BackupState

    /** Nothing was changed. The numbers are texts in strings.xml, and [reason] comes from :core. */
    data class Failed(val title: Int, val message: Int, val reason: String? = null) : BackupState
}

class BackupViewModel(
    private val files: PickedFiles,
    private val backups: BackupStore,
    /** The restored data can have other reminder times. */
    private val onRestored: () -> Unit = {},
) : ViewModel() {
    private val currentState = MutableStateFlow<BackupState>(BackupState.Ready)
    val state: StateFlow<BackupState> = currentState

    fun save(file: Uri) = run(BackupState.Saving, R.string.backup_not_saved) {
        try {
            val header = backups.save(
                openForWriting = { files.openForWriting(file) },
                openForReading = { files.openForReading(file) },
            )

            BackupState.Saved(header)
        } catch (error: Exception) {
            deleteBroken(file)
            throw error
        }
    }

    /** Reads the file. After that the user must agree. */
    fun check(file: Uri) = run(BackupState.Checking, R.string.nothing_restored) {
        val header = backups.check { files.openForReading(file) }

        BackupState.Confirm(file, header, backups.countAnswers())
    }

    fun restore() {
        val confirmed = currentState.value as? BackupState.Confirm ?: return

        run(BackupState.Restoring, R.string.nothing_restored) {
            backups.restore({ files.openForReading(confirmed.file) }, confirmed.header)

            onRestored()

            BackupState.Restored(confirmed.header)
        }
    }

    private fun run(working: BackupState, failedTitle: Int, action: suspend () -> BackupState) {
        if (isWorking()) return

        currentState.value = working

        viewModelScope.launch {
            currentState.value = try {
                action()
            } catch (error: CancellationException) {
                throw error
            } catch (error: BadContentException) {
                BackupState.Failed(failedTitle, R.string.bad_backup, error.reason)
            } catch (error: Exception) {
                // Only the name: the message can have the path of a file or an answer.
                Log.w("Backup", "Failed: ${error.javaClass.name}")
                BackupState.Failed(failedTitle, R.string.backup_problem)
            }
        }
    }

    private fun isWorking(): Boolean = when (currentState.value) {
        BackupState.Saving, BackupState.Checking, BackupState.Restoring -> true
        else -> false
    }

    /** A part of a backup would be refused anyway, but the user should not find it and trust it. */
    private suspend fun deleteBroken(file: Uri) = withContext(Dispatchers.IO) {
        try {
            files.delete(file)
        } catch (error: Exception) {
            Log.w("Backup", "Not deleted: ${error.javaClass.name}")
        }
    }
}
