package app.aced.ui

import androidx.lifecycle.SavedStateHandle
import app.aced.core.newtasks.DEFAULT_TASK_COUNT

/** What an order is made of. It is enough to read a reply again. */
data class OrderChoice(val topics: List<String>, val types: List<String>, val count: Int)

/**
 * Everything of the screen "New tasks" that must survive the end of the process,
 * while the user is in the chat with the model.
 */
class NewTasksSaved(private val handle: SavedStateHandle) {
    var isAuto: Boolean
        get() = handle["auto"] ?: true
        set(value) { handle["auto"] = value }

    var topics: Set<String>
        get() = handle.get<ArrayList<String>>("topics").orEmpty().toSet()
        set(value) { handle["topics"] = ArrayList(value) }

    /** Null until the user changes the formats. */
    var types: Set<String>?
        get() = handle.get<ArrayList<String>>("types")?.toSet()
        set(value) { handle["types"] = value?.let { ArrayList(it) } }

    var count: Int
        get() = handle["count"] ?: DEFAULT_TASK_COUNT
        set(value) { handle["count"] = value }

    /** The order of the last copied prompt. */
    var promptOrder: OrderChoice?
        get() = readOrder("prompt")
        set(value) = writeOrder("prompt", value)

    /** The order with which [reply] was read. */
    var replyOrder: OrderChoice?
        get() = readOrder("reply-order")
        set(value) = writeOrder("reply-order", value)

    var reply: String?
        get() = handle["reply"]
        set(value) { handle["reply"] = value }

    var check: String?
        get() = handle["check"]
        set(value) { handle["check"] = value }

    var off: Set<Int>
        get() = handle.get<IntArray>("off")?.toSet().orEmpty()
        set(value) { handle["off"] = value.toIntArray() }

    /** After "Add": the next prompt and reply start from nothing. The choice stays. */
    fun forgetTasks() {
        promptOrder = null
        replyOrder = null
        reply = null
        check = null
        off = emptySet()
    }

    private fun readOrder(name: String): OrderChoice? {
        val topics = handle.get<ArrayList<String>>("$name-topics") ?: return null
        val types = handle.get<ArrayList<String>>("$name-types") ?: return null
        val count = handle.get<Int>("$name-count") ?: return null

        return OrderChoice(topics, types, count)
    }

    private fun writeOrder(name: String, order: OrderChoice?) {
        handle["$name-topics"] = order?.let { ArrayList(it.topics) }
        handle["$name-types"] = order?.let { ArrayList(it.types) }
        handle["$name-count"] = order?.count
    }
}
