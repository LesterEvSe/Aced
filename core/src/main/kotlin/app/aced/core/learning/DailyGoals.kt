package app.aced.core.learning

import java.time.LocalDate
import java.util.TreeMap

const val DEFAULT_DAILY_GOAL = 10

/** The daily goals of the user. [saved] has the day from which each goal counts. */
class DailyGoals(saved: Map<LocalDate, Int> = emptyMap()) {
    private val byDate = TreeMap(saved)

    init {
        // Every day would meet a goal of 0, and the streak would never end.
        require(saved.values.all { it > 0 }) { "The goal must be at least 1" }
    }

    /** Before the first saved goal the user had the default one. */
    fun goalOf(day: LocalDate): Int = byDate.floorEntry(day)?.value ?: DEFAULT_DAILY_GOAL
}
