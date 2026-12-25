package app.aced.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import app.aced.core.practice.PracticeRequest

/** The open screens, the visible one last. The first one is always Today. */
class Navigator(saved: List<String> = emptyList()) {
    private var stack by mutableStateOf(restore(saved))

    val current: Screen get() = stack.last()

    /** The keys of all open screens. A screen keeps its scroll position under its key. */
    val keys: List<String> get() = stack.mapIndexed { depth, screen -> "$depth ${screen.toText()}" }

    val canGoBack: Boolean get() = stack.size > 1

    fun open(screen: Screen) {
        if (screen != current) {
            stack = stack + screen
        }
    }

    fun back() {
        if (canGoBack) {
            stack = stack.dropLast(1)
        }
    }

    /** A tab of the bottom bar. Back from it leads to Today. */
    fun openTab(tab: Screen) {
        stack = if (tab == Screen.Today) listOf(tab) else listOf(Screen.Today, tab)
    }

    fun startPractice(request: PracticeRequest) =
        open(Screen.Exercise(System.currentTimeMillis(), request))

    fun save(): ArrayList<String> = ArrayList(stack.map { it.toText() })

    private fun restore(saved: List<String>): List<Screen> =
        saved.mapNotNull(::readScreen).ifEmpty { listOf(Screen.Today) }
}
