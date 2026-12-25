package app.aced.core.reminders

import java.time.LocalDate
import java.time.LocalTime
import java.time.ZonedDateTime

/**
 * The next moment of every time, the earliest first. The same time twice gives one moment.
 * If the goal of today is met, today has no more reminders.
 */
fun nextReminders(times: List<LocalTime>, now: ZonedDateTime, isGoalMet: Boolean): List<ZonedDateTime> =
    times.distinct()
        .map { time -> nextMoment(time, now, isGoalMet) }
        .sorted()

private fun nextMoment(time: LocalTime, now: ZonedDateTime, isGoalMet: Boolean): ZonedDateTime {
    val today = now.toLocalDate()
    val atToday = at(today, time, now)

    if (!isGoalMet && atToday.isAfter(now)) return atToday

    return at(today.plusDays(1), time, now)
}

// A time that the change to summer time skips moves one hour later.
private fun at(date: LocalDate, time: LocalTime, now: ZonedDateTime): ZonedDateTime =
    ZonedDateTime.of(date, time, now.zone)
