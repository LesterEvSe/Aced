package app.aced.core.reminders

import java.time.LocalTime
import kotlin.test.Test
import kotlin.test.assertEquals

class ReminderSettingsTest {
    @Test
    fun savedAndReadAgain() {
        val changed = DEFAULT_REMINDERS.copy(isOn = true).change(2, Reminder(LocalTime.of(0, 5), isOn = false))

        assertEquals("+;13:00+;18:00+;00:05-", changed.toText())
        assertEquals(changed, readReminderSettings(changed.toText()))
        assertEquals(listOf(LocalTime.of(13, 0), LocalTime.of(18, 0)), changed.activeTimes)
    }

    @Test
    fun switchedOffHasNoTimes() = assertEquals(emptyList(), DEFAULT_REMINDERS.activeTimes)

    @Test
    fun brokenTextGivesTheDefaults() {
        val broken = listOf(null, "", "+", "?;13:00+;18:00+;21:00+", "+;13:00+;18:00+;25:00+", "+;13:00+;18:00+;21:00")

        for (text in broken) {
            assertEquals(DEFAULT_REMINDERS, readReminderSettings(text), "Text: $text")
        }
    }
}
