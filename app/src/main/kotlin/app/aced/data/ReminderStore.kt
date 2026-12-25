package app.aced.data

import app.aced.core.reminders.ReminderSettings
import app.aced.core.reminders.readReminderSettings

private const val NAME = "reminders"

/** The reminders are one row of the settings, so they are in the backup. */
class ReminderStore(private val database: AcedDatabase) {
    suspend fun read(): ReminderSettings = readReminderSettings(database.decisions().readSetting(NAME))

    suspend fun save(settings: ReminderSettings) =
        database.decisions().saveSetting(SettingRow(NAME, settings.toText()))
}
