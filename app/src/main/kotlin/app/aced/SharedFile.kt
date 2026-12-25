package app.aced

import android.content.Intent
import android.net.Uri
import androidx.core.content.IntentCompat

/** A file that another app sends with "Share" or "Open with". */
sealed interface SharedFile {
    data class Found(val uri: Uri) : SharedFile

    /** Something was shared, but it is no file, for example only a text. */
    data object Missing : SharedFile
}

/** Null if the app was not started with a file. */
fun readSharedFile(intent: Intent): SharedFile? {
    // The list of recent apps starts the app again with the old intent.
    val isFromHistory = intent.flags and Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY != 0

    if (isFromHistory) return null

    val uri = when (intent.action) {
        Intent.ACTION_VIEW -> intent.data
        Intent.ACTION_SEND -> IntentCompat.getParcelableExtra(intent, Intent.EXTRA_STREAM, Uri::class.java)
        else -> return null
    }

    return uri?.let(SharedFile::Found) ?: SharedFile.Missing
}
