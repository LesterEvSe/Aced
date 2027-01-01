package app.aced

import android.util.Log
import kotlinx.coroutines.CancellationException

/**
 * Gives false if [action] has failed. A cancelled action is no failure, so it still stops its coroutine.
 * The log gets only the name of the error: the message can have the text of an answer or a book.
 */
suspend fun runSafely(tag: String, action: suspend () -> Unit): Boolean =
    try {
        action()
        true
    } catch (error: CancellationException) {
        throw error
    } catch (error: Exception) {
        Log.w(tag, "Failed: ${error.javaClass.name}")
        false
    }
