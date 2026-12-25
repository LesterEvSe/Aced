package app.aced.ui

import android.util.Log
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.LifecycleStartEffect
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/** What a screen has read from the database, and the changes of the user. */
class Reading<T>(
    private val scope: CoroutineScope,
    private val read: suspend () -> T,
) {
    /** Null until the first read is done. */
    var value by mutableStateOf<T?>(null)
        private set

    var isFailed by mutableStateOf(false)
        private set

    private var job: Job? = null

    fun readAgain() {
        job?.cancel()
        job = scope.launch { attempt { value = read() } }
    }

    /** Saves a change of the user and reads again. */
    fun change(action: suspend () -> Unit) {
        scope.launch {
            val isSaved = attempt(action)

            if (isSaved) {
                readAgain()
            }
        }
    }

    private suspend fun attempt(action: suspend () -> Unit): Boolean =
        try {
            action()
            isFailed = false
            true
        } catch (error: CancellationException) {
            throw error
        } catch (error: Exception) {
            Log.w("Aced", "Database: ${error.javaClass.name}")
            isFailed = true
            false
        }
}

/** Reads every time the screen is shown, also after the app comes back: a new day may have started. */
@Composable
fun <T> readWhenShown(key: Any? = Unit, read: suspend () -> T): Reading<T> {
    val scope = rememberCoroutineScope()
    val reading = remember(key) { Reading(scope, read) }

    LifecycleStartEffect(reading) {
        reading.readAgain()
        onStopOrDispose { }
    }

    return reading
}
