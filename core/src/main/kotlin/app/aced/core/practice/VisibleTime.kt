package app.aced.core.practice

import kotlin.time.Duration
import kotlin.time.TimeMark
import kotlin.time.TimeSource

private const val MOST_SECONDS = 300L

/** Counts the time of one task, but only while the app is on the screen. */
internal class VisibleTime(private val timeSource: TimeSource) {
    private var before = Duration.ZERO
    private var visibleSince: TimeMark? = null

    fun show() {
        if (visibleSince == null) {
            visibleSince = timeSource.markNow()
        }
    }

    fun hide() {
        before = count()
        visibleSince = null
    }

    /** Starts again from zero for the next task. */
    fun restart() {
        before = Duration.ZERO
        visibleSince = visibleSince?.let { timeSource.markNow() }
    }

    fun seconds(): Int = count().inWholeSeconds.coerceAtMost(MOST_SECONDS).toInt()

    private fun count(): Duration = before + (visibleSince?.elapsedNow() ?: Duration.ZERO)
}
