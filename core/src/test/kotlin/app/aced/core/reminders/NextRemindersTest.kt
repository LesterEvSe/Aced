package app.aced.core.reminders

import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime
import kotlin.test.Test
import kotlin.test.assertEquals

private val ZONE = ZoneId.of("Europe/Kyiv")
private val TIMES = listOf(LocalTime.of(13, 0), LocalTime.of(18, 0), LocalTime.of(21, 0))

private fun at(text: String): ZonedDateTime = LocalDateTime.parse(text).atZone(ZONE)

private fun next(now: String, times: List<LocalTime> = TIMES, isGoalMet: Boolean = false) =
    nextReminders(times, at(now), isGoalMet)

class NextRemindersTest {
    @Test
    fun beforeAllTimes() = assertEquals(
        listOf(at("2027-01-10T13:00"), at("2027-01-10T18:00"), at("2027-01-10T21:00")),
        next("2027-01-10T08:00"),
    )

    @Test
    fun betweenTheTimes() = assertEquals(
        listOf(at("2027-01-10T18:00"), at("2027-01-10T21:00"), at("2027-01-11T13:00")),
        next("2027-01-10T13:00"),
    )

    @Test
    fun afterAllTimes() = assertEquals(
        listOf(at("2027-01-11T13:00"), at("2027-01-11T18:00"), at("2027-01-11T21:00")),
        next("2027-01-10T22:00"),
    )

    @Test
    fun midnight() {
        val midnight = listOf(LocalTime.MIDNIGHT)

        assertEquals(listOf(at("2027-01-11T00:00")), next("2027-01-10T23:59", midnight))
        assertEquals(listOf(at("2027-01-12T00:00")), next("2027-01-11T00:00", midnight))
    }

    // In Kyiv the clock jumps from 03:00 to 04:00 on 28 March 2027.
    @Test
    fun changeToSummerTime() {
        val skipped = listOf(LocalTime.of(3, 30))

        assertEquals(listOf(at("2027-03-28T04:30")), next("2027-03-28T01:00", skipped))
        assertEquals(listOf(at("2027-03-29T03:30")), next("2027-03-28T05:00", skipped))
        assertEquals(at("2027-03-28T13:00"), next("2027-03-27T22:00").first())
    }

    @Test
    fun metGoalLeavesOnlyLaterDays() = assertEquals(
        listOf(at("2027-01-11T13:00"), at("2027-01-11T18:00"), at("2027-01-11T21:00")),
        next("2027-01-10T08:00", isGoalMet = true),
    )

    @Test
    fun noTimes() = assertEquals(emptyList(), next("2027-01-10T08:00", emptyList()))

    @Test
    fun theSameTimeTwice() = assertEquals(
        listOf(at("2027-01-10T13:00")),
        next("2027-01-10T08:00", listOf(LocalTime.of(13, 0), LocalTime.of(13, 0))),
    )
}
