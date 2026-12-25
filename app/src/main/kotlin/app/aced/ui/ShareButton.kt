package app.aced.ui

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.util.Log
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import app.aced.MainActivity
import app.aced.R
import app.aced.data.ContentSharing
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

/** Makes a file with all tasks and theory and opens the share menu of Android. */
@Composable
fun ShareButton(sharing: ContentSharing) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var isWorking by remember { mutableStateOf(false) }
    var isFailed by remember { mutableStateOf(false) }

    val share: () -> Unit = {
        if (!isWorking) {
            isWorking = true

            scope.launch {
                isFailed = !openShareMenu(context, sharing)
                isWorking = false
            }
        }
    }

    OutlineButton(stringResource(R.string.share_content), onClick = share, modifier = Modifier.fillMaxWidth())
    Note(stringResource(R.string.share_note))

    if (isFailed) {
        Text(stringResource(R.string.share_failed), color = Colors.wrong, style = Type.note)
    }
}

private suspend fun openShareMenu(context: Context, sharing: ContentSharing): Boolean =
    try {
        context.startActivity(shareIntent(context, sharing.makeFile()))
        true
    } catch (error: CancellationException) {
        throw error
    } catch (error: Exception) {
        // For example, the phone has no free space.
        Log.w("Share", "Could not share: ${error.javaClass.name}")
        false
    }

fun shareIntent(context: Context, file: Uri): Intent {
    val send = Intent(Intent.ACTION_SEND)
        .setType("application/json")
        .putExtra(Intent.EXTRA_STREAM, file)
        .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)

    // Aced can open such files too, but sharing with itself makes no sense.
    val itself = arrayOf(ComponentName(context, MainActivity::class.java))

    return Intent.createChooser(send, null).putExtra(Intent.EXTRA_EXCLUDE_COMPONENTS, itself)
}
