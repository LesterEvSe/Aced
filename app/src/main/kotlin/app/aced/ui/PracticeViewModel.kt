package app.aced.ui

import android.util.Log
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.clearText
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.aced.core.practice.Practice
import app.aced.core.practice.PracticeRequest
import app.aced.core.practice.PracticeState
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

data class PracticeUi(
    /** Which start of a practice this belongs to. */
    val session: Long? = null,
    val state: PracticeState = PracticeState.Starting,
    /** The last call failed, so [state] is still the old one. */
    val isFailed: Boolean = false,
)

/** Keeps the running practice and the typed answer, also when the screen is created again. */
class PracticeViewModel(private val newPractice: (PracticeRequest) -> Practice) : ViewModel() {
    private val current = MutableStateFlow(PracticeUi())
    val ui: StateFlow<PracticeUi> = current

    /** The typed text or the chosen option. It stays until the answer is saved. */
    val draft = TextFieldState()

    private var practice: Practice? = null
    private var isVisible = false

    /** Something else is shown instead of the task, so its time does not run. */
    private var isCovered = false

    /** Starts a new practice, unless it is the one that is running already. */
    fun open(session: Long, request: PracticeRequest) {
        if (current.value.session == session) return

        val started = newPractice(request)

        isCovered = false

        if (isVisible) {
            started.onShow()
        }

        practice = started
        draft.clearText()
        current.value = PracticeUi(session)

        startSet()
    }

    fun show() {
        isVisible = true

        if (!isCovered) {
            practice?.onShow()
        }
    }

    fun hide() {
        isVisible = false
        practice?.onHide()
    }

    /** The explanation of a format stands in the place of the task. */
    fun cover() {
        isCovered = true
        practice?.onHide()
    }

    fun uncover() {
        isCovered = false

        if (isVisible) {
            practice?.onShow()
        }
    }

    fun startSet() = call { startSet() }

    fun answer() {
        val text = draft.text.toString()

        call { answer(text) }
    }

    fun next() = call { next() }

    fun dispute() = call { dispute() }

    /** For one of the mistakes in the result of a set. */
    fun dispute(attemptId: Long) = call { dispute(attemptId) }

    fun hideTask() = call { hideTask() }

    private fun call(action: suspend Practice.() -> Unit) {
        val called = practice ?: return

        viewModelScope.launch {
            val isDone = attempt { called.action() }

            // The user may have started another practice in the meantime.
            if (called !== practice) return@launch

            if (called.state is PracticeState.Answered) {
                draft.clearText()
            }

            current.value = current.value.copy(state = called.state, isFailed = !isDone)
        }
    }

    private suspend fun attempt(action: suspend () -> Unit): Boolean =
        try {
            action()
            true
        } catch (error: CancellationException) {
            throw error
        } catch (error: Exception) {
            // Only the name: the message can have the text of an answer.
            Log.w("Practice", "Database: ${error.javaClass.name}")
            false
        }
}
