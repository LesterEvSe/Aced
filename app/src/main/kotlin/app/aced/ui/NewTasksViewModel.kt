package app.aced.ui

import android.util.Log
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.aced.core.content.BadContentException
import app.aced.core.newtasks.TaskOrder
import app.aced.data.NewTaskStore
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** A longer text is not a reply, and the saved state of a screen must stay small. */
const val LONGEST_REPLY = 100_000

/** Prepares the prompts, reads the pasted replies and adds the tasks that the user left. */
class NewTasksViewModel(
    private val store: NewTaskStore,
    /** The formats of the exam. */
    private val allTypes: List<String>,
    private val copy: (String) -> Unit,
    handle: SavedStateHandle,
) : ViewModel() {
    private val saved = NewTasksSaved(handle)

    private val current = MutableStateFlow(
        NewTasksUi(
            isAuto = saved.isAuto,
            topics = saved.topics,
            types = saved.types ?: allTypes.toSet(),
            count = saved.count,
        ),
    )
    val ui: StateFlow<NewTasksUi> = current

    init {
        readSavedReplies()
    }

    fun setAuto(isAuto: Boolean) {
        saved.isAuto = isAuto
        current.update { it.copy(isAuto = isAuto, notice = null) }
    }

    fun switchTopic(topic: String) {
        val topics = current.value.topics.switch(topic)

        saved.topics = topics
        current.update { it.copy(topics = topics, notice = null) }
    }

    fun switchType(type: String) {
        val types = current.value.types.switch(type)

        saved.types = types
        current.update { it.copy(types = types, notice = null) }
    }

    fun setCount(count: Int) {
        saved.count = count
        current.update { it.copy(count = count, notice = null) }
    }

    fun copyPrompt() = run(Spot.PROMPT) {
        val choice = readChoice()

        if (choice.topics.isEmpty()) {
            show(Notice.NoOpenTopic(Spot.PROMPT))
            return@run
        }

        val prepared = store.prepare(choice.topics, choice.types, choice.count)
        val missing = prepared.withoutTheory.map { it.name }
        val order = prepared.order

        if (order == null) {
            show(Notice.NoTheory(missing, Spot.PROMPT))
            return@run
        }

        copy(store.writePrompt(order))
        saved.promptOrder = choice
        show(Notice.PromptCopied(missing))
    }

    /** [text] is what the clipboard had after the tap. */
    fun pasteReply(text: String?) {
        val reply = accept(text, Spot.REPLY) ?: return

        run(Spot.REPLY) {
            // The reply belongs to the copied prompt, also if the choice was changed after it.
            val choice = saved.promptOrder ?: readChoice()
            val order = prepareOrder(choice, Spot.REPLY) ?: return@run
            val read = store.readReply(reply, order)

            saved.reply = reply
            saved.replyOrder = choice
            saved.check = null
            saved.off = emptySet()

            current.update { it.copy(reply = read, checks = emptyMap(), off = emptySet()) }
        }
    }

    fun copyCheckPrompt() = run(Spot.CHECK) {
        copy(store.writeCheckPrompt(current.value.newTasks))
        show(Notice.CheckCopied)
    }

    /** Switches off every task that the other model does not fully agree with. */
    fun pasteCheck(text: String?) {
        val check = accept(text, Spot.CHECK) ?: return

        run(Spot.CHECK) {
            val checks = store.readCheck(check, current.value.newTasks)
            val marked = checks.filterValues { it.isMarked }.keys
            val off = current.value.off + marked

            saved.check = check
            saved.off = off

            current.update { it.copy(checks = checks, off = off) }
        }
    }

    fun switchTask(number: Int) {
        if (current.value.isBusy) return

        val off = current.value.off.switch(number)

        saved.off = off
        current.update { it.copy(off = off, notice = null) }
    }

    fun add() = run(Spot.REPLY) {
        val count = store.add(current.value.chosenTasks)

        saved.forgetTasks()
        current.update { it.copy(reply = null, checks = emptyMap(), off = emptySet()) }
        show(Notice.Added(count))
    }

    /** After the end of the process. The same reply gives the same numbers, so the switches still fit. */
    private fun readSavedReplies() {
        val reply = saved.reply ?: return
        val choice = saved.replyOrder ?: return

        run(Spot.REPLY) {
            val order = prepareOrder(choice, Spot.REPLY) ?: return@run
            val read = store.readReply(reply, order)
            val new = read.tasks.filterNot { it.isRepeated }
            val checks = saved.check?.let { store.readCheck(it, new) }.orEmpty()

            current.update { it.copy(reply = read, checks = checks, off = saved.off) }
        }
    }

    private suspend fun readChoice(): OrderChoice {
        val ui = current.value

        if (ui.isAuto) {
            val topics = store.chooseTopics().map { it.id }

            return OrderChoice(topics, allTypes, ui.count)
        }

        val types = allTypes.filter { it in ui.types }

        return OrderChoice(ui.topics.toList(), types, ui.count)
    }

    /** Gives null and shows why, if there can be no order. */
    private suspend fun prepareOrder(choice: OrderChoice, spot: Spot): TaskOrder? {
        if (choice.topics.isEmpty()) {
            show(Notice.NoOpenTopic(spot))
            return null
        }

        if (choice.types.isEmpty()) {
            // Only possible without a copied prompt: the user unselected every format.
            return prepareOrder(choice.copy(types = allTypes), spot)
        }

        val prepared = store.prepare(choice.topics, choice.types, choice.count)

        if (prepared.order == null) {
            show(Notice.NoTheory(prepared.withoutTheory.map { it.name }, spot))
        }

        return prepared.order
    }

    /** Gives null and shows why, if the pasted text cannot be a reply. */
    private fun accept(text: String?, spot: Spot): String? {
        if (text.isNullOrBlank()) {
            show(Notice.EmptyClipboard(spot))
            return null
        }

        if (text.length > LONGEST_REPLY) {
            show(Notice.TooLong(spot))
            return null
        }

        return text
    }

    private fun show(notice: Notice) {
        current.update { it.copy(notice = notice) }
    }

    /** One action at a time, so a second tap does nothing. */
    private fun run(spot: Spot, action: suspend () -> Unit) {
        if (current.value.isBusy) return

        current.update { it.copy(isBusy = true, notice = null) }

        viewModelScope.launch {
            try {
                action()
            } catch (error: CancellationException) {
                throw error
            } catch (error: BadContentException) {
                show(Notice.BadReply(error.reason, spot))
            } catch (error: Exception) {
                // Only the name: the message can have text of a book.
                Log.w("NewTasks", "Failed: ${error.javaClass.name}")
                show(Notice.Failed(spot))
            }

            current.update { it.copy(isBusy = false) }
        }
    }

    private fun <T> Set<T>.switch(item: T): Set<T> = if (item in this) this - item else this + item
}
