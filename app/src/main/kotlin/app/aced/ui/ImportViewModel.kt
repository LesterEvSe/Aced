package app.aced.ui

import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.aced.R
import app.aced.core.content.BadContentException
import app.aced.data.FileTooBigException
import app.aced.data.ImportResult
import app.aced.data.Importer
import app.aced.data.PickedFiles
import app.aced.data.PreviousVersion
import app.aced.data.PreviousVersions
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

sealed interface ImportState {
    data object Ready : ImportState
    data object Working : ImportState
    data class Done(val result: ImportResult) : ImportState
    /** The file breaks the rules. The reason comes from :core. */
    data class BadFile(val reason: String) : ImportState
    /** The file could not be read or saved. The number is a text in strings.xml. */
    data class Failed(val message: Int) : ImportState
}

class ImportViewModel(
    private val files: PickedFiles,
    private val importer: Importer,
    private val versions: PreviousVersions,
) : ViewModel() {
    private val currentState = MutableStateFlow<ImportState>(ImportState.Ready)
    val state: StateFlow<ImportState> = currentState

    /** Another app shared a text and no file. */
    fun showNoFile() {
        if (currentState.value != ImportState.Working) {
            currentState.value = ImportState.Failed(R.string.shared_no_file)
        }
    }

    fun import(file: Uri) = importBytes(hasMarks = true) { files.read(file) }

    /** Imports a copy that the app made before an earlier import. So nothing in it is new. */
    fun bringBack(version: PreviousVersion) = importBytes(hasMarks = false) { versions.read(version) }

    private fun importBytes(hasMarks: Boolean, readBytes: suspend () -> ByteArray) {
        if (currentState.value == ImportState.Working) {
            return
        }

        currentState.value = ImportState.Working

        viewModelScope.launch {
            val bytes = read(readBytes) ?: return@launch
            currentState.value = save(bytes, hasMarks)
        }
    }

    /** Gives null and shows a message if the file cannot be read. */
    private suspend fun read(readBytes: suspend () -> ByteArray): ByteArray? =
        try {
            withContext(Dispatchers.IO) { readBytes() }
        } catch (error: CancellationException) {
            throw error
        } catch (_: FileTooBigException) {
            currentState.value = ImportState.Failed(R.string.file_too_big)
            null
        } catch (error: Exception) {
            // The file belongs to another app, so any error is possible.
            Log.w("Import", "Could not read: ${error.javaClass.name}")
            currentState.value = ImportState.Failed(R.string.file_not_read)
            null
        }

    private suspend fun save(bytes: ByteArray, hasMarks: Boolean): ImportState =
        try {
            ImportState.Done(importer.import(bytes, hasMarks, beforeSave = versions::keep))
        } catch (error: CancellationException) {
            throw error
        } catch (error: BadContentException) {
            ImportState.BadFile(error.reason)
        } catch (error: Exception) {
            // For example, the phone has no free space.
            Log.w("Import", "Could not save: ${error.javaClass.name}")
            ImportState.Failed(R.string.import_failed)
        }
}
