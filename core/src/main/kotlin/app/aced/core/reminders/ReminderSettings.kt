package app.aced.core.reminders

import java.time.LocalTime
import java.time.format.DateTimeParseException

private const val SEPARATOR = ";"
private const val ON = "+"
private const val OFF = "-"

data class Reminder(val time: LocalTime, val isOn: Boolean = true)

/** [isOn] switches all reminders. There are always [REMINDER_COUNT] of them. */
data class ReminderSettings(val isOn: Boolean, val reminders: List<Reminder>) {
    /** Empty if nothing has to be reminded. */
    val activeTimes: List<LocalTime>
        get() = if (isOn) reminders.filter { it.isOn }.map { it.time } else emptyList()

    fun change(index: Int, reminder: Reminder): ReminderSettings =
        copy(reminders = reminders.mapIndexed { place, old -> if (place == index) reminder else old })

    /** For example "+;13:00+;18:00+;21:00-". */
    fun toText(): String {
        val parts = reminders.map { it.time.toString() + sign(it.isOn) }

        return (listOf(sign(isOn)) + parts).joinToString(SEPARATOR)
    }
}

val DEFAULT_REMINDERS = ReminderSettings(
    isOn = false,
    reminders = listOf(13, 18, 21).map { Reminder(LocalTime.of(it, 0)) },
)

val REMINDER_COUNT = DEFAULT_REMINDERS.reminders.size

/** Gives the defaults if nothing is saved or the text is broken, so the app always starts. */
fun readReminderSettings(text: String?): ReminderSettings {
    val parts = text?.split(SEPARATOR) ?: return DEFAULT_REMINDERS

    if (parts.size != REMINDER_COUNT + 1) return DEFAULT_REMINDERS

    val isOn = readSign(parts.first()) ?: return DEFAULT_REMINDERS
    val reminders = parts.drop(1).mapNotNull(::readReminder)

    if (reminders.size != REMINDER_COUNT) return DEFAULT_REMINDERS

    return ReminderSettings(isOn, reminders)
}

private fun readReminder(text: String): Reminder? {
    val isOn = readSign(text.takeLast(1)) ?: return null

    return try {
        Reminder(LocalTime.parse(text.dropLast(1)), isOn)
    } catch (error: DateTimeParseException) {
        null
    }
}

private fun sign(isOn: Boolean): String = if (isOn) ON else OFF

private fun readSign(text: String): Boolean? = when (text) {
    ON -> true
    OFF -> false
    else -> null
}
